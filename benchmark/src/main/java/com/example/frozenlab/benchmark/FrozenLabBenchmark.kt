package com.example.frozenlab.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercício 12 — Baseline Profile: o mesmo fluxo com código só interpretado/JIT e com código
 * pré-compilado (AOT) pelo perfil.
 *
 * Fluxo medido: abrir o app e tocar em "6 · Singleton pesado no primeiro acesso".
 * O custo do exercício 6 está em código Kotlin do PRÓPRIO app (loop montando o HashMap). Código do
 * framework (measure de TextView, decode de bitmap) já vem compilado na imagem do sistema, então ali o
 * perfil quase não muda nada. Em apps reais, com muito código próprio e bibliotecas (Compose, DI,
 * serialização), a diferença aparece em toda tela nova.
 *
 * Como rodar (aparelho físico, API 28+, conectado por adb):
 *  1. ./gradlew :app:generateBaselineProfile        (roda o FrozenLabBaselineProfileGenerator)
 *  2. ./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest
 *
 * O que comparar no resultado:
 *  - A métrica de Lab:HeavyService:registry (em ms, gerada pelo TraceSectionMetric): deve cair
 *    bastante com o perfil (None x Partial).
 *  - frameDurationCpuMs / frameOverrunMs (FrameTimingMetric): P90/P99 do frame do clique.
 *  - Os traces de cada iteração ficam em benchmark/build/outputs e abrem no Perfetto.
 */
@RunWith(AndroidJUnit4::class)
class FrozenLabBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun singletonNoCompilation() = measureSingleton(CompilationMode.None())

    @Test
    fun singletonWithBaselineProfile() = measureSingleton(CompilationMode.Partial(BaselineProfileMode.Require))

    @OptIn(ExperimentalMetricApi::class)
    private fun measureSingleton(mode: CompilationMode) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(
            FrameTimingMetric(),
            TraceSectionMetric("Lab:HeavyService:registry"),
        ),
        compilationMode = mode,
        startupMode = StartupMode.COLD,
        iterations = 10,
    ) {
        startActivityAndWait()
        clickCase(SINGLETON_CASE)
        device.wait(Until.hasObject(By.textStartsWith("Singleton pronto")), 10_000)
    }
}

/** Gera o perfil passando pelo mesmo fluxo (abrir o app + exercício 6). */
@RunWith(AndroidJUnit4::class)
class FrozenLabBaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE) {
        startActivityAndWait()
        clickCase(SINGLETON_CASE)
        device.wait(Until.hasObject(By.textStartsWith("Singleton pronto")), 10_000)
    }
}

private const val PACKAGE = "com.example.frozenlab"
private const val SINGLETON_CASE = "6 · Singleton pesado no primeiro acesso"

/** Acha o botão pelo texto (rolando a tela se precisar) e clica. */
private fun MacrobenchmarkScope.clickCase(label: String) {
    val selector = By.text(label)
    val button = device.findObject(selector)
        ?: device.findObject(By.scrollable(true))?.scrollUntil(Direction.DOWN, Until.findObject(selector))
        ?: error("Botão \"$label\" não encontrado")
    button.click()
}
