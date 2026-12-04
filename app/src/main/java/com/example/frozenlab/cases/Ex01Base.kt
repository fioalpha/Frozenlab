package com.example.frozenlab.cases

import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase

/**
 * Exercício 1 — Linha de base.
 *
 * Toque cinco vezes e meça no Perfetto a duração típica do Choreographer#doFrame e do DrawFrame.
 * Esperado: Actual Timeline verde; main thread Running durante o frame e Sleeping até o próximo vsync.
 * Guarde esses números: são a referência de "normal" para os outros exercícios.
 */
fun ex01Base(lab: FrozenLabActivity): List<LabCase> {
    var taps = 0
    return listOf(
        LabCase("1 · Normal (sem frozen)") {
            trace("Lab:Normal") { lab.status.text = "Toque ${++taps}" }
        },
    )
}
