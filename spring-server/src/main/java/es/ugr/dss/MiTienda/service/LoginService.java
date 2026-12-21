package es.ugr.dss.MiTienda.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;

import es.ugr.dss.MiTienda.model.User;
import es.ugr.dss.MiTienda.repository.UserRepo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Service
public class LoginService {

    public enum AuthResult {
        SUCCESS,
        INVALID_INPUT,
        INVALID_CREDENTIALS,
        USER_ALREADY_EXISTS
    }

    private final AuthenticationManager authenticationManager;
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public LoginService(
            AuthenticationManager authenticationManager,
            UserRepo userRepo,
            PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthResult login(String username, String password, HttpServletRequest request) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return AuthResult.INVALID_INPUT;
        }

        try {
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(username.trim(), password);
            Authentication authentication = authenticationManager.authenticate(authToken);

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            if (request != null) {
                HttpSession session = request.getSession(true);
                session.setAttribute(
                        HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                        context
                );
            }

            return AuthResult.SUCCESS;
        } catch (AuthenticationException ex) {
            return AuthResult.INVALID_CREDENTIALS;
        }
    }

    public AuthResult register(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return AuthResult.INVALID_INPUT;
        }

        String cleanUsername = username.trim();
        if (userRepo.existsByUsername(cleanUsername)) {
            return AuthResult.USER_ALREADY_EXISTS;
        }

        User newUser = new User();
        newUser.setUsername(cleanUsername);
        newUser.setPassword(passwordEncoder.encode(password));
        newUser.setRole("USER");

        userRepo.save(newUser);
        return AuthResult.SUCCESS;
    }
}