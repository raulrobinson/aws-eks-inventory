package com.example.inventory.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("InventoryMetadataResponse - Pruebas del DTO de metadatos")
class InventoryMetadataResponseTest {

    @Test
    @DisplayName("Debe crear una instancia correctamente")
    void testCreation() {
        Instant now = Instant.now();
        InventoryMetadataResponse response = new InventoryMetadataResponse(
                now,
                10,
                5,
                20
        );

        assertNotNull(response);
        assertEquals(now, response.lastRefresh());
        assertEquals(10, response.totalServices());
        assertEquals(5, response.totalClusters());
        assertEquals(20, response.totalNamespaces());
    }

    @Test
    @DisplayName("Debe permitir valores nulos para lastRefresh")
    void testNullLastRefresh() {
        InventoryMetadataResponse response = new InventoryMetadataResponse(
                null,
                0,
                0,
                0
        );

        assertNull(response.lastRefresh());
        assertEquals(0, response.totalServices());
    }

    @Test
    @DisplayName("Debe comparar correctamente dos instancias iguales")
    void testEquality() {
        Instant now = Instant.now();
        InventoryMetadataResponse response1 = new InventoryMetadataResponse(now, 10, 5, 20);
        InventoryMetadataResponse response2 = new InventoryMetadataResponse(now, 10, 5, 20);

        assertEquals(response1, response2);
    }

    @Test
    @DisplayName("Debe generar el mismo hash para instancias iguales")
    void testHashCode() {
        Instant now = Instant.now();
        InventoryMetadataResponse response1 = new InventoryMetadataResponse(now, 10, 5, 20);
        InventoryMetadataResponse response2 = new InventoryMetadataResponse(now, 10, 5, 20);

        assertEquals(response1.hashCode(), response2.hashCode());
    }

}

@DisplayName("MicroserviceInventoryResponse - Pruebas del DTO de microservicios")
class MicroserviceInventoryResponseTest {

    @Test
    @DisplayName("Debe crear una instancia correctamente")
    void testCreation() {
        List<String> services = List.of("api-service", "web-service");
        List<String> ingressHosts = List.of("api.example.com", "web.example.com");
        List<PodInventoryResponse> pods = List.of(
                new PodInventoryResponse("pod-1", "Running", "node-1", "", "", 0),
                new PodInventoryResponse("pod-2", "Running", "node-2", "", "", 0)
        );

        MicroserviceInventoryResponse response = new MicroserviceInventoryResponse(
                "account-1",
                "us-east-1",
                "cluster-1",
                "default",
                "Deployment",
                "my-service",
                "image:v1.0",
                3,
                3,
                3,
                "OK",
                services,
                ingressHosts,
                pods
        );

        assertNotNull(response);
        assertEquals("account-1", response.account());
        assertEquals("us-east-1", response.region());
        assertEquals("cluster-1", response.cluster());
        assertEquals("default", response.namespace());
        assertEquals("Deployment", response.type());
        assertEquals("my-service", response.name());
        assertEquals("image:v1.0", response.image());
        assertEquals(3, response.desiredReplicas());
        assertEquals(3, response.readyReplicas());
        assertEquals(3, response.availableReplicas());
        assertEquals("OK", response.status());
        assertEquals(2, response.services().size());
        assertEquals(2, response.ingressHosts().size());
        assertEquals(2, response.pods().size());
    }

    @Test
    @DisplayName("Debe permitir listas vacías")
    void testEmptyLists() {
        MicroserviceInventoryResponse response = new MicroserviceInventoryResponse(
                "account-1",
                "us-east-1",
                "cluster-1",
                "default",
                "Deployment",
                "my-service",
                "image:v1.0",
                0,
                0,
                0,
                "STOPPED",
                List.of(),
                List.of(),
                List.of()
        );

        assertTrue(response.services().isEmpty());
        assertTrue(response.ingressHosts().isEmpty());
        assertTrue(response.pods().isEmpty());
    }

    @Test
    @DisplayName("Debe comparar correctamente dos instancias iguales")
    void testEquality() {
        List<PodInventoryResponse> pods = List.of();
        MicroserviceInventoryResponse response1 = new MicroserviceInventoryResponse(
                "account-1", "us-east-1", "cluster-1", "default", "Deployment",
                "my-service", "image:v1.0", 3, 3, 3, "OK",
                List.of(), List.of(), pods
        );
        MicroserviceInventoryResponse response2 = new MicroserviceInventoryResponse(
                "account-1", "us-east-1", "cluster-1", "default", "Deployment",
                "my-service", "image:v1.0", 3, 3, 3, "OK",
                List.of(), List.of(), pods
        );

        assertEquals(response1, response2);
    }

}

@DisplayName("PodInventoryResponse - Pruebas del DTO de pods")
class PodInventoryResponseTest {

    @Test
    @DisplayName("Debe crear una instancia correctamente")
    void testCreation() {
        PodInventoryResponse response = new PodInventoryResponse(
                "pod-1",
                "Running",
                "node-1",
                "OK",
                "Pod is running",
                0
        );

        assertNotNull(response);
        assertEquals("pod-1", response.name());
        assertEquals("Running", response.phase());
        assertEquals("node-1", response.nodeName());
        assertEquals("OK", response.reason());
        assertEquals("Pod is running", response.message());
        assertEquals(0, response.restartCount());
    }

    @Test
    @DisplayName("Debe permitir valores nulos")
    void testNullValues() {
        PodInventoryResponse response = new PodInventoryResponse(
                "pod-1",
                null,
                null,
                null,
                null,
                0
        );

        assertNull(response.phase());
        assertNull(response.nodeName());
        assertNull(response.reason());
        assertNull(response.message());
    }

    @Test
    @DisplayName("Debe manejar múltiples reinicios")
    void testMultipleRestarts() {
        PodInventoryResponse response = new PodInventoryResponse(
                "pod-crashed",
                "CrashLoopBackOff",
                "node-1",
                "BackOff",
                "Container crashed",
                5
        );

        assertEquals("CrashLoopBackOff", response.phase());
        assertEquals(5, response.restartCount());
    }

    @Test
    @DisplayName("Debe comparar correctamente dos instancias iguales")
    void testEquality() {
        PodInventoryResponse response1 = new PodInventoryResponse(
                "pod-1", "Running", "node-1", "OK", "Running", 0
        );
        PodInventoryResponse response2 = new PodInventoryResponse(
                "pod-1", "Running", "node-1", "OK", "Running", 0
        );

        assertEquals(response1, response2);
    }

}

