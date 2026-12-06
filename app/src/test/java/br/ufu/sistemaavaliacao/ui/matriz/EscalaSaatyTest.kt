package br.ufu.sistemaavaliacao.ui.matriz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EscalaSaatyTest {

    @Test
    fun `valorDePosicao nos extremos e no centro`() {
        assertEquals(9.0, EscalaSaaty.valorDePosicao(0), 0.0)
        assertEquals(2.0, EscalaSaaty.valorDePosicao(7), 0.0)
        assertEquals(1.0, EscalaSaaty.valorDePosicao(8), 0.0)
        assertEquals(0.5, EscalaSaaty.valorDePosicao(9), 1e-12)
        assertEquals(1.0 / 9, EscalaSaaty.valorDePosicao(16), 1e-12)
    }

    @Test
    fun `constantes da escala`() {
        assertEquals(17, EscalaSaaty.POSICOES)
        assertEquals(8, EscalaSaaty.CENTRO)
    }

    @Test
    fun `posicaoDeValor e inversa de valorDePosicao`() {
        for (p in 0..16) {
            assertEquals(p, EscalaSaaty.posicaoDeValor(EscalaSaaty.valorDePosicao(p)))
        }
    }

    @Test
    fun `rotulos`() {
        assertEquals("Igual", EscalaSaaty.rotulo(1.0))
        assertEquals("3 (pouco melhor)", EscalaSaaty.rotulo(3.0))
        assertEquals("5 (melhor)", EscalaSaaty.rotulo(5.0))
        assertEquals("9 (extremamente melhor)", EscalaSaaty.rotulo(9.0))
        assertEquals("3 (pouco melhor)", EscalaSaaty.rotulo(1 / 3.0))
        assertEquals("7 (muito melhor)", EscalaSaaty.rotulo(7.0))
        assertEquals("7 (muito melhor)", EscalaSaaty.rotulo(1 / 7.0))
        assertEquals("2 (intermediário)", EscalaSaaty.rotulo(2.0))
        assertEquals("8 (intermediário)", EscalaSaaty.rotulo(1 / 8.0))
    }

    @Test
    fun `posicao fora de 0 a 16 lanca IllegalArgumentException`() {
        assertThrows(IllegalArgumentException::class.java) { EscalaSaaty.valorDePosicao(-1) }
        assertThrows(IllegalArgumentException::class.java) { EscalaSaaty.valorDePosicao(17) }
    }
}
