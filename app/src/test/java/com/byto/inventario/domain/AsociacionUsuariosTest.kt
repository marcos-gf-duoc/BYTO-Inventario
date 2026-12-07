package com.byto.inventario.domain

import com.byto.inventario.data.fake.DatosSinteticos
import com.byto.inventario.data.model.Perfil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AsociacionUsuariosTest {

    @Test
    fun cadaPerfilUsaSuUsuarioDeDemostracion() {
        assertEquals("OP-001", AsociacionUsuarios.usuarioDemoPara(Perfil.OPERADOR))
        assertEquals("EB-001", AsociacionUsuarios.usuarioDemoPara(Perfil.ENCARGADO_BODEGA))
        assertEquals("GE-001", AsociacionUsuarios.usuarioDemoPara(Perfil.GERENTE))
        assertEquals("GE-001", AsociacionUsuarios.usuarioDemoPara(Perfil.ADMINISTRADOR))
    }

    @Test
    fun todosLosIdsExistenEnLosDatosSinteticos() {
        // Si alguien cambia los usuarios de demostración, esta prueba avisa.
        val ids = DatosSinteticos.usuarios.map { it.id }
        Perfil.entries.forEach { perfil ->
            assertTrue(perfil.name, AsociacionUsuarios.usuarioDemoPara(perfil) in ids)
        }
    }
}
