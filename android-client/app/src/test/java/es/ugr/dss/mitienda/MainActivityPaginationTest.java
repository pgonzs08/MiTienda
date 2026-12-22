package es.ugr.dss.mitienda;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;

import java.io.IOException;

import es.ugr.dss.mitienda.api.ApiClient;
import es.ugr.dss.mitienda.testutil.DirectExecutorService;
import es.ugr.dss.mitienda.testutil.FakeCatalogServer;
import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockWebServer;

/**
 * Paginación del catálogo: qué página se pide y cuándo están habilitados
 * los botones «Anterior» (prevPage) y «Siguiente» (nextPage).
 */
@RunWith(RobolectricTestRunner.class)
public class MainActivityPaginationTest {

    private static final int PAGE = MainActivity.PAGE_SIZE;

    private MockWebServer server;
    private FakeCatalogServer catalog;
    private ActivityController<MainActivity> controller;

    @Before
    public void setUp() throws IOException {
        catalog = new FakeCatalogServer(0);
        server = new MockWebServer();
        server.setDispatcher(catalog);
        server.start();
        ApiClient.overrideForTesting(server.url("/").toString(), new DirectExecutorService());
    }

    @After
    public void tearDown() throws IOException {
        if (controller != null) {
            controller.pause().stop().destroy();
        }
        ApiClient.resetForTesting();
        server.shutdown();
    }

    private MainActivity launchWith(int totalProducts) {
        catalog.setTotalElements(totalProducts);
        controller = Robolectric.buildActivity(MainActivity.class).setup();
        return controller.get();
    }

    private static Button prev(MainActivity a) {
        return a.findViewById(R.id.prevPage);
    }

    private static Button next(MainActivity a) {
        return a.findViewById(R.id.nextPage);
    }

    private static String indicator(MainActivity a) {
        return ((TextView) a.findViewById(R.id.txtPageIndicator)).getText().toString();
    }

    private static int shownProducts(MainActivity a) {
        RecyclerView recycler = a.findViewById(R.id.recyclerProducts);
        return recycler.getAdapter() != null ? recycler.getAdapter().getItemCount() : 0;
    }

    private int lastRequestedPage() {
        HttpUrl url = catalog.lastProductRequest().getRequestUrl();
        return Integer.parseInt(url.queryParameter("page"));
    }

    @Test
    public void primeraPagina_anteriorDeshabilitado_siguienteHabilitado() {
        MainActivity activity = launchWith(PAGE * 2 + 3); // 3 páginas

        assertFalse("En la primera página «Anterior» debe estar deshabilitado", prev(activity).isEnabled());
        assertTrue(next(activity).isEnabled());
        assertEquals("Página 1 de 3", indicator(activity));
        assertEquals(PAGE, shownProducts(activity));
    }

    @Test
    public void primeraPeticion_pidePaginaCeroConTamanoYOrden() {
        launchWith(5);

        HttpUrl url = catalog.lastProductRequest().getRequestUrl();
        assertEquals("GET", catalog.lastProductRequest().getMethod());
        assertEquals("/api/products", url.encodedPath());
        assertEquals("0", url.queryParameter("page"));
        assertEquals(String.valueOf(PAGE), url.queryParameter("size"));
        assertEquals("productoId,asc", url.queryParameter("sort"));
    }

    @Test
    public void siguiente_cargaLaPaginaSiguiente_yHabilitaAnterior() {
        MainActivity activity = launchWith(PAGE * 2 + 3);

        next(activity).performClick();

        assertEquals(1, lastRequestedPage());
        assertEquals("Página 2 de 3", indicator(activity));
        assertTrue(prev(activity).isEnabled());
        assertTrue(next(activity).isEnabled());
    }

    @Test
    public void ultimaPagina_siguienteDeshabilitado_anteriorHabilitado() {
        MainActivity activity = launchWith(PAGE * 2 + 3);

        next(activity).performClick();
        next(activity).performClick();

        assertEquals(2, lastRequestedPage());
        assertEquals("Página 3 de 3", indicator(activity));
        assertFalse("En la última página «Siguiente» debe estar deshabilitado", next(activity).isEnabled());
        assertTrue(prev(activity).isEnabled());
        assertEquals(3, shownProducts(activity));
    }

    @Test
    public void anterior_vuelveALaPrimeraPagina_yDeshabilitaAnterior() {
        MainActivity activity = launchWith(PAGE * 2);

        next(activity).performClick();
        prev(activity).performClick();

        assertEquals(0, lastRequestedPage());
        assertEquals("Página 1 de 2", indicator(activity));
        assertFalse(prev(activity).isEnabled());
        assertTrue(next(activity).isEnabled());
    }

    @Test
    public void unaSolaPagina_ambosBotonesDeshabilitados() {
        MainActivity activity = launchWith(PAGE); // justo una página llena

        assertFalse(prev(activity).isEnabled());
        assertFalse(next(activity).isEnabled());
        assertEquals("Página 1 de 1", indicator(activity));
        assertEquals(PAGE, shownProducts(activity));
    }

    @Test
    public void catalogoVacio_ambosBotonesDeshabilitados_yMensaje() {
        MainActivity activity = launchWith(0);

        assertFalse(prev(activity).isEnabled());
        assertFalse(next(activity).isEnabled());
        TextView status = activity.findViewById(R.id.txtStatus);
        assertEquals(View.VISIBLE, status.getVisibility());
        assertEquals("No hay productos disponibles.", status.getText().toString());
    }

    @Test
    public void errorDelServidor_seQuedaEnLaPaginaActual_conLosBotonesComoEstaban() {
        MainActivity activity = launchWith(PAGE * 3);

        catalog.failWith(500);
        next(activity).performClick();

        // Sigue en la página 1: «Anterior» deshabilitado y «Siguiente» disponible para reintentar
        assertFalse(prev(activity).isEnabled());
        assertTrue(next(activity).isEnabled());
        assertEquals("Página 1 de 3", indicator(activity));
        TextView status = activity.findViewById(R.id.txtStatus);
        assertEquals("Error al cargar productos (500)", status.getText().toString());

        // Al recuperarse el servidor, «Siguiente» vuelve a pedir la página 2
        catalog.failWith(0);
        next(activity).performClick();
        assertEquals(1, lastRequestedPage());
        assertEquals("Página 2 de 3", indicator(activity));
    }

    @Test
    public void errorEnLaPrimeraCarga_botonesDeshabilitados() {
        catalog.failWith(503);
        MainActivity activity = launchWith(PAGE * 3);

        assertFalse(prev(activity).isEnabled());
        assertFalse(next(activity).isEnabled());
    }

    @Test
    public void alVolver_recargaLaMismaPagina() {
        MainActivity activity = launchWith(PAGE * 3);
        next(activity).performClick();
        int requestsBefore = catalog.getProductRequests().size();

        controller.pause().stop().restart().start().resume();

        assertEquals(requestsBefore + 1, catalog.getProductRequests().size());
        assertEquals(1, lastRequestedPage());
        assertEquals("Página 2 de 3", indicator(activity));
    }

    @Test
    public void siLaPaginaYaNoExiste_vaALaUltima() {
        MainActivity activity = launchWith(PAGE * 3);
        next(activity).performClick();
        next(activity).performClick(); // página 3 de 3

        // Mientras tanto se han borrado productos: ahora solo hay 2 páginas
        catalog.setTotalElements(PAGE * 2);
        controller.pause().stop().restart().start().resume();

        assertEquals(1, lastRequestedPage());
        assertEquals("Página 2 de 2", indicator(activity));
        assertFalse(next(activity).isEnabled());
        assertTrue(prev(activity).isEnabled());
    }

    @Test
    public void laPaginaSeConservaAlRecrearLaActividad() {
        launchWith(PAGE * 3);
        next(controller.get()).performClick();

        controller.recreate();
        MainActivity recreated = controller.get();

        assertNotNull(recreated);
        assertEquals(1, lastRequestedPage());
        assertEquals("Página 2 de 3", indicator(recreated));
    }
}
