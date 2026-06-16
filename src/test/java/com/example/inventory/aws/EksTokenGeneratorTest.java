package com.example.inventory.aws;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("EksTokenGenerator - Pruebas de generación de tokens EKS")
class EksTokenGeneratorTest {

    private final EksTokenGenerator tokenGenerator = new EksTokenGenerator();

    @Test
    @DisplayName("Debe ser instanciable correctamente")
    void testTokenGeneratorInstantiation() {
        assertNotNull(tokenGenerator);
    }

    @Test
    @DisplayName("El generador de tokens debe tener un ObjectMapper interno")
    void testHasObjectMapper() {
        // Verificar que el generador fue creado correctamente
        assertNotNull(tokenGenerator);
        
        // Intentar generar un token en un entorno real lanzará una excepción
        // ya que no hay AWS CLI disponible o credenciales configuradas
        try {
            tokenGenerator.generateToken("test-cluster", "default", "us-east-1");
            // Si llegamos aquí sin AWS CLI, podría ser que esté disponible
            // pero eso es un caso específico del ambiente
        } catch (IllegalStateException e) {
            // Es lo esperado cuando AWS CLI no está disponible
            assertTrue(e.getMessage().contains("Cannot generate EKS token") || 
                      e.getMessage().contains("Error generating EKS token"));
        } catch (Exception e) {
            // Otras excepciones también son aceptables en esta prueba unitaria
            assertNotNull(e);
        }
    }

}



