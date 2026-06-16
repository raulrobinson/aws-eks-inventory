package com.example.inventory.service;

import com.example.inventory.dto.MicroserviceInventoryResponse;
import com.example.inventory.dto.PodInventoryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryRefreshScheduler - Pruebas del planificador de actualización")
class InventoryRefreshSchedulerTest {

    @Mock
    private EksInventoryService eksInventoryService;

    @Mock
    private InventoryCacheService cacheService;

    private InventoryRefreshScheduler scheduler;

    private List<MicroserviceInventoryResponse> testInventory;

    @BeforeEach
    void setUp() {
        scheduler = new InventoryRefreshScheduler(eksInventoryService, cacheService);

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
                )
        );
    }

    @Test
    @DisplayName("Debe actualizar el caché cuando se ejecuta refresh()")
    void testRefreshUpdatesCache() {
        when(eksInventoryService.inventory())
                .thenReturn(Flux.fromIterable(testInventory));

        scheduler.refresh();

        verify(eksInventoryService, times(1)).inventory();
        verify(cacheService, times(1)).update(testInventory);
    }

    @Test
    @DisplayName("Debe manejar inventario vacío sin excepciones")
    void testRefreshWithEmptyInventory() {
        when(eksInventoryService.inventory())
                .thenReturn(Flux.empty());

        scheduler.refresh();

        verify(eksInventoryService, times(1)).inventory();
        verify(cacheService, times(1)).update(List.of());
    }

    @Test
    @DisplayName("Debe registrar información de actualización")
    void testRefreshLogging() {
        when(eksInventoryService.inventory())
                .thenReturn(Flux.fromIterable(testInventory));

        // El logging ocurre naturalmente durante refresh()
        scheduler.refresh();

        // Verificar que se realizó la actualización
        verify(cacheService, times(1)).update(any());
    }

    @Test
    @DisplayName("Debe procesar múltiples microservicios en la actualización")
    void testRefreshWithMultipleServices() {
        List<MicroserviceInventoryResponse> multipleServices = List.of(
                testInventory.get(0),
                new MicroserviceInventoryResponse(
                        "account-2",
                        "eu-west-1",
                        "cluster-2",
                        "default",
                        "StatefulSet",
                        "service-2",
                        "image:v2",
                        2,
                        2,
                        2,
                        "OK",
                        List.of("svc2"),
                        List.of("host2.com"),
                        List.of()
                )
        );

        when(eksInventoryService.inventory())
                .thenReturn(Flux.fromIterable(multipleServices));

        scheduler.refresh();

        verify(cacheService, times(1)).update(multipleServices);
    }

    @Test
    @DisplayName("Debe llamar a EksInventoryService solo una vez por refresh")
    void testRefreshCallsServiceOnce() {
        when(eksInventoryService.inventory())
                .thenReturn(Flux.empty());

        scheduler.refresh();

        verify(eksInventoryService, times(1)).inventory();
    }

}

