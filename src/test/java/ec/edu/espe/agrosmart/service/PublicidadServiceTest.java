package ec.edu.espe.agrosmart.service;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.test.StepVerifier;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class PublicidadServiceTest {

    @Test
    void generarPublicidad_caminoFeliz_debeEmitirElTextoDelModelo() {
        // Arrange
        AgroSmartAIService ia = Mockito.mock(AgroSmartAIService.class);
        when(ia.generarPublicidad(any(), any()))
                .thenReturn("Quinua organica fresca para tu tienda saludable");
        PublicidadService service = new PublicidadService(ia);

        // Act & Assert
        StepVerifier.create(service.generarPublicidad("Quinua organica de altura",
                        "tiendas de alimentación saludable"))
                .expectNext("Quinua organica fresca para tu tienda saludable")
                .verifyComplete();
    }

    @Test
    void generarPublicidad_cuandoElProveedorFalla_debeEmitirMensajeDeRespaldoSinPropagarError() {
        // Arrange
        AgroSmartAIService ia = Mockito.mock(AgroSmartAIService.class);
        when(ia.generarPublicidad(any(), any()))
                .thenThrow(new RuntimeException("429 Too Many Requests"));
        PublicidadService service = new PublicidadService(ia);

        // Act & Assert
        StepVerifier.create(service.generarPublicidad("Quinua organica de altura",
                        "tiendas de alimentación saludable"))
                .expectNextMatches(texto -> texto.contains("no disponible"))
                .verifyComplete();
    }
}