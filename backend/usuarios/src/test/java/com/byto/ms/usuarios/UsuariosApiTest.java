package com.byto.ms.usuarios;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de integración: levanta el microservicio completo (con H2 en memoria y los datos
 * iniciales) y le hace peticiones HTTP simuladas con MockMvc, como lo haría la app.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UsuariosApiTest {

    @Autowired
    private MockMvc mvc;

    private String token(String usuarioId, String pin) throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/sesion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"" + usuarioId + "\",\"pin\":\"" + pin + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String json = r.getResponse().getContentAsString();
        // "token":"<valor>" → se toma el valor sin depender de una librería JSON.
        return json.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    @Test
    void loginDevuelveElUsuarioSinPin() throws Exception {
        mvc.perform(post("/api/v1/sesion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"ge-001\",\"pin\":\"123459\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.id").value("GE-001"))
                .andExpect(jsonPath("$.usuario.perfil").value("GERENTE"))
                .andExpect(jsonPath("$.usuario.pinHash").doesNotExist());
    }

    @Test
    void pinIncorrectoRespondeElFormatoDeErrorDelContrato() throws Exception {
        mvc.perform(post("/api/v1/sesion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"OP-001\",\"pin\":\"000000\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("PIN_INCORRECTO"));
    }

    @Test
    void pinConLetrasEsDatoInvalido() throws Exception {
        mvc.perform(post("/api/v1/sesion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"OP-001\",\"pin\":\"12ab56\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
    }

    @Test
    void elTokenIdentificaAlUsuario() throws Exception {
        String token = token("EB-001", "123458");
        mvc.perform(get("/api/v1/sesion").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("EB-001"))
                .andExpect(jsonPath("$.ubicacionesIds[0]").value("B-ST-1"));
    }

    @Test
    void unOperadorNoPuedeAdministrarCuentas() throws Exception {
        String token = token("OP-001", "123456");
        mvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("SIN_PERMISO"));
    }

    @Test
    void registroCreaUnaCuentaPendienteQueNoPuedeIngresar() throws Exception {
        mvc.perform(post("/api/v1/usuarios/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"perfil\":\"GERENTE\",\"etiqueta\":\"Gerente Norte\",\"pin\":\"481526\",\"pinConfirmacion\":\"481526\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("GE-002"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        mvc.perform(post("/api/v1/sesion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":\"GE-002\",\"pin\":\"481526\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CUENTA_PENDIENTE"));
    }

    @Test
    void elAdministradorApruebaUnaSolicitudYLaCuentaPuedeIngresar() throws Exception {
        String admin = token("AD-001", "123460");
        mvc.perform(put("/api/v1/usuarios/OP-003").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"ACTIVO\",\"ubicacionesIds\":[\"T-CC-1\",\"T-CC-2\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACTIVO"));

        token("OP-003", "123461");
    }

    @Test
    void unaRutaInexistenteDa404() throws Exception {
        mvc.perform(get("/api/v1/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RUTA_INEXISTENTE"));
    }
}
