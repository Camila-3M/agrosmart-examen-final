package ec.edu.espe.agrosmart.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductoFiltersTest {

    @Test
    void isValid_conPrecioMayorACeroYConCorreos_debeSerTrue() {
        // Arrange
        Producto producto = new Producto(1L, "Quinua organica", "Quinua", new BigDecimal("4.50"), List.of("ventas@agrosmart.ec"));

        // Act
        boolean resultado = ProductoFilters.IS_VALID.test(producto);

        // Assert
        assertTrue(resultado);
    }

    @Test
    void isValid_conPrecioCero_debeSerFalse() {
        // Arrange
        Producto producto = new Producto(2L, "Quinua negra", "Quinua", BigDecimal.ZERO, List.of("ventas@agrosmart.ec"));

        // Act
        boolean resultado = ProductoFilters.IS_VALID.test(producto);

        // Assert
        assertFalse(resultado);
    }

    @Test
    void isValid_conListaDeCorreosVacia_debeSerFalse() {
        // Arrange
        Producto producto = new Producto(3L, "Quinua perlada", "Quinua", new BigDecimal("4.10"), List.of());

        // Act
        boolean resultado = ProductoFilters.IS_VALID.test(producto);

        // Assert
        assertFalse(resultado);
    }

    @Test
    void aMayusculas_debeDevolverUnaInstanciaNuevaSinMutarLaOriginal() {
        // Arrange
        Producto original = new Producto(4L, "quinua roja", "Quinua", new BigDecimal("5.20"), List.of("ventas@agrosmart.ec"));

        // Act
        Producto transformado = ProductoFilters.A_MAYUSCULAS.apply(original);

        // Assert
        assertTrue(transformado != original);
        assertTrue("quinua roja".equals(original.getNombre())); // el original no cambió
        assertTrue("QUINUA ROJA".equals(transformado.getNombre()));
    }
}