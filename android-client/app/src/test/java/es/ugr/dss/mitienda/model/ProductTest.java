package es.ugr.dss.mitienda.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import com.google.gson.Gson;

import org.junit.Test;

/** Lectura de productos tal y como los devuelve la API (HAL de Spring Data REST). */
public class ProductTest {

    private final Gson gson = new Gson();

    private Product parse(String json) {
        return gson.fromJson(json, Product.class);
    }

    @Test
    public void leeNombreYPrecio() {
        Product p = parse("{\"productoNombre\":\"Teclado\",\"price\":19.99}");

        assertEquals("Teclado", p.getName());
        assertEquals(19.99, p.getPrice(), 1e-9);
    }

    @Test
    public void idDesdeElCampoProductoId() {
        assertEquals(Long.valueOf(4), parse("{\"productoId\":4}").getId());
        assertEquals(Long.valueOf(5), parse("{\"id\":5}").getId());
    }

    @Test
    public void idDesdeElEnlaceSelf() {
        Product p = parse("{\"productoNombre\":\"Ratón\","
                + "\"_links\":{\"self\":{\"href\":\"http://10.0.2.2:8080/api/products/12\"}}}");

        assertEquals(Long.valueOf(12), p.getId());
    }

    @Test
    public void idDesdeEnlaceConParametros() {
        Product p = parse("{\"_links\":{\"self\":{\"href\":\"http://host/api/products/7?projection=x\"}}}");

        assertEquals(Long.valueOf(7), p.getId());
    }

    @Test
    public void sinIdNiEnlaceValido_idNulo() {
        assertNull(parse("{\"productoNombre\":\"X\"}").getId());
        assertNull(parse("{\"_links\":{\"self\":{\"href\":\"http://host/api/products/abc\"}}}").getId());
        assertNull(parse("{\"_links\":{\"self\":{\"href\":\"http://host/api/products/\"}}}").getId());
    }

    @Test
    public void igualdadPorId() {
        Product a = parse("{\"productoId\":1,\"productoNombre\":\"A\"}");
        Product b = parse("{\"_links\":{\"self\":{\"href\":\"http://h/api/products/1\"}},\"productoNombre\":\"B\"}");
        Product c = parse("{\"productoId\":2}");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
    }

    @Test
    public void sinId_noEsIgualAOtroSinId() {
        assertNotEquals(parse("{\"productoNombre\":\"A\"}"), parse("{\"productoNombre\":\"A\"}"));
    }
}
