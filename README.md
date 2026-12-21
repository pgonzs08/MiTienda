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
│   ├── gradle/
│   ├── build.gradle.kts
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
- API REST bajo `/api`: `/api/products` y `/api/users` (Spring Data REST), y `/api/auth`, `/api/cart` y `/api/checkout` (controladores propios) para el cliente Android.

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

### Pantallas

| Actividad | Función |
| :--- | :--- |
| `MainActivity` | Lista los productos obtenidos de `GET /api/products` y permite añadirlos al carrito |
| `CartActivity` | Muestra el carrito, permite quitar productos, iniciar sesión, registrarse y finalizar la compra |
| `MapsActivity` | Mapa de Google Maps con los almacenes y puntos de venta, y navegación hasta ellos |

### Componentes principales

- `api/ApiClient`: cliente Retrofit + OkHttp. Guarda las cookies de sesión. También añade la cabecera `Authorization: Bearer <token>` si hay un token guardado, aunque el servidor autentica por sesión y no la usa.
- `api/ProductApi`: interfaz con los endpoints del servidor.
- `api/WarehousesAPI`: devuelve una lista **simulada** de almacenes en Granada (no consulta el servidor).
- `auth/SessionManager`: guarda la sesión (usuario y token) en `SharedPreferences`.
- `views/`: adaptadores de `RecyclerView` y el controlador del mapa.

### Requisitos

- **Android Studio** reciente, compatible con Android Gradle Plugin 9.5.
- Android SDK 37 (`compileSdk` y `targetSdk`); el `minSdk` es 26 (Android 8.0).
- Un emulador o dispositivo con Google Play Services, necesario para el mapa.

### Configuración

- **URL del servidor:** está fija en `ApiClient.BASE_URL` como `http://10.0.2.2:8080/`, la dirección con la que el emulador de Android llega al `localhost` del ordenador. Para un dispositivo físico, cámbiala por la IP del ordenador en la red local y añádela a `app/src/main/res/xml/network_security_config.xml`, que solo permite tráfico HTTP sin cifrar hacia `10.0.2.2` y `localhost`.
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

### Endpoints que usa el cliente

Todos están implementados en el servidor. La sesión se mantiene con la cookie `JSESSIONID`, que `ApiClient` guarda y reenvía, y el carrito está ligado a esa sesión.

| Método y ruta | Controlador | Acceso | Cuerpo / respuesta |
| :--- | :--- | :--- | :--- |
| `GET /api/products` | Spring Data REST | Público | Lista HAL (`_embedded.products`) |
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

---

## Integración continua

El flujo [`.github/workflows/maven.yml`](.github/workflows/maven.yml) (*Java CI with Maven*) se ejecuta en cada `push` y cada *pull request* hacia `main`:

1. Prepara JDK 17 (Temurin) con caché de dependencias de Maven.
2. Ejecuta `mvn -B package` dentro de `spring-server/`, que compila y lanza las pruebas.
3. Envía el grafo de dependencias de `spring-server/` a GitHub para las alertas de Dependabot.

El cliente Android no se compila en la CI.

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
