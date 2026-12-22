package es.ugr.dss.mitienda;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowDialog;

import java.io.IOException;

import es.ugr.dss.mitienda.api.ApiClient;
import es.ugr.dss.mitienda.testutil.DirectExecutorService;
import es.ugr.dss.mitienda.testutil.FakeCatalogServer;
import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockWebServer;

/**
 * Paginación de la pantalla de gestión de productos: mismos botones que el catálogo,
 * y además qué página se muestra después de añadir o borrar un producto.
 */
@RunWith(RobolectricTestRunner.class)
public class ProductManagementPaginationTest {

    private static final int PAGE = ProductManagementActivity.PAGE_SIZE;

    private MockWebServer server;
    private FakeCatalogServer catalog;
    private ActivityController<ProductManagementActivity> controller;

    @Before
    public void setUp() throws IOException {
        catalog = new FakeCatalogServer(0);
        catalog.setRole("ADMIN");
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

    private ProductManagementActivity launchWith(int totalProducts) {
        catalog.setTotalElements(totalProducts);
        controller = Robolectric.buildActivity(ProductManagementActivity.class).setup();
        return controller.get();
    }

    private static View prev(ProductManagementActivity a) {
        return a.findViewById(R.id.prevPage);
    }

    private static View next(ProductManagementActivity a) {
        return a.findViewById(R.id.nextPage);
    }

    private static String indicator(ProductManagementActivity a) {
        return ((TextView) a.findViewById(R.id.txtPageIndicator)).getText().toString();
    }

    private static int shownProducts(ProductManagementActivity a) {
        RecyclerView recycler = a.findViewById(R.id.recyclerAdminProducts);
        return recycler.getAdapter() != null ? recycler.getAdapter().getItemCount() : 0;
    }

    private int lastRequestedPage() {
        HttpUrl url = catalog.lastProductRequest().getRequestUrl();
        return Integer.parseInt(url.queryParameter("page"));
    }

    /** Pulsa «Eliminar» en la primera fila y confirma el diálogo. */
    private static void deleteFirstRow(ProductManagementActivity activity) {
        RecyclerView recycler = activity.findViewById(R.id.recyclerAdminProducts);
        recycler.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.EXACTLY));
        recycler.layout(0, 0, 1080, 2000);
        RecyclerView.ViewHolder row = recycler.findViewHolderForAdapterPosition(0);
        assertNotNull("No hay ninguna fila en la lista", row);
        row.itemView.findViewById(R.id.btnDeleteProduct).performClick();

        Dialog dialog = ShadowDialog.getLatestDialog();
        assertTrue(dialog instanceof AlertDialog);
        ((AlertDialog) dialog).getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        // El diálogo entrega el clic con un mensaje al hilo principal
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void primeraPagina_anteriorDeshabilitado_siguienteHabilitado() {
        ProductManagementActivity activity = launchWith(PAGE * 2 + 3);

        assertFalse(prev(activity).isEnabled());
        assertTrue(next(activity).isEnabled());
        assertEquals("Página 1 de 3", indicator(activity));
        assertEquals(PAGE, shownProducts(activity));

        HttpUrl url = catalog.lastProductRequest().getRequestUrl();
        assertEquals("0", url.queryParameter("page"));
        assertEquals(String.valueOf(PAGE), url.queryParameter("size"));
        assertEquals("productoId,asc", url.queryParameter("sort"));
    }

    @Test
    public void navegarHastaLaUltimaPagina_yVolver() {
        ProductManagementActivity activity = launchWith(PAGE * 2 + 3);

        next(activity).performClick();
        assertEquals("Página 2 de 3", indicator(activity));
        assertTrue(prev(activity).isEnabled());
        assertTrue(next(activity).isEnabled());

        next(activity).performClick();
        assertEquals(2, lastRequestedPage());
        assertEquals("Página 3 de 3", indicator(activity));
        assertFalse("En la última página «Siguiente» debe estar deshabilitado", next(activity).isEnabled());
        assertTrue(prev(activity).isEnabled());
        assertEquals(3, shownProducts(activity));

        prev(activity).performClick();
        prev(activity).performClick();
        assertEquals(0, lastRequestedPage());
        assertFalse(prev(activity).isEnabled());
    }

    @Test
    public void unaSolaPagina_ambosBotonesDeshabilitados() {
        ProductManagementActivity activity = launchWith(4);

        assertFalse(prev(activity).isEnabled());
        assertFalse(next(activity).isEnabled());
        assertEquals("Página 1 de 1", indicator(activity));
    }

    @Test
    public void catalogoVacio_ambosBotonesDeshabilitados_yMensaje() {
        ProductManagementActivity activity = launchWith(0);

        assertFalse(prev(activity).isEnabled());
        assertFalse(next(activity).isEnabled());
        TextView message = activity.findViewById(R.id.txtManagementMessage);
        assertEquals(View.VISIBLE, message.getVisibility());
        assertEquals(activity.getString(R.string.management_empty), message.getText().toString());
    }

    @Test
    public void sinPermisosDeAdmin_noSePidenProductos() {
        catalog.setRole("USER");
        ProductManagementActivity activity = launchWith(PAGE * 3);

        assertEquals(View.GONE, activity.findViewById(R.id.sectionManagement).getVisibility());
        assertEquals(0, catalog.getProductRequests().size());
    }

    @Test
    public void errorDelServidor_seQuedaEnLaPaginaActual() {
        ProductManagementActivity activity = launchWith(PAGE * 3);

        catalog.failWith(500);
        next(activity).performClick();

        assertFalse(prev(activity).isEnabled());
        assertTrue(next(activity).isEnabled());
        assertEquals("Página 1 de 3", indicator(activity));

        catalog.failWith(0);
        next(activity).performClick();
        assertEquals("Página 2 de 3", indicator(activity));
    }

    @Test
    public void alAnadirUnProducto_vaALaPaginaDondeQueda() {
        ProductManagementActivity activity = launchWith(PAGE * 2); // 2 páginas llenas

        ((EditText) activity.findViewById(R.id.edtProductName)).setText("Nuevo");
        ((EditText) activity.findViewById(R.id.edtProductPrice)).setText("9,99");
        activity.findViewById(R.id.btnAddProduct).performClick();

        // El producto 21 abre una tercera página
        assertEquals(PAGE * 2 + 1, catalog.getTotalElements());
        assertEquals(2, lastRequestedPage());
        assertEquals("Página 3 de 3", indicator(activity));
        assertEquals(1, shownProducts(activity));
        assertFalse(next(activity).isEnabled());
    }

    @Test
    public void alBorrar_recargaLaMismaPagina() {
        ProductManagementActivity activity = launchWith(PAGE * 3);
        next(activity).performClick(); // página 2 de 3

        deleteFirstRow(activity);

        assertEquals(PAGE * 3 - 1, catalog.getTotalElements());
        assertEquals(1, lastRequestedPage());
        assertEquals("Página 2 de 3", indicator(activity));
    }

    @Test
    public void alBorrarElUltimoProductoDeLaUltimaPagina_vaALaAnterior() {
        ProductManagementActivity activity = launchWith(PAGE + 1); // la página 2 tiene 1 producto
        next(activity).performClick();
        assertEquals("Página 2 de 2", indicator(activity));
        assertEquals(1, shownProducts(activity));

        deleteFirstRow(activity);

        assertEquals(0, lastRequestedPage());
        assertEquals("Página 1 de 1", indicator(activity));
        assertFalse(prev(activity).isEnabled());
        assertFalse(next(activity).isEnabled());
    }

    @Test
    public void laPaginaSeConservaAlRecrearLaActividad() {
        launchWith(PAGE * 3);
        next(controller.get()).performClick();

        controller.recreate();

        assertEquals(1, lastRequestedPage());
        assertEquals("Página 2 de 3", indicator(controller.get()));
    }
}
