package es.ugr.dss.MiTienda.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import es.ugr.dss.MiTienda.service.LoginService;
import es.ugr.dss.MiTienda.service.LoginService.AuthResult;
import jakarta.servlet.http.HttpServletRequest;

@Controller
public class AuthController {
	
	@Autowired
	private LoginService loginService;
	
	@GetMapping("/login")
	public String login() {
		return "login";
	}

	@GetMapping("/register")
	public String showRegisterForm() {
		return "register";
	}
	

	@PostMapping("/api/auth/login")
	@ResponseBody
	public ResponseEntity<Void> apiLogin(
	        @RequestBody Map<String, String> credentials,
	        HttpServletRequest request) {

	    String username = credentials != null ? credentials.get("username") : null;
	    String password = credentials != null ? credentials.get("password") : null;

	    AuthResult result = loginService.login(username, password, request);
	    return switch (result) {
	        case SUCCESS -> ResponseEntity.ok().build();
	        case INVALID_INPUT -> ResponseEntity.badRequest().build();
	        case INVALID_CREDENTIALS -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
	        default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	    };
	}

	/**
	 * Devuelve el usuario de la sesión actual y su rol, para que los clientes
	 * (app Android) sepan si pueden gestionar productos.
	 * 200 {"username": "...", "role": "ADMIN" | "USER"} o 401 si no hay sesión.
	 */
	@GetMapping("/api/auth/me")
	@ResponseBody
	public ResponseEntity<Map<String, String>> currentUser(Authentication authentication) {
	    if (authentication == null
	            || !authentication.isAuthenticated()
	            || authentication instanceof AnonymousAuthenticationToken) {
	        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
	    }

	    String role = authentication.getAuthorities().stream()
	            .map(GrantedAuthority::getAuthority)
	            .filter(a -> a.startsWith("ROLE_"))
	            .map(a -> a.substring("ROLE_".length()))
	            .findFirst()
	            .orElse("");

	    return ResponseEntity.ok(Map.of("username", authentication.getName(), "role", role));
	}

	@PostMapping("/api/auth/register")
	@ResponseBody
	public ResponseEntity<Void> apiRegister(@RequestBody Map<String, String> payload) {
	    String username = payload != null ? payload.get("username") : null;
	    String password = payload != null ? payload.get("password") : null;

	    AuthResult result = loginService.register(username, password);
	    return switch (result) {
	        case SUCCESS -> ResponseEntity.status(HttpStatus.CREATED).build();
	        case INVALID_INPUT -> ResponseEntity.badRequest().build();
	        case USER_ALREADY_EXISTS -> ResponseEntity.status(HttpStatus.CONFLICT).build();
	        default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
	    };
	}
}
