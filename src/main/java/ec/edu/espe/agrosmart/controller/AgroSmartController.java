package ec.edu.espe.agrosmart.controller;

import ec.edu.espe.agrosmart.domain.Producto;
import ec.edu.espe.agrosmart.service.ProductoService;
import ec.edu.espe.agrosmart.service.PublicidadService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
public class AgroSmartController {

    private final ProductoService productoService;
    private final PublicidadService publicidadService;

    public AgroSmartController(ProductoService productoService, PublicidadService publicidadService) {
        this.productoService = productoService;
        this.publicidadService = publicidadService;
    }

    @GetMapping("/api/productos")
    public Flux<Producto> obtenerProductos() {
        return productoService.obtenerProductosComercializables();
    }

    @GetMapping("/api/productos/{id}")
    public Mono<Producto> obtenerProductoPorId(@PathVariable Long id) {
        // Si no existe, ProductoService emite un error que GlobalExceptionHandler
        // traduce a HTTP 404.
        return productoService.buscarPorId(id);
    }

    @GetMapping("/api/agrosmart/publicidad")
    public Mono<String> generarPublicidad(@RequestParam String producto, @RequestParam String audiencia) {
        return publicidadService.generarPublicidad(producto, audiencia);
    }
}