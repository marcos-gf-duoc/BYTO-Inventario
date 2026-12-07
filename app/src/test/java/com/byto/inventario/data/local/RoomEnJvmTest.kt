package com.byto.inventario.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.byto.inventario.data.model.EstadoAlerta
import com.byto.inventario.data.model.EstadoStock
import com.byto.inventario.data.model.FiltroMovimientos
import com.byto.inventario.data.model.NuevoMovimiento
import com.byto.inventario.data.model.TipoAlerta
import com.byto.inventario.data.model.TipoMovimiento
import com.byto.inventario.data.repository.ReglaNegocioException
import com.byto.inventario.data.repository.SinConexionException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

/**
 * Room en la JVM con Robolectric (guía 3 del curso): las mismas reglas que prueba
 * LocalInventarioRepositoryTest en el emulador, más la copia local y los feriados del EFT.
 * Corre en segundos y sin emulador, así que también cuenta en el reporte de JaCoCo.
 *
 * Cada prueba usa una base en memoria: se crea vacía y desaparece al cerrarla.
 */
@RunWith(RobolectricTestRunner::class)
class RoomEnJvmTest {

    private lateinit var baseDatos: BytoDatabase
    private lateinit var repositorio: LocalInventarioRepository

    @Before
    fun preparar() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        // allowMainThreadQueries: en la prueba no hay pantalla que se pueda trabar.
        baseDatos = Room.inMemoryDatabaseBuilder(contexto, BytoDatabase::class.java).allowMainThreadQueries().build()
        repositorio = LocalInventarioRepository(baseDatos, retardoMs = 0)
    }

    @After
    fun cerrar() = baseDatos.close()

    private fun movimiento(tipo: TipoMovimiento, codigo: String, cantidad: Int, motivo: String? = null) =
        NuevoMovimiento(tipo, "T-ST-1", codigo, cantidad, operadorId = "OP-001", motivo = motivo)

    private fun stock(codigo: String) = runBlocking { repositorio.obtenerExistencia("T-ST-1", codigo).existencia.stock }

    private fun codigoDeError(bloque: suspend () -> Unit): String =
        assertThrows(ReglaNegocioException::class.java) { runBlocking { bloque() } }.codigo

    // ---------- Carga inicial y consultas ----------

    @Test
    fun primerArranqueCargaLosDatosSinteticos() = runBlocking {
        assertEquals(13, repositorio.obtenerUbicaciones("GE-001").size)
        assertEquals(4, repositorio.obtenerUbicaciones("EB-001").size)
        assertEquals(25, repositorio.obtenerExistencias("T-ST-1").size)
        assertEquals(6, repositorio.obtenerMovimientos().size)
        assertEquals(7, repositorio.obtenerAlertas().size)
        assertEquals(listOf("OP-001", "OP-002"), repositorio.obtenerOperadores())
    }

    @Test
    fun busquedaFiltrosYProductoPorEan() = runBlocking {
        assertEquals(1, repositorio.obtenerExistencias("T-ST-1", busqueda = "mat de").size)
        assertEquals(1, repositorio.obtenerExistencias("T-ST-1", estado = EstadoStock.SIN_STOCK).size)
        assertEquals("DE-03", repositorio.buscarProductoPorEan(" 2000000000084 ")?.codigoInterno)
        assertNull(repositorio.buscarProductoPorEan("2000000000999"))
        assertEquals(2, repositorio.obtenerMovimientos(FiltroMovimientos(tipo = TipoMovimiento.ENTRADA)).size)
        assertEquals(1, repositorio.obtenerAlertas(tipo = TipoAlerta.REPOSICION, estado = EstadoAlerta.ABIERTA).size)
    }

    @Test
    fun loginConPinDeDemostracion() = runBlocking {
        assertEquals("OP-001", repositorio.autenticar(" op-001 ", "123456").id)
        assertEquals("PIN_INCORRECTO", codigoDeError { repositorio.autenticar("OP-001", "000000") })
        assertEquals("NO_ENCONTRADO", codigoDeError { repositorio.autenticar("XX-999", "123456") })
        repositorio.cerrarSesion()
    }

    @Test
    fun tableroResumeCadaUbicacion() = runBlocking {
        val tablero = repositorio.obtenerTablero()
        assertEquals(12, tablero.resumenes.size)
        assertEquals(7, tablero.totalAlertasAbiertas)
        val centro = tablero.resumenes.first { it.ubicacion.id == "T-ST-1" }
        assertEquals(1, centro.productosSinStock)
        assertEquals(4, centro.alertasAbiertas) // ALE-0001, 0004, 0005 y 0006
    }

    // ---------- Movimientos y alertas ----------

    @Test
    fun salidaQueDejaStockBajoAbreAlertaYLosCambiosPersisten() = runBlocking {
        val resultado = repositorio.registrarMovimiento(movimiento(TipoMovimiento.SALIDA, "TE-02", 15))
        assertEquals("MOV-0007", resultado.movimiento.id)
        assertEquals(TipoAlerta.STOCK_BAJO, resultado.alertasGeneradas.single().tipo)

        // Un repositorio nuevo sobre la misma base = volver a abrir la app.
        val otro = LocalInventarioRepository(baseDatos, retardoMs = 0)
        assertEquals(5, otro.obtenerExistencia("T-ST-1", "TE-02").existencia.stock)
    }

    @Test
    fun movimientosRechazadosNoGuardanNada() {
        assertEquals("STOCK_INSUFICIENTE", codigoDeError { repositorio.registrarMovimiento(movimiento(TipoMovimiento.SALIDA, "TE-02", 30)) })
        assertEquals("MOTIVO_OBLIGATORIO", codigoDeError { repositorio.registrarMovimiento(movimiento(TipoMovimiento.AJUSTE, "TE-02", -1)) })
        assertEquals("NO_ENCONTRADO", codigoDeError { repositorio.registrarMovimiento(movimiento(TipoMovimiento.ENTRADA, "XX-99", 1)) })
        assertEquals("UBICACION_SIN_STOCK", codigoDeError {
            repositorio.registrarMovimiento(NuevoMovimiento(TipoMovimiento.ENTRADA, "CM", "TE-02", 1, "OP-001"))
        })
        assertEquals("UBICACION_INACTIVA", codigoDeError {
            repositorio.registrarMovimiento(NuevoMovimiento(TipoMovimiento.ENTRADA, "T-CC-3", "TE-02", 1, "OP-001"))
        })
        assertEquals(20, stock("TE-02"))
    }

    @Test
    fun ajusteCambiaElNivelDeLaAlertaYEntradaLaCierra() = runBlocking {
        repositorio.registrarMovimiento(movimiento(TipoMovimiento.AJUSTE, "DE-03", -4, motivo = "Merma")) // 7 → 3
        val alerta = repositorio.obtenerAlertas(ubicacionId = "T-ST-1", tipo = TipoAlerta.STOCK_BAJO)
            .first { it.codigoInterno == "DE-03" }
        assertEquals(EstadoStock.CRITICO, alerta.nivel)

        repositorio.registrarMovimiento(movimiento(TipoMovimiento.ENTRADA, "MU-01", 12))
        assertTrue(repositorio.obtenerAlertas(ubicacionId = "T-ST-1").filter { it.codigoInterno == "MU-01" }.all { it.estado == EstadoAlerta.CERRADA })
    }

    @Test
    fun conteoAbreDescalceQueSeRevisaUnaVez() = runBlocking {
        val descalce = repositorio.registrarMovimiento(movimiento(TipoMovimiento.CONTEO, "TE-02", 18))
            .alertasGeneradas.first { it.tipo == TipoAlerta.DESCALCE }
        assertEquals(-2, descalce.diferencia)
        assertEquals(EstadoAlerta.REVISADA, repositorio.marcarDescalceRevisado(descalce.id).estado)
        assertEquals("ALERTA_NO_REVISABLE", codigoDeError { repositorio.marcarDescalceRevisado(descalce.id) })
        assertEquals("NO_ENCONTRADO", codigoDeError { repositorio.marcarDescalceRevisado("ALE-9999") })
    }

    @Test
    fun reposicionUnaSolaVezYSoloEnTiendas() = runBlocking {
        val alerta = repositorio.declararReposicion("T-ST-2", "TE-03", "EB-001", "  Antes del feriado  ")
        assertEquals("Antes del feriado", alerta.observacion)
        assertEquals("REPOSICION_YA_ABIERTA", codigoDeError { repositorio.declararReposicion("T-ST-2", "TE-03", "EB-001") })
        assertEquals("UBICACION_NO_ES_TIENDA", codigoDeError { repositorio.declararReposicion("B-ST-1", "TE-03", "EB-001") })
        assertEquals("OBSERVACION_MUY_LARGA", codigoDeError { repositorio.declararReposicion("T-ST-3", "TE-03", "EB-001", "x".repeat(201)) })
    }

    @Test
    fun activarUnaUbicacionYElInterruptorSinConexion() = runBlocking {
        assertTrue(repositorio.cambiarEstadoUbicacion("T-CC-3", activa = true).activa)
        repositorio.sinConexion = true
        assertThrows(SinConexionException::class.java) { runBlocking { repositorio.obtenerTablero() } }
        Unit // Una prueba no debe devolver un valor (assertThrows devuelve la excepción).
    }

    // ---------- Copia local del backend (EFT) ----------

    @Test
    fun laCopiaLocalEmpiezaVaciaGuardaYSeVacia() = runBlocking {
        val copia = LocalInventarioRepository(
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), BytoDatabase::class.java)
                .allowMainThreadQueries().build(),
            retardoMs = 0, cargarDatosIniciales = false
        )
        assertTrue(copia.ubicacionesGuardadas().isEmpty())

        // Lo que "llegó del backend" (aquí, desde el repositorio con datos) se guarda en la copia.
        copia.guardarUbicaciones(repositorio.obtenerUbicaciones("OP-001"))
        copia.guardarExistencias(repositorio.obtenerExistencias("T-ST-1"))
        copia.guardarMovimientos(repositorio.obtenerMovimientos())
        copia.guardarAlertas(repositorio.obtenerAlertas())
        assertEquals(3, copia.ubicacionesGuardadas().size)
        assertEquals(7, copia.obtenerExistencia("T-ST-1", "DE-03").existencia.stock)
        assertEquals(6, copia.obtenerMovimientos().size)

        // Guardar de nuevo reemplaza (no duplica).
        copia.guardarUbicaciones(repositorio.obtenerUbicaciones("OP-001"))
        assertEquals(3, copia.ubicacionesGuardadas().size)

        copia.vaciar()
        assertTrue(copia.ubicacionesGuardadas().isEmpty())
        assertTrue(copia.obtenerAlertas().isEmpty())
    }

    @Test
    fun losFeriadosGuardadosSeConsultanPorFecha() = runBlocking {
        val dao = baseDatos.feriadoDao()
        dao.guardar(listOf(FeriadoEntity("2026-12-25", "Navidad"), FeriadoEntity("2026-12-08", "Inmaculada Concepción")))
        assertEquals("Inmaculada Concepción", dao.proximoDesde("2026-12-07")?.nombre)
        assertEquals("Navidad", dao.proximoDesde("2026-12-09")?.nombre)
        assertNull(dao.proximoDesde("2026-12-26"))
    }

    @Test
    fun conversorDeFechas() {
        val conversores = Conversores()
        val ahora = Instant.parse("2026-12-07T12:00:00Z")
        assertEquals(ahora, conversores.instanteDesdeMilisegundos(conversores.instanteAMilisegundos(ahora)))
        assertNull(conversores.instanteDesdeMilisegundos(null))
        assertFalse(conversores.instanteAMilisegundos(ahora) == null)
    }
}
