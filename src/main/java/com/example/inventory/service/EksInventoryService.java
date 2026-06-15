package com.example.inventory.service;

import com.example.inventory.aws.EksTokenGenerator;
import com.example.inventory.config.InventoryProperties;
import com.example.inventory.dto.MicroserviceInventoryResponse;
import com.example.inventory.dto.PodInventoryResponse;
import io.fabric8.kubernetes.api.model.*;
import io.fabric8.kubernetes.api.model.networking.v1.Ingress;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.networking.v1.IngressRule;
import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.KubernetesClientBuilder;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.eks.EksClient;

import java.util.*;
import java.util.stream.Collectors;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class EksInventoryService {

    private final InventoryProperties properties;
    private final EksTokenGenerator tokenGenerator = new EksTokenGenerator();

    public Flux<MicroserviceInventoryResponse> inventory() {
        return Flux.fromIterable(properties.accounts())
                .flatMap(account ->
                        Mono.fromCallable(() -> inventoryAccountBlocking(account))
                                .subscribeOn(Schedulers.boundedElastic())
                                .flatMapMany(Flux::fromIterable)
                );
    }

    private List<MicroserviceInventoryResponse> inventoryAccountBlocking(
            InventoryProperties.AccountConfig account
    ) {
        Region region = Region.of(account.region());

        try (EksClient eksClient = EksClient.builder()
                .region(region)
                .credentialsProvider(ProfileCredentialsProvider.create(account.awsProfile()))
                .build()) {

            List<String> clusters = eksClient.listClusters().clusters();

            List<MicroserviceInventoryResponse> result = new ArrayList<>();

            for (String clusterName : clusters) {
                result.addAll(
                        inventoryClusterBlocking(account, eksClient, clusterName)
                );
            }

            return result;
        }
    }

    private List<MicroserviceInventoryResponse> inventoryClusterBlocking(
            InventoryProperties.AccountConfig account,
            EksClient eksClient,
            String clusterName
    ) {
        var cluster = eksClient.describeCluster(r -> r.name(clusterName)).cluster();

        String token = tokenGenerator.generateToken(
                clusterName,
                account.awsProfile(),
                account.region()
        );

        Config config = new Config();
        config.setMasterUrl(cluster.endpoint());
        config.setOauthToken(token);
        config.setCaCertData(cluster.certificateAuthority().data());
        config.setTrustCerts(false);

        try (var client = new KubernetesClientBuilder().withConfig(config).build()) {

            List<Deployment> deployments = client.apps()
                    .deployments()
                    .inAnyNamespace()
                    .list()
                    .getItems();

            List<Pod> pods = client.pods()
                    .inAnyNamespace()
                    .list()
                    .getItems();

            List<Service> services = client.services()
                    .inAnyNamespace()
                    .list()
                    .getItems();

            List<Ingress> ingresses = client.network()
                    .v1()
                    .ingresses()
                    .inAnyNamespace()
                    .list()
                    .getItems();

            Set<String> ignoredNamespaces = new HashSet<>(Optional.ofNullable(properties.ignoredNamespaces())
                    .orElse(List.of()));

            return deployments.stream()
                    .filter(deployment -> !ignoredNamespaces.contains(
                            deployment.getMetadata().getNamespace()
                    ))
                    .map(deployment -> mapDeployment(
                            account,
                            clusterName,
                            deployment,
                            pods,
                            services,
                            ingresses
                    ))
                    .toList();
        }
    }

    private MicroserviceInventoryResponse mapDeployment(
            InventoryProperties.AccountConfig account,
            String clusterName,
            Deployment deployment,
            List<Pod> allPods,
            List<Service> allServices,
            List<Ingress> allIngresses
    ) {
        String namespace = deployment.getMetadata().getNamespace();
        String deploymentName = deployment.getMetadata().getName();

        Integer desired = Optional.ofNullable(deployment.getSpec().getReplicas()).orElse(0);
        Integer ready = Optional.ofNullable(deployment.getStatus().getReadyReplicas()).orElse(0);
        Integer available = Optional.ofNullable(deployment.getStatus().getAvailableReplicas()).orElse(0);

        String status = resolveStatus(desired, available);

        Map<String, String> selectorLabels = Optional.ofNullable(deployment.getSpec().getSelector())
                .map(LabelSelector::getMatchLabels)
                .orElse(Map.of());

        List<Pod> deploymentPods = allPods.stream()
                .filter(pod -> namespace.equals(pod.getMetadata().getNamespace()))
                .filter(pod -> matchLabels(
                        pod.getMetadata().getLabels(),
                        selectorLabels
                ))
                .toList();

        List<String> serviceNames = allServices.stream()
                .filter(service -> namespace.equals(service.getMetadata().getNamespace()))
                .filter(service -> serviceMatchesDeployment(service, selectorLabels))
                .map(service -> service.getMetadata().getName())
                .toList();

        List<String> ingressHosts = allIngresses.stream()
                .filter(ingress -> namespace.equals(ingress.getMetadata().getNamespace()))
                .filter(ingress -> ingress.getSpec() != null)
                .filter(ingress -> ingress.getSpec().getRules() != null)
                .flatMap(ingress -> ingress.getSpec().getRules().stream())
                .map(IngressRule::getHost)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        String image = deployment.getSpec()
                .getTemplate()
                .getSpec()
                .getContainers()
                .stream()
                .map(Container::getImage)
                .collect(Collectors.joining(", "));

        return new MicroserviceInventoryResponse(
                account.name(),
                account.region(),
                clusterName,
                namespace,
                "Deployment",
                deploymentName,
                image,
                desired,
                ready,
                available,
                status,
                serviceNames,
                ingressHosts,
                deploymentPods.stream()
                        .map(this::mapPod)
                        .toList()
        );
    }

    private String resolveStatus(Integer desired, Integer available) {
        if (desired == 0) {
            return "STOPPED";
        }

        if (available.equals(desired)) {
            return "OK";
        }

        if (available > 0) {
            return "DEGRADED";
        }

        return "DOWN";
    }

    private boolean serviceMatchesDeployment(
            Service service,
            Map<String, String> deploymentSelectorLabels
    ) {
        Map<String, String> serviceSelector = Optional.ofNullable(service.getSpec())
                .map(ServiceSpec::getSelector)
                .orElse(Map.of());

        if (serviceSelector.isEmpty() || deploymentSelectorLabels.isEmpty()) {
            return false;
        }

        return matchLabels(deploymentSelectorLabels, serviceSelector);
    }

    private boolean matchLabels(
            Map<String, String> sourceLabels,
            Map<String, String> expectedLabels
    ) {
        if (sourceLabels == null || expectedLabels == null || expectedLabels.isEmpty()) {
            return false;
        }

        return expectedLabels.entrySet()
                .stream()
                .allMatch(entry ->
                        entry.getValue().equals(sourceLabels.get(entry.getKey()))
                );
    }

    private PodInventoryResponse mapPod(Pod pod) {
        String reason = pod.getStatus() != null ? pod.getStatus().getReason() : null;
        String message = pod.getStatus() != null ? pod.getStatus().getMessage() : null;

        if ((reason == null || reason.isBlank()) && pod.getStatus() != null && pod.getStatus().getConditions() != null) {
            reason = pod.getStatus().getConditions()
                    .stream()
                    .filter(condition -> "PodScheduled".equals(condition.getType()))
                    .map(PodCondition::getReason)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);

            message = pod.getStatus().getConditions()
                    .stream()
                    .filter(condition -> "PodScheduled".equals(condition.getType()))
                    .map(PodCondition::getMessage)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(message);
        }

        int restartCount = Optional.ofNullable(pod.getStatus())
                .map(PodStatus::getContainerStatuses)
                .orElse(List.of())
                .stream()
                .mapToInt(containerStatus ->
                        Optional.ofNullable(containerStatus.getRestartCount()).orElse(0)
                )
                .sum();

        return new PodInventoryResponse(
                pod.getMetadata().getName(),
                pod.getStatus() != null ? pod.getStatus().getPhase() : null,
                pod.getSpec() != null ? pod.getSpec().getNodeName() : null,
                reason,
                message,
                restartCount
        );
    }
}