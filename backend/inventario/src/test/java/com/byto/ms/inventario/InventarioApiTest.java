package com.byto.ms.inventario;

import com.byto.ms.inventario.excepcion.NoAutenticadoException;
import com.byto.ms.inventario.excepcion.ServicioNoDisponibleException;
import com.byto.ms.inventario.modelo.Enums.Perfil;
import com.byto.ms.inventario.seguridad.ClienteUsuarios;
import com.byto.ms.inventario.seguridad.UsuarioSesion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de integración del microservicio de inventario con los datos iniciales.
 *
 * El cliente del microservicio de usuarios se reemplaza por un mock (@MockitoBean): cada
 * "token" de prueba devuelve un usuario de demostración. Así se prueban los permisos de cada
 * rol sin levantar el otro microservicio.
 *
 * @Transactional: cada prueba se deshace al terminar, así no se afectan entre sí.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InventarioApiTest {

    private static final List<String> SANTIAGO = List.of("T-ST-1", "T-ST-2", "T-ST-3");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClienteUsuarios usuarios;

    @BeforeEach
    void usuariosDeDemostracion() {
        when(usuarios.usuarioDe("Bearer op")).thenReturn(new UsuarioSesion("OP-001", Perfil.OPERADOR, SANTIAGO, List.of()));
        when(usuarios.usuarioDe("Bearer op-cc")).thenReturn(new UsuarioSesion("OP-003", Perfil.OPERADOR, List.of("T-CC-3"), List.of()));
        when(usuarios.usuarioDe("Bearer eb")).thenReturn(new UsuarioSesion("EB-001", Perfil.ENCARGADO_BODEGA, List.of("B-ST-1"), SANTIAGO));
        when(usuarios.usuarioDe("Bearer ge")).thenReturn(new UsuarioSesion("GE-001", Perfil.GERENTE, List.of(), List.of()));
        when(usuarios.usuarioDe("Bearer ad")).thenReturn(new UsuarioSesion("AD-001", Perfil.ADMINISTRADOR, List.of(), List.of()));
        when(usuarios.usuarioDe("Bearer malo")).thenThrow(new NoAutenticadoException("SESION_INVALIDA", "Sesión inválida."));
        when(usuarios.usuarioDe("Bearer caido")).thenThrow(new ServicioNoDisponibleException("USUARIOS_NO_DISPONIBLE", "No responde."));
    }

    private MockHttpServletRequestBuilder como(String token, MockHttpServletRequestBuilder peticion) {
        return peticion.header("Authorization", "Bearer " + token);
    }

    private MockHttpServletRequestBuilder movimiento(String token, String json) {
        return como(token, post("/api/v1/movimientos").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // ---------- Sesión ----------

    @Test
    void tokenInvalidoDa401ConElFormatoDelContrato() throws Exception {
        mvc.perform(como("malo", get("/api/v1/ubicaciones")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("SESION_INVALIDA"));
    }

    @Test
    void siUsuariosNoRespondeDa503() throws Exception {
        mvc.perform(como("caido", get("/api/v1/ubicaciones")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("USUARIOS_NO_DISPONIBLE"));
    }

    // ---------- Ubicaciones y existencias ----------

    @Test
    void cadaPerfilVeSusUbicaciones() throws Exception {
        mvc.perform(como("op", get("/api/v1/ubicaciones"))).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(como("eb", get("/api/v1/ubicaciones"))).andExpect(jsonPath("$", hasSize(4)));
        mvc.perform(como("ge", get("/api/v1/ubicaciones"))).andExpect(jsonPath("$", hasSize(13)))
                .andExpect(jsonPath("$[0].id").value("CM"));
    }

    @Test
    void existenciasConBusquedaSinTildesYFiltroDeEstado() throws Exception {
        mvc.perform(como("op", get("/api/v1/ubicaciones/T-ST-1/existencias").param("q", "AUDIFONOS")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].producto.codigoInterno").value("TE-01"))
                .andExpect(jsonPath("$[0].existencia.stock").value(18));
        mvc.perform(como("op", get("/api/v1/ubicaciones/T-ST-1/existencias").param("estado", "CRITICO")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].producto.codigoInterno").value("RH-01"));
    }

    @Test
    void unOperadorNoVeOtraRegionYElAdministradorNoVeStock() throws Exception {
        mvc.perform(como("op", get("/api/v1/ubicaciones/T-LS-1/existencias"))).andExpect(status().isForbidden());
        mvc.perform(como("ad", get("/api/v1/ubicaciones/T-ST-1/existencias"))).andExpect(status().isForbidden());
    }

    @Test
    void productoPorEan() throws Exception {
        mvc.perform(como("op", get("/api/v1/productos/ean/2000000000084")))
                .andExpect(jsonPath("$.codigoInterno").value("DE-03"));
        mvc.perform(como("op", get("/api/v1/productos/ean/2000000000999")))
                .andExpect(status().isNotFound());
    }

    @Test
    void soloElAdministradorActivaUbicaciones() throws Exception {
        String json = "{\"activa\":true}";
        mvc.perform(como("ge", patch("/api/v1/ubicaciones/T-CC-3").contentType(MediaType.APPLICATION_JSON).content(json)))
                .andExpect(status().isForbidden());
        mvc.perform(como("ad", patch("/api/v1/ubicaciones/T-CC-3").contentType(MediaType.APPLICATION_JSON).content(json)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activa").value(true));
    }

    // ---------- Movimientos ----------

    @Test
    void salidaQueDejaStockBajoAbreUnaAlerta() throws Exception {
        mvc.perform(movimiento("op", "{\"tipo\":\"SALIDA\",\"ubicacionId\":\"T-ST-1\",\"codigoInterno\":\"TE-02\",\"cantidad\":12}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.movimiento.id").value("MOV-0007"))
                .andExpect(jsonPath("$.movimiento.operadorId").value("OP-001"))
                .andExpect(jsonPath("$.movimiento.stockDespues").value(8))
                .andExpect(jsonPath("$.alertasGeneradas[0].tipo").value("STOCK_BAJO"))
                .andExpect(jsonPath("$.alertasGeneradas[0].nivel").value("BAJO"));
    }

    @Test
    void salidaMayorQueElStockDa409() throws Exception {
        mvc.perform(movimiento("op", "{\"tipo\":\"SALIDA\",\"ubicacionId\":\"T-ST-1\",\"codigoInterno\":\"RH-01\",\"cantidad\":4}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("STOCK_INSUFICIENTE"));
    }

    @Test
    void ajusteSinMotivoDa400() throws Exception {
        mvc.perform(movimiento("op", "{\"tipo\":\"AJUSTE\",\"ubicacionId\":\"T-ST-1\",\"codigoInterno\":\"TE-02\",\"cantidad\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("MOTIVO_OBLIGATORIO"));
    }

    @Test
    void conteoDistintoAbreDescalce() throws Exception {
        mvc.perform(movimiento("op", "{\"tipo\":\"CONTEO\",\"ubicacionId\":\"T-ST-3\",\"codigoInterno\":\"TE-05\",\"cantidad\":17}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertasGeneradas[0].tipo").value("DESCALCE"))
                .andExpect(jsonPath("$.alertasGeneradas[0].diferencia").value(-3));
    }

    @Test
    void entradaCierraLaReposicionYElStockBajo() throws Exception {
        mvc.perform(movimiento("op", "{\"tipo\":\"ENTRADA\",\"ubicacionId\":\"T-ST-1\",\"codigoInterno\":\"MU-01\",\"cantidad\":12}"))
                .andExpect(status().isCreated());
        mvc.perform(como("eb", get("/api/v1/alertas").param("ubicacionId", "T-ST-1").param("estado", "ABIERTA")))
                .andExpect(jsonPath("$[?(@.codigoInterno == 'MU-01')]", hasSize(0)));
    }

    @Test
    void elEncargadoNoRegistraMovimientos() throws Exception {
        mvc.perform(movimiento("eb", "{\"tipo\":\"ENTRADA\",\"ubicacionId\":\"T-ST-1\",\"codigoInterno\":\"TE-02\",\"cantidad\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void noSeRegistraEnUnaTiendaInactiva() throws Exception {
        mvc.perform(movimiento("op-cc", "{\"tipo\":\"ENTRADA\",\"ubicacionId\":\"T-CC-3\",\"codigoInterno\":\"TE-02\",\"cantidad\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("UBICACION_INACTIVA"));
    }

    @Test
    void historialSegunElPerfil() throws Exception {
        // Operador: solo los suyos, aunque pida los de otro.
        mvc.perform(como("op", get("/api/v1/movimientos").param("usuarioId", "OP-002")))
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[*].operadorId", everyItem(is("OP-001"))));
        // Encargado de Santiago: no ve el movimiento de La Serena.
        mvc.perform(como("eb", get("/api/v1/movimientos"))).andExpect(jsonPath("$", hasSize(5)));
        // Gerente: todos, del más reciente al más antiguo.
        mvc.perform(como("ge", get("/api/v1/movimientos")))
                .andExpect(jsonPath("$", hasSize(6)))
                .andExpect(jsonPath("$[0].id").value("MOV-0006"));
        // Filtro de fechas inclusivo (UTC).
        mvc.perform(como("ge", get("/api/v1/movimientos")
                        .param("desde", "2026-10-17T00:00:00Z").param("hasta", "2026-10-17T23:59:59Z")))
                .andExpect(jsonPath("$", hasSize(2)));
    }

    // ---------- Alertas ----------

    @Test
    void alertasSegunLasUbicacionesDelUsuario() throws Exception {
        mvc.perform(como("op", get("/api/v1/alertas").param("estado", "ABIERTA"))).andExpect(jsonPath("$", hasSize(6)));
        mvc.perform(como("eb", get("/api/v1/alertas").param("estado", "ABIERTA"))).andExpect(jsonPath("$", hasSize(7)));
        mvc.perform(como("ad", get("/api/v1/alertas"))).andExpect(status().isForbidden());
    }

    @Test
    void reposicionDuplicadaDa409() throws Exception {
        String json = "{\"ubicacionId\":\"T-ST-1\",\"codigoInterno\":\"MU-01\"}";
        mvc.perform(como("eb", post("/api/v1/alertas/reposicion").contentType(MediaType.APPLICATION_JSON).content(json)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("REPOSICION_YA_ABIERTA"));
    }

    @Test
    void elEncargadoDeclaraUnaReposicion() throws Exception {
        String json = "{\"ubicacionId\":\"T-ST-2\",\"codigoInterno\":\"TE-03\",\"observacion\":\"Antes del feriado\"}";
        mvc.perform(como("eb", post("/api/v1/alertas/reposicion").contentType(MediaType.APPLICATION_JSON).content(json)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("ALE-0008"))
                .andExpect(jsonPath("$.declaradaPorId").value("EB-001"));
        mvc.perform(como("op", post("/api/v1/alertas/reposicion").contentType(MediaType.APPLICATION_JSON).content(json)))
                .andExpect(status().isForbidden());
    }

    @Test
    void descalceRevisadoUnaSolaVez() throws Exception {
        String json = "{\"estado\":\"REVISADA\"}";
        mvc.perform(como("eb", patch("/api/v1/alertas/ALE-0002").contentType(MediaType.APPLICATION_JSON).content(json)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("REVISADA"));
        mvc.perform(como("ge", patch("/api/v1/alertas/ALE-0002").contentType(MediaType.APPLICATION_JSON).content(json)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ALERTA_NO_REVISABLE"));
    }

    // ---------- Tablero ----------

    @Test
    void tableroSoloParaElGerente() throws Exception {
        mvc.perform(como("ge", get("/api/v1/tablero")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumenes", hasSize(12)))
                .andExpect(jsonPath("$.totalAlertasAbiertas").value(7));
        mvc.perform(como("eb", get("/api/v1/tablero"))).andExpect(status().isForbidden());
    }
}
