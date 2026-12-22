package es.ugr.dss.MiTienda.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.rest.core.event.ValidatingRepositoryEventListener;
import org.springframework.data.rest.webmvc.config.RepositoryRestConfigurer;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import es.ugr.dss.MiTienda.model.Product;

/**
 * Valida los productos que se crean o modifican a través de Spring Data REST
 * (/api/products). Si los datos no son válidos, la API responde 400 Bad Request.
 */
@Configuration
public class RestValidationConfig implements RepositoryRestConfigurer {

	@Override
	public void configureValidatingRepositoryEventListener(ValidatingRepositoryEventListener listener) {
		Validator productValidator = new ProductValidator();
		listener.addValidator("beforeCreate", productValidator);
		listener.addValidator("beforeSave", productValidator);
	}

	static class ProductValidator implements Validator {

		@Override
		public boolean supports(Class<?> clazz) {
			return Product.class.isAssignableFrom(clazz);
		}

		@Override
		public void validate(Object target, Errors errors) {
			Product product = (Product) target;

			if (product.getName() == null || product.getName().isBlank()) {
				errors.rejectValue("name", "product.name.empty", "El nombre del producto es obligatorio.");
			}

			double price = product.getPrice();
			if (Double.isNaN(price) || Double.isInfinite(price) || price < 0) {
				errors.rejectValue("price", "product.price.invalid", "El precio debe ser un número mayor o igual que 0.");
			}
		}
	}
}
