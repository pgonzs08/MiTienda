package es.ugr.dss.mitienda.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.widget.Button;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.ArrayList;
import java.util.List;

import es.ugr.dss.mitienda.model.PageInfo;

/** Estado de los botones de paginación, sin actividad ni servidor. */
@RunWith(RobolectricTestRunner.class)
public class PaginationControllerTest {

    private Button prev;
    private Button next;
    private TextView indicator;
    private final List<Integer> requested = new ArrayList<>();
    private PaginationController pagination;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        prev = new Button(context);
        next = new Button(context);
        indicator = new TextView(context);
        pagination = new PaginationController(prev, next, indicator, requested::add);
    }

    @Test
    public void antesDeCargar_botonesDeshabilitados() {
        assertFalse(prev.isEnabled());
        assertFalse(next.isEnabled());
        assertNull(pagination.getLastPageInfo());
    }

    @Test
    public void mientrasCarga_botonesDeshabilitados() {
        pagination.onPageLoaded(new PageInfo(1, 10, 30, 3));
        assertTrue(prev.isEnabled());

        pagination.onLoadStarted(2);

        assertFalse(prev.isEnabled());
        assertFalse(next.isEnabled());
        assertEquals(2, pagination.getCurrentPage());
    }

    @Test
    public void losBotonesPidenLaPaginaAnteriorYSiguiente() {
        pagination.onPageLoaded(new PageInfo(1, 10, 30, 3));

        next.performClick();
        prev.performClick();

        assertEquals(List.of(2, 0), requested);
    }

    @Test
    public void indicador() {
        pagination.onPageLoaded(new PageInfo(1, 10, 30, 3));
        assertEquals("Página 2 de 3", indicator.getText().toString());

        pagination.onPageLoaded(new PageInfo(0, 10, 0, 0));
        assertEquals("Página 1 de 1", indicator.getText().toString());
    }

    @Test
    public void paginaInexistente_pideLaUltima_sinCambiarElEstado() {
        pagination.onPageLoaded(new PageInfo(2, 10, 30, 3));

        int redirect = pagination.onPageLoaded(new PageInfo(3, 10, 30, 3));

        assertEquals(2, redirect);
        assertEquals(2, pagination.getLastPageInfo().getNumber());
    }

    @Test
    public void paginaValida_noRedirige() {
        assertEquals(PaginationController.NO_REDIRECT,
                pagination.onPageLoaded(new PageInfo(0, 10, 5, 1)));
    }

    @Test
    public void errorAlCargar_vuelveALaPaginaAnterior() {
        pagination.onPageLoaded(new PageInfo(0, 10, 30, 3));
        pagination.onLoadStarted(1);

        pagination.onLoadFailed();

        assertEquals(0, pagination.getCurrentPage());
        assertFalse(prev.isEnabled());
        assertTrue(next.isEnabled());
    }

    @Test
    public void errorEnLaPrimeraCarga_botonesSiguenDeshabilitados() {
        pagination.onLoadStarted(0);

        pagination.onLoadFailed();

        assertFalse(prev.isEnabled());
        assertFalse(next.isEnabled());
    }

    @Test
    public void paginaParaUnProductoNuevo() {
        // 20 productos en páginas de 10: el nuevo (el 21) abre la página 2 (índice desde 0)
        pagination.onPageLoaded(new PageInfo(0, 10, 20, 2));
        assertEquals(2, pagination.pageForNewItem());

        // 15 productos: el nuevo cabe en la página 1
        pagination.onPageLoaded(new PageInfo(0, 10, 15, 2));
        assertEquals(1, pagination.pageForNewItem());
    }

    @Test
    public void paginaParaUnProductoNuevo_sinDatos_esLaActual() {
        pagination.setCurrentPage(3);

        assertEquals(3, pagination.pageForNewItem());
    }

    @Test
    public void setCurrentPage_noAdmiteNegativos() {
        pagination.setCurrentPage(-4);

        assertEquals(0, pagination.getCurrentPage());
    }
}
