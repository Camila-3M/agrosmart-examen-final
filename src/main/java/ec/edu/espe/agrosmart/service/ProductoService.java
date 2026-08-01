package ec.edu.espe.agrosmart.service;

import ec.edu.espe.agrosmart.domain.Producto;
import ec.edu.espe.agrosmart.domain.ProductoFilters;
import ec.edu.espe.agrosmart.exception.ProductoNoEncontradoException;
import ec.edu.espe.agrosmart.mapper.ProductoMapper;
import ec.edu.espe.agrosmart.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import java.math.BigDecimal;
import java.util.Collections;

@Service
public class ProductoService {

    // Producto genérico emitido cuando, tras filtrar, no queda ningún
    // producto comercializable (defaultIfEmpty).
    private static final Producto PRODUCTO_GENERICO = new Producto(
            0L, "SIN PRODUCTOS COMERCIALIZABLES", "N/A", BigDecimal.ZERO, Collections.emptyList());

    private final ProductoRepository repository;

    public ProductoService(ProductoRepository repository) {
        this.repository = repository;
    }

    public Flux<Producto> obtenerProductosComercializables() {
        // fromCallable difiere la consulta: nada se ejecuta hasta que alguien se suscriba.
        return Mono.fromCallable(repository::findAll)
                // boundedElastic: JPA/Hibernate bloquea el hilo. Si esto corriera en el
                // event loop de Netty, un solo hilo bloqueado degradaría TODAS las peticiones.
                .subscribeOn(Schedulers.boundedElastic())
                // Convierte el Mono<List<ProductoEntity>> materializado en un Flux<ProductoEntity>.
                .flatMapMany(Flux::fromIterable)
                // Entidad del ORM -> modelo de dominio inmutable.
                .map(ProductoMapper::toDominio)
                // Transformación 1 a 1 sobre el dominio inmutable (crea una instancia nueva).
                .map(ProductoFilters.A_MAYUSCULAS)
                // Descarta los productos no comercializables (regla de negocio central).
                .filter(ProductoFilters.IS_VALID)
                // Efecto lateral de trazabilidad, sin transformar el flujo.
                .doOnNext(ProductoFilters.LOG_PRODUCTO)
                // Si el filtro dejó el flujo vacío, se emite un producto genérico en su lugar.
                .defaultIfEmpty(PRODUCTO_GENERICO);
    }

    public Mono<Producto> buscarPorId(Long id) {
        return Mono.fromCallable(() -> repository.findById(id))
                .subscribeOn(Schedulers.boundedElastic())
                // Optional vacío -> Mono vacío; Optional con valor -> Mono con valor.
                .flatMap(Mono::justOrEmpty)
                .map(ProductoMapper::toDominio)
                // switchIfEmpty resuelve el "no encontrado" DENTRO del flujo reactivo,
                // sin sacar el valor del contexto reactivo con block() ni un if externo.
                .switchIfEmpty(Mono.error(new ProductoNoEncontradoException(id)));
    }
}