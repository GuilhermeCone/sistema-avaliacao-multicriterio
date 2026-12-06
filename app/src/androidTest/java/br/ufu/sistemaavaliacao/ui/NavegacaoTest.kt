package br.ufu.sistemaavaliacao.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.espresso.Espresso
import androidx.test.espresso.NoActivityResumedException
import br.ufu.sistemaavaliacao.FakeDecisionDataSource
import org.junit.Rule
import org.junit.Test

class NavegacaoTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun splashZero_vaiDiretoParaCategorias() {
        rule.setContent { CompareAiApp(fonte = FakeDecisionDataSource.padrao(), splashMs = 0L) }
        rule.waitForIdle()
        rule.onNodeWithText("O que você quer avaliar hoje?").assertIsDisplayed()
    }

    @Test
    fun splash_mostraSloganEDepoisCategorias() {
        rule.mainClock.autoAdvance = false
        rule.setContent { CompareAiApp(fonte = FakeDecisionDataSource.padrao(), splashMs = 2_000L) }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Decida com clareza.").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(1_600)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithText("O que você quer avaliar hoje?").assertIsDisplayed()
    }

    @Test
    fun voltarEmCategorias_naoRetornaAoSplash() {
        rule.mainClock.autoAdvance = false
        rule.setContent { CompareAiApp(fonte = FakeDecisionDataSource.padrao(), splashMs = 2_000L) }
        rule.mainClock.advanceTimeBy(2_100)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithText("O que você quer avaliar hoje?").assertIsDisplayed()
        try {
            Espresso.pressBack()
        } catch (_: NoActivityResumedException) {
            // sem destino anterior a activity encerra; o importante é não exibir o Splash
        }
        rule.onNodeWithText("Decida com clareza.").assertDoesNotExist()
    }
}
