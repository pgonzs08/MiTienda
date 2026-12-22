# DISCLAIMER: Esta app contiene múltiples vulnerabilidades que no pueden ser resueltas debido a las restricciones del enunciado de práctica. NO SE RECOMIENDA SU USO COMERCIAL.

# 🛒 MiTienda

[![Java CI with Maven](https://github.com/pgonzs08/MiTienda/actions/workflows/maven.yml/badge.svg)](https://github.com/pgonzs08/MiTienda/actions/workflows/maven.yml)
![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6db33f)
![Android](https://img.shields.io/badge/Android-minSdk%2026-3ddc84)
![Licencia MIT](https://img.shields.io/badge/licencia-MIT-blue)

Tienda en línea desarrollada para la asignatura **Desarrollo de Software Seguro (DSS)** de la Universidad de Granada. El repositorio contiene dos proyectos:

| Carpeta | Proyecto | Tecnología |
| :--- | :--- | :--- |
| [`spring-server/`](spring-server/) | Servidor web y API REST | Java 17, Spring Boot 3.5, Maven |
| [`android-client/`](android-client/) | Aplicación móvil cliente | Android (Java), Retrofit, Google Maps, Gradle |

---

## Tabla de contenidos

1. [Estructura del repositorio](#estructura-del-repositorio)
2. [Servidor (`spring-server`)](#servidor-spring-server)
3. [Cliente Android (`android-client`)](#cliente-android-android-client)
4. [Ejecutar el sistema completo](#ejecutar-el-sistema-completo)
5. [Integración continua](#integración-continua)
6. [Metodología de desarrollo](#metodología-de-desarrollo)
7. [Licencia](#licencia)

---

## Estructura del repositorio

```text
Práctica3/
├── .github/workflows/maven.yml   # CI: compila y prueba spring-server
├── spring-server/                # Aplicación Spring Boot (web + API REST)
│   ├── src/
│   ├── User Interface/           # Capturas de la interfaz web en PDF
│   ├── pom.xml
│   └── README.md                 # Documentación detallada del servidor
├── android-client/               # Aplicación Android
│   ├── app/
│   │   └── src/
│   │       ├── main/             # Código, layouts, menú y recursos
│   │       ├── test/             # Pruebas unitarias (JUnit 4 + Robolectric)
│   │       └── androidTest/      # Pruebas instrumentadas (plantilla)
│   ├── gradle/                   # Wrapper y catálogo de versiones (libs.versions.toml)
│   ├── build.gradle.kts
│   ├── gradle.properties
│   └── settings.gradle.kts
├── LICENSE
└── README.md
```

---

## Servidor (`spring-server`)

Aplicación web con Spring MVC, Thymeleaf, Spring Security, Spring Data JPA y una base de datos H2 en fichero. Ofrece:

- Catálogo público con búsqueda por nombre y filtro de precio.
- Carrito por sesión, registro e inicio de sesión (contraseñas con BCrypt).
- Panel de administración para dar de alta, editar, borrar y exportar productos.
- API REST bajo `/api`: `/api/products` y `/api/users` (Spring Data REST), y `/api/auth`, `/api/cart` y `/api/checkout` (controladores propios) para el cliente Android. El catálogo es público y paginado. Crear, modificar o borrar productos por la API exige el rol `ADMIN`.

### Arranque rápido

Requiere **JDK 17** o superior. No hace falta instalar Maven: el proyecto incluye el Maven Wrapper.

```bash
cd spring-server
./mvnw spring-boot:run          # Linux / macOS
.\mvnw.cmd spring-boot:run      # Windows
```

La aplicación queda disponible en <http://localhost:8080>. Para las pruebas:

```bash
cd spring-server
./mvnw test
```

Rutas, usuario administrador, modelo de datos, pruebas y puntos de seguridad pendientes están descritos en [`spring-server/README.md`](spring-server/README.md).

---

## Cliente Android (`android-client`)

Aplicación nativa en Java que consume la API del servidor.

### Navegación

Todas las pantallas comparten una **barra de navegación inferior** (`BottomNavigationView`) con cuatro secciones: **Catálogo**, **Warehouses**, **Carrito** y **Gestión**.

El catálogo es la raíz de la app. Las demás secciones se abren encima de él y se sustituyen entre sí, así que el botón «atrás» siempre vuelve al catálogo. Al volver, el catálogo se recarga y conserva la página en la que estaba.

### Pantallas

| Actividad | Sección | Función |
| :--- | :--- | :--- |
| `MainActivity` | Catálogo | Lista los productos de `GET /api/products` **por páginas** y permite añadirlos al carrito |
| `MapsActivity` | Warehouses | Mapa de Google Maps con los almacenes y puntos de venta, la posición del usuario y cómo llegar hasta ellos |
| `CartActivity` | Carrito | Muestra el carrito, permite quitar productos, iniciar sesión y finalizar la compra |
| `ProductManagementActivity` | Gestión | Alta y borrado de productos, solo para usuarios `ADMIN` |

#### Catálogo paginado

El catálogo pide los productos de 10 en 10 (`MainActivity.PAGE_SIZE`) con `GET /api/products?page=N&size=10&sort=productoId,asc`. Los botones de paginación están fijos en la parte inferior, encima de la barra de navegación:

- **Anterior** (`prevPage`) está deshabilitado en la primera página.
- **Siguiente** (`nextPage`) está deshabilitado en la última página.
- Si solo hay una página, o el catálogo está vacío, los dos están deshabilitados.
- Entre los dos botones se muestra «Página X de Y».

El estado de los botones se calcula a partir del bloque `page` de la respuesta (`model/PageInfo`). Mientras se carga una página, los dos botones se deshabilitan para evitar pulsaciones dobles. Además:

- Si la carga falla, se queda en la página anterior y los botones vuelven a su estado, de modo que se puede reintentar.
- Si la página pedida ya no existe porque se han borrado productos, se carga la última.
- La página actual se conserva al girar la pantalla.

#### Gestión de productos (solo `ADMIN`)

1. Al entrar, la pantalla pregunta al servidor quién es el usuario con `GET /api/auth/me`.
2. Sin sesión, muestra un formulario de login (`POST /api/auth/login`). Con una cuenta que no es `ADMIN`, muestra «No autorizado».
3. Un administrador ve un formulario para añadir productos (`POST /api/products`) y la lista de productos con un botón **Eliminar** (`DELETE /api/products/{id}`), que pide confirmación.

El nombre es obligatorio. El precio admite coma o punto decimal y debe ser un número mayor o igual que 0. Las respuestas `401` (sesión caducada), `403` (sin permisos) y `400` (datos rechazados) muestran su propio mensaje.

Los permisos los aplica el servidor: la comprobación del rol en la app solo decide qué se muestra. Para probarlo, usa el administrador que crea el servidor al arrancar (ver [`spring-server/README.md`](spring-server/README.md#usuario-administrador)).

#### Almacenes

El servidor no tiene endpoint de almacenes, porque no formaba parte de la práctica 1. Los tres almacenes de Granada están **precargados en la app** (`api/WarehousesAPI`), que los devuelve como si fueran una llamada de Retrofit para que el resto del código no dependa de dónde salen.

### Componentes principales

- `api/ApiClient`: cliente Retrofit + OkHttp. Guarda las cookies de sesión y, si el servidor responde `401`, borra la sesión guardada. También añade la cabecera `Authorization: Bearer <token>` si hay un token guardado, aunque el servidor autentica por sesión y no la usa.
- `api/ProductApi`: interfaz con los endpoints del servidor y los DTO de petición y respuesta.
- `api/WarehousesAPI`: almacenes precargados en la app (no consulta el servidor).
- `auth/SessionManager`: guarda la sesión (usuario y token) en `SharedPreferences`.
- `model/`: `Product`, `Warehouse` y `PageInfo` (paginación). El id de un producto se toma de `productoId` o, si no viene, del enlace HAL `_links.self.href`.
- `navigation/BottomNavigation`: configura la barra inferior de cada pantalla y decide a qué actividad lleva cada sección.
- `views/`: adaptadores de `RecyclerView` (catálogo, carrito y gestión) y el controlador del mapa.

### Requisitos

- **Android Studio** reciente, compatible con Android Gradle Plugin 9.5.
- Android SDK 37 (`compileSdk` y `targetSdk`); el `minSdk` es 26 (Android 8.0).
- Un emulador o dispositivo con Google Play Services, necesario para el mapa.

### Configuración

- **URL del servidor:** está fija en `ApiClient.DEFAULT_BASE_URL` como `http://10.0.2.2:8080/`, la dirección con la que el emulador de Android llega al `localhost` del ordenador. Para un dispositivo físico, cámbiala por la IP del ordenador en la red local y añádela a `app/src/main/res/xml/network_security_config.xml`, que solo permite tráfico HTTP sin cifrar hacia `10.0.2.2` y `localhost`.
- **Clave de Google Maps:** no está en el repositorio. Añádela a `android-client/local.properties`, que git ignora:

  ```properties
  MAPS_API_KEY=tu_clave_de_google_maps
  ```

  `app/build.gradle.kts` la lee de ahí, o de la propiedad de Gradle `MAPS_API_KEY` (`-PMAPS_API_KEY=...` o `~/.gradle/gradle.properties`), y la inyecta en el manifiesto mediante el marcador `${MAPS_API_KEY}`. Sin clave, la app compila, pero el mapa no carga.

### Compilación

Abre la carpeta `android-client/` en Android Studio y ejecuta la configuración `app`, o desde la terminal:

```bash
cd android-client
./gradlew assembleDebug         # Linux / macOS
.\gradlew.bat assembleDebug     # Windows
```

### Pruebas

Las pruebas unitarias están en `app/src/test/` y se ejecutan en la JVM, sin emulador:

```bash
cd android-client
./gradlew testDebugUnitTest          # Linux / macOS
.\gradlew.bat testDebugUnitTest      # Windows
```

El informe queda en `app/build/reports/tests/testDebugUnitTest/index.html`. Hay 11 clases y 74 casos:

| Clase | Casos | Qué prueba |
| :--- | ---: | :--- |
| `ProductApiTest` | 15 | Contrato con el servidor contra un `MockWebServer`: ruta, método, parámetros y cuerpo JSON de cada petición, lectura de las respuestas HAL y de la paginación, y reenvío de la cookie `JSESSIONID` tras el login |
| `MainActivityPaginationTest` | 12 | Paginación del catálogo con Robolectric: página y orden pedidos; «Anterior» deshabilitado en la primera página y «Siguiente» en la última; una sola página; catálogo vacío; errores del servidor; recarga al volver; página que ya no existe; rotación |
| `PageInfoTest` | 9 | Primera, intermedia y última página; catálogo vacío; página fuera de rango; lectura del JSON |
| `BottomNavigationTest` | 8 | Destino de cada sección, sección marcada en cada pantalla, y cómo queda la pila al navegar (el catálogo se reutiliza y las secciones se sustituyen) |
| `ProductTest` | 7 | Id desde `productoId` o desde el enlace `self`, enlaces mal formados e igualdad por id |
| `ProductManagementPriceTest` | 5 | Validación del precio del formulario de alta (coma o punto, vacío, negativos, texto, `NaN` e infinito) |
| `WarehousesAPITest` | 5 | Los tres almacenes precargados, su entrega asíncrona en el hilo principal y la cancelación |
| `WarehouseTest` | 4 | Nombres de campo alternativos e id desde el enlace `self` |
| `ApiClientSessionTest` | 4 | Cabecera `Authorization` y borrado de la sesión guardada ante un `401` |
| `SessionManagerTest` | 4 | Guardar, leer y borrar la sesión en `SharedPreferences` |
| `ExampleUnitTest` | 1 | Plantilla de Android Studio |

Las pruebas que necesitan Android (actividades, `SharedPreferences`, `Looper`) usan **Robolectric**, fijado en el SDK 36 en `app/src/test/resources/robolectric.properties` porque Robolectric todavía no admite el 37. En los tests, `ApiClient.overrideForTesting()` apunta el cliente a un `MockWebServer` y ejecuta las llamadas en el mismo hilo, así que la interfaz ya está actualizada cuando termina cada acción.

> **Rutas con caracteres no ASCII en Windows.** `gradle.properties` usa `-Dfile.encoding=COMPAT` en lugar de `UTF-8`. Gradle pasa el classpath de los tests en un fichero que el lanzador de Java lee con la codificación del sistema. Con `UTF-8`, una ruta como `Práctica3` llega mal y todas las pruebas fallan con `ClassNotFoundException`. Las fuentes se siguen compilando en UTF-8.

`app/src/androidTest/` solo contiene la prueba de plantilla. Las pruebas de interfaz se hacen con Robolectric para no depender de un emulador.

### Endpoints que usa el cliente

Todos están implementados en el servidor. La sesión se mantiene con la cookie `JSESSIONID`, que `ApiClient` guarda y reenvía, y el carrito está ligado a esa sesión.

| Método y ruta | Controlador | Acceso | Cuerpo / respuesta |
| :--- | :--- | :--- | :--- |
| `GET /api/products?page=N&size=10&sort=productoId,asc` | Spring Data REST | Público | Página HAL: `_embedded.products` y `page` (`number`, `size`, `totalElements`, `totalPages`). La usa el catálogo |
| `GET /api/products` | Spring Data REST | Público | Primera página con el tamaño por defecto (20). La usa la pantalla de gestión |
| `POST /api/products` | Spring Data REST | `ADMIN` | JSON `{"productoNombre", "price"}` → `201`; `400` datos inválidos, `401` sin sesión, `403` sin permisos |
| `DELETE /api/products/{id}` | Spring Data REST | `ADMIN` | `204`; `404` si ya no existe, `401` sin sesión, `403` sin permisos |
| `GET /api/auth/me` | `AuthController` | Público | `{"username", "role"}` de la sesión actual, o `401` |
| `POST /api/auth/login` | `AuthController` | Público | JSON `{"username", "password"}` → `200`, `400` o `401`; abre la sesión |
| `POST /api/auth/register` | `AuthController` | Público | JSON `{"username", "password"}` → `201`, `400` o `409` |
| `GET /api/cart` | `CartController` | Público | `[{"product": {"productoId", "productoNombre", "price"}, "quantity"}]` |
| `POST /api/cart/add/{id}` | `CartController` | Público | Añade una unidad → `200` |
| `DELETE /api/cart/delete/{id}` | `CartController` | Público | Quita una unidad; si llega a cero, el producto sale del carrito → `200` |
| `POST /api/checkout` | `CartController` | Sesión iniciada | Devuelve el total (`double`) y vacía el carrito |

El servidor expone además `POST /api/cart/undo/{id}`, que usa la web para deshacer un añadido. Las rutas bajo `/api/**` no exigen token CSRF.

---

## Ejecutar el sistema completo

1. Arranca el servidor (`cd spring-server && ./mvnw spring-boot:run`) y comprueba que <http://localhost:8080/api/products> responde.
2. Inicia un emulador de Android desde Android Studio.
3. Ejecuta la app `android-client`. El catálogo se carga desde el servidor a través de `10.0.2.2:8080`.
4. Para añadir o borrar productos, entra en la sección **Gestión** de la barra inferior e inicia sesión con el usuario `admin`.

---

## Integración continua

El flujo [`.github/workflows/maven.yml`](.github/workflows/maven.yml) (*Java CI with Maven*) se ejecuta en cada `push` y cada *pull request* hacia `main`:

1. Prepara JDK 17 (Temurin) con caché de dependencias de Maven.
2. Ejecuta `mvn -B package` dentro de `spring-server/`, que compila y lanza las pruebas.
3. Envía el grafo de dependencias de `spring-server/` a GitHub para las alertas de Dependabot.

El cliente Android no se compila ni se prueba en la CI. Sus pruebas se lanzan en local con `./gradlew testDebugUnitTest` (ver [Pruebas](#pruebas)).

---

## Metodología de desarrollo

El proyecto sigue **GitHub Flow**: `main` debe estar siempre estable.

1. Cada cambio empieza con una **Issue**, que se asigna quien vaya a trabajar en ella.
2. Se crea una rama desde `main` (`feature/...`, `fix/...`) y se hacen commits pequeños con prefijos como `feat:`, `fix:`, `ref:`, `style:` o `doc:`.
3. Se abre una **Pull Request** hacia `main` que enlaza la Issue (`Closes #12`). Para hacer *merge* necesita la revisión de otra persona del equipo y que la CI pase.

El detalle está en [`spring-server/README.md`](spring-server/README.md#metodología-de-desarrollo).

---

## Licencia

Distribuido bajo la licencia **MIT**. Consulta [LICENSE](LICENSE).

Autor: Pablo González Santamarta · Repositorio: <https://github.com/pgonzs08/MiTienda>
