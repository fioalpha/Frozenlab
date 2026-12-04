package com.example.frozenlab.cases

import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.HeavyServiceHolder
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

/**
 * Exercício 6 — Singleton pesado.
 *
 *  - Primeiro acesso no clique: o main thread paga a inicialização inteira.
 *    No trace: Lab:HeavyService.<init> com filhos :registry (Running), :config (D, I/O) e :crypto (Running).
 *    (Equivale a um `object` com init pesado, a um `by lazy` ou a um @Singleton do Hilt/Koin criado sob demanda.)
 *  - Warm-up atrasado: a thread Lab-Warmup começa a inicializar e, 50 ms depois, o main thread pede o singleton.
 *    No trace: "Lock contention on a monitor lock (owner tid: N)" + Sleeping no main; o Waker é Lab-Warmup.
 *    `by lazy` (modo SYNCHRONIZED, o padrão) e a inicialização de classe de um `object` travam do mesmo jeito.
 *
 * Pergunta: por que "fazer em background" não resolveu no segundo caso?
 */
fun ex06Singleton(lab: FrozenLabActivity) = listOf(
    LabCase("6 · Singleton pesado no primeiro acesso") {
        trace("Lab:SingletonOnMain") {
            HeavyServiceHolder.reset()
            val svc = HeavyServiceHolder.get(lab.filesDir)
            lab.status.text = "Singleton pronto no main (${svc.registrySize} entradas)"
        }
    },
    LabCase("6 · Singleton com warm-up atrasado (contenção)") {
        HeavyServiceHolder.reset()
        thread(name = "Lab-Warmup") { HeavyServiceHolder.get(lab.filesDir) }
        lab.status.postDelayed({
            trace("Lab:SingletonContention:mainGet") {
                val svc = HeavyServiceHolder.get(lab.filesDir)
                lab.status.text = "Singleton obtido após espera (${svc.registrySize})"
            }
        }, 50)
    },
)
