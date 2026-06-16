package com.example.inventory.service;

import com.example.inventory.dto.MicroserviceInventoryResponse;
import com.example.inventory.dto.PodInventoryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DisplayName("InventoryCacheService - Pruebas del servicio de caché")
class InventoryCacheServiceTest {

    private InventoryCacheService cacheService;
    private List<MicroserviceInventoryResponse> testInventory;

    @BeforeEach
    void setUp() {
        cacheService = new InventoryCacheService();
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
                        List.of("svc1"),
                        List.of("host1.com"),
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
                        List.of("svc2"),
                        List.of("host2.com"),
                        List.of()
                )
        );
    }

    @Test
    @DisplayName("Debe inicializar con inventario vacío")
    void testInitialStateIsEmpty() {
        assertNotNull(cacheService.getInventory());
        assertTrue(cacheService.getInventory().isEmpty());
    }

    @Test
    @DisplayName("Debe inicializar con lastRefresh nulo")
    void testInitialLastRefreshIsNull() {
        assertNull(cacheService.getLastRefresh());
    }

    @Test
    @DisplayName("Debe actualizar el inventario correctamente")
    void testUpdateInventory() {
        cacheService.update(testInventory);

        List<MicroserviceInventoryResponse> cached = cacheService.getInventory();
        assertNotNull(cached);
        assertEquals(2, cached.size());
        assertEquals("service-1", cached.get(0).name());
        assertEquals("service-2", cached.get(1).name());
    }

    @Test
    @DisplayName("Debe actualizar el timestamp de lastRefresh")
    void testUpdateLastRefreshTimestamp() {
        Instant before = Instant.now();
        cacheService.update(testInventory);
        Instant after = Instant.now();

        Instant lastRefresh = cacheService.getLastRefresh();
        assertNotNull(lastRefresh);
        assertTrue(lastRefresh.isAfter(before) || lastRefresh.equals(before));
        assertTrue(lastRefresh.isBefore(after) || lastRefresh.equals(after));
    }

    @Test
    @DisplayName("Debe reemplazar inventario anterior al actualizar")
    void testUpdateReplacesOldInventory() {
        cacheService.update(testInventory);
        assertEquals(2, cacheService.getInventory().size());

        List<MicroserviceInventoryResponse> newInventory = List.of(
                testInventory.get(0)
        );

        cacheService.update(newInventory);
        assertEquals(1, cacheService.getInventory().size());
        assertEquals("service-1", cacheService.getInventory().get(0).name());
    }

    @Test
    @DisplayName("Debe permitir actualización a inventario vacío")
    void testUpdateToEmptyInventory() {
        cacheService.update(testInventory);
        assertFalse(cacheService.getInventory().isEmpty());

        cacheService.update(List.of());
        assertTrue(cacheService.getInventory().isEmpty());
    }

    @Test
    @DisplayName("Debe ser thread-safe en actualizaciones concurrentes")
    void testConcurrentUpdates() throws InterruptedException {
        int threads = 10;
        CountDownLatch latch = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            final int threadNum = i;
            new Thread(() -> {
                try {
                    cacheService.update(testInventory);
                } finally {
                    latch.countDown();
                }
            }).start();
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertNotNull(cacheService.getInventory());
        assertEquals(2, cacheService.getInventory().size());
    }

    @Test
    @DisplayName("Debe ser thread-safe en lecturas concurrentes")
    void testConcurrentReads() throws InterruptedException {
        cacheService.update(testInventory);

        int threads = 10;
        CountDownLatch latch = new CountDownLatch(threads);
        AtomicReference<Exception> exception = new AtomicReference<>();

        for (int i = 0; i < threads; i++) {
            new Thread(() -> {
                try {
                    List<MicroserviceInventoryResponse> inventory = cacheService.getInventory();
                    assertEquals(2, inventory.size());
                    assertNotNull(cacheService.getLastRefresh());
                } catch (Exception e) {
                    exception.set(e);
                } finally {
                    latch.countDown();
                }
            }).start();
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertNull(exception.get());
    }

    @Test
    @DisplayName("Debe retornar lista inmutable o copia del inventario")
    void testInventoryIsNotModifiable() {
        cacheService.update(testInventory);
        List<MicroserviceInventoryResponse> cached = cacheService.getInventory();

        // Intentar modificar la lista retornada no debe afectar el caché
        assertThrows(
                UnsupportedOperationException.class,
                () -> cached.add(testInventory.get(0))
        );
    }

    @Test
    @DisplayName("Debe mantener múltiples actualizaciones independientes")
    void testMultipleUpdatesAreIndependent() {
        cacheService.update(testInventory);
        Instant firstRefresh = cacheService.getLastRefresh();

        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        cacheService.update(List.of(testInventory.get(0)));
        Instant secondRefresh = cacheService.getLastRefresh();

        assertNotEquals(firstRefresh, secondRefresh);
        assertTrue(secondRefresh.isAfter(firstRefresh));
        assertEquals(1, cacheService.getInventory().size());
    }

}

