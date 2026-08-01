# AgroSmart — Plataforma de Comercialización Agrícola

Proyecto del examen final práctico de Programación Avanzada. Es una aplicación Spring Boot
que expone un catálogo de productos agrícolas de forma reactiva (WebFlux), persistiéndolos
con JPA/Hibernate y generando frases publicitarias para cada producto mediante LangChain4j.

El problema de diseño central que resuelve: **JPA/Hibernate y LangChain4j son
bloqueantes**, mientras que **WebFlux corre sobre el event loop de Netty, que no puede
bloquearse**. Todo el trabajo bloqueante se aísla en `Schedulers.boundedElastic()`.

---

## Mi semilla personal

| Parámetro | Valor | Cómo se obtuvo |
|---|---|---|
| Cédula | 1726356858 | — |
| NN (dos últimos dígitos) | `58` | últimos 2 dígitos de la cédula |
| Nombre de la tabla | `tbl_productos_base_58` | `tbl_productos_base_` + NN |
| Puerto | `8158` | `81` + NN |
| Último dígito de cédula | `8` | — |
| Categoría | Quinua | dígito `8` → tabla de categorías del enunciado |
| Audiencia para el prompt de IA | tiendas de alimentación saludable | según categoría Quinua |

Sembré 5 productos de Quinua: 3 comercializables (`precio_usd > 0` y con correos) y 2
no comercializables (uno con `precio_usd = 0`, otro con la lista de correos vacía).

---

## Arquitectura

```
 HTTP (Netty, event loop — nunca se bloquea)
   │
   ▼
 AgroSmartController          WebFlux: devuelve Mono/Flux, nunca List ni block()
   │
   ▼
 ProductoService               Project Reactor: filter, map, doOnNext,
   │                           defaultIfEmpty, switchIfEmpty
   │
   ├─► Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())
   │        ▼
   │   ProductoRepository (JpaRepository) — BLOQUEANTE
   │        ▼
   │   Hibernate / PostgreSQL → tbl_productos_base_58
   │
   └─► Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())
            ▼
       AgroSmartAIService (@AiService) — BLOQUEANTE (HTTP al modelo)
```

### Estructura de paquetes

```
src/main/java/ec/edu/espe/agrosmart/
├── AgroSmartApplication.java
├── controller/AgroSmartController.java
├── service/
│   ├── ProductoService.java
│   ├── AgroSmartAIService.java
│   └── PublicidadService.java
├── repository/ProductoRepository.java
├── entity/ProductoEntity.java
├── domain/
│   ├── Producto.java
│   └── ProductoFilters.java
├── mapper/ProductoMapper.java
├── exception/
│   ├── ProductoNoEncontradoException.java
│   └── GlobalExceptionHandler.java
└── config/DataSeeder.java
```

Separé `ProductoEntity` (mutable, del ORM) de `Producto` (inmutable, mi dominio) a
propósito: Hibernate necesita constructor vacío y setters para materializar objetos por
reflexión, algo incompatible con la inmutabilidad que exige la Fase 3. `ProductoMapper`
es el único puente entre ambos mundos.

---

## Cómo ejecutar el proyecto

### Requisitos
- Java 21
- Maven
- Docker Desktop corriendo (uso Docker Compose Support, Opción A del enunciado)

### Pasos

```bash
git clone https://github.com/Camila-3M/agrosmart-final-maldonado.git
cd agrosmart-final-maldonado
mvn spring-boot:run
```

Al arrancar, Spring Boot usa `spring-boot-docker-compose` para levantar automáticamente
un contenedor PostgreSQL a partir de `compose.yaml`, con la base `agrosmart_db` y las
credenciales `agrosmart`/`agrosmart`. No hace falta instalar PostgreSQL localmente ni
declarar `spring.datasource.*` a mano: Spring las inyecta al detectar el contenedor.

El log de arranque debe mostrar el perfil `prod` activo y el puerto `8158`:

```
Hibernate: 
    alter table if exists tbl_productos_base_58 
       add constraint UKn8mgplfbcii15hv8av3bky3p7 unique (nombre_producto)
2026-07-31T22:38:20.961-05:00  INFO 31252 --- [agrosmart] [           main] j.LocalContainerEntityManagerFactoryBean : Initialized JPA EntityManagerFactory for persistence unit 'default'
2026-07-31T22:38:22.187-05:00  INFO 31252 --- [agrosmart] [           main] o.s.b.web.embedded.netty.NettyWebServer  : Netty started on port 8158 (http)
2026-07-31T22:38:22.192-05:00  INFO 31252 --- [agrosmart] [           main] e.e.espe.agrosmart.AgroSmartApplication  : Started AgroSmartApplication in 20.775 seconds (process running for 21.146)
```

### Ejecutar las pruebas

```bash
mvn test
```

Salida real obtenida:

```
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running ec.edu.espe.agrosmart.domain.ProductoFiltersTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.066 s -- in ec.edu.espe.agrosmart.domain.ProductoFiltersTest
[INFO] Running ec.edu.espe.agrosmart.domain.ProductoTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.008 s -- in ec.edu.espe.agrosmart.domain.ProductoTest
[INFO] Running ec.edu.espe.agrosmart.service.ProductoServiceTest
WARNING: A Java agent has been loaded dynamically (C:\Users\camil\.m2\repository\net\bytebuddy\byte-buddy-agent\1.14.19\byte-buddy-agent-1.14.19.jar)
WARNING: If a serviceability tool is in use, please run with -XX:+EnableDynamicAgentLoading to hide this warning
WARNING: If a serviceability tool is not in use, please run with -Djdk.instrument.traceUsage for more information
WARNING: Dynamic loading of agents will be disallowed by default in a future release
Java HotSpot(TM) 64-Bit Server VM warning: Sharing is only supported for boot loader classes because bootstrap classpath has been appended
[AgroSmart] producto procesado -> id=null, nombre=QUINUA ORGANICA DE ALTURA
[AgroSmart] producto procesado -> id=null, nombre=QUINUA BLANCA PREMIUM
[AgroSmart] producto procesado -> id=null, nombre=QUINUA ROJA ANDINA
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.098 s -- in ec.edu.espe.agrosmart.service.ProductoServiceTest
[INFO] Running ec.edu.espe.agrosmart.service.PublicidadServiceTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.091 s -- in ec.edu.espe.agrosmart.service.PublicidadServiceTest
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  4.564 s
[INFO] Finished at: 2026-07-31T23:15:38-05:00
[INFO] ------------------------------------------------------------------------
```

Las pruebas mockean `ProductoRepository` y `AgroSmartAIService` con Mockito, por lo que
corren sin necesidad de PostgreSQL ni conexión a internet.

---

## Endpoints

| Método | Ruta | Retorno | Descripción |
|---|---|---|---|
| `GET` | `/api/productos` | `Flux<Producto>` | Productos comercializables (válidos) |
| `GET` | `/api/productos/{id}` | `Mono<Producto>` | Producto por id; `404` si no existe |
| `GET` | `/api/agrosmart/publicidad` | `Mono<String>` | Frase publicitaria generada por IA |

### Ejemplos con `curl`

```bash
curl http://localhost:8158/api/productos
```
```
StatusCode        : 200
StatusDescription : OK
Content           : [{"id":1,"nombre":"QUINUA ORGANICA DE ALTURA","categoria":"Quinua","precioUsd":4.50,"correosNotificacion":["ventas@agrosmart.ec","pedidos@agrosmart.ec"]},{"id":2,"nombre":"QUINUA BLANCA PREMIUM","cate...
RawContent        : HTTP/1.1 200 OK
                    transfer-encoding: chunked
                    Content-Type: application/json
                    
                    [{"id":1,"nombre":"QUINUA ORGANICA DE ALTURA","categoria":"Quinua","precioUsd":4.50,"correosNotificacion":["ventas@agrosm...
Forms             : {}
Headers           : {[transfer-encoding, chunked], [Content-Type, application/json]}
Images            : {}
InputFields       : {}
Links             : {}
ParsedHtml        : mshtml.HTMLDocumentClass
RawContentLength  : 410
```

```bash
curl http://localhost:8158/api/productos/1
```
```
StatusCode        : 200                                                                                                                                                                                                          
StatusDescription : OK
Content           : {"id":1,"nombre":"Quinua organica de altura","categoria":"Quinua","precioUsd":4.50,"correosNotificacion":["ventas@agrosmart.ec","pedidos@agrosmart.ec"]}
RawContent        : HTTP/1.1 200 OK
                    Content-Length: 152
                    Content-Type: application/json
                    
                    {"id":1,"nombre":"Quinua organica de altura","categoria":"Quinua","precioUsd":4.50,"correosNotificacion":["ventas@agrosmart.ec",...
Forms             : {}
Headers           : {[Content-Length, 152], [Content-Type, application/json]}
Images            : {}
InputFields       : {}
Links             : {}
ParsedHtml        : mshtml.HTMLDocumentClass
RawContentLength  : 152
```

```bash
curl -i http://localhost:8158/api/productos/9999
```
```
cmdlet Invoke-WebRequest en la posición 1 de la canalización de comandos
Proporcione valores para los parámetros siguientes:
Uri: 
curl : No se encuentra la unidad. No existe ninguna unidad con el nombre 'http'.
En línea: 1 Carácter: 1
+ curl -i http://localhost:8158/api/productos/9999
+ ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
    + CategoryInfo          : ObjectNotFound: (http:String) [Invoke-WebRequest], DriveNotFoundException
    + FullyQualifiedErrorId : DriveNotFound,Microsoft.PowerShell.Commands.InvokeWebRequestCommand
```

```bash
curl "http://localhost:8158/api/agrosmart/publicidad?producto=Quinua%20organica%20de%20altura&audiencia=tiendas%20de%20alimentaci%C3%B3n%20saludable"
```
```
StatusCode        : 200
StatusDescription : OK
Content           : "Quinua orgánica de altura: el superalimento que tus clientes aman. ¡Salud en cada bocado!"
RawContent        : HTTP/1.1 200 OK
                    Content-Length: 93
                    Content-Type: text/plain;charset=UTF-8
                    
                    "Quinua orgánica de altura: el superalimento que tus clientes aman. ¡Salud en cada bocado!"
Forms             : {}
Headers           : {[Content-Length, 93], [Content-Type, text/plain;charset=UTF-8]}
Images            : {}
InputFields       : {}
Links             : {}
ParsedHtml        : mshtml.HTMLDocumentClass
RawContentLength  : 93
```

El id inexistente responde `404` porque `buscarPorId` termina en
`Mono.error(new ProductoNoEncontradoException(id))` cuando no encuentra el producto, y
`GlobalExceptionHandler` (`@RestControllerAdvice` +
`@ExceptionHandler(ProductoNoEncontradoException.class)`) traduce esa excepción a
`ResponseEntity.status(HttpStatus.NOT_FOUND)`. Sin ese manejador, Spring devolvería un
500 genérico.

---

## Justificación de los operadores reactivos

Todo esto vive en `ProductoService.java`.

**`obtenerProductosComercializables()`**

```java
return Mono.fromCallable(repository::findAll)
        .subscribeOn(Schedulers.boundedElastic())
        .flatMapMany(Flux::fromIterable)
        .map(ProductoMapper::toDominio)
        .map(ProductoFilters.A_MAYUSCULAS)
        .filter(ProductoFilters.IS_VALID)
        .doOnNext(ProductoFilters.LOG_PRODUCTO)
        .defaultIfEmpty(PRODUCTO_GENERICO);
```

- **`Mono.fromCallable(repository::findAll)`**: difiere la consulta bloqueante hasta
  que alguien se suscribe. Usé `fromCallable` y no `Mono.just(repository.findAll())`
  porque `just` evaluaría `findAll()` de inmediato, al armar la cadena, antes de que
  `subscribeOn` pudiera moverlo a otro hilo.
- **`.subscribeOn(Schedulers.boundedElastic())`**: mueve esa llamada bloqueante a un
  pool aparte, dejando libre el event loop de Netty (que solo tiene unos pocos hilos y
  atiende todas las peticiones concurrentes).
- **`.flatMapMany(Flux::fromIterable)`**: convierte el `Mono<List<ProductoEntity>>`
  materializado en un `Flux<ProductoEntity>` elemento por elemento.
- **`.map(ProductoMapper::toDominio)`**: traduce cada entidad del ORM a mi modelo de
  dominio inmutable.
- **`.map(ProductoFilters.A_MAYUSCULAS)`**: transforma el nombre a mayúsculas
  construyendo una instancia nueva de `Producto` (no puede mutar, es inmutable).
- **`.filter(ProductoFilters.IS_VALID)`**: aplica la regla de negocio central que
  descarta productos con `precioUsd <= 0` o sin correos de notificación.
- **`.doOnNext(ProductoFilters.LOG_PRODUCTO)`**: efecto lateral de trazabilidad
  (imprime id y nombre), sin transformar el flujo.
- **`.defaultIfEmpty(PRODUCTO_GENERICO)`**: si el filtro dejó el flujo vacío, emite un
  producto genérico en su lugar, en vez de una lista vacía silenciosa.

**`buscarPorId(Long id)`**

```java
return Mono.fromCallable(() -> repository.findById(id))
        .subscribeOn(Schedulers.boundedElastic())
        .flatMap(Mono::justOrEmpty)
        .map(ProductoMapper::toDominio)
        .switchIfEmpty(Mono.error(new ProductoNoEncontradoException(id)));
```

- **`.flatMap(Mono::justOrEmpty)`**: convierte el `Optional<ProductoEntity>` en un
  `Mono` (vacío si el `Optional` estaba vacío).
- **`.switchIfEmpty(Mono.error(...))`**: si el flujo quedó vacío, lo sustituye por
  **otro publisher completo** en este caso, un `Mono` que termina en error. Usé
  `switchIfEmpty` en vez de `defaultIfEmpty` aquí porque no tiene sentido devolver un
  "producto genérico" cuando alguien pide explícitamente un id que no existe: lo
  correcto es señalar el error, que luego se traduce a HTTP 404.

En resumen: `defaultIfEmpty` sustituye por un **valor**; `switchIfEmpty` sustituye por
un **flujo entero**, que en mi caso es un flujo de error.

---

## El puente bloqueante → reactivo

Netty (el servidor detrás de WebFlux) usa un *event loop*: un puñado de hilos que
atienden **todas** las peticiones concurrentes, cada uno con tareas cortas y no
bloqueantes. `repository.findAll()` (JPA/Hibernate) y la llamada a
`AgroSmartAIService` (HTTP síncrono al modelo) son ambas **bloqueantes**: el hilo que
las ejecuta se queda esperando la respuesta (de PostgreSQL o del proveedor de IA) sin
poder atender nada más mientras tanto.

Si cualquiera de esas llamadas corriera directamente en un hilo del event loop, ese
hilo quedaría secuestrado, y como hay muy pocos hilos de event loop, **todas** las
peticiones concurrentes se verían afectadas, no solo la que originó la llamada
bloqueante. Por eso en `ProductoService` y en `PublicidadService` envuelvo cada llamada
bloqueante en `Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())`:
`boundedElastic` es un pool de hilos diseñado específicamente para tareas de I/O
bloqueante, separado del event loop.

---

## Inmutabilidad y lógica funcional (`domain/`)

`Producto` es una clase `final`, con todos sus atributos `private final` y sin
setters. La lista de correos requiere **dos** copias defensivas:

- **En el constructor** (`new ArrayList<>(correosNotificacion)`): protege el objeto de
  cambios hechos a la lista original *después* de construirlo.
- **En el getter** (`Collections.unmodifiableList(new ArrayList<>(...))`): protege al
  objeto de que alguien modifique la lista que le devuelve el getter.

Si solo existiera la copia del getter, alguien podría seguir mutando la lista original
después de construir el `Producto` y su estado interno cambiaría sin pasar por ningún
método del objeto justo lo que rompe la inmutabilidad. Mi prueba
`constructor_alMutarLaListaOriginalDespuesDeConstruir_noDebeAfectarAlProducto` en
`ProductoTest` demuestra este caso concreto.

`ProductoFilters` define la lógica de negocio como lambdas: `IS_VALID` (`Predicate`),
`LOG_PRODUCTO` (`Consumer`) y `A_MAYUSCULAS` (`Function`, que construye una instancia
nueva de `Producto` en vez de mutar la recibida).

---

## Integración con LangChain4j

`AgroSmartAIService` es una interfaz `@AiService` con un prompt declarado por
`@UserMessage`, con dos variables mapeadas por `@V("producto")` y `@V("audiencia")`. El
modelo se configura únicamente por `properties` (sin `@Bean`), en
`application-prod.properties`:

```properties
langchain4j.open-ai.chat-model.api-key=demo
langchain4j.open-ai.chat-model.model-name=gpt-4o-mini
langchain4j.open-ai.chat-model.timeout=30s
```

Como uso la clave demo compartida de LangChain4j, la llamada puede fallar por cuota
agotada. `PublicidadService` aísla la llamada en `boundedElastic`, le pone un
`timeout(Duration.ofSeconds(30))` y, si falla, la recupera con `onErrorResume` en vez
de propagar el error y tumbar el endpoint:

```java
return Mono.fromCallable(() -> aiService.generarPublicidad(producto, audiencia))
        .subscribeOn(Schedulers.boundedElastic())
        .timeout(Duration.ofSeconds(30))
        .onErrorResume(e -> Mono.just(
                "Publicidad no disponible en este momento (" + e.getClass().getSimpleName() + ")"));
```

---

## Evidencias

Las capturas de arranque, `psql \d`, los 4 `curl` y las pruebas en verde están en
[`docs/evidencias/`](docs/evidencias/), commiteadas dentro del historial para que
queden fechadas.

---

## Declaración de integridad académica

Este repositorio es de mi autoría individual. El enlace a mi video de defensa oral está
declarado en `IDENTIDAD.md`, junto con mi semilla personal y la verificación de acceso
en incógnito.