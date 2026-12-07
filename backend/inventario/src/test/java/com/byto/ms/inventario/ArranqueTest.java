package com.byto.ms.inventario;

import com.byto.ms.inventario.excepcion.ServicioNoDisponibleException;
import com.byto.ms.inventario.seguridad.ClienteUsuarios;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Arranca la aplicación con el cliente de usuarios REAL (sin mocks), para comprobar que todas
 * las piezas se pueden crear. En las pruebas, la URL de usuarios apunta a un puerto sin servidor.
 */
@SpringBootTest
class ArranqueTest {

    @Autowired
    private ClienteUsuarios clienteUsuarios;

    @Test
    void siUsuariosNoEstaEncendidoSeInformaComoServicioNoDisponible() {
        var error = assertThrows(ServicioNoDisponibleException.class, () -> clienteUsuarios.usuarioDe("Bearer x"));
        assertEquals("USUARIOS_NO_DISPONIBLE", error.getCodigo());
    }
}
