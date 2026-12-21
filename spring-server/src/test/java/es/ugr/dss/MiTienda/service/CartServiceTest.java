package es.ugr.dss.MiTienda.service;

import es.ugr.dss.MiTienda.model.Product;
import jakarta.persistence.EntityNotFoundException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private CartService cartService;

    @Test
    @DisplayName("addProduct incrementa la cantidad del producto en el carrito")
    void addProduct_DeberiaAnadirEIncrementarCantidad() {

        Long productId = 1L;
        Product mockProduct = new Product();
        given(productService.getProductById(productId)).willReturn(mockProduct);

        cartService.addProduct(productId);
        cartService.addProduct(productId);

        Map<Product, Integer> cart = cartService.getProductsInCart();

        assertThat(cart).hasSize(1);
        assertThat(cart.get(mockProduct)).isEqualTo(2);
    }

    @Test
    @DisplayName("removeProduct elimina el producto del carrito")
    void removeProduct_DeberiaEliminarProductoDelCarrito() {

        Long productId = 1L;
        cartService.addProduct(productId);

        cartService.removeProduct(productId);
        Map<Product, Integer> cart = cartService.getProductsInCart();

        assertThat(cart).isEmpty();
    }

    @Test
    @DisplayName("removeProduct resta una unidad si el producto tiene más de una")
    void removeProduct_DeberiaDecrementarCantidad() {

        Long productId = 1L;
        Product mockProduct = new Product();
        given(productService.getProductById(productId)).willReturn(mockProduct);

        cartService.addProduct(productId);
        cartService.addProduct(productId);
        cartService.addProduct(productId);

        cartService.removeProduct(productId);
        Map<Product, Integer> cart = cartService.getProductsInCart();

        assertThat(cart.get(mockProduct)).isEqualTo(2);
    }

    @Test
    @DisplayName("removeProduct elimina el producto cuando su cantidad llega a cero")
    void removeProduct_DeberiaEliminarAlLlegarACero() {

        Long productId = 1L;
        cartService.addProduct(productId);
        cartService.addProduct(productId);

        cartService.removeProduct(productId);
        cartService.removeProduct(productId);

        assertThat(cartService.getProductsInCart()).isEmpty();
    }

    @Test
    @DisplayName("removeProduct no hace nada con un id nulo o que no está en el carrito")
    void removeProduct_DeberiaIgnorarIdNuloOInexistente() {

        Long productId = 1L;
        Product mockProduct = new Product();
        given(productService.getProductById(productId)).willReturn(mockProduct);
        cartService.addProduct(productId);

        cartService.removeProduct(null);
        cartService.removeProduct(99L);

        Map<Product, Integer> cart = cartService.getProductsInCart();
        assertThat(cart).hasSize(1);
        assertThat(cart.get(mockProduct)).isEqualTo(1);
    }

    @Test
    @DisplayName("clear vacía el carrito por completo")
    void clear_DeberiaVaciarCarrito() {

        cartService.addProduct(1L);
        cartService.addProduct(2L);
        cartService.addProduct(2L);

        cartService.clear();

        assertThat(cartService.getProductsInCart()).isEmpty();
    }

    @Test
    @DisplayName("getProductsInCart borra productos cuando ProductService devuelve EntityNotFoundException")
    void getProductsInCart_DeberiaElimiarProductosEliminados() {

        Long idExistente = 1L;
        Long idInexistente = 2L;

        Product mockProduct = new Product();

        given(productService.getProductById(idExistente)).willReturn(mockProduct);
        given(productService.getProductById(idInexistente)).willThrow(new EntityNotFoundException());

        cartService.addProduct(idExistente);
        cartService.addProduct(idInexistente);

        Map<Product, Integer> cart = cartService.getProductsInCart();

        assertThat(cart).hasSize(1);
        assertThat(cart).containsKey(mockProduct);
        assertThat(cart.get(mockProduct)).isEqualTo(1);
    }
    
    @Test
    @DisplayName("getProductsInCart resiste al encontrar productos que se eliminaron")
    void getProductsInCart_ResisteEliminarProductos() {
    	Long id1 = 1L;
    	
    	Product product1 = new Product();
    	
    	given(productService.getProductById(id1)).willReturn(product1);
    	
    	cartService.addProduct(id1);
        
        productService.deleteProduct(id1);
        
        given(productService.getProductById(id1)).willReturn(null);
        
        Map<Product, Integer> cart = cartService.getProductsInCart();
        
        assertThat(cart).doesNotContainKey(product1);
        
    }
    

    @Test
    @DisplayName("getProductsInCart devuelve un mapa inmodificable")
    void getProductsInCart_DeberiaDevolverMapaInmodificable() {

        Long productId = 1L;
        Product mockProduct = new Product();
        given(productService.getProductById(productId)).willReturn(mockProduct);

        cartService.addProduct(productId);
        Map<Product, Integer> cart = cartService.getProductsInCart();

        assertThatThrownBy(() -> cart.put(mockProduct, 5))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}