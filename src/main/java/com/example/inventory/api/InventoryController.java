package com.example.inventory.api;

import com.example.inventory.dto.InventoryMetadataResponse;
import com.example.inventory.dto.MicroserviceInventoryResponse;
import com.example.inventory.service.InventoryCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryCacheService cacheService;

    @GetMapping("/microservices")
    public Flux<MicroserviceInventoryResponse> getInventory() {
        return Flux.fromIterable(cacheService.getInventory());
    }

    @GetMapping("/metadata")
    public Mono<InventoryMetadataResponse> metadata() {
        List<MicroserviceInventoryResponse> inventory =
                cacheService.getInventory();

        int totalServices = inventory.size();

        int totalClusters = (int) inventory.stream()
                .map(item -> item.account() + ":" + item.region() + ":" + item.cluster())
                .distinct()
                .count();

        int totalNamespaces = (int) inventory.stream()
                .map(item -> item.account() + ":" + item.region() + ":" + item.cluster() + ":" + item.namespace())
                .distinct()
                .count();

        return Mono.just(
                new InventoryMetadataResponse(
                        cacheService.getLastRefresh(),
                        totalServices,
                        totalClusters,
                        totalNamespaces
                )
        );
    }

    @GetMapping("/problems")
    public Flux<MicroserviceInventoryResponse> getProblems() {
        return Flux.fromIterable(
                cacheService.getInventory()
                        .stream()
                        .filter(item -> !"OK".equalsIgnoreCase(item.status()))
                        .toList()
        );
    }

    @GetMapping("/clusters/{cluster}/microservices")
    public Flux<MicroserviceInventoryResponse> getByCluster(
            @PathVariable String cluster
    ) {
        return Flux.fromIterable(
                cacheService.getInventory()
                        .stream()
                        .filter(item -> cluster.equalsIgnoreCase(item.cluster()))
                        .toList()
        );
    }

    @GetMapping("/namespaces/{namespace}/microservices")
    public Flux<MicroserviceInventoryResponse> getByNamespace(
            @PathVariable String namespace
    ) {
        return Flux.fromIterable(
                cacheService.getInventory()
                        .stream()
                        .filter(item -> namespace.equalsIgnoreCase(item.namespace()))
                        .toList()
        );
    }

    @GetMapping("/status/{status}")
    public Flux<MicroserviceInventoryResponse> getByStatus(
            @PathVariable String status
    ) {
        return Flux.fromIterable(
                cacheService.getInventory()
                        .stream()
                        .filter(item -> status.equalsIgnoreCase(item.status()))
                        .toList()
        );
    }
}