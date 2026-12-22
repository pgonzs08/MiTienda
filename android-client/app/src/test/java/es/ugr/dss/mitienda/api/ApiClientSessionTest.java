package es.ugr.dss.mitienda.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import es.ugr.dss.mitienda.auth.SessionManager;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

/** Relación entre ApiClient y la sesión guardada en el dispositivo. */
@RunWith(RobolectricTestRunner.class)
public class ApiClientSessionTest {

    private MockWebServer server;
    private SessionManager session;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        ApiClient.resetForTesting();
        ApiClient.overrideForTesting(server.url("/").toString(), null);
        Context context = ApplicationProvider.getApplicationContext();
        ApiClient.init(context);
        session = ApiClient.getSessionManager();
        session.clearSession();
    }

    @After
    public void tearDown() throws IOException {
        ApiClient.resetForTesting();
        server.shutdown();
    }

    @Test
    public void sinToken_noEnviaAuthorization() throws Exception {
        server.enqueue(new MockResponse().setBody("{}"));

        ApiClient.getProductApi().getProducts().execute();

        assertNull(server.takeRequest(5, TimeUnit.SECONDS).getHeader("Authorization"));
    }

    @Test
    public void conToken_enviaBearer() throws Exception {
        session.saveSession("admin", "tok-1");
        server.enqueue(new MockResponse().setBody("{}"));

        ApiClient.getProductApi().getProducts().execute();

        assertEquals("Bearer tok-1",
                server.takeRequest(5, TimeUnit.SECONDS).getHeader("Authorization"));
    }

    @Test
    public void respuesta401_borraLaSesionGuardada() throws Exception {
        session.saveSession("admin", null);
        assertTrue(session.isLoggedIn());
        server.enqueue(new MockResponse().setResponseCode(401));

        ApiClient.getProductApi().getCurrentUser().execute();

        assertFalse(session.isLoggedIn());
        assertNull(session.getUsername());
    }

    @Test
    public void otrosErrores_noBorranLaSesion() throws Exception {
        session.saveSession("admin", null);
        server.enqueue(new MockResponse().setResponseCode(403));

        ApiClient.getProductApi().createProduct(new ProductApi.ProductRequest("X", 1)).execute();

        assertTrue(session.isLoggedIn());
    }
}
