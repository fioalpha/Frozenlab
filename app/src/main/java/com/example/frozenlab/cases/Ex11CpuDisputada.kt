package com.example.frozenlab.cases

import android.animation.ValueAnimator
import android.os.Process
import android.os.SystemClock
import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

/**
 * Exercício 11 — CPU disputada por threads do próprio app durante uma animação de 4 s.
 *
 * 2x núcleos threads em loop, com prioridade normal (como um Dispatchers.Default lotado).
 * No trace: main thread e RenderThread em Runnable / Runnable (Preempted) entre os frames; frames vermelhos.
 * Em aparelho rápido isso costuma gerar slow frames, não frozen. Em aparelho fraco pode congelar.
 * Pergunta: que fração do tempo o main thread passou Runnable em vez de Running?
 */
fun ex11CpuDisputada(lab: FrozenLabActivity) = listOf(
    LabCase("11 · CPU disputada (threads normais)") {
        cpuContention(lab, background = false)
    },
)

internal fun cpuContention(lab: FrozenLabActivity, background: Boolean) {
    val end = SystemClock.uptimeMillis() + 4_000
    val n = Runtime.getRuntime().availableProcessors() * 2
    repeat(n) { i ->
        thread(name = "Lab-Hog-$i") {
            if (background) Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            trace(if (background) "Lab:HogBackground" else "Lab:HogNormal") {
                var x = 0.0
                while (SystemClock.uptimeMillis() < end) x += Math.sqrt(x + 1)
            }
        }
    }
    ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 4_000
        addUpdateListener { anim ->
            val v = anim.animatedValue as Float
            lab.status.rotation = v
            lab.status.text = "Animando ${v.toInt()}°" // um pouco de trabalho de UI por frame
        }
        start()
    }
}
