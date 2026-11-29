package com.reproductor.musica.domain

import com.reproductor.musica.domain.donation.Cbu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de las reglas del CBU (pantalla "Colaborar").
 * Se corren en la PC con: gradlew :domain:test
 */
class CbuTest {

    /**
     * CBU de ejemplo armado a mano (no es una cuenta real):
     * banco 011, sucursal 0599 → verificador 5; cuenta 2000000123456 → verificador 9.
     */
    private val valid = "0110599520000001234569"

    @Test
    fun `un CBU con verificadores correctos es valido`() {
        assertTrue(Cbu.isValid(valid))
        // Con espacios o guiones también (se limpian).
        assertTrue(Cbu.isValid("0110 5995 2000-0001 2345 69"))
    }

    @Test
    fun `un numero cambiado se detecta`() {
        assertFalse(Cbu.isValid("0110599520000001234560")) // último dígito mal
        assertFalse(Cbu.isValid("0120599520000001234569")) // banco mal
        assertFalse(Cbu.isValid("011059952000000123456"))  // le falta un número
    }

    @Test
    fun `separa en partes y formatea`() {
        val p = Cbu.parts(valid)!!
        assertEquals("011", p.bank)
        assertEquals("0599", p.branch)
        assertEquals("5", p.check1)
        assertEquals("2000000123456", p.account)
        assertEquals("9", p.check2)
        assertEquals("0110 5995 2000 0001 2345 69", Cbu.format(valid))
        assertNull(Cbu.parts("123"))
    }

    @Test
    fun `detecta CVU de billetera virtual`() {
        assertTrue(Cbu.isVirtual("0000003100000000000000"))
        assertFalse(Cbu.isVirtual(valid))
    }
}
