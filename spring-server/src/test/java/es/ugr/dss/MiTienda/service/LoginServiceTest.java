package es.ugr.dss.MiTienda.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import es.ugr.dss.MiTienda.model.User;
import es.ugr.dss.MiTienda.repository.UserRepo;
import es.ugr.dss.MiTienda.service.LoginService.AuthResult;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepo userRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private LoginService loginService;

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    @DisplayName("login")
    class LoginTests {

        @ParameterizedTest(name = "usuario=''{0}'', contraseña=''{1}''")
        @CsvSource(value = {"NULL, pass", "user, NULL", "'', pass", "user, ''", "'   ', pass", "user, '   '"},
                nullValues = "NULL")
        @DisplayName("login devuelve INVALID_INPUT si falta el usuario o la contraseña")
        void login_DeberiaDevolverInvalidInput_CuandoFaltanDatos(String username, String password) {
            AuthResult result = loginService.login(username, password, new MockHttpServletRequest());

            assertThat(result).isEqualTo(AuthResult.INVALID_INPUT);
            verifyNoInteractions(authenticationManager);
        }

        @Test
        @DisplayName("login autentica, guarda el contexto en la sesión y devuelve SUCCESS")
        void login_DeberiaGuardarContextoEnSesion_CuandoCredencialesValidas() {
            Authentication auth = new UsernamePasswordAuthenticationToken(
                    "user", null, AuthorityUtils.createAuthorityList("ROLE_USER"));
            given(authenticationManager.authenticate(any())).willReturn(auth);
            MockHttpServletRequest request = new MockHttpServletRequest();

            AuthResult result = loginService.login("  user  ", "pass", request);

            assertThat(result).isEqualTo(AuthResult.SUCCESS);

            ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);
            verify(authenticationManager).authenticate(captor.capture());
            assertThat(captor.getValue().getPrincipal()).isEqualTo("user");
            assertThat(captor.getValue().getCredentials()).isEqualTo("pass");

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(auth);

            Object stored = request.getSession().getAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            assertThat(stored).isInstanceOf(SecurityContext.class);
            assertThat(((SecurityContext) stored).getAuthentication()).isSameAs(auth);
        }

        @Test
        @DisplayName("login devuelve SUCCESS sin fallar aunque no haya petición HTTP")
        void login_DeberiaFuncionarSinRequest() {
            Authentication auth = new UsernamePasswordAuthenticationToken(
                    "user", null, AuthorityUtils.createAuthorityList("ROLE_USER"));
            given(authenticationManager.authenticate(any())).willReturn(auth);

            assertThat(loginService.login("user", "pass", null)).isEqualTo(AuthResult.SUCCESS);
        }

        @Test
        @DisplayName("login devuelve INVALID_CREDENTIALS y no crea sesión si la autenticación falla")
        void login_DeberiaDevolverInvalidCredentials_CuandoAutenticacionFalla() {
            given(authenticationManager.authenticate(any()))
                    .willThrow(new BadCredentialsException("Bad credentials"));
            MockHttpServletRequest request = new MockHttpServletRequest();

            AuthResult result = loginService.login("user", "wrong", request);

            assertThat(result).isEqualTo(AuthResult.INVALID_CREDENTIALS);
            assertThat(request.getSession(false)).isNull();
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        }
    }

    @Nested
    @DisplayName("register")
    class RegisterTests {

        @ParameterizedTest(name = "usuario=''{0}'', contraseña=''{1}''")
        @CsvSource(value = {"NULL, pass", "user, NULL", "'', pass", "user, ''", "'   ', pass", "user, '   '"},
                nullValues = "NULL")
        @DisplayName("register devuelve INVALID_INPUT si falta el usuario o la contraseña")
        void register_DeberiaDevolverInvalidInput_CuandoFaltanDatos(String username, String password) {
            assertThat(loginService.register(username, password)).isEqualTo(AuthResult.INVALID_INPUT);
            verifyNoInteractions(userRepo);
        }

        @Test
        @DisplayName("register devuelve USER_ALREADY_EXISTS si el usuario ya existe")
        void register_DeberiaDevolverUserAlreadyExists_CuandoUsuarioExiste() {
            given(userRepo.existsByUsername("user")).willReturn(true);

            AuthResult result = loginService.register(" user ", "pass");

            assertThat(result).isEqualTo(AuthResult.USER_ALREADY_EXISTS);
            verify(userRepo, never()).save(any());
        }

        @Test
        @DisplayName("register guarda el usuario con nombre recortado, contraseña cifrada y rol USER")
        void register_DeberiaGuardarUsuario_CuandoDatosValidos() {
            given(userRepo.existsByUsername("user")).willReturn(false);
            given(passwordEncoder.encode("pass")).willReturn("encoded");

            AuthResult result = loginService.register("  user  ", "pass");

            assertThat(result).isEqualTo(AuthResult.SUCCESS);

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepo).save(captor.capture());
            User saved = captor.getValue();
            assertThat(saved.getUsername()).isEqualTo("user");
            assertThat(saved.getPassword()).isEqualTo("encoded");
            assertThat(saved.getRole()).isEqualTo("USER");
        }
    }
}
