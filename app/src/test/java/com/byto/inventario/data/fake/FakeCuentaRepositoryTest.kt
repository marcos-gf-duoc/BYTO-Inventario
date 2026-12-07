package com.byto.inventario.data.fake

import com.byto.inventario.data.model.Perfil
import com.byto.inventario.data.repository.CodigosCuenta
import com.byto.inventario.data.repository.ReglaNegocioException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/** El repositorio falso debe comportarse como el backend, porque las pruebas de ViewModels confían en él. */
class FakeCuentaRepositoryTest {

    private val repo = FakeCuentaRepository()

    private suspend fun esperarRechazo(codigoEsperado: String, bloque: suspend () -> Unit) {
        try {
            bloque()
            fail("Se esperaba ReglaNegocioException($codigoEsperado)")
        } catch (e: ReglaNegocioException) {
            assertEquals(codigoEsperado, e.codigo)
        }
    }

    @Test
    fun registroCreaUnOperadorYNoAdmiteCorreosRepetidos() = runTest {
        val cuenta = repo.registrar("Nueva", "Nueva@Ejemplo.cl", "secreto1")
        assertEquals(Perfil.OPERADOR, cuenta.perfil)
        assertEquals("nueva@ejemplo.cl", cuenta.correo)
        esperarRechazo(CodigosCuenta.CORREO_DUPLICADO) { repo.registrar("Otra", "nueva@ejemplo.cl", "secreto2") }
    }

    @Test
    fun recuperacionCambiaLaPasswordYElCodigoSirveUnaVez() = runTest {
        repo.registrar("Nueva", "nueva@ejemplo.cl", "secreto1")
        val codigo = repo.solicitarCodigo("nueva@ejemplo.cl")

        esperarRechazo(CodigosCuenta.CODIGO_INVALIDO) { repo.confirmarRecuperacion("nueva@ejemplo.cl", "000000", "secreto2") }
        repo.confirmarRecuperacion("nueva@ejemplo.cl", codigo, "secreto2")

        assertEquals("nueva@ejemplo.cl", repo.iniciarSesion("nueva@ejemplo.cl", "secreto2").correo)
        esperarRechazo(CodigosCuenta.CODIGO_INVALIDO) { repo.confirmarRecuperacion("nueva@ejemplo.cl", codigo, "secreto3") }
        esperarRechazo(CodigosCuenta.NO_ENCONTRADO) { repo.solicitarCodigo("nadie@ejemplo.cl") }
    }

    @Test
    fun perfilExigeLaPasswordActual() = runTest {
        val cuenta = repo.registrar("Nueva", "nueva@ejemplo.cl", "secreto1")
        esperarRechazo(CodigosCuenta.CONTRASENA_ACTUAL_INCORRECTA) {
            repo.actualizarPerfil(cuenta.id, "Cambiada", "equivocada", null)
        }
        val actualizada = repo.actualizarPerfil(cuenta.id, "Cambiada", "secreto1", "secreto9")
        assertEquals("Cambiada", actualizada.nombre)
        assertEquals("Cambiada", repo.iniciarSesion("nueva@ejemplo.cl", "secreto9").nombre)
    }
}
