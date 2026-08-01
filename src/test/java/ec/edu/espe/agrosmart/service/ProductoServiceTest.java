package ec.edu.espe.agrosmart.service;

import ec.edu.espe.agrosmart.entity.ProductoEntity;
import ec.edu.espe.agrosmart.exception.ProductoNoEncontradoException;
import ec.edu.espe.agrosmart.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

class ProductoServiceTest {

    private List<ProductoEntity> datosDePrueba() {
        return List.of(
                new ProductoEntity("Quinua organica de altura", new BigDecimal("4.50"), 500, "Quinua", "ventas@agrosmart.ec,pedidos@agrosmart.ec"),
                new ProductoEntity("Quinua blanca premium", new BigDecimal("3.80"), 350, "Quinua", "ventas@agrosmart.ec"),
                new ProductoEntity("Quinua roja andina", new BigDecimal("5.20"), 200, "Quinua", "exportaciones@agrosmart.ec"),
                new ProductoEntity("Quinua negra experimental", BigDecimal.ZERO, 50, "Quinua", "ventas@agrosmart.ec"),
                new ProductoEntity("Quinua perlada sin distribuidor", new BigDecimal("4.10"), 120, "Quinua", "")
        );
    }

    @Test
    void obtenerProductosComercializables_conTresValidosYDosInvalidos_debeEmitirSoloLosValidos() {
        // Arrange
        ProductoRepository repo = Mockito.mock(ProductoRepository.class);
        when(repo.findAll()).thenReturn(datosDePrueba());
        ProductoService service = new ProductoService(repo);

        // Act
        Flux<ec.edu.espe.agrosmart.domain.Producto> flujo = service.obtenerProductosComercializables();

        // Assert
        StepVerifier.create(flujo)
                .expectNextCount(3)
                .verifyComplete();
    }

    @Test
    void obtenerProductosComercializables_conTodosInvalidos_debeEmitirSoloElGenerico() {
        // Arrange
        ProductoRepository repo = Mockito.mock(ProductoRepository.class);
        List<ProductoEntity> soloInvalidos = List.of(
                new ProductoEntity("Quinua negra experimental", BigDecimal.ZERO, 50, "Quinua", "ventas@agrosmart.ec"),
                new ProductoEntity("Quinua perlada sin distribuidor", new BigDecimal("4.10"), 120, "Quinua", "")
        );
        when(repo.findAll()).thenReturn(soloInvalidos);
        ProductoService service = new ProductoService(repo);

        // Act
        Flux<ec.edu.espe.agrosmart.domain.Producto> flujo = service.obtenerProductosComercializables();

        // Assert
        StepVerifier.create(flujo)
                .expectNextCount(1) // el producto genérico de defaultIfEmpty
                .verifyComplete();
    }

    @Test
    void buscarPorId_conIdInexistente_debeTerminarEnError() {
        // Arrange
        ProductoRepository repo = Mockito.mock(ProductoRepository.class);
        when(repo.findById(anyLong())).thenReturn(Optional.empty());
        ProductoService service = new ProductoService(repo);

        // Act & Assert
        StepVerifier.create(service.buscarPorId(999L))
                .expectError(ProductoNoEncontradoException.class)
                .verify();
    }
}