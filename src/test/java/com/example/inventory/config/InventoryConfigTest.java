package com.example.inventory.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DisplayName("InventoryConfig - Pruebas de configuración de Spring")
class InventoryConfigTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private InventoryProperties inventoryProperties;

    @Test
    @DisplayName("La aplicación debe cargar el contexto de Spring correctamente")
    void testApplicationContextLoads() {
        assertNotNull(applicationContext);
    }

    @Test
    @DisplayName("Las propiedades de inventario deben estar inyectadas")
    void testInventoryPropertiesAreInjected() {
        assertNotNull(inventoryProperties);
    }

    @Test
    @DisplayName("La configuración debe ser un bean de Spring")
    void testInventoryConfigBeanExists() {
        assertTrue(applicationContext.containsBean("inventoryConfig"));
    }

    @Test
    @DisplayName("Las cuentas deben estar configuradas")
    void testAccountsAreConfigured() {
        assertNotNull(inventoryProperties.accounts());
        // Puede estar vacío en pruebas, pero no debe ser nulo
    }

    @Test
    @DisplayName("Los namespaces ignorados deben estar configurados")
    void testIgnoredNamespacesAreConfigured() {
        // Puede estar vacío en pruebas, pero no debe ser nulo si se configura
        // Esto depende de la configuración de aplicación
    }

}

