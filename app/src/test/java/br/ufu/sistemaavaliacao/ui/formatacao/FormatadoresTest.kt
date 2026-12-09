package br.ufu.sistemaavaliacao.ui.formatacao

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatadoresTest {

    @Test
    fun `valorComUnidade`() {
        assertEquals("R$ 4.575", Formatadores.valorComUnidade(4575.0, "R$"))
        assertEquals("1,2 kg", Formatadores.valorComUnidade(1.2, "kg"))
        assertEquals("8,5/10", Formatadores.valorComUnidade(8.5, "nota (1-10)"))
        assertEquals("5.000 mAh", Formatadores.valorComUnidade(5000.0, "mAh"))
    }

    @Test
    fun `valorComUnidade em reais usa duas casas so quando ha centavos`() {
        assertEquals("R$ 2.692,80", Formatadores.valorComUnidade(2692.8, "R$"))
        assertEquals("R$ 2.692,85", Formatadores.valorComUnidade(2692.85, "R$"))
        assertEquals("R$ 4.575", Formatadores.valorComUnidade(4575.0, "R$"))
        assertEquals("R$ 4.575", Formatadores.valorComUnidade(4574.999, "R$"))
    }

    @Test
    fun `valorComUnidade com NaN nao lanca`() {
        assertEquals("—", Formatadores.valorComUnidade(Double.NaN, "R$"))
    }

    @Test
    fun `percentual e afinidade`() {
        assertEquals("32%", Formatadores.percentual(0.3175))
        assertEquals("100%", Formatadores.percentual(1.0))
        assertEquals("0%", Formatadores.percentual(0.0))
        assertEquals("56% de afinidade", Formatadores.afinidade(0.5577))
    }

    @Test
    fun `indice e razao de consistencia`() {
        assertEquals("0,56", Formatadores.indice(0.5577))
        assertEquals("0,01", Formatadores.razaoConsistencia(0.0149))
    }

    @Test
    fun `resultados nao contem espaco nao separavel`() {
        val s = Formatadores.valorComUnidade(1234567.0, "R$")
        assertEquals(false, s.contains('\u00A0') || s.contains('\u202F'))
    }

    @Test
    fun decimal4UsaVirgulaEQuatroCasas() {
        assertEquals("0,1235", Formatadores.decimal4(0.123456))
        assertEquals("0,0000", Formatadores.decimal4(0.0))
        assertEquals("—", Formatadores.decimal4(Double.NaN))
    }
}
