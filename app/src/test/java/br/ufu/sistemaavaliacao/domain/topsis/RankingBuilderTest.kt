package br.ufu.sistemaavaliacao.domain.topsis

import br.ufu.sistemaavaliacao.data.model.Produto
import br.ufu.sistemaavaliacao.domain.TipoCriterio.BENEFICIO
import br.ufu.sistemaavaliacao.domain.TipoCriterio.CUSTO
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class RankingBuilderTest {

    private val produtos = listOf("A", "B", "C", "D", "E").map { Produto(id = it, nome = "Produto $it") }

    private val matriz = arrayOf(
        doubleArrayOf(4200.0, 8500.0, 16.0, 512.0, 9.0, 8.0, 1.4, 2.0),
        doubleArrayOf(3600.0, 6200.0, 8.0, 256.0, 11.0, 6.0, 1.8, 1.0),
        doubleArrayOf(5300.0, 9800.0, 32.0, 1024.0, 7.0, 9.0, 1.6, 3.0),
        doubleArrayOf(3900.0, 7000.0, 16.0, 512.0, 10.0, 7.0, 1.3, 2.0),
        doubleArrayOf(4800.0, 9100.0, 16.0, 512.0, 8.0, 9.0, 1.9, 3.0)
    )
    private val pesos = listOf(0.1317, 0.2974, 0.1960, 0.1165, 0.0683, 0.1068, 0.0424, 0.0409)
    private val tipos = listOf(CUSTO, BENEFICIO, BENEFICIO, BENEFICIO, BENEFICIO, BENEFICIO, CUSTO, BENEFICIO)

    @Test
    fun `ordem da simulacao`() {
        val r = RankingBuilder.montar(produtos, TopsisEngine.calcular(matriz, pesos, tipos))
        assertEquals(listOf("C", "E", "A", "D", "B"), r.map { it.produto.id })
        assertEquals(listOf(1, 2, 3, 4, 5), r.map { it.posicao })
        assertEquals(0.8419, r[0].coeficienteProximidade, 1e-3)
        assertEquals(0.0266, r[0].distanciaIdeal, 1e-3)
        assertEquals(0.1418, r[0].distanciaAntiIdeal, 1e-3)
    }

    @Test
    fun `empate mantem ordem original`() {
        val m = arrayOf(doubleArrayOf(5.0), doubleArrayOf(5.0), doubleArrayOf(5.0))
        val ps = produtos.take(3)
        val r = RankingBuilder.montar(ps, TopsisEngine.calcular(m, listOf(1.0), listOf(BENEFICIO)))
        assertEquals(listOf("A", "B", "C"), r.map { it.produto.id })
        assertEquals(listOf(1, 2, 3), r.map { it.posicao })
    }

    @Test
    fun `numero de produtos diferente do resultado lanca`() {
        val resultado = TopsisEngine.calcular(matriz, pesos, tipos)
        try {
            RankingBuilder.montar(produtos.take(3), resultado)
            fail("Esperava IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }
}
