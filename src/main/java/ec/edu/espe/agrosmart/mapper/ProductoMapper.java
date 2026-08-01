package ec.edu.espe.agrosmart.mapper;

import ec.edu.espe.agrosmart.domain.Producto;
import ec.edu.espe.agrosmart.entity.ProductoEntity;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class ProductoMapper {

    private ProductoMapper() {
    }

    public static Producto toDominio(ProductoEntity entity) {
        List<String> correos = toListaCorreos(entity.getCorreosNotificacion());
        return new Producto(
                entity.getIdProducto(),
                entity.getNombreProducto(),
                entity.getCategoria(),
                entity.getPrecioUsd(),
                correos);
    }

    private static List<String> toListaCorreos(String correosCsv) {
        if (correosCsv == null || correosCsv.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(correosCsv.split(","))
                .map(String::trim)
                .filter(correo -> !correo.isEmpty())
                .toList();
    }
}