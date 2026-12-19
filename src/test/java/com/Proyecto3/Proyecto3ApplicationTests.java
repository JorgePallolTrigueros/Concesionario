package com.Proyecto3;

import com.Proyecto3.entities.Usuario;
import com.Proyecto3.repositorios.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:otra_base")
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@Transactional
class Proyecto3ApplicationTests {
    @Autowired MockMvc api;
    @Autowired JdbcTemplate db;
    @Autowired UsuarioRepository usuarios;

    private String datos(int dias) {
        return """
                {"nombre":"María-José","apellidos":"O'Neill García","correo":"prueba@example.org",
                 "modelo":"Bruma X","fecha":"%s"}
                """.formatted(LocalDate.now().plusDays(dias));
    }

    private MockHttpServletRequestBuilder formulario(String datos) throws Exception {
        var respuesta = api.perform(get("/api/csrf"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
                .andReturn();
        String token = JsonPath.read(respuesta.getResponse().getContentAsString(), "$.token");
        var sesion = (MockHttpSession) respuesta.getRequest().getSession(false);
        return post("/api/pruebas").session(sesion).header("X-CSRF-TOKEN", token)
                .contentType(APPLICATION_JSON).content(datos);
    }

    @Test
    void demoAisladaDeLaConfiguracionExterna() throws Exception {
        try (var conexion = db.getDataSource().getConnection()) {
            assertThat(conexion.getMetaData().getURL()).startsWith("jdbc:h2:mem:").doesNotContain("otra_base");
        }
    }

    @Test
    void estadoYCatalogoSonPublicos() throws Exception {
        api.perform(get("/api/estado")).andExpect(status().isOk())
                .andExpect(content().json("{\"demo\":true}"))
                .andExpect(header().string("Content-Security-Policy", containsString("base-uri 'none'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        api.perform(get("/api/modelos")).andExpect(status().isOk())
                .andExpect(content().json("[\"Alba GT\",\"Bruma X\",\"Cima S\"]"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 90})
    void guardaLaSolicitudSinCrearUnaCuentaNiDevolverDatosPersonales(int dias) throws Exception {
        api.perform(formulario(datos(dias))).andExpect(status().isCreated())
                .andExpect(content().string("{\"mensaje\":\"Solicitud recibida\"}"));
        assertThat(db.queryForObject("SELECT nombre FROM solicitud_prueba", String.class)).isEqualTo("María-José");
        assertThat(db.queryForObject("SELECT fecha FROM solicitud_prueba", LocalDate.class))
                .isEqualTo(LocalDate.now().plusDays(dias));
        assertThat(usuarios.count()).isZero();
    }

    @Test
    void exigeElTokenDeLaMismaSesion() throws Exception {
        api.perform(post("/api/pruebas").contentType(APPLICATION_JSON).content(datos(10)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").isString());
        api.perform(formulario(datos(10)).session(new MockHttpSession()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.error").isString());
        assertThat(db.queryForObject("SELECT COUNT(*) FROM solicitud_prueba", Integer.class)).isZero();
    }

    @Test
    void lasSolicitudesYLosUsuariosNoSePuedenConsultar() throws Exception {
        api.perform(formulario(datos(10))).andExpect(status().isCreated());
        for (String ruta : List.of("/api/pruebas", "/api/pruebas/1", "/api/usuarios", "/api/usuarios/1")) {
            var respuesta = api.perform(get(ruta)).andExpect(status().isForbidden()).andReturn();
            assertThat(respuesta.getResponse().getContentAsString()).doesNotContain("prueba@example.org");
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 91})
    void rechazaFechasFueraDelPlazo(int dias) throws Exception {
        api.perform(formulario(datos(dias))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isString());
    }

    @Test
    void rechazaCamposAdicionalesDatosInvalidosYModelosDesconocidos() throws Exception {
        String valido = datos(5);
        for (String cuerpo : List.of(
                valido.replace("}", ",\"nif\":\"no solicitado\"}"),
                valido.replace("Bruma X", "Modelo inexistente"),
                valido.replace("María-José", " "),
                valido.replace("María-José", "a".repeat(61)),
                valido.replace("O'Neill García", "Apellido123"),
                valido.replace("prueba@example.org", "correo inválido"),
                valido.replace("example.org", "a".repeat(60) + "." + "b".repeat(60) + "." + "c".repeat(24) + ".org"),
                valido.replace(LocalDate.now().plusDays(5).toString(), "2027-02-31"),
                "{")) {
            var respuesta = api.perform(formulario(cuerpo)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").isString()).andReturn();
            assertThat(respuesta.getResponse().getContentAsString()).doesNotContain("prueba@example.org");
        }
        assertThat(db.queryForObject("SELECT COUNT(*) FROM solicitud_prueba", Integer.class)).isZero();
    }

    @Test
    void elIdentificadorDeUsuarioSeGeneraConJpa() {
        var usuario = usuarios.saveAndFlush(new Usuario("Ana", "Soto", null, "ana@example.org"));
        assertThat(usuario.getId()).isPositive();
        assertThat(usuarios.findById(usuario.getId())).isPresent();
    }
}
