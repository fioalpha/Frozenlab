package com.example.frozenlab.cases

import android.os.Process
import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.HeavyServiceHolder
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

/**
 * Exercício 6 — Solução: warm-up em background, e a UI nunca bloqueia esperando o objeto.
 *
 * A tela mostra "inicializando" e recebe o singleton por callback. Main thread livre, Actual Timeline verde.
 * Em produção: nada pesado em construtores, dependências caras como Lazy<T>/Provider<T>, App Startup sem
 * trabalho pesado no main thread, e a tela observando um estado (StateFlow) em vez de chamar get().
 */
fun ex06Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("6 · solução · warm-up em background") {
        HeavyServiceHolder.reset()
        lab.status.text = "Inicializando em background..."
        thread(name = "Lab-Warmup") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            val svc = HeavyServiceHolder.get(lab.filesDir)
            lab.runOnUiThread {
                trace("Lab:SingletonFixed:show") {
                    lab.status.text = "Singleton pronto em background (${svc.registrySize})"
                }
            }
        }
    },
)
