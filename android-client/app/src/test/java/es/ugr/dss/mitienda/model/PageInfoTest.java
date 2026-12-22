package es.ugr.dss.mitienda.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;

import org.junit.Test;

public class PageInfoTest {

    @Test
    public void primeraDeVarias_soloHaySiguiente() {
        PageInfo page = new PageInfo(0, 10, 25, 3);

        assertTrue(page.isFirst());
        assertFalse(page.isLast());
        assertFalse(page.hasPrevious());
        assertTrue(page.hasNext());
    }

    @Test
    public void paginaIntermedia_hayAnteriorYSiguiente() {
        PageInfo page = new PageInfo(1, 10, 25, 3);

        assertTrue(page.hasPrevious());
        assertTrue(page.hasNext());
    }

    @Test
    public void ultimaPagina_soloHayAnterior() {
        PageInfo page = new PageInfo(2, 10, 25, 3);

        assertFalse(page.isFirst());
        assertTrue(page.isLast());
        assertTrue(page.hasPrevious());
        assertFalse(page.hasNext());
    }

    @Test
    public void unaSolaPagina_esPrimeraYUltima() {
        PageInfo page = new PageInfo(0, 10, 7, 1);

        assertFalse(page.hasPrevious());
        assertFalse(page.hasNext());
    }

    @Test
    public void catalogoVacio_esPrimeraYUltima() {
        PageInfo page = new PageInfo(0, 10, 0, 0);

        assertTrue(page.isFirst());
        assertTrue(page.isLast());
        assertFalse(page.isBeyondLastPage());
        assertEquals(0, page.lastPageIndex());
    }

    @Test
    public void paginaInexistente_seDetectaYSeSabeCualEsLaUltima() {
        PageInfo page = new PageInfo(3, 10, 25, 3);

        assertTrue(page.isBeyondLastPage());
        assertEquals(2, page.lastPageIndex());
    }

    @Test
    public void paginaExistente_noEstaFueraDeRango() {
        assertFalse(new PageInfo(2, 10, 25, 3).isBeyondLastPage());
    }

    @Test
    public void single_sinPaginacion() {
        PageInfo withItems = PageInfo.single(4);
        assertEquals(1, withItems.getTotalPages());
        assertEquals(4, withItems.getTotalElements());
        assertFalse(withItems.hasNext());

        PageInfo empty = PageInfo.single(0);
        assertEquals(0, empty.getTotalPages());
        assertFalse(empty.hasNext());
    }

    @Test
    public void seLeeDelJsonDeSpringDataRest() {
        String json = "{\"size\":2,\"totalElements\":3,\"totalPages\":2,\"number\":1}";

        PageInfo page = new Gson().fromJson(json, PageInfo.class);

        assertEquals(2, page.getSize());
        assertEquals(3, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
        assertEquals(1, page.getNumber());
        assertTrue(page.isLast());
    }
}
