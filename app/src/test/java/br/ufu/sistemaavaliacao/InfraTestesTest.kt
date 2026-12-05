package br.ufu.sistemaavaliacao

import app.cash.turbine.test
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Smoke test: prova que kotlinx-coroutines-test e Turbine resolvem e rodam na JVM. */
class InfraTestesTest {
    @Test
    fun runTestETurbineFuncionam() = runTest {
        flowOf(1).test {
            assertEquals(1, awaitItem())
            awaitComplete()
        }
    }
}
