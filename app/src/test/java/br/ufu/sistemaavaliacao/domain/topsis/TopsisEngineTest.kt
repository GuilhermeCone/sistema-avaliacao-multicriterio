package br.ufu.sistemaavaliacao.domain.topsis

import br.ufu.sistemaavaliacao.domain.TipoCriterio
import br.ufu.sistemaavaliacao.domain.TipoCriterio.BENEFICIO
import br.ufu.sistemaavaliacao.domain.TipoCriterio.CUSTO
import br.ufu.sistemaavaliacao.domain.ahp.AhpEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TopsisEngineTest {

    private val tol = 1e-4

    // Produtos A..E; colunas: Preço, Desempenho, RAM, Armazenamento, Bateria, Tela, Peso, Suporte
    private val matrizDecisao = arrayOf(
        doubleArrayOf(4200.0, 8500.0, 16.0, 512.0, 9.0, 8.0, 1.4, 2.0),
        doubleArrayOf(3600.0, 6200.0, 8.0, 256.0, 11.0, 6.0, 1.8, 1.0),
        doubleArrayOf(5300.0, 9800.0, 32.0, 1024.0, 7.0, 9.0, 1.6, 3.0),
        doubleArrayOf(3900.0, 7000.0, 16.0, 512.0, 10.0, 7.0, 1.3, 2.0),
        doubleArrayOf(4800.0, 9100.0, 16.0, 512.0, 8.0, 9.0, 1.9, 3.0)
    )
    private val tipos = listOf(CUSTO, BENEFICIO, BENEFICIO, BENEFICIO, BENEFICIO, BENEFICIO, CUSTO, BENEFICIO)

    private val matrizAhp = arrayOf(
        doubleArrayOf(1.0, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 2.0, 3.0, 4.0),
        doubleArrayOf(3.0, 1.0, 2.0, 3.0, 4.0, 3.0, 5.0, 5.0),
        doubleArrayOf(2.0, 1.0 / 2, 1.0, 2.0, 3.0, 2.0, 4.0, 4.0),
        doubleArrayOf(1.0, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 1.0, 3.0, 3.0),
        doubleArrayOf(1.0 / 2, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0, 1.0 / 2, 2.0, 2.0),
        doubleArrayOf(1.0 / 2, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 1.0, 3.0, 3.0),
        doubleArrayOf(1.0 / 3, 1.0 / 5, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0 / 3, 1.0, 1.0),
        doubleArrayOf(1.0 / 4, 1.0 / 5, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0 / 3, 1.0, 1.0)
    )
    private val pesos = AhpEngine.calcular(matrizAhp).pesos

    private fun simulacao() = TopsisEngine.calcular(matrizDecisao, pesos, tipos)

    private fun assertLista(esperado: List<Double>, atual: List<Double>) {
        assertEquals(esperado.size, atual.size)
        esperado.forEachIndexed { i, e -> assertEquals(e, atual[i], tol) }
    }

    private fun assertRejeita(bloco: () -> Unit) {
        try {
            bloco()
            fail("Esperava IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test
    fun `simulacao distancias`() {
        val r = simulacao()
        assertLista(listOf(0.0884, 0.1419, 0.0266, 0.0972, 0.0878), r.distanciaPositiva)
        assertLista(listOf(0.0607, 0.0264, 0.1418, 0.0506, 0.0680), r.distanciaNegativa)
    }

    @Test
    fun `simulacao proximidade`() {
        assertLista(listOf(0.4068, 0.1570, 0.8419, 0.3423, 0.4365), simulacao().proximidade)
    }

    @Test
    fun `custo inverte ideais`() {
        val m = arrayOf(doubleArrayOf(10.0), doubleArrayOf(20.0))
        assertLista(listOf(1.0, 0.0), TopsisEngine.calcular(m, listOf(1.0), listOf(CUSTO)).proximidade)
        assertLista(listOf(0.0, 1.0), TopsisEngine.calcular(m, listOf(1.0), listOf(BENEFICIO)).proximidade)
    }

    @Test
    fun `expoe intermediarios`() {
        val r = simulacao()
        assertEquals(5, r.matrizNormalizada.size)
        assertEquals(5, r.matrizPonderada.size)
        r.matrizPonderada.forEach { assertEquals(8, it.size) }
        assertEquals(8, r.idealPositivo.size)
        assertEquals(8, r.idealNegativo.size)
        val maxDesempenho = r.matrizPonderada.maxOf { it[1] }
        assertEquals(maxDesempenho, r.idealPositivo[1], 1e-12)
        assertEquals(r.matrizPonderada[2][1], r.idealPositivo[1], 1e-12) // produto C
    }

    @Test
    fun `coluna zerada nao gera NaN`() {
        val m = arrayOf(doubleArrayOf(0.0, 3.0), doubleArrayOf(0.0, 4.0))
        val r = TopsisEngine.calcular(m, listOf(0.5, 0.5), listOf(BENEFICIO, BENEFICIO))
        assertTrue(r.proximidade.all { it.isFinite() })
        assertTrue(r.matrizNormalizada.flatten().all { it.isFinite() })
        assertEquals(0.0, r.matrizNormalizada[0][0], 0.0)
    }

    @Test
    fun `alternativas identicas dao proximidade 0 sem NaN`() {
        val m = arrayOf(doubleArrayOf(5.0, 7.0), doubleArrayOf(5.0, 7.0))
        val r = TopsisEngine.calcular(m, listOf(0.5, 0.5), listOf(BENEFICIO, CUSTO))
        assertEquals(listOf(0.0, 0.0), r.proximidade)
        assertTrue(r.distanciaPositiva.all { it.isFinite() })
    }

    @Test
    fun `uma alternativa gera proximidade 0`() {
        val r = TopsisEngine.calcular(arrayOf(doubleArrayOf(3.0, 4.0)), listOf(0.5, 0.5), listOf(BENEFICIO, CUSTO))
        assertEquals(listOf(0.0), r.proximidade)
        assertTrue(r.proximidade.all { it.isFinite() })
    }

    @Test
    fun `rejeita entradas invalidas`() {
        assertRejeita { TopsisEngine.calcular(emptyArray(), listOf(1.0), listOf(BENEFICIO)) }
        assertRejeita { TopsisEngine.calcular(arrayOf(doubleArrayOf()), emptyList(), emptyList()) }
        val m = arrayOf(doubleArrayOf(1.0, 2.0), doubleArrayOf(3.0, 4.0))
        assertRejeita { TopsisEngine.calcular(m, listOf(1.0), listOf(BENEFICIO, BENEFICIO)) }
        assertRejeita { TopsisEngine.calcular(m, listOf(0.5, 0.5), listOf(BENEFICIO)) }
        val irregular = arrayOf(doubleArrayOf(1.0, 2.0), doubleArrayOf(3.0))
        assertRejeita { TopsisEngine.calcular(irregular, listOf(0.5, 0.5), listOf(BENEFICIO, BENEFICIO)) }
    }

    @Test
    fun `TipoCriterio de`() {
        assertEquals(BENEFICIO, TipoCriterio.de("beneficio"))
        assertEquals(CUSTO, TipoCriterio.de("CUSTO"))
        assertRejeita { TipoCriterio.de("XYZ") }
    }
}
