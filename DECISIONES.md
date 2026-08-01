# 🧭 DECISIONES.md — Bitácora de diseño

---

## Datos

- **Nombre:** Camila José Maldonado Reina
- **Cédula:** 1726356858
- **NN (dos últimos dígitos):** 58
- **Categoría asignada (según el último dígito):** Quinua (8)

---

## Fase 1 — Configuración y perfiles

**1.1** ¿Qué archivo activa el perfil `prod` y qué línea exacta lo hace?

> En src/main/resources/application.properties, la línea spring.profiles.active=prod activa el perfil. Esto hace que
> Spring Boot cargue además application-prod.properties, donde está mi puerto y la configuración de LangChain4j.

**1.2** Pega la línea del log de arranque donde se ve tu puerto y el perfil activo.

```
Hibernate: 
    alter table if exists tbl_productos_base_58 
       add constraint UKn8mgplfbcii15hv8av3bky3p7 unique (nombre_producto)
2026-07-31T22:38:20.961-05:00  INFO 31252 --- [agrosmart] [           main] j.LocalContainerEntityManagerFactoryBean : Initialized JPA EntityManagerFactory for persistence unit 'default'
2026-07-31T22:38:22.187-05:00  INFO 31252 --- [agrosmart] [           main] o.s.b.web.embedded.netty.NettyWebServer  : Netty started on port 8158 (http)
2026-07-31T22:38:22.192-05:00  INFO 31252 --- [agrosmart] [           main] e.e.espe.agrosmart.AgroSmartApplication  : Started AgroSmartApplication in 20.775 seconds (process running for 21.146)
```

**1.3** ¿Qué habría pasado si dejabas `ddl-auto=create-drop` en lugar de `update`?
Responde pensando en tus datos sembrados.

> Con create-drop, Hibernate borra el esquema completo al apagar la aplicación y lo vuelve a crear vacío en cada
> arranque. Como mi DataSeeder es idempotente (if (repository.count() == 0)), en cada reinicio volvería a sembrar los 5
> productos desde cero por lo que no habría error de duplicado, pero perdería cualquier dato que hubiera insertado manualmente
> durante las pruebas (por ejemplo si pruebo insertar un producto extra). Con update, en cambio,
> Hibernate solo ajusta el esquema a las entidades sin borrar filas existentes, así que mis datos sobreviven entre
> arranques.

**1.4** ¿Levantaste PostgreSQL con `compose.yaml` (Opción A) o con una instalación local
(Opción B)? ¿Qué ventaja tiene la que elegiste?

> Yo elegí la opción A (`compose.yaml`) porque ya sabía como configurarlo por anteriores trabajos, la principal ventaja
> que yo encontro en usar la opción A es que no necesito revisar versiones ni compatibilidad y sobre todo, por
> comodidad propia.
---

## Fase 2 — Persistencia con JPA/Hibernate

**2.1** ¿Cuál es el nombre exacto de tu tabla y de dónde salió ese nombre?

> Mi tabla es tbl_productos_base_58. El nombre sale de mi semilla por los dos últimos dígitos de mi cédula (172635658)
> son 58, y la regla es tbl_productos_base_ + esos dos dígitos. Lo declaré en ProductoEntity con @Table(name =
> "tbl_productos_base_58").

**2.2** Pega la salida de `psql -d agrosmart_db -c "\d tbl_productos_base_NN"` y
señala dónde se ve la restricción `unique` y el `length` de 120.

```

```

**2.3** ¿Por qué usaste `BigDecimal` y no `double` para `precio_usd`? Relaciónalo con el
tipo que generó Hibernate en PostgreSQL.

> `double` representa números en binario y no puede expresar exactamente cantidades
> decimales como `4.50`, lo que introduce errores de redondeo acumulativos. `BigDecimal`
> representa el valor de forma exacta. En mi entidad declaré `@Column(name = "precio_usd",
> precision = 10, scale = 2)` sobre un campo `BigDecimal`, y Hibernate generó la columna
> como `numeric(10,2)` en PostgreSQL, que también es un tipo decimal exacto.

**2.4** ¿Cómo hiciste idempotente tu siembra y qué pasaría en el segundo arranque si no
lo fuera? (piensa en la restricción `unique` de `nombre_producto`)

> En `DataSeeder.run(...)` envolví toda la siembra en
> `if (repository.count() == 0) { ... }`. Sin ese chequeo, cada arranque intentaría
> volver a insertar los mismos 5 productos con los mismos nombres (ej. "Quinua
> organica de altura"), y como `nombre_producto` tiene `unique = true`, el segundo
> arranque lanzaría una excepción `duplicate key value violates unique constraint` al
> intentar insertar un nombre que ya existe.

---

## Fase 3 — Modelo inmutable y lógica funcional

**3.1** ¿Por qué tienes **dos** clases (`ProductoEntity` y `Producto`) en lugar de una?
¿Qué te impide hacer inmutable directamente la entidad de Hibernate?

> Hibernate necesita materializar objetos por reflexión: exige un constructor vacío y
> setters para poblar los campos después de instanciar el objeto. Eso es
> estructuralmente incompatible con la inmutabilidad, que exige que todo el estado se
> fije de una sola vez en el constructor y nunca vuelva a cambiar. Por eso
> `ProductoEntity` (mutable, con constructor vacío) vive en `entity/`, y `Producto`
> (inmutable) vive en `domain/`; `ProductoMapper.toDominio(...)` es el único puente
> entre ambas.

**3.2** Escribe el código exacto de **tus dos** copias defensivas e indica en qué línea
está cada una.

```java
public Producto(Long id, String nombre, String categoria, BigDecimal precioUsd,
                 List<String> correosNotificacion) {
    this.id = id;
    this.nombre = nombre;
    this.categoria = categoria;
    this.precioUsd = precioUsd;
    this.correosNotificacion = new ArrayList<>(correosNotificacion);
}

public List<String> getCorreosNotificacion() {
    return Collections.unmodifiableList(new ArrayList<>(correosNotificacion));
}
```
> Linea 15 a 21 y de 39 a 41

**3.3** ¿Por qué la copia defensiva **solo en el getter** no sería suficiente? Describe
el ataque concreto que quedaría abierto sobre **tu** clase.

> Si el constructor guardara la referencia original sin copiarla
> (`this.correosNotificacion = correosNotificacion;`), entonces quien construyó el
> objeto podría seguir con una referencia a esa misma lista por fuera. Por ejemplo:
> `List<String> correos = new ArrayList<>(); correos.add("a@x.com"); Producto p = new
> Producto(..., correos); correos.add("intruso@x.com");` aunque nadie llamó a ningún
> método de `p`, su lista interna ahora tendría 2 correos en vez de 1, porque
> `this.correosNotificacion` sigue siendo la misma lista que `correos`. Mi prueba
> `constructor_alMutarLaListaOriginalDespuesDeConstruir_noDebeAfectarAlProducto`
> reproduce exactamente este ataque y confirma que con mi copia defensiva no ocurre.

**3.4** ¿Cómo implementaste `A_MAYUSCULAS` para no mutar el `Producto` recibido?

```java
public static final Function<Producto, Producto> A_MAYUSCULAS = producto ->
        new Producto(
                producto.getId(),
                producto.getNombre() == null ? null : producto.getNombre().toUpperCase(),
                producto.getCategoria(),
                producto.getPrecioUsd(),
                producto.getCorreosNotificacion());
```
> No existe ningún setter en `Producto` para "cambiarle" el nombre, así que la única
> forma de obtener una versión en mayúsculas es construir una instancia completamente
> nueva con `new Producto(...)`, copiando todos los demás campos tal cual y
> transformando solo el nombre. El objeto original (`producto`) nunca se modifica; mi
> prueba `aMayusculas_debeDevolverUnaInstanciaNuevaSinMutarLaOriginal` lo confirma
> comparando que el nombre del original sigue en minúsculas después de la
> transformación.
---

## Fase 4 — Servicio reactivo y aislamiento del bloqueo

**4.1** Pega tu método `obtenerProductosComercializables()` completo.

```java
public Flux<Producto> obtenerProductosComercializables() {
    return Mono.fromCallable(repository::findAll)
            .subscribeOn(Schedulers.boundedElastic())
            .flatMapMany(Flux::fromIterable)
            .map(ProductoMapper::toDominio)
            .map(ProductoFilters.A_MAYUSCULAS)
            .filter(ProductoFilters.IS_VALID)
            .doOnNext(ProductoFilters.LOG_PRODUCTO)
            .defaultIfEmpty(PRODUCTO_GENERICO);
}
```

**4.2** ¿Qué pasa **exactamente** si eliminas
`.subscribeOn(Schedulers.boundedElastic())` de ese método? Si lo probaste, indica qué
hilo aparecía en el log antes y después.

>

**4.3** ¿Por qué `Mono.fromCallable(...)` y no `Mono.just(repository.findAll())`?
(pista: cuándo se ejecuta cada uno)

> `Mono.just(valor)` evalúa su argumento **inmediatamente**, en el hilo que arma la
> cadena reactiva — es decir, `repository.findAll()` se ejecutaría de forma bloqueante
> ANTES de que `subscribeOn` tenga oportunidad de mover algo a otro hilo, porque el
> valor ya se calculó al construir el `Mono`. `Mono.fromCallable(...)` en cambio
> difiere la ejecución: no llama a `repository.findAll()` hasta que alguien se
> suscribe al `Mono`, y para ese momento `subscribeOn(boundedElastic())` ya está
> aplicado, así que la llamada bloqueante ocurre en el hilo correcto desde el
> principio.

**4.4** En **tu** código, ¿dónde usaste `defaultIfEmpty` y dónde `switchIfEmpty`, y por
qué no son intercambiables en esos dos lugares?

> Uso `defaultIfEmpty(PRODUCTO_GENERICO)` en `obtenerProductosComercializables()`:
> si tras el `filter(IS_VALID)` no queda ningún producto, emito un valor de reemplazo
> fijo y el flujo termina normalmente (sin error). Uso
> `switchIfEmpty(Mono.error(new ProductoNoEncontradoException(id)))` en
> `buscarPorId(id)`: si el `findById` no encontró nada, no tiene sentido devolver "un
> producto genérico" — necesito señalar que ESE id específico no existe, y eso se
> traduce después a HTTP 404. No son intercambiables porque `defaultIfEmpty` solo
> puede sustituir por un **valor**, nunca por un flujo de error; si quisiera terminar
> en error tendría que usar `switchIfEmpty`.

**4.5** ¿Por qué `doOnNext` no sirve para transformar el elemento, si aparentemente
"recibe" el producto?

> `doOnNext` recibe un `Consumer<T>`, cuya firma es `void accept(T t)` — no devuelve
> nada. Puede leer el producto y ejecutar un efecto lateral (como mi
> `LOG_PRODUCTO`, que hace `System.out.printf`), pero no puede reemplazar el elemento
> que sigue fluyendo por la cadena. El producto que pasa al siguiente operador después
> de `doOnNext` es exactamente el mismo objeto que entró, sin ninguna modificación.
> Para transformar hace falta `map`, cuyo `Function<T, R>` sí devuelve un valor nuevo.

---

## Fase 5 — Módulo de IA con LangChain4j

**5.1** Pega tu interfaz `AgroSmartAIService` completa.

```java
@AiService
public interface AgroSmartAIService {

    @UserMessage("""
            Redacta una frase publicitaria de máximo 100 caracteres para vender \
            {{producto}} dirigido a {{audiencia}}.""")
    String generarPublicidad(@V("producto") String producto,
                              @V("audiencia") String audiencia);
}
```

**5.2** ¿Qué hace `@V("producto")` y qué pasaría si lo quitaras dejando solo el
parámetro?

> `@V("producto")` le dice a LangChain4j que el valor de ese parámetro debe
> sustituirse en el placeholder `{{producto}}` del prompt de `@UserMessage`. Sin esa
> anotación, LangChain4j no sabría a qué variable del template corresponde cada
> argumento del método, y el prompt fallaría en tiempo de ejecución (o requeriría un
> solo parámetro sin nombre, lo cual no aplica aquí porque tengo dos: `producto` y
> `audiencia`).

**5.3** ¿En qué archivo y con qué líneas configuraste el modelo? ¿Por qué **no** hizo
falta declarar un `@Bean`?

> En `application-prod.properties`:
> ```
> langchain4j.open-ai.chat-model.api-key=demo
> langchain4j.open-ai.chat-model.model-name=gpt-4o-mini
> langchain4j.open-ai.chat-model.timeout=30s
> ```
> No hizo falta un `@Bean` porque el starter
> `langchain4j-open-ai-spring-boot-starter` trae su propia autoconfiguración: al
> detectar esas propiedades en el classpath, construye automáticamente el
> `ChatLanguageModel` y lo registra como bean de Spring. `@AiService` en mi interfaz
> hace que LangChain4j genere una implementación en tiempo de arranque que usa ese
> modelo autoconfigurado.

**5.4** ¿Por qué la llamada a la IA también necesita `boundedElastic`, si no es una
consulta a base de datos?

> Porque también es una operación de I/O bloqueante: `aiService.generarPublicidad(...)`
> hace una petición HTTP síncrona al proveedor del modelo y el hilo que la invoca se
> queda esperando la respuesta de la red, igual que con JPA. La causa (base de datos
> vs. HTTP externo) es distinta, pero el problema para el event loop de Netty es
> idéntico: un hilo bloqueado esperando I/O. Por eso en `PublicidadService` envuelvo la
> llamada en `Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())`, igual
> que hago con el repositorio.

**5.5** Si tu proveedor devolvió un error durante el examen, pega el mensaje real y la
respuesta que produjo tu `onErrorResume`.

```

```

---

## Fase 6 — API reactiva con WebFlux

**6.1** Pega la salida real de tus cuatro `curl`.

```
PS D:\Universidad\ESPE_6_7\PROGRAMACION_AVANZADA\FINAL\agrosmart-final-maldonado> curl http://localhost:8158/api/productos                                                                                                       

Advertencia de seguridad: riesgo de ejecución de script
Invoke-WebRequest analiza el contenido de la página web. El código de script de la página web se puede ejecutar cuando se analiza la página.
      ACCIÓN RECOMENDADA:
      Usa el modificador -UseBasicParsing para evitar la ejecución de código de script.

      ¿Quieres continuar?
    
[S] Sí  [O] Sí a todo  [N] No  [T] No a todo  [U] Suspender  [?] Ayuda (el valor predeterminado es "N"): S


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



PS D:\Universidad\ESPE_6_7\PROGRAMACION_AVANZADA\FINAL\agrosmart-final-maldonado> curl http://localhost:8158/api/productos/1

Advertencia de seguridad: riesgo de ejecución de script
Invoke-WebRequest analiza el contenido de la página web. El código de script de la página web se puede ejecutar cuando se analiza la página.
      ACCIÓN RECOMENDADA:
      Usa el modificador -UseBasicParsing para evitar la ejecución de código de script.

      ¿Quieres continuar?
    
[S] Sí  [O] Sí a todo  [N] No  [T] No a todo  [U] Suspender  [?] Ayuda (el valor predeterminado es "N"): S                                                                                                                       
                                                                                                                                                                                                                                 
                                                                                                                                                                                                                                 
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



PS D:\Universidad\ESPE_6_7\PROGRAMACION_AVANZADA\FINAL\agrosmart-final-maldonado> curl -i http://localhost:8158/api/productos/9999

cmdlet Invoke-WebRequest en la posición 1 de la canalización de comandos
Proporcione valores para los parámetros siguientes:
Uri: 
curl : No se encuentra la unidad. No existe ninguna unidad con el nombre 'http'.
En línea: 1 Carácter: 1
+ curl -i http://localhost:8158/api/productos/9999
+ ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
    + CategoryInfo          : ObjectNotFound: (http:String) [Invoke-WebRequest], DriveNotFoundException
    + FullyQualifiedErrorId : DriveNotFound,Microsoft.PowerShell.Commands.InvokeWebRequestCommand
 
PS D:\Universidad\ESPE_6_7\PROGRAMACION_AVANZADA\FINAL\agrosmart-final-maldonado> curl "http://localhost:8158/api/agrosmart/publicidad?producto=Quinua%20organica%20de%20altura&audiencia=tiendas%20de%20alimentaci%C3%B3n%20saludable"

Advertencia de seguridad: riesgo de ejecución de script
Invoke-WebRequest analiza el contenido de la página web. El código de script de la página web se puede ejecutar cuando se analiza la página.
      ACCIÓN RECOMENDADA:
      Usa el modificador -UseBasicParsing para evitar la ejecución de código de script.

      ¿Quieres continuar?
    
[S] Sí  [O] Sí a todo  [N] No  [T] No a todo  [U] Suspender  [?] Ayuda (el valor predeterminado es "N"): S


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

**6.2** ¿Cómo lograste que el id inexistente responda **404** y no 500?

> `buscarPorId` termina en `Mono.error(new ProductoNoEncontradoException(id))` cuando
> no encuentra el producto. `GlobalExceptionHandler`, anotado con
> `@RestControllerAdvice`, tiene un método `handleNoEncontrado` anotado con
> `@ExceptionHandler(ProductoNoEncontradoException.class)` que intercepta esa
> excepción específica y construye una respuesta con
> `ResponseEntity.status(HttpStatus.NOT_FOUND)`. Sin este manejador, Spring
> devolvería un 500 genérico para cualquier excepción no controlada.

**6.3** ¿Qué pasaría si tu controlador devolviera `List<Producto>` en lugar de
`Flux<Producto>`? ¿Seguiría compilando? ¿Seguiría siendo no bloqueante?

>

---

## Fase 7 — Pruebas unitarias

**7.1** Pega la salida real de tus pruebas (`./mvnw test` o `./gradlew test`).

```

```

**7.2** ¿Cuántos productos espera tu `expectNextCount(...)` y por qué ese número
concreto? Relaciónalo con tu semilla.

>

**7.3** ¿Por qué mockeaste `ProductoRepository` en lugar de dejar que la prueba consulte
PostgreSQL?

>

**7.4** ¿Qué demuestra `assertNotSame` que `assertEquals` **no** demuestra en tu prueba
de copia defensiva?

>

**7.5** ¿Por qué una prueba de un `Flux` que no llama a `verifyComplete()` (o a
`verify()`) no está probando nada?

>

---

## Fase 8 — Integración y cierre

**8.1** Pega tu `git log --oneline --graph --all`.

```

```

**8.2** ¿Qué fase te tomó más tiempo del previsto y por qué?

>

**8.3** Si tuvieras 30 minutos más, ¿qué mejorarías **primero** de tu entrega y por qué
esa y no otra?

> Completaría este cuestionario.

**8.4** Declara honestamente qué herramientas consultaste durante el examen
(documentación, apuntes, asistentes de IA) y para qué. **Esta declaración no descuenta
puntaje**; su omisión o falsedad sí constituye falta de honestidad académica.

> Tuve un problema con Docker desktop debido que para otra materia había utilizado la aplicación de PostgreSQL
> local y no había bajado el servicio, razón por la cual no me dejó arrancar el proyecto en cierto punto, en esta
> parte me ayudé de Claude para poder hallar este error porque revisé mi configuración y no encontraba fallo, esta IA
> me explicó y me ayudó con comandos mediante la terminal para poder solucionar este problema.
