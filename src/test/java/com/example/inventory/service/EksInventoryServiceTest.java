package com.example.inventory.service;

import com.example.inventory.config.InventoryProperties;
import com.example.inventory.dto.MicroserviceInventoryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.test.StepVerifier;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("EksInventoryService - Pruebas de integración con AWS EKS")
class EksInventoryServiceTest {

    private EksInventoryService eksInventoryService;
    private InventoryProperties inventoryProperties;

    @BeforeEach
    void setUp() {
        // Crear configuración de prueba con una cuenta vacía
        List<InventoryProperties.AccountConfig> accounts = List.of(
                new InventoryProperties.AccountConfig("test-account", "us-east-1", "default")
        );
        inventoryProperties = new InventoryProperties(accounts, List.of("kube-system", "kube-public"));
        eksInventoryService = new EksInventoryService(inventoryProperties);
    }

    @Test
    @DisplayName("El servicio debe ser instanciado correctamente")
    void testServiceInstantiation() {
        assertNotNull(eksInventoryService);
    }

    @Test
    @DisplayName("El método inventory() debe retornar un Flux")
    void testInventoryReturnsFlux() {
        assertNotNull(eksInventoryService.inventory());
    }

    @Test
    @DisplayName("Debe manejar cuentas vacías sin excepciones")
    void testInventoryWithNoAccounts() {
        InventoryProperties emptyProperties = new InventoryProperties(
                List.of(),
                List.of("kube-system")
        );
        eksInventoryService = new EksInventoryService(emptyProperties);

        StepVerifier.create(eksInventoryService.inventory())
                .expectNextCount(0)
                .verifyComplete();
    }

    @Test
    @DisplayName("Debe validar que se ignoran namespaces configurados")
    void testIgnoredNamespaces() {
        assertNotNull(inventoryProperties.ignoredNamespaces());
        assertTrue(inventoryProperties.ignoredNamespaces().contains("kube-system"));
        assertTrue(inventoryProperties.ignoredNamespaces().contains("kube-public"));
    }

    @Test
    @DisplayName("Debe retornar lista de cuentas configuradas")
    void testAccountsConfiguration() {
        assertNotNull(inventoryProperties.accounts());
        assertEquals(1, inventoryProperties.accounts().size());

        InventoryProperties.AccountConfig account = inventoryProperties.accounts().get(0);
        assertEquals("test-account", account.name());
        assertEquals("us-east-1", account.region());
        assertEquals("default", account.awsProfile());
    }

    @Test
    @DisplayName("El flux de inventario debe ser creado sin excepciones")
    void testInventoryFluxCreation() {
        assertNotNull(eksInventoryService.inventory());
        // En pruebas unitarias sin AWS configurado, el flux simplemente no emitirá elementos
    }

}



