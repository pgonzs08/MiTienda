package es.ugr.dss.mitienda.testutil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Simula GET /api/products de Spring Data REST: devuelve la página pedida con el bloque
 * {@code page}, como el servidor real. El número de productos se puede cambiar durante
 * el test y se puede forzar un error HTTP.
 *
 * Con {@link #setRole(String)} simula además una sesión iniciada para GET /api/auth/me,
 * y entonces acepta altas (POST /api/products → 201) y borrados (DELETE → 204), que
 * cambian el número de productos.
 */
public class FakeCatalogServer extends Dispatcher {

    private volatile int totalElements;
    private volatile int forcedErrorCode = 0;
    /** Rol de la sesión simulada; null = sin sesión (GET /api/auth/me → 401). */
    private volatile String role;
    private final List<RecordedRequest> productRequests = new ArrayList<>();

    public FakeCatalogServer(int totalElements) {
        this.totalElements = totalElements;
    }

    public void setTotalElements(int totalElements) {
        this.totalElements = totalElements;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public int getTotalElements() {
        return totalElements;
    }

    /** A partir de ahora GET /api/products responde con este código (0 = sin error). */
    public void failWith(int code) {
        this.forcedErrorCode = code;
    }

    public synchronized List<RecordedRequest> getProductRequests() {
        return new ArrayList<>(productRequests);
    }

    public synchronized RecordedRequest lastProductRequest() {
        return productRequests.isEmpty() ? null : productRequests.get(productRequests.size() - 1);
    }

    @Override
    public MockResponse dispatch(RecordedRequest request) {
        String path = request.getRequestUrl().encodedPath();
        String method = request.getMethod();
        if ("POST".equals(method) && "/api/products".equals(path)) {
            if (!"ADMIN".equals(role)) {
                return new MockResponse().setResponseCode(role == null ? 401 : 403);
            }
            totalElements++;
            return new MockResponse().setResponseCode(201);
        }
        if ("DELETE".equals(method) && path.startsWith("/api/products/")) {
            if (!"ADMIN".equals(role)) {
                return new MockResponse().setResponseCode(role == null ? 401 : 403);
            }
            totalElements = Math.max(0, totalElements - 1);
            return new MockResponse().setResponseCode(204);
        }
        if ("/api/products".equals(path)) {
            synchronized (this) {
                productRequests.add(request);
            }
            if (forcedErrorCode != 0) {
                return new MockResponse().setResponseCode(forcedErrorCode);
            }
            int page = intParam(request, "page", 0);
            int size = intParam(request, "size", 20);
            return json(pageJson(page, size, totalElements));
        }
        if ("/api/cart".equals(path)) {
            return json("[]");
        }
        if ("/api/auth/me".equals(path)) {
            if (role == null) {
                return new MockResponse().setResponseCode(401);
            }
            return json("{\"username\":\"test\",\"role\":\"" + role + "\"}");
        }
        return new MockResponse().setResponseCode(404);
    }

    private static int intParam(RecordedRequest request, String name, int defaultValue) {
        String value = request.getRequestUrl().queryParameter(name);
        return value != null ? Integer.parseInt(value) : defaultValue;
    }

    private static MockResponse json(String body) {
        return new MockResponse()
                .setHeader("Content-Type", "application/hal+json")
                .setBody(body);
    }

    /** Cuerpo HAL de una página, con el mismo formato que Spring Data REST. */
    public static String pageJson(int page, int size, int totalElements) {
        int totalPages = (totalElements + size - 1) / size;
        StringBuilder items = new StringBuilder();
        int from = page * size;
        int to = Math.min(from + size, totalElements);
        for (int i = from; i < to; i++) {
            if (items.length() > 0) {
                items.append(',');
            }
            long id = i + 1;
            items.append(String.format(Locale.ROOT,
                    "{\"productoNombre\":\"Producto %d\",\"price\":%d.5,"
                            + "\"_links\":{\"self\":{\"href\":\"http://localhost/api/products/%d\"}}}",
                    id, id, id));
        }
        return "{\"_embedded\":{\"products\":[" + items + "]},"
                + "\"page\":{\"size\":" + size + ",\"totalElements\":" + totalElements
                + ",\"totalPages\":" + totalPages + ",\"number\":" + page + "}}";
    }
}
