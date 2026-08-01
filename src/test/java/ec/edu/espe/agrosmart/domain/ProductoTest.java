package ec.edu.espe.agrosmart.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ProductoTest {
    @Test
    void constructor_conDatosValidos_debeExponerlosMedianteGetters() {
        // Arrange
        List<String> correos = new ArrayList<>(List.of("ventas@agrosmart.ec"));

        // Act
        Producto producto = new Producto(1L, "Quinua organica", "Quinua", new BigDecimal("4.50"), correos);

        // Assert
        assertEquals(1L, producto.getId());
        assertEquals("Quinua organica", producto.getNombre());
        assertEquals("Quinua", producto.getCategoria());
        assertEquals(new BigDecimal("4.50"), producto.getPrecioUsd());
        assertEquals(1, producto.getCorreosNotificacion().size());
    }

    @Test
    void constructor_alMutarLaListaOriginalDespuesDeConstruir_noDebeAfectarAlProducto() {
        // Arrange
        List<String> correos = new ArrayList<>();
        correos.add("ventas@agrosmart.ec");
        Producto producto = new Producto(1L, "Quinua organica", "Quinua", new BigDecimal("4.50"), correos);

        // Act: mutamos la lista original DESPUÉS de construir el objeto
        correos.add("intruso@mail.com");

        // Assert: el estado interno del producto no cambió (copia defensiva de entrada)
        assertEquals(1, producto.getCorreosNotificacion().size());
    }

    @Test
    void getCorreosNotificacion_debeDevolverUnaListaDistintaEInmodificable() {
        // Arrange
        List<String> correos = new ArrayList<>(List.of("ventas@agrosmart.ec"));
        Producto producto = new Producto(1L, "Quinua organica", "Quinua", new BigDecimal("4.50"), correos);

        // Act
        List<String> obtenidos = producto.getCorreosNotificacion();

        // Assert: no es la misma referencia (copia defensiva de salida) y es de solo lectura
        assertNotSame(correos, obtenidos);
        assertThrows(UnsupportedOperationException.class, () -> obtenidos.add("otro@mail.com"));
    }
}