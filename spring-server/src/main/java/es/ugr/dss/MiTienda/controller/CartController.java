package es.ugr.dss.MiTienda.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import es.ugr.dss.MiTienda.model.Product;
import es.ugr.dss.MiTienda.service.CartService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class CartController {

	@Autowired
	private CartService cartService;

	@GetMapping("/cart")
	public String cart(Model model) { 
		Map<Product, Integer> cartItems = this.cartService.getProductsInCart();
		model.addAttribute("cartItems", cartItems);
		return "cart"; 
	}

	@GetMapping("/api/cart")
	@ResponseBody
	public ResponseEntity<List> getCartProductsWithQuantityJson() {
		Map<Product, Integer> cartItems = this.cartService.getProductsInCart();
		List result = new ArrayList<>();

		for (Map.Entry<Product, Integer> entry : cartItems.entrySet()) {
			Map<String, Object> product = new HashMap<>();
			Product p = entry.getKey();
			product.put("productoId", p.getId());
			product.put("productoNombre", p.getName());
			product.put("price", p.getPrice());
			Integer quantity = entry.getValue();
			if (product != null && quantity != null && quantity > 0) {
				Map<String, Object> item = new HashMap<>();
				item.put("product", product);
				item.put("quantity", quantity);
				result.add(item);
			}
		}

		return ResponseEntity.ok(result);
	}
	
	@PostMapping("/api/cart/add/{id}")
	public ResponseEntity<Void> addToCart(@PathVariable("id") Long id) {
	    cartService.addProduct(id);
	    return ResponseEntity.ok().build();
	}
	
	@DeleteMapping("/api/cart/delete/{id}")
	public ResponseEntity<Void> removeFromCart(@PathVariable("id") Long id) {
	    cartService.removeProduct(id);
	    return ResponseEntity.ok().build();
	}

	@PostMapping("/api/cart/undo/{id}")
	public ResponseEntity<Void> undoAdd(@PathVariable("id") Long id) {
		this.cartService.removeProduct(id);
		return ResponseEntity.ok().build();
	}

	
	@PostMapping("/cart/remove/{id}")
	public String removeFromCartView(@PathVariable("id") Long id) {
		this.cartService.removeProduct(id);
		return "redirect:/cart";
	}

	@PostMapping("/api/checkout")
	@ResponseBody
	public ResponseEntity<Double> checkout() {
	    Map<Product, Integer> items = cartService.getProductsInCart(); // o el método equivalente en tu servicio/sesión

	    double total = 0.0;
	    if (items != null) {
	        for (Map.Entry<Product, Integer> item : items.entrySet()) {
	            total += item.getKey().getPrice() * item.getValue();
	        }
	    }

	    cartService.clear();
	    return ResponseEntity.ok(total);
	}
	
}