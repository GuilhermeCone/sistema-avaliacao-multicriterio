package br.ufu.sistemaavaliacao.domain.ahp

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MatrizComparacaoTest {

    @Test
    fun `igualImportancia(3) e toda 1_0`() {
        val m = MatrizComparacao.igualImportancia(3)
        assertEquals(3, m.size)
        m.forEach { linha -> assertArrayEquals(doubleArrayOf(1.0, 1.0, 1.0), linha, 0.0) }
    }

    @Test
    fun `comJulgamento define o reciproco`() {
        val m = MatrizComparacao.comJulgamento(MatrizComparacao.igualImportancia(3), 0, 1, 5.0)
        assertEquals(5.0, m[0][1], 0.0)
        assertEquals(0.2, m[1][0], 1e-12)
        assertEquals(1.0, m[0][0], 0.0)
        assertEquals(1.0, m[2][2], 0.0)
    }

    @Test
    fun `aceita 1_3 vindo da UI`() {
        val m = MatrizComparacao.comJulgamento(MatrizComparacao.igualImportancia(3), 0, 1, 0.3333333333)
        assertEquals(0.3333333333, m[0][1], 1e-9)
        assertEquals(3.0, m[1][0], 1e-6)
    }

    @Test
    fun `nao altera a matriz original`() {
        val original = MatrizComparacao.igualImportancia(3)
        MatrizComparacao.comJulgamento(original, 0, 1, 5.0)
        assertEquals(1.0, original[0][1], 0.0)
        assertEquals(1.0, original[1][0], 0.0)
    }

    @Test
    fun `rejeita diagonal`() {
        assertThrows(IllegalArgumentException::class.java) {
            MatrizComparacao.comJulgamento(MatrizComparacao.igualImportancia(3), 1, 1, 1.0)
        }
    }

    @Test
    fun `rejeita 10_0`() {
        assertThrows(IllegalArgumentException::class.java) {
            MatrizComparacao.comJulgamento(MatrizComparacao.igualImportancia(3), 0, 1, 10.0)
        }
    }

    @Test
    fun `rejeita 0_0`() {
        assertThrows(IllegalArgumentException::class.java) {
            MatrizComparacao.comJulgamento(MatrizComparacao.igualImportancia(3), 0, 1, 0.0)
        }
    }

    @Test
    fun `rejeita NaN`() {
        assertThrows(IllegalArgumentException::class.java) {
            MatrizComparacao.comJulgamento(MatrizComparacao.igualImportancia(3), 0, 1, Double.NaN)
        }
    }

    @Test
    fun `rejeita indice 5 em 3x3`() {
        assertThrows(IllegalArgumentException::class.java) {
            MatrizComparacao.comJulgamento(MatrizComparacao.igualImportancia(3), 0, 5, 3.0)
        }
    }
}
