package es.ugr.dss.MiTienda.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import es.ugr.dss.MiTienda.service.LoginService;
import es.ugr.dss.MiTienda.service.LoginService.AuthResult;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc(addFilters = false) // Desactiva los filtros de seguridad para aislar la prueba de la vista
class AuthControllerTest {

    private static final String CREDENCIALES = "{\"username\":\"user\",\"password\":\"pass\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoginService loginService;

    @Test
    @DisplayName("GET /login debe responder con estado 200 OK y devolver la vista 'login'")
    @WithMockUser
    void login_DeberiaDevolverVistaLogin() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    @DisplayName("GET /register debe responder con estado 200 OK y devolver la vista 'register'")
    @WithMockUser
    void register_DeberiaDevolverVistaRegister() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"));
    }

    @Nested
    @DisplayName("POST /api/auth/login")
    class ApiLoginTests {

        @Test
        @DisplayName("devuelve 200 OK cuando las credenciales son válidas")
        void apiLogin_DeberiaDevolverOk_CuandoSuccess() throws Exception {
            given(loginService.login(eq("user"), eq("pass"), any())).willReturn(AuthResult.SUCCESS);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(CREDENCIALES))
                    .andExpect(status().isOk());

            verify(loginService).login(eq("user"), eq("pass"), any());
        }

        @Test
        @DisplayName("devuelve 400 Bad Request cuando faltan datos")
        void apiLogin_DeberiaDevolverBadRequest_CuandoInvalidInput() throws Exception {
            given(loginService.login(any(), any(), any())).willReturn(AuthResult.INVALID_INPUT);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("devuelve 401 Unauthorized cuando las credenciales son incorrectas")
        void apiLogin_DeberiaDevolverUnauthorized_CuandoInvalidCredentials() throws Exception {
            given(loginService.login(any(), any(), any())).willReturn(AuthResult.INVALID_CREDENTIALS);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(CREDENCIALES))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("devuelve 500 ante un resultado inesperado del servicio")
        void apiLogin_DeberiaDevolverError_CuandoResultadoInesperado() throws Exception {
            given(loginService.login(any(), any(), any())).willReturn(AuthResult.USER_ALREADY_EXISTS);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(CREDENCIALES))
                    .andExpect(status().isInternalServerError());
        }
    }

    @Nested
    @DisplayName("GET /api/auth/me")
    class CurrentUserTests {

        @Test
        @DisplayName("devuelve 401 si no hay usuario autenticado")
        void me_DeberiaDevolverUnauthorized_SinAutenticacion() throws Exception {
            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("devuelve 401 si el usuario es anónimo")
        void me_DeberiaDevolverUnauthorized_ConUsuarioAnonimo() throws Exception {
            var anonimo = new AnonymousAuthenticationToken(
                    "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));

            mockMvc.perform(get("/api/auth/me").principal(anonimo))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("devuelve el nombre y el rol (sin prefijo ROLE_) del usuario autenticado")
        void me_DeberiaDevolverUsuarioYRol() throws Exception {
            var admin = new UsernamePasswordAuthenticationToken(
                    "admin", null, AuthorityUtils.createAuthorityList("ROLE_ADMIN"));

            mockMvc.perform(get("/api/auth/me").principal(admin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("admin"))
                    .andExpect(jsonPath("$.role").value("ADMIN"));
        }
    }

    @Nested
    @DisplayName("POST /api/auth/register")
    class ApiRegisterTests {

        @Test
        @DisplayName("devuelve 201 Created cuando el usuario se registra")
        void apiRegister_DeberiaDevolverCreated_CuandoSuccess() throws Exception {
            given(loginService.register("user", "pass")).willReturn(AuthResult.SUCCESS);

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(CREDENCIALES))
                    .andExpect(status().isCreated());

            verify(loginService).register("user", "pass");
        }

        @Test
        @DisplayName("devuelve 400 Bad Request cuando faltan datos")
        void apiRegister_DeberiaDevolverBadRequest_CuandoInvalidInput() throws Exception {
            given(loginService.register(any(), any())).willReturn(AuthResult.INVALID_INPUT);

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("devuelve 409 Conflict cuando el usuario ya existe")
        void apiRegister_DeberiaDevolverConflict_CuandoUsuarioExiste() throws Exception {
            given(loginService.register("user", "pass")).willReturn(AuthResult.USER_ALREADY_EXISTS);

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(CREDENCIALES))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("devuelve 500 ante un resultado inesperado del servicio")
        void apiRegister_DeberiaDevolverError_CuandoResultadoInesperado() throws Exception {
            given(loginService.register("user", "pass")).willReturn(AuthResult.INVALID_CREDENTIALS);

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(CREDENCIALES))
                    .andExpect(status().isInternalServerError());
        }
    }
}
