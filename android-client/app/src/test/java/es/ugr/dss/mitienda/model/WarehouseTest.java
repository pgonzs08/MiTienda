package es.ugr.dss.mitienda.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.google.gson.Gson;

import org.junit.Test;

public class WarehouseTest {

    private final Gson gson = new Gson();

    @Test
    public void constructor() {
        Warehouse w = new Warehouse(1L, "Centro", "Calle 1", 37.17, -3.60);

        assertEquals(Long.valueOf(1), w.getId());
        assertEquals("Centro", w.getName());
        assertEquals("Calle 1", w.getAddress());
        assertEquals(37.17, w.getLatitude(), 1e-9);
        assertEquals(-3.60, w.getLongitude(), 1e-9);
    }

    @Test
    public void aceptaNombresDeCampoAlternativos() {
        Warehouse w = gson.fromJson("{\"almacenId\":3,\"almacenNombre\":\"Norte\","
                + "\"direccion\":\"Av. 2\",\"lat\":37.18,\"lng\":-3.61}", Warehouse.class);

        assertEquals(Long.valueOf(3), w.getId());
        assertEquals("Norte", w.getName());
        assertEquals("Av. 2", w.getAddress());
        assertEquals(37.18, w.getLatitude(), 1e-9);
        assertEquals(-3.61, w.getLongitude(), 1e-9);
    }

    @Test
    public void idDesdeElEnlaceSelf() {
        Warehouse w = gson.fromJson("{\"_links\":{\"self\":{\"href\":\"http://h/api/warehouses/9\"}}}",
                Warehouse.class);

        assertEquals(Long.valueOf(9), w.getId());
    }

    @Test
    public void igualdadPorId() {
        assertEquals(new Warehouse(1L, "A", "x", 0, 0), new Warehouse(1L, "B", "y", 1, 1));
        assertNotEquals(new Warehouse(1L, "A", "x", 0, 0), new Warehouse(2L, "A", "x", 0, 0));
    }
}
