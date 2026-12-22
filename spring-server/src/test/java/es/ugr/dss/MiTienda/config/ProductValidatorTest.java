package es.ugr.dss.MiTienda.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;

import es.ugr.dss.MiTienda.config.RestValidationConfig.ProductValidator;
import es.ugr.dss.MiTienda.model.Product;

class ProductValidatorTest {

    private final ProductValidator validator = new ProductValidator();

    private static Product producto(String nombre, double precio) {
        Product p = new Product();
        p.setName(nombre);
        p.setPrice(precio);
        return p;
    }

    private Errors validar(Product product) {
        Errors errors = new BeanPropertyBindingResult(product, "product");
        validator.validate(product, errors);
        return errors;
    }

    @Test
    @DisplayName("supports acepta solo la clase Product")
    void supports_DeberiaAceptarSoloProduct() {
        assertThat(validator.supports(Product.class)).isTrue();
        assertThat(validator.supports(String.class)).isFalse();
    }

    @Test
    @DisplayName("un producto con nombre y precio >= 0 es válido")
    void validate_ProductoValido_SinErrores() {
        assertThat(validar(producto("Teclado", 49.9)).hasErrors()).isFalse();
        assertThat(validar(producto("Gratis", 0)).hasErrors()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    @DisplayName("un nombre vacío o en blanco se rechaza")
    void validate_NombreVacio_DeberiaRechazar(String nombre) {
        Errors errors = validar(producto(nombre, 10));
        assertThat(errors.getFieldError("name")).isNotNull();
    }

    @Test
    @DisplayName("un nombre nulo se rechaza")
    void validate_NombreNulo_DeberiaRechazar() {
        Errors errors = validar(producto(null, 10));
        assertThat(errors.getFieldError("name")).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.01, -100, Double.NaN, Double.POSITIVE_INFINITY})
    @DisplayName("un precio negativo, NaN o infinito se rechaza")
    void validate_PrecioInvalido_DeberiaRechazar(double precio) {
        Errors errors = validar(producto("Teclado", precio));
        assertThat(errors.getFieldError("price")).isNotNull();
    }
}
