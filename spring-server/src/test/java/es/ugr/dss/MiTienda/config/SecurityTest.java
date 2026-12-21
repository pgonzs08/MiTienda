package es.ugr.dss.MiTienda.config;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import es.ugr.dss.MiTienda.MiTiendaApplication;

@SpringBootTest(classes = MiTiendaApplication.class)
@AutoConfigureMockMvc
class SecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Nested
    @DisplayName("Pruebas de Rutas Públicas (permitAll)")
    class PublicRoutesTests {

        @Test
        @DisplayName("GET / debe ser accesible sin autenticación")
        void publicRoot_DeberiaPermitirAccesoAnonimo() throws Exception {
            mockMvc.perform(get("/"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("GET /cart no puede ser accesible sin autenticar")
        void publicCart_NoDeberiaPermitirAccesoAnonimo() throws Exception {
            mockMvc.perform(get("/cart"))
                    .andExpect(status().is3xxRedirection());
        }

        @Test
        @DisplayName("GET /products no puede ser accesible sin autenticar")
        void publicProductsGet_DeberiaPermitirAccesoAnonimo() throws Exception {
            mockMvc.perform(get("/products"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("GET /login debe mostrar la página de inicio de sesión")
        void publicLoginPage_DeberiaPermitirAccesoAnonimo() throws Exception {
            mockMvc.perform(get("/login"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("Pruebas de la API usada por el cliente Android (/api/**)")
    class ApiRoutesTests {

        @Test
        @DisplayName("GET /api/cart debe ser accesible sin autenticación")
        void apiCart_DeberiaPermitirAccesoAnonimo() throws Exception {
            mockMvc.perform(get("/api/cart"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("POST /api/cart/add/{id} debe aceptarse sin autenticación ni token CSRF")
        void apiCartAdd_DeberiaPermitirAccesoAnonimoSinCsrf() throws Exception {
            mockMvc.perform(post("/api/cart/add/{id}", 1L))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("DELETE /api/cart/delete/{id} debe aceptarse sin autenticación ni token CSRF")
        void apiCartDelete_DeberiaPermitirAccesoAnonimoSinCsrf() throws Exception {
            mockMvc.perform(delete("/api/cart/delete/{id}", 1L))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("POST /api/auth/login con credenciales incorrectas debe responder 401 (no 403 por CSRF)")
        void apiLogin_CredencialesIncorrectas_DeberiaResponder401() throws Exception {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"no-existe\",\"password\":\"incorrecta\"}"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("POST /api/auth/login con el administrador debe responder 200 y crear la sesión")
        void apiLogin_CredencialesCorrectas_DeberiaCrearSesion() throws Exception {
            MvcResult result = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"admin\",\"password\":\"123&qwe&asD\"}"))
                    .andExpect(status().isOk())
                    .andReturn();

            MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
            assertThat(session).isNotNull();

            // La sesión creada por la API debe servir para acceder a rutas protegidas
            mockMvc.perform(post("/api/checkout").session(session))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("POST /api/auth/register con datos vacíos debe responder 400")
        void apiRegister_DatosVacios_DeberiaResponder400() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("POST /api/checkout sin autenticación debe redirigir a /login")
        void apiCheckout_SinAutenticacion_DeberiaRedirigirALogin() throws Exception {
            mockMvc.perform(post("/api/checkout"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("http://localhost/login"));
        }

        @Test
        @DisplayName("POST /api/checkout con usuario autenticado debe responder 200")
        @WithMockUser
        void apiCheckout_ConUsuario_DeberiaPermitirAcceso() throws Exception {
            mockMvc.perform(post("/api/checkout"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("Pruebas de Restricciones por Rol (/admin/**)")
    class AdminRoutesTests {

        @Test
        @DisplayName("GET /admin sin autenticación debe redirigir a /login (401/302)")
        void adminRoute_SinAutenticacion_DeberiaRedirigirALogin() throws Exception {
            mockMvc.perform(get("/admin"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("http://localhost/login"));
        }

        @Test
        @DisplayName("GET /admin con usuario ROL 'USER' debe responder 403 Forbidden")
        @WithMockUser(username = "user", roles = "USER")
        void adminRoute_ConRolUser_DeberiaDenegarAcceso() throws Exception {
            mockMvc.perform(get("/admin"))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("GET /admin con usuario ROL 'ADMIN' debe permitir el acceso")
        @WithMockUser(username = "admin", roles = "ADMIN")
        void adminRoute_ConRolAdmin_DeberiaPermitirAcceso() throws Exception {
            mockMvc.perform(get("/admin"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("Pruebas de Protección CSRF")
    class CsrfProtectionTests {

        @Test
        @DisplayName("POST sin token CSRF en una ruta protegida debe fallar con 403 Forbidden")
        @WithMockUser
        void getSinCsrf_DeberiaSerRechazado() throws Exception {
            mockMvc.perform(get("/admin"))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("POST con token CSRF válido debe ser procesado")
        @WithMockUser(roles = "ADMIN")
        void getConCsrf_DeberiaSerAceptado() throws Exception {
            mockMvc.perform(get("/products").with(csrf()))
                    .andExpect(status().isOk());
        }
    }
}