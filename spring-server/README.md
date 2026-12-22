# 🛒 MiTienda

Aplicación web de tienda en línea desarrollada con **Java 17** y **Spring Boot 3.5**. Permite consultar y filtrar un catálogo de productos, añadirlos a un carrito, registrarse e iniciar sesión, y gestionar el catálogo desde un panel de administración.

![Java 17](https://img.shields.io/badge/Java-17-orange)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-6db33f)
![Maven](https://img.shields.io/badge/build-Maven-c71a36)
![Licencia MIT](https://img.shields.io/badge/licencia-MIT-blue)

---

## Tabla de contenidos

1. [Funcionalidades](#funcionalidades)
2. [Tecnologías](#tecnologías)
3. [Requisitos previos](#requisitos-previos)
4. [Ejecución](#ejecución)
5. [Usuario administrador](#usuario-administrador)
6. [Rutas de la aplicación](#rutas-de-la-aplicación)
7. [API REST](#api-rest)
8. [Estructura del proyecto](#estructura-del-proyecto)
9. [Base de datos](#base-de-datos)
10. [Pruebas](#pruebas)
11. [Empaquetado](#empaquetado)
12. [Integración continua](#integración-continua)
13. [Seguridad: puntos pendientes](#seguridad-puntos-pendientes)
14. [Metodología de desarrollo](#metodología-de-desarrollo)
15. [Licencia](#licencia)

---

## Funcionalidades

- **Catálogo público:** búsqueda por nombre y filtro por precio mínimo y máximo.
- **Carrito:** cada sesión mantiene su propio carrito con la cantidad de cada producto. Al añadir un producto aparece un aviso con la opción de deshacer.
- **Cuentas de usuario:** registro de nuevos usuarios (rol `USER`) e inicio de sesión con formulario. Las contraseñas se guardan cifradas con BCrypt.
- **Panel de administración:** alta, edición y borrado de productos.
- **Exportación:** descarga de los productos como script SQL (`products.sql`).
- **API REST** bajo `/api`: productos y usuarios (Spring Data REST), y autenticación, carrito y compra para el [cliente Android](../android-client/). Cualquiera puede consultar el catálogo, pero solo un `ADMIN` puede crear, modificar o borrar productos por la API.
- **Validación en la API:** el alta y la edición de productos por la API rechazan con `400` un nombre vacío o un precio negativo o no numérico.
- **Compra:** `POST /api/checkout` calcula el total del carrito y lo vacía.
- **Páginas de error** personalizadas (403, 404, 405, 5xx y genérica).

---

## Tecnologías

| Capa | Tecnología |
| :--- | :--- |
| Lenguaje | Java 17 |
| Framework | Spring Boot 3.5.16 (Spring MVC, Tomcat embebido) |
| Persistencia | Spring Data JPA, Hibernate |
| API REST | Spring Data REST |
| Seguridad | Spring Security (inicio de sesión por formulario y por API JSON, roles, BCrypt) |
| Validación | `Validator` de Spring registrado en Spring Data REST (`RestValidationConfig`) |
| Vistas | Thymeleaf y `thymeleaf-extras-springsecurity6` |
| Estilos e iconos | Bootstrap 5.3.0 y Bootstrap Icons 1.11.0 (por CDN) |
| JavaScript | Script propio sin librerías (`products.js`) |
| Base de datos | H2 en fichero |
| Construcción | Maven y Maven Wrapper |
| Pruebas | JUnit 5, Mockito, AssertJ, MockMvc y Spring Security Test |
| CI | GitHub Actions |

El proyecto declara también **Lombok**, aunque el código actual no lo utiliza.

> Las versiones de las dependencias las gestiona `spring-boot-starter-parent`, por lo que no aparecen una a una en el `pom.xml`.

---

## Requisitos previos

- **JDK 17** o superior.
- Conexión a internet la primera vez (Maven descarga las dependencias) y para cargar Bootstrap desde el CDN.
- **No** hace falta instalar Maven ni un servidor de aplicaciones: el proyecto incluye el Maven Wrapper y Tomcat va embebido.

---

## Ejecución

### Desde la terminal (recomendado)

En la carpeta `spring-server/` del repositorio:

```bash
# Linux / macOS
./mvnw spring-boot:run
```

```cmd
:: Windows
.\mvnw.cmd spring-boot:run
```

Cuando aparezca `Started MiTiendaApplication`, abre <http://localhost:8080>.

### Desde un IDE

- **VS Code:** instala *Spring Boot Extension Pack*, abre el panel *Spring Boot Dashboard* y pulsa **Start** sobre `MiTienda`.
- **Eclipse / Spring Tool Suite:** `File > Import > Maven > Existing Maven Projects`, selecciona la carpeta `spring-server/` y ejecútalo con *Run As > Spring Boot App*.

En ambos casos la clase de arranque es `es.ugr.dss.MiTienda.MiTiendaApplication`.

---

## Usuario administrador

Al arrancar, `SecurityConfig` comprueba si existe el usuario `admin` y, si no existe, lo crea con estas credenciales:

| Usuario | Contraseña | Rol |
| :--- | :--- | :--- |
| `admin` | `123&qwe&asD` | `ADMIN` |

> ⚠️ **Antes de publicar la aplicación, cambia estas credenciales.** Están escritas en `src/main/java/es/ugr/dss/MiTienda/config/SecurityConfig.java`.

---

## Rutas de la aplicación

### Páginas web

| Ruta | Método | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `/`, `/index` | GET | Público | Página de inicio |
| `/products` | GET | Público | Catálogo. Admite `query`, `minPrice` y `maxPrice` |
| `/register` | GET, POST | Público | Registro de usuarios |
| `/login` | GET, POST | Público | Inicio de sesión |
| `/logout` | POST | Sesión iniciada | Cierre de sesión |
| `/cart` | GET | Sesión iniciada | Ver el carrito |
| `/cart/remove/{id}` | POST | Sesión iniciada | Quitar una unidad de un producto y volver a `/cart` |
| `/admin` | GET | `ADMIN` | Panel de administración |
| `/admin/export` | GET | `ADMIN` | Descarga `products.sql` |
| `/products/add` | GET, POST | `ADMIN` | Alta de producto |
| `/products/edit/{id}` | GET | `ADMIN` | Formulario de edición |
| `/products/update/{id}` | POST | `ADMIN` | Guardar la edición |
| `/products/delete/{id}` | POST | `ADMIN` | Borrar un producto |

El catálogo añade productos al carrito y deshace el añadido a través de la API (`/api/cart/add/{id}` y `/api/cart/undo/{id}`, ver [API REST](#api-rest)).

### Consola de H2

Disponible en <http://localhost:8080/h2-console> y accesible solo con la sesión iniciada. Usa la URL JDBC `jdbc:h2:file:./data/shopdb.h2` y el usuario y la contraseña definidos en `application.properties`.

---

## API REST

Todas las rutas bajo `/api/**` están exentas de la protección CSRF.

### Repositorios (Spring Data REST)

| Ruta | Método | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `/api/products`, `/api/products/{id}` | GET | Público | Consulta del catálogo (HAL, paginado) |
| `/api/products` | POST | `ADMIN` | Alta de producto → `201` con cabecera `Location` |
| `/api/products/{id}` | PUT, PATCH | `ADMIN` | Edición de producto |
| `/api/products/{id}` | DELETE | `ADMIN` | Borrado de producto → `204` (`404` si no existe) |
| `/api/users/**` | Todos | `ADMIN` | Gestión de usuarios |

Las escrituras en `/api/products/**` responden:

- `401` sin sesión. En esta ruta no se redirige a `/login`, para que un cliente de la API no confunda la página de login con una respuesta correcta. El resto de rutas protegidas sigue redirigiendo a `/login`.
- `403` con sesión de un usuario que no es `ADMIN`.
- `400` si los datos no son válidos: nombre vacío o nulo, o precio negativo, `NaN` o infinito (`RestValidationConfig.ProductValidator`, en los eventos `beforeCreate` y `beforeSave`). Los formularios web del panel de administración no pasan por este validador.

Cuerpo de un alta (`POST /api/products`, `Content-Type: application/json`):

```json
{ "productoNombre": "Teclado mecánico", "price": 49.9 }
```

#### Paginación del catálogo

`GET /api/products` devuelve páginas de 20 productos por defecto. Admite los parámetros de Spring Data:

| Parámetro | Ejemplo | Descripción |
| :--- | :--- | :--- |
| `page` | `page=1` | Número de página, empezando en 0 |
| `size` | `size=10` | Productos por página |
| `sort` | `sort=productoId,asc` | Orden. Usa el **nombre JSON** del campo (`productoId`, `productoNombre`, `price`). Un nombre que no existe en el JSON, como `id`, se ignora sin dar error |

La respuesta incluye el bloque `page`, que el cliente usa para saber si hay página anterior o siguiente:

```json
{
  "_embedded": { "products": [ { "productoNombre": "Teclado mecánico", "price": 49.9, "_links": { "self": { "href": "http://localhost:8080/api/products/1" } } } ] },
  "page": { "size": 10, "totalElements": 23, "totalPages": 3, "number": 0 }
}
```

Si se pide una página que no existe, la lista llega vacía y `number` es mayor o igual que `totalPages`.

### Autenticación (`AuthController` y `LoginService`)

Login y registro reciben JSON con la forma `{"username": "...", "password": "..."}`. El nombre de usuario se recorta (`trim`) antes de usarse.

| Ruta | Método | Acceso | Respuestas |
| :--- | :--- | :--- | :--- |
| `/api/auth/login` | POST | Público | `200` sesión iniciada · `400` faltan datos · `401` credenciales incorrectas |
| `/api/auth/register` | POST | Público | `201` usuario creado con rol `USER` · `400` faltan datos · `409` el usuario ya existe |
| `/api/auth/me` | GET | Público | `200` `{"username": "admin", "role": "ADMIN"}` con la sesión actual · `401` sin sesión |

El cliente Android usa `/api/auth/me` para decidir si muestra la gestión de productos. El servidor sigue siendo quien aplica los permisos.

Un inicio de sesión correcto guarda el contexto de seguridad en la sesión HTTP. El cliente debe reenviar la cookie `JSESSIONID` en las peticiones siguientes.

### Carrito y compra (`CartController`)

El carrito pertenece a la sesión HTTP (`CartService` es `@SessionScope`).

| Ruta | Método | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `/api/cart` | GET | Público | Contenido del carrito en JSON (ver abajo). Omite las cantidades nulas o no positivas |
| `/api/cart/add/{id}` | POST | Público | Añade una unidad del producto → `200` |
| `/api/cart/undo/{id}` | POST | Público | Quita una unidad del producto → `200` |
| `/api/cart/delete/{id}` | DELETE | Público | Quita una unidad del producto → `200` |
| `/api/checkout` | POST | Sesión iniciada | Devuelve el total (`double`) y vacía el carrito. Sin sesión, redirige a `/login` |

Quitar un producto resta una unidad; cuando la cantidad llega a cero, el producto sale del carrito.

Respuesta de `GET /api/cart`:

```json
[
  {
    "product": { "productoId": 1, "productoNombre": "Teclado mecánico", "price": 49.9 },
    "quantity": 2
  }
]
```

### Formato de los productos

Los productos se serializan con estos nombres de campo:

```json
{
  "productoId": 1,
  "productoNombre": "Teclado mecánico",
  "price": 49.9
}
```

---

## Estructura del proyecto

```text
spring-server/
├── .mvn/wrapper/                   # Configuración del Maven Wrapper
├── data/                           # Base de datos H2 (se crea al arrancar)
├── src/
│   ├── main/
│   │   ├── java/es/ugr/dss/MiTienda/
│   │   │   ├── config/             # SecurityConfig, RestValidationConfig
│   │   │   ├── controller/         # Product, Cart, Auth, Registration, View, Export
│   │   │   ├── service/            # Product, Cart, Login, ExportDatabase, CustomUserDetails
│   │   │   ├── repository/         # ProductRepo, UserRepo
│   │   │   ├── model/              # Product, User
│   │   │   ├── MiTiendaApplication.java
│   │   │   └── ServletInitializer.java
│   │   └── resources/
│   │       ├── templates/          # Páginas Thymeleaf (y error/)
│   │       ├── static/js/          # products.js
│   │       └── application.properties
│   └── test/
│       ├── java/es/ugr/dss/MiTienda/   # Pruebas unitarias y de integración
│       └── resources/application-test.properties
├── User Interface/                 # Capturas de la interfaz web en PDF
├── mvnw / mvnw.cmd                 # Maven Wrapper
├── pom.xml
├── LICENSE
└── README.md
```

El flujo de integración continua está en la raíz del repositorio, en `.github/workflows/maven.yml`.

La aplicación sigue una arquitectura por capas: **controlador → servicio → repositorio → modelo**. El carrito (`CartService`) es un componente de ámbito de sesión que guarda, para cada producto, la cantidad añadida.

---

## Base de datos

- Se usa **H2 almacenada en fichero** (`./data/shopdb.h2`), por lo que los datos **se conservan entre ejecuciones**. La carpeta `data/` se crea sola en el directorio desde el que arrancas la aplicación.
- Hibernate crea y actualiza las tablas automáticamente (`spring.jpa.hibernate.ddl-auto=update`).
- Entidades:
  - `Product`: `id` (generado), `name` y `price`.
  - `User` (tabla `app_users`): `username` (clave), `password` cifrada y `role`.
- Para empezar con una base de datos vacía, detén la aplicación y borra la carpeta `data/`.

---

## Pruebas

```bash
./mvnw test
```

Hay 16 clases de test y 108 casos que cubren controladores, servicios, modelos, validación y seguridad. Usan JUnit 5, Mockito, AssertJ, MockMvc y Spring Security Test.

| Clase | Casos | Qué prueba |
| :--- | ---: | :--- |
| `SecurityTest` | 26 | Permisos de cada ruta, incluida la API del cliente Android: acceso anónimo al carrito, login sin CSRF, checkout solo con sesión, `/api/auth/me`, y gestión de productos por la API (`GET` público, `401` sin sesión, `403` para `USER`, alta `201` y borrado `204` como `ADMIN`, `400` con datos inválidos) |
| `LoginServiceTest` | 17 | Inicio de sesión y registro por API: datos vacíos, credenciales incorrectas, contexto guardado en la sesión, usuario duplicado, contraseña cifrada y rol `USER` |
| `AuthControllerTest` | 13 | Vistas `/login` y `/register`; códigos de estado de `/api/auth/login`, `/api/auth/register` y `/api/auth/me` |
| `CartControllerTest` | 11 | Vista `/cart`, JSON de `/api/cart`, añadir, deshacer, borrar y `/api/checkout` (total y vaciado) |
| `ProductValidatorTest` | 9 | Validador de la API: productos válidos, nombre vacío o nulo, precios negativos, `NaN` e infinitos |
| `CartServiceTest` | 9 | Añadir, restar unidades, `clear()` y productos eliminados del catálogo |
| `ProductControllerTest` | 7 | Vista del catálogo, formularios de alta y edición, y guardar, editar (también un producto inexistente) y borrar desde el panel |
| `ProductServiceTest` | 4 | Listar, buscar por id, guardar y borrar a través del repositorio |
| `ExportTest` | 3 | Script SQL de exportación: contenido, comillas simples escapadas y catálogo vacío |
| Resto | 9 | `MiTiendaApplicationTests`, `ExportControllerTest`, `RegistrationControllerTest`, `ViewControllerTest`, `ProductTest`, `UserTest` y `CustomUserDetailsServiceTest` |

`ProductTest` usa el perfil `test` (`application-test.properties`), con una base de datos H2 en memoria que se crea y se destruye en cada ejecución. Las pruebas con `@SpringBootTest` que no activan ese perfil, como `SecurityTest`, usan la base de datos en fichero de `./data/`.

---

## Empaquetado

```bash
./mvnw clean package
java -jar target/MiTienda-0.0.1-SNAPSHOT.jar
```

El resultado es un JAR ejecutable con Tomcat embebido. El proyecto incluye también `ServletInitializer`, por si se necesita desplegarlo en un servidor de aplicaciones externo.

---

## Integración continua

El flujo `.github/workflows/maven.yml` (*Java CI with Maven*), en la raíz del repositorio, se ejecuta en cada `push` y en cada *pull request* hacia `main`. Prepara JDK 17 (Temurin), ejecuta `mvn -B package` dentro de `spring-server/`, que compila y lanza las pruebas, y envía el grafo de dependencias a GitHub.

---

## Seguridad: puntos pendientes

Antes de usar la aplicación fuera de un entorno de desarrollo, conviene resolver estos puntos:

- **Credenciales en el código.** La contraseña del administrador está en `SecurityConfig.java` y las de la base de datos en `application.properties`. Se recomienda moverlas a variables de entorno.
- **Escrituras de la API sin CSRF.** Las escrituras en `/api/products/**` ya exigen rol `ADMIN`, pero `/api/**` no comprueba el token CSRF. Si un administrador tiene la sesión abierta en el navegador, otra web podría enviar peticiones en su nombre. Como mitigación, la cookie de sesión podría usar `SameSite=Strict`.
- **Validación solo en la API.** `RestValidationConfig` valida los productos que llegan por `/api/products`, pero no los de los formularios del panel web.
- **Carrito de la API sin autenticación ni CSRF.** `/api/cart/**` es público y no exige token CSRF. Como el carrito va ligado a la cookie de sesión, otra web podría hacer que el navegador de un usuario añada o quite productos de su carrito.
- **Fijación de sesión en el login por API.** `LoginService` guarda la autenticación en la sesión existente sin cambiar su identificador, a diferencia del login por formulario de Spring Security. Conviene llamar a `request.changeSessionId()` tras autenticar.

---

## Metodología de desarrollo

El proyecto sigue **GitHub Flow** con integración continua: la rama `main` siempre debe estar estable.

### 1. Issues

Toda funcionalidad nueva, corrección o refactorización empieza con una **Issue**.

1. Abre la Issue con un título claro (por ejemplo, `[Feature] Añadir filtro de precio`) y describe el problema, el comportamiento esperado y los criterios de aceptación.
2. Elige una Issue **sin persona asignada** y asígnatela antes de empezar, para no duplicar trabajo.

### 2. Ramas

**No se hacen commits directamente sobre `main`.** Crea una rama a partir de ella:

```bash
git checkout main
git pull origin main
git checkout -b feature/issue-12-filtros-catalogo
```

Haz commits pequeños y con mensajes descriptivos:

```bash
git commit -m "feat: implementar filtro de precio min/max en ProductRepo (#12)"
```

### 3. Pull Requests

1. Sube la rama con `git push origin feature/issue-12-filtros-catalogo` y abre una *Pull Request* hacia `main`.
2. Enlaza la Issue en la descripción con `Closes #12` o `Fixes #12`.
3. Otra persona del equipo debe revisar el código y las pruebas automáticas deben pasar.
4. Tras la aprobación, se hace el *merge* a `main` y se elimina la rama.

```text
[ Issue sin asignar ] ➔ [ Asignarse ] ➔ [ Rama ] ➔ [ Commits ] ➔ [ Pull Request ] ➔ [ Revisión y CI ] ➔ [ Merge a main ]
```

---

## Licencia

Proyecto distribuido bajo la licencia **MIT**. Consulta el archivo [LICENSE](LICENSE).

Autor: Pablo González Santamarta · Repositorio: <https://github.com/pgonzs08/MiTienda>