package com.example.frozenlab.cases

import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase

/**
 * Exercício 11 — Solução: as mesmas threads com THREAD_PRIORITY_BACKGROUND.
 *
 * As threads Lab-Hog continuam rodando, mas a UI ganha a CPU quando precisa: frames verdes.
 * Em produção: trabalho pesado não urgente num dispatcher próprio com prioridade baixa, e paralelismo
 * limitado (limitedParallelism) em vez de lotar o Dispatchers.Default.
 */
fun ex11Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("11 · solução · CPU disputada (threads background)") {
        cpuContention(lab, background = true)
    },
)
