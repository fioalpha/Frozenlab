package com.example.frozenlab.cases

import com.example.frozenlab.ComplexScreenActivity
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase

/**
 * Exercício 8 — Solução: a mesma tela com hierarquia rasa.
 *
 * As mesmas 256 views num único GridLayout, sem weight: cada view é medida uma vez.
 * No trace: measure curto no primeiro doFrame da tela. Em produção: ConstraintLayout, ou Compose com
 * layout plano, e nada de weight dentro de weight.
 */
fun ex08Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("8 · solução · abrir tela com layout raso") {
        openComplexScreen(lab, ComplexScreenActivity.MODE_FLAT)
    },
)
