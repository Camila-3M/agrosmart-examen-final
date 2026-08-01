package ec.edu.espe.agrosmart.config;

import ec.edu.espe.agrosmart.entity.ProductoEntity;
import ec.edu.espe.agrosmart.repository.ProductoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;

@Component
public class DataSeeder implements CommandLineRunner {
    private static final String CATEGORIA = "Quinua";
    private final ProductoRepository repository;

    public DataSeeder(ProductoRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        // Idempotente: si ya hay datos, no se vuelve a sembrar en cada arranque.
        if (repository.count() == 0) {
            repository.save(new ProductoEntity(
                    "Quinua organica de altura",
                    new BigDecimal("4.50"),
                    500,
                    CATEGORIA,
                    "ventas@agrosmart.ec,pedidos@agrosmart.ec"));

            repository.save(new ProductoEntity(
                    "Quinua blanca premium",
                    new BigDecimal("3.80"),
                    350,
                    CATEGORIA,
                    "ventas@agrosmart.ec"));

            repository.save(new ProductoEntity(
                    "Quinua roja andina",
                    new BigDecimal("5.20"),
                    200,
                    CATEGORIA,
                    "exportaciones@agrosmart.ec"));

            // Inválido: precio_usd = 0 (con correos)
            repository.save(new ProductoEntity(
                    "Quinua negra experimental",
                    new BigDecimal("0.00"),
                    50,
                    CATEGORIA,
                    "ventas@agrosmart.ec"));

            // Inválido: lista de correos vacía (con precio > 0)
            repository.save(new ProductoEntity(
                    "Quinua perlada sin distribuidor",
                    new BigDecimal("4.10"),
                    120,
                    CATEGORIA,
                    ""));
        }
    }
}