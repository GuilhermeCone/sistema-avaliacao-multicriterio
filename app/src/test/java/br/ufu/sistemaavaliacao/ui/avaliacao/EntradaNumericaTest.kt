package br.ufu.sistemaavaliacao.ui.avaliacao

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EntradaNumericaTest {

    @Test
    fun `texto invalido devolve null`() {
        listOf("", "   ", "abc", "-1", "-0,5", "NaN", "Infinity", "-Infinity", "1e5", "0x10", "1d", "1.234,5", "12,5,3", "1 2", ",", ".")
            .forEach { assertNull("'$it' deveria ser inválido", interpretarValor(it)) }
    }

    @Test
    fun `numero grande demais que vira infinito e rejeitado`() {
        assertNull(interpretarValor("9".repeat(400)))
    }

    @Test
    fun `virgula e ponto decimais sao aceitos`() {
        assertEquals(12.5, interpretarValor("12,5")!!, 0.0)
        assertEquals(12.5, interpretarValor("12.5")!!, 0.0)
        assertEquals(0.5, interpretarValor(",5")!!, 0.0)
    }

    @Test
    fun `espacos nas pontas sao ignorados e zero e valido`() {
        assertEquals(7.0, interpretarValor(" 7 ")!!, 0.0)
        assertEquals(0.0, interpretarValor("0")!!, 0.0)
        assertEquals(12.0, interpretarValor("12,")!!, 0.0)
    }

    @Test
    fun `texto de edicao usa virgula e nao agrupa`() {
        assertEquals("2692,8", textoDeEdicao(2692.8))
        assertEquals("4575", textoDeEdicao(4575.0))
        assertEquals("1,58", textoDeEdicao(1.58))
    }

    @Test
    fun `incrementar soma o passo e decrementar nunca fica abaixo de zero`() {
        assertEquals(1.68, incrementar(1.58, 0.1), 1e-12)
        assertEquals(0.0, decrementar(0.05, 0.1), 0.0)
        assertEquals(1.0, decrementar(1.5, 0.5), 1e-12)
    }
}
