package com.example.inventory;

import com.example.inventory.api.InventoryController;
import com.example.inventory.dto.MicroserviceInventoryResponse;
import com.example.inventory.dto.PodInventoryResponse;
import com.example.inventory.service.InventoryCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class MainApplicationTests {

    @Autowired
    private InventoryCacheService cacheService;

    @Autowired
    private InventoryController controller;

    private List<MicroserviceInventoryResponse> testInventory;

    @BeforeEach
    void setUp() {
        testInventory = List.of(
                new MicroserviceInventoryResponse(
                        "account-1",
                        "us-east-1",
                        "cluster-1",
                        "default",
                        "Deployment",
                        "service-1",
                        "image:v1",
                        3,
                        3,
                        3,
                        "OK",
                        List.of("service1.example.com"),
                        List.of("https://service1.example.com"),
                        List.of(new PodInventoryResponse("pod-1", "Running", "node-1", "", "", 0))
                ),
                new MicroserviceInventoryResponse(
                        "account-1",
                        "us-east-1",
                        "cluster-1",
                        "kube-system",
                        "Deployment",
                        "service-2",
                        "image:v2",
                        1,
                        0,
                        0,
                        "ERROR",
                        List.of("service2.example.com"),
                        List.of("https://service2.example.com"),
                        List.of(new PodInventoryResponse("pod-2", "CrashLoopBackOff", "node-2", "BackOff", "Init error", 5))
                ),
                new MicroserviceInventoryResponse(
                        "account-2",
                        "eu-west-1",
                        "cluster-2",
                        "default",
                        "StatefulSet",
                        "service-3",
                        "image:v3",
                        2,
                        2,
                        2,
                        "OK",
                        List.of("service3.example.com"),
                        List.of("https://service3.example.com"),
                        List.of(new PodInventoryResponse("pod-3", "Running", "node-3", "", "", 0))
                )
        );
    }

    @Test
    void contextLoads() {
        assertNotNull(cacheService);
        assertNotNull(controller);
    }

    @Test
    void testCacheServiceUpdate() {
        cacheService.update(testInventory);

        List<MicroserviceInventoryResponse> cached = cacheService.getInventory();
        assertEquals(3, cached.size());
        assertEquals("service-1", cached.get(0).name());
        assertEquals("service-2", cached.get(1).name());
        assertEquals("service-3", cached.get(2).name());
    }

    @Test
    void testCacheServiceLastRefresh() {
        Instant before = Instant.now();
        cacheService.update(testInventory);
        Instant after = Instant.now();

        Instant lastRefresh = cacheService.getLastRefresh();
        assertNotNull(lastRefresh);
        assertTrue(lastRefresh.isAfter(before) || lastRefresh.equals(before));
        assertTrue(lastRefresh.isBefore(after) || lastRefresh.equals(after));
    }

    @Test
    void testControllerGetInventory() {
        cacheService.update(testInventory);

        StepVerifier.create(controller.getInventory())
                .expectNextCount(3)
                .verifyComplete();
    }

    @Test
    void testControllerGetProblems() {
        cacheService.update(testInventory);

        StepVerifier.create(controller.getProblems())
                .expectNextMatches(item -> "ERROR".equalsIgnoreCase(item.status()))
                .verifyComplete();
    }

    @Test
    void testControllerGetByCluster() {
        cacheService.update(testInventory);

        StepVerifier.create(controller.getByCluster("cluster-1"))
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    void testControllerGetByNamespace() {
        cacheService.update(testInventory);

        StepVerifier.create(controller.getByNamespace("default"))
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    void testControllerGetByStatus() {
        cacheService.update(testInventory);

        StepVerifier.create(controller.getByStatus("OK"))
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    void testControllerMetadata() {
        cacheService.update(testInventory);

        StepVerifier.create(controller.metadata())
                .expectNextMatches(metadata ->
                    metadata.totalServices() == 3 &&
                    metadata.totalClusters() == 2 &&
                    metadata.totalNamespaces() == 3
                )
                .verifyComplete();
    }

    @Test
    void testControllerMetadataEmptyInventory() {
        cacheService.update(List.of());

        StepVerifier.create(controller.metadata())
                .expectNextMatches(metadata ->
                    metadata.totalServices() == 0 &&
                    metadata.totalClusters() == 0 &&
                    metadata.totalNamespaces() == 0
                )
                .verifyComplete();
    }

}
