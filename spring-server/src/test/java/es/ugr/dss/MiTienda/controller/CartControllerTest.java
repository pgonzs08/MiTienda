package es.ugr.dss.MiTienda.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.ugr.dss.MiTienda.model.Product;
import es.ugr.dss.MiTienda.service.CartService;
import es.ugr.dss.MiTienda.service.ProductService;

@WebMvcTest(controllers = CartController.class)
@AutoConfigureMockMvc(addFilters = false)
class CartControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CartService cartService;

    @MockitoBean
    private ProductService productService;

    private static Product producto(long id, String nombre, double precio) {
        Product p = new Product();
        p.setId(id);
        p.setName(nombre);
        p.setPrice(precio);
        return p;
    }

    @Test
    @DisplayName("GET /cart debe cargar la vista 'cart' con el contenido del carrito")
    @WithMockUser
    void cart_DeberiaDevolverVistaCartConElementos() throws Exception {
        // Arrange
        Product producto = new Product();
        Map<Product, Integer> cartItems = new HashMap<>();
        cartItems.put(producto, 2);

        given(cartService.getProductsInCart()).willReturn(cartItems);

        // Act & Assert
        mockMvc.perform(get("/cart"))
                .andExpect(status().isOk())
                .andExpect(view().name("cart"))
                .andExpect(model().attributeExists("cartItems"))
                .andExpect(model().attribute("cartItems", cartItems));

        verify(cartService).getProductsInCart();
    }

    @Test
    @DisplayName("GET /api/cart debe devolver los productos del carrito con su cantidad en JSON")
    void apiCart_DeberiaDevolverProductosConCantidadEnJson() throws Exception {
        // Arrange
        Map<Product, Integer> cartItems = new HashMap<>();
        cartItems.put(producto(1L, "Teclado", 49.9), 2);
        cartItems.put(producto(2L, "Ratón", 19.5), 1);

        given(cartService.getProductsInCart()).willReturn(cartItems);

        // Act & Assert
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].product.productoId").value(containsInAnyOrder(1, 2)))
                .andExpect(jsonPath("$[*].product.productoNombre").value(containsInAnyOrder("Teclado", "Ratón")))
                .andExpect(jsonPath("$[*].product.price").value(containsInAnyOrder(49.9, 19.5)))
                .andExpect(jsonPath("$[*].quantity").value(containsInAnyOrder(2, 1)));
    }

    @Test
    @DisplayName("GET /api/cart debe omitir los productos con cantidad nula o no positiva")
    void apiCart_DeberiaOmitirCantidadesNoPositivas() throws Exception {
        // Arrange
        Map<Product, Integer> cartItems = new HashMap<>();
        cartItems.put(producto(1L, "Teclado", 49.9), 3);
        cartItems.put(producto(2L, "Ratón", 19.5), 0);
        cartItems.put(producto(3L, "Monitor", 120.0), null);

        given(cartService.getProductsInCart()).willReturn(cartItems);

        // Act & Assert
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].product.productoId").value(1))
                .andExpect(jsonPath("$[0].quantity").value(3));
    }

    @Test
    @DisplayName("GET /api/cart debe devolver una lista vacía si el carrito está vacío")
    void apiCart_DeberiaDevolverListaVacia() throws Exception {
        given(cartService.getProductsInCart()).willReturn(Map.of());

        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("POST /api/cart/add/{id} debe añadir un producto y devolver status OK")
    @WithMockUser
    void addToCart_DeberiaAnadirProductoYOK() throws Exception {
        // Arrange
        Long productId = 1L;

        // Act & Assert
        mockMvc.perform(post("/api/cart/add/{id}", productId)
                        .with(csrf())) // Incluye el token CSRF para peticiones POST
                .andExpect(status().isOk());

        verify(cartService).addProduct(productId);
    }

    @Test
    @DisplayName("POST /api/cart/undo/{id} debe eliminar un producto y devolver status OK")
    @WithMockUser
    void addToCartUndo_DeberiaEliminarProductoYOK() throws Exception {
        // Arrange
        Long productId = 1L;

        // Act & Assert
        mockMvc.perform(post("/api/cart/undo/{id}", productId)
                        .with(csrf())) // Incluye el token CSRF para peticiones POST
                .andExpect(status().isOk());

        verify(cartService).removeProduct(productId);
    }

    @Test
    @DisplayName("DELETE /api/cart/delete/{id} debe eliminar un producto y devolver status OK")
    void apiDeleteFromCart_DeberiaEliminarProductoYOK() throws Exception {
        Long productId = 7L;

        mockMvc.perform(delete("/api/cart/delete/{id}", productId))
                .andExpect(status().isOk());

        verify(cartService).removeProduct(productId);
    }

    @Test
    @DisplayName("POST /cart/remove/{id} debe eliminar un producto y redirigir a /cart")
    @WithMockUser
    void removeFromCart_DeberiaEliminarProductoYRedirigirACart() throws Exception {
        // Arrange
        Long productId = 1L;

        // Act & Assert
        mockMvc.perform(post("/cart/remove/{id}", productId)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));

        verify(cartService).removeProduct(productId);
    }

    @Test
    @DisplayName("POST /api/checkout debe devolver el total del carrito y vaciarlo")
    @WithMockUser
    void checkout_DeberiaDevolverTotalYVaciarCarrito() throws Exception {
        // Arrange
        Map<Product, Integer> cartItems = new HashMap<>();
        cartItems.put(producto(1L, "Teclado", 10.0), 2);
        cartItems.put(producto(2L, "Ratón", 2.5), 3);

        given(cartService.getProductsInCart()).willReturn(cartItems);

        // Act & Assert: 10.0 * 2 + 2.5 * 3 = 27.5
        mockMvc.perform(post("/api/checkout"))
                .andExpect(status().isOk())
                .andExpect(content().string("27.5"));

        InOrder orden = inOrder(cartService);
        orden.verify(cartService).getProductsInCart();
        orden.verify(cartService).clear();
    }

    @Test
    @DisplayName("POST /api/checkout con el carrito vacío debe devolver 0.0")
    @WithMockUser
    void checkout_DeberiaDevolverCero_CuandoCarritoVacio() throws Exception {
        given(cartService.getProductsInCart()).willReturn(Map.of());

        mockMvc.perform(post("/api/checkout"))
                .andExpect(status().isOk())
                .andExpect(content().string("0.0"));

        verify(cartService).clear();
    }

    @Test
    @DisplayName("POST /api/checkout debe tolerar que el servicio devuelva null")
    @WithMockUser
    void checkout_DeberiaDevolverCero_CuandoServicioDevuelveNull() throws Exception {
        given(cartService.getProductsInCart()).willReturn(null);

        mockMvc.perform(post("/api/checkout"))
                .andExpect(status().isOk())
                .andExpect(content().string("0.0"));

        verify(cartService).clear();
    }
}
