package com.magi.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("dev")
@Import(DevServer.Entorno.class)
class ApiTest {

    @Autowired WebApplicationContext contexto;
    @Autowired JdbcClient db;
    @Autowired Clock reloj;
    MockMvc api;

    @BeforeEach
    void preparar() {
        api = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    String token(String dni) throws Exception {
        var json = api.perform(login(dni, "magi-demo")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    static MockHttpServletRequestBuilder login(String dni, String password) {
        return post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"dni\":\"%s\",\"password\":\"%s\"}".formatted(dni, password));
    }

    static MockHttpServletRequestBuilder como(String token, MockHttpServletRequestBuilder peticion) {
        return peticion.header("Authorization", "Bearer " + token);
    }

    String docente(int n) {
        return db.sql("SELECT document FROM docent ORDER BY id_docent OFFSET :n LIMIT 1").param("n", n).query(String.class).single();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/docentes", "/api/guardias", "/api/guardias/historico", "/api/inicio", "/api/grupos",
            "/api/informes/faltas?desde=2026-01-01&hasta=2026-01-31"})
    void sinSesionNoSeVeNada(String ruta) throws Exception {
        api.perform(get(ruta)).andExpect(status().isUnauthorized());
    }

    @Test
    void elProfesoradoNoEntraEnAdministracion() throws Exception {
        String yo = token(docente(0));
        api.perform(como(yo, get("/api/docentes"))).andExpect(status().isForbidden());
        api.perform(como(yo, post("/api/demo"))).andExpect(status().isForbidden());
        api.perform(como(yo, get("/api/inicio"))).andExpect(status().isOk()).andExpect(jsonPath("$.semana.length()").value(5));
    }

    @Test
    void unaContrasenaPublicadaNoVale() throws Exception {
        String dni = docente(1);
        db.sql("UPDATE usuarios SET password = :h WHERE dni = :d").param("d", dni)
                .param("h", new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("changeme")).update();
        api.perform(login(dni, "changeme")).andExpect(status().isForbidden());
        api.perform(login(dni, "otra")).andExpect(status().isUnauthorized());
    }

    @Test
    void cambiarLaContrasenaCierraLasDemasSesiones() throws Exception {
        String dni = docente(2);
        String viejo = token(dni);
        String admin = token("admin");
        api.perform(como(admin, org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/docentes/" + dni + "/password"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"nueva-clave\"}")).andExpect(status().isNoContent());
        api.perform(como(viejo, get("/api/inicio"))).andExpect(status().isUnauthorized());
    }

    @Test
    void laCookieNoSirveParaCambiosDesdeOtraPagina() throws Exception {
        var cookie = new Cookie("magi_sesion", token(docente(3)));
        api.perform(get("/api/inicio").cookie(cookie)).andExpect(status().isOk());
        api.perform(post("/api/fichajes/entrada").cookie(cookie)).andExpect(status().isUnauthorized());
        api.perform(post("/api/fichajes/entrada").cookie(cookie).header("X-Magi", "1")).andExpect(status().isOk());
    }

    @Test
    void ficharEntradaYSalida() throws Exception {
        String yo = token(docente(4));
        api.perform(como(yo, post("/api/fichajes/salida"))).andExpect(status().isConflict());
        api.perform(como(yo, post("/api/fichajes/entrada"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.dentro").value(true))
                .andExpect(jsonPath("$.tramos[0].entrada").value(org.hamcrest.Matchers.startsWith("10:"))); // hora de Madrid, no UTC
        api.perform(como(yo, post("/api/fichajes/entrada"))).andExpect(status().isConflict());
        api.perform(como(yo, post("/api/fichajes/salida"))).andExpect(status().isOk()).andExpect(jsonPath("$.dentro").value(false));
    }

    @Test
    void faltarElDiaCompletoGeneraGuardiasYGanaQuienLlegaPrimero() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        // Alguien que hoy no falta, con clase que aún no ha terminado y que nadie más deja sin cubrir.
        var clase = db.sql("""
                SELECT ds.id_docent, ds.id_sessio FROM docent_sessio ds JOIN sessions_horari sh ON sh.id_sessio = ds.id_sessio
                WHERE sh.dia_setmana = :dia AND sh.hora_fins > '12:00'
                  AND NOT EXISTS (SELECT 1 FROM ausencies a WHERE a.id_docent = ds.id_docent AND a.fecha_ausencia = :hoy)
                  AND ds.id_docent > 6 ORDER BY 1, 2 LIMIT 1
                """).param("dia", "LMXJVSD".substring(hoy.getDayOfWeek().getValue() - 1, hoy.getDayOfWeek().getValue()))
                .param("hoy", hoy).query((rs, i) -> new int[] {rs.getInt(1), rs.getInt(2)}).single();
        String cuerpo = "{\"idDocente\":%d,\"fecha\":\"%s\",\"motivo\":\"PERMISO\",\"diaCompleto\":true}".formatted(clase[0], hoy);
        String admin = token("admin");
        api.perform(como(admin, post("/api/ausencias")).contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isCreated());
        api.perform(como(admin, post("/api/ausencias")).contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isConflict());

        String primera = token(docente(4));
        api.perform(como(primera, get("/api/guardias")))
                .andExpect(jsonPath("$[?(@.idSesion == %d)].estado".formatted(clase[1])).value("LIBRE"));
        api.perform(como(primera, post("/api/guardias/" + clase[1]))).andExpect(status().isCreated());
        api.perform(como(token(docente(5)), post("/api/guardias/" + clase[1]))).andExpect(status().isConflict());
        api.perform(como(primera, get("/api/guardias")))
                .andExpect(jsonPath("$[?(@.idSesion == %d)].mia".formatted(clase[1])).value(true));
    }

    @Test
    void altaDeDocente() throws Exception {
        String admin = token("admin");
        String cuerpo = "{\"dni\":\"12345678z\",\"nombre\":\"Ana María\",\"apellidos\":\"Pérez Gil\",\"password\":\"magi-demo\"}";
        api.perform(como(admin, post("/api/docentes")).contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isCreated());
        api.perform(como(admin, post("/api/docentes")).contentType(MediaType.APPLICATION_JSON).content(cuerpo)).andExpect(status().isConflict());
        api.perform(como(token("12345678Z"), get("/api/auth/yo"))).andExpect(jsonPath("$.nombre").value("Ana María Pérez Gil"));
    }

    @Test
    void informes() throws Exception {
        String admin = token("admin");
        LocalDate hoy = LocalDate.now(reloj);
        String rango = "?desde=" + hoy.minusDays(30) + "&hasta=" + hoy;
        api.perform(como(admin, get("/api/informes/faltas" + rango))).andExpect(status().isOk()).andExpect(jsonPath("$[0].docente").isString());
        api.perform(como(admin, get("/api/informes/faltas"))).andExpect(status().isBadRequest());
        var pdf = api.perform(como(admin, get("/api/informes/faltas.pdf" + rango))).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF)).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
        var excel = api.perform(como(admin, get("/api/informes/faltas.xlsx" + rango))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(excel, 0, 2)).isEqualTo("PK");
    }
}
