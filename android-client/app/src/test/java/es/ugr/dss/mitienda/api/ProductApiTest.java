package es.ugr.dss.mitienda.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import es.ugr.dss.mitienda.api.ProductApi.CartItem;
import es.ugr.dss.mitienda.api.ProductApi.CurrentUser;
import es.ugr.dss.mitienda.api.ProductApi.ProductResponse;
import es.ugr.dss.mitienda.testutil.FakeCatalogServer;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import retrofit2.Response;

/**
 * Contrato entre la app y el servidor: ruta, método y cuerpo de cada petición
 * de {@link ProductApi}, y lectura de las respuestas.
 */
public class ProductApiTest {

    private MockWebServer server;
    private ProductApi api;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        ApiClient.overrideForTesting(server.url("/").toString(), null);
        api = ApiClient.getProductApi();
    }

    @After
    public void tearDown() throws IOException {
        ApiClient.resetForTesting();
        server.shutdown();
    }

    private RecordedRequest takeRequest() throws InterruptedException {
        RecordedRequest request = server.takeRequest(5, TimeUnit.SECONDS);
        assertNotNull("No llegó ninguna petición al servidor", request);
        return request;
    }

    private static MockResponse json(String body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody(body);
    }

    // --- Catálogo ---

    @Test
    public void getProductsPage_pidePaginaTamanoYOrden() throws Exception {
        server.enqueue(json(FakeCatalogServer.pageJson(2, 5, 12)));

        api.getProductsPage(2, 5).execute();

        RecordedRequest request = takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/products", request.getRequestUrl().encodedPath());
        assertEquals("2", request.getRequestUrl().queryParameter("page"));
        assertEquals("5", request.getRequestUrl().queryParameter("size"));
        assertEquals("productoId,asc", request.getRequestUrl().queryParameter("sort"));
    }

    @Test
    public void getProductsPage_leeProductosYPaginacion() throws Exception {
        server.enqueue(json(FakeCatalogServer.pageJson(1, 5, 12)));

        ProductResponse body = api.getProductsPage(1, 5).execute().body();

        assertNotNull(body);
        assertEquals(5, body.getProducts().size());
        assertEquals("Producto 6", body.getProducts().get(0).getName());
        assertEquals(Long.valueOf(6), body.getProducts().get(0).getId());
        assertEquals(1, body.getPage().getNumber());
        assertEquals(3, body.getPage().getTotalPages());
        assertEquals(12, body.getPage().getTotalElements());
        assertTrue(body.getPage().hasPrevious());
        assertTrue(body.getPage().hasNext());
    }

    @Test
    public void getProducts_sinPaginacionEnLaRespuesta() throws Exception {
        server.enqueue(json("{\"_embedded\":{\"products\":[{\"productoNombre\":\"A\",\"price\":1}]}}"));

        ProductResponse body = api.getProducts().execute().body();

        assertEquals(1, body.getProducts().size());
        assertNull(body.getPage());
    }

    @Test
    public void respuestaSinEmbedded_listaNula() throws Exception {
        server.enqueue(json("{}"));

        assertNull(api.getProducts().execute().body().getProducts());
    }

    // --- Gestión de productos ---

    @Test
    public void createProduct_enviaJsonConLosNombresDelServidor() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201));

        Response<Void> response = api.createProduct(new ProductApi.ProductRequest("Monitor", 149.9)).execute();

        assertEquals(201, response.code());
        RecordedRequest request = takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/products", request.getPath());
        assertTrue(request.getHeader("Content-Type").startsWith("application/json"));
        JsonObject body = JsonParser.parseString(request.getBody().readUtf8()).getAsJsonObject();
        assertEquals("Monitor", body.get("productoNombre").getAsString());
        assertEquals(149.9, body.get("price").getAsDouble(), 1e-9);
        assertFalse("No debe enviarse el nombre interno del campo", body.has("name"));
    }

    @Test
    public void deleteProduct_usaElIdEnLaRuta() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));

        api.deleteProduct(7L).execute();

        RecordedRequest request = takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/products/7", request.getPath());
    }

    @Test
    public void createProduct_sinPermisos_devuelveElCodigo() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(403));

        assertEquals(403, api.createProduct(new ProductApi.ProductRequest("X", 1)).execute().code());
    }

    @Test
    public void getCurrentUser_admin() throws Exception {
        server.enqueue(json("{\"username\":\"admin\",\"role\":\"ADMIN\"}"));

        CurrentUser user = api.getCurrentUser().execute().body();

        assertEquals("/api/auth/me", takeRequest().getPath());
        assertEquals("admin", user.getUsername());
        assertEquals("ADMIN", user.getRole());
        assertTrue(user.isAdmin());
    }

    @Test
    public void getCurrentUser_usuarioNormal_noEsAdmin() throws Exception {
        server.enqueue(json("{\"username\":\"ana\",\"role\":\"USER\"}"));

        assertFalse(api.getCurrentUser().execute().body().isAdmin());
    }

    // --- Autenticación y sesión ---

    @Test
    public void login_enviaCredencialesEnJson() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200));

        api.login(new ProductApi.LoginRequest("admin", "secreto")).execute();

        RecordedRequest request = takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/auth/login", request.getPath());
        JsonObject body = JsonParser.parseString(request.getBody().readUtf8()).getAsJsonObject();
        assertEquals("admin", body.get("username").getAsString());
        assertEquals("secreto", body.get("password").getAsString());
    }

    @Test
    public void laCookieDeSesionSeReenviaEnLasSiguientesPeticiones() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200)
                .addHeader("Set-Cookie", "JSESSIONID=abc123; Path=/; HttpOnly"));
        server.enqueue(json("{\"username\":\"admin\",\"role\":\"ADMIN\"}"));

        api.login(new ProductApi.LoginRequest("admin", "x")).execute();
        takeRequest();
        api.getCurrentUser().execute();

        String cookie = takeRequest().getHeader("Cookie");
        assertNotNull("La sesión no se reenvía", cookie);
        assertTrue(cookie.contains("JSESSIONID=abc123"));
    }

    // --- Carrito ---

    @Test
    public void addToCart_rutaConId() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200));

        api.addToCart(3L).execute();

        RecordedRequest request = takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/cart/add/3", request.getPath());
    }

    @Test
    public void getCart_leeProductosYCantidades() throws Exception {
        server.enqueue(json("[{\"product\":{\"productoId\":1,\"productoNombre\":\"A\",\"price\":2.5},"
                + "\"quantity\":3}]"));

        List<CartItem> items = api.getCart().execute().body();

        assertEquals("/api/cart", takeRequest().getPath());
        assertEquals(1, items.size());
        assertEquals("A", items.get(0).getProduct().getName());
        assertEquals(3, items.get(0).getQuantity());
    }

    @Test
    public void deleteFromCart_rutaConId() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200));

        api.deleteFromCart(4L).execute();

        RecordedRequest request = takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/cart/delete/4", request.getPath());
    }

    @Test
    public void checkout_devuelveElTotal() throws Exception {
        server.enqueue(json("42.5"));

        Double total = api.checkout().execute().body();

        RecordedRequest request = takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/checkout", request.getPath());
        assertEquals(42.5, total, 1e-9);
    }
}
