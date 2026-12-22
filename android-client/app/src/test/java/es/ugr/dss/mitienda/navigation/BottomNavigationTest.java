package es.ugr.dss.mitienda.navigation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.Intent;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;

import java.io.IOException;

import es.ugr.dss.mitienda.CartActivity;
import es.ugr.dss.mitienda.MainActivity;
import es.ugr.dss.mitienda.MapsActivity;
import es.ugr.dss.mitienda.ProductManagementActivity;
import es.ugr.dss.mitienda.R;
import es.ugr.dss.mitienda.api.ApiClient;
import es.ugr.dss.mitienda.testutil.DirectExecutorService;
import es.ugr.dss.mitienda.testutil.FakeCatalogServer;
import okhttp3.mockwebserver.MockWebServer;

/** Barra de navegación inferior: a dónde lleva cada elemento y cómo queda la pila. */
@RunWith(RobolectricTestRunner.class)
public class BottomNavigationTest {

    private MockWebServer server;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.setDispatcher(new FakeCatalogServer(3));
        server.start();
        ApiClient.overrideForTesting(server.url("/").toString(), new DirectExecutorService());
    }

    @After
    public void tearDown() throws IOException {
        ApiClient.resetForTesting();
        server.shutdown();
    }

    @Test
    public void cadaElementoDelMenuLlevaASuPantalla() {
        assertEquals(MainActivity.class, BottomNavigation.destinationFor(R.id.nav_catalog));
        assertEquals(MapsActivity.class, BottomNavigation.destinationFor(R.id.nav_warehouses));
        assertEquals(CartActivity.class, BottomNavigation.destinationFor(R.id.nav_cart));
        assertEquals(ProductManagementActivity.class, BottomNavigation.destinationFor(R.id.nav_management));
        assertNull(BottomNavigation.destinationFor(R.id.prevPage));
    }

    @Test
    public void elMenuTieneLasCuatroSecciones() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        BottomNavigationView nav = activity.findViewById(R.id.bottomNavigation);

        assertNotNull(nav);
        assertEquals(4, nav.getMenu().size());
        assertEquals(R.id.nav_catalog, nav.getSelectedItemId());
    }

    @Test
    public void desdeElCatalogo_abreElCarrito_sinCerrarElCatalogo() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        BottomNavigationView nav = activity.findViewById(R.id.bottomNavigation);

        nav.setSelectedItemId(R.id.nav_cart);

        Intent started = shadowOf(activity).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(CartActivity.class.getName(), started.getComponent().getClassName());
        assertFalse("El catálogo es la raíz de la pila", activity.isFinishing());
        // La barra del catálogo sigue marcando el catálogo
        assertEquals(R.id.nav_catalog, nav.getSelectedItemId());
    }

    @Test
    public void desdeElCatalogo_abreGestionYAlmacenes() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        BottomNavigationView nav = activity.findViewById(R.id.bottomNavigation);

        nav.setSelectedItemId(R.id.nav_management);
        assertEquals(ProductManagementActivity.class.getName(),
                shadowOf(activity).getNextStartedActivity().getComponent().getClassName());

        nav.setSelectedItemId(R.id.nav_warehouses);
        assertEquals(MapsActivity.class.getName(),
                shadowOf(activity).getNextStartedActivity().getComponent().getClassName());
    }

    @Test
    public void pulsarLaSeccionActual_noAbreNada() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        BottomNavigationView nav = activity.findViewById(R.id.bottomNavigation);

        nav.setSelectedItemId(R.id.nav_catalog);

        assertNull(shadowOf(activity).getNextStartedActivity());
    }

    @Test
    public void desdeElCarrito_volverAlCatalogo_reutilizaElCatalogoYCierraElCarrito() {
        CartActivity cart = Robolectric.buildActivity(CartActivity.class).setup().get();
        BottomNavigationView nav = cart.findViewById(R.id.bottomNavigation);
        assertEquals(R.id.nav_cart, nav.getSelectedItemId());

        nav.setSelectedItemId(R.id.nav_catalog);

        Intent started = shadowOf(cart).getNextStartedActivity();
        assertEquals(MainActivity.class.getName(), started.getComponent().getClassName());
        int flags = started.getFlags();
        assertTrue((flags & Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0);
        assertTrue((flags & Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0);
        assertTrue("Las secciones se sustituyen entre sí", cart.isFinishing());
    }

    @Test
    public void desdeElCarrito_irAGestion_cierraElCarrito() {
        CartActivity cart = Robolectric.buildActivity(CartActivity.class).setup().get();
        BottomNavigationView nav = cart.findViewById(R.id.bottomNavigation);

        nav.setSelectedItemId(R.id.nav_management);

        Intent started = shadowOf(cart).getNextStartedActivity();
        assertEquals(ProductManagementActivity.class.getName(), started.getComponent().getClassName());
        assertEquals(0, started.getFlags() & Intent.FLAG_ACTIVITY_CLEAR_TOP);
        assertTrue(cart.isFinishing());
    }

    @Test
    public void gestion_marcaSuPropiaSeccion() {
        Activity management = Robolectric.buildActivity(ProductManagementActivity.class).setup().get();
        BottomNavigationView nav = management.findViewById(R.id.bottomNavigation);

        assertEquals(R.id.nav_management, nav.getSelectedItemId());
    }
}
