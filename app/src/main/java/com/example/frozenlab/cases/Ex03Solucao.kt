package com.example.frozenlab.cases

import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

private val publishLock = Any()
private var sharedValue = 0

/**
 * Exercício 3 — Solução: segurar o lock só para publicar o resultado.
 *
 * O trabalho lento acontece FORA do synchronized; o lock fica preso por microssegundos,
 * só para trocar o valor compartilhado. O main thread pega o lock na hora.
 *
 * No trace: Lab:OwnerWorksOutsideLock em Lab-Owner, e nenhum "Lock contention" no main thread.
 * Regra prática: nunca faça I/O, rede ou trabalho pesado segurando um lock que a UI também usa.
 */
fun ex03Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("3 · solução · lock só para publicar") {
        thread(name = "Lab-Owner") {
            val result = trace("Lab:OwnerWorksOutsideLock") {
                Thread.sleep(1_000)
                42
            }
            synchronized(publishLock) { sharedValue = result }
        }
        lab.status.postDelayed({
            trace("Lab:MainWantsLock") {
                val value = synchronized(publishLock) { sharedValue }
                lab.status.text = "Lock obtido na hora (valor atual: $value)"
            }
        }, 50)
    },
)
