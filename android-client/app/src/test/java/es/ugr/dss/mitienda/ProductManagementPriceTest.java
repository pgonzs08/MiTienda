package es.ugr.dss.mitienda;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Validación del precio que escribe el administrador al dar de alta un producto. */
public class ProductManagementPriceTest {

    @Test
    public void aceptaPuntoYComaDecimal() {
        assertEquals(12.5, ProductManagementActivity.parsePrice("12.5"), 1e-9);
        assertEquals(12.5, ProductManagementActivity.parsePrice("12,5"), 1e-9);
        assertEquals(3.0, ProductManagementActivity.parsePrice("  3 "), 1e-9);
    }

    @Test
    public void aceptaCero() {
        assertEquals(0.0, ProductManagementActivity.parsePrice("0"), 1e-9);
    }

    @Test
    public void rechazaVacioYNulo() {
        assertNull(ProductManagementActivity.parsePrice(null));
        assertNull(ProductManagementActivity.parsePrice(""));
        assertNull(ProductManagementActivity.parsePrice("   "));
    }

    @Test
    public void rechazaNegativos() {
        assertNull(ProductManagementActivity.parsePrice("-1"));
        assertNull(ProductManagementActivity.parsePrice("-0,01"));
    }

    @Test
    public void rechazaTextoYValoresNoFinitos() {
        assertNull(ProductManagementActivity.parsePrice("abc"));
        assertNull(ProductManagementActivity.parsePrice("1,2,3"));
        assertNull(ProductManagementActivity.parsePrice("NaN"));
        assertNull(ProductManagementActivity.parsePrice("Infinity"));
    }
}
