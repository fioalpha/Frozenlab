package com.example.frozenlab.cases

import android.content.Intent
import androidx.tracing.trace
import com.example.frozenlab.ComplexScreenActivity
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase

/**
 * Exercício 8 — Trocar de tela, o momento em que frozen frames mais aparecem.
 *
 * Abre uma tela com LinearLayouts aninhados usando weight + wrap_content. Cada nível mede os filhos duas
 * vezes, então as 256 folhas são medidas ~2^8 vezes.
 *
 * No trace: activityStart e Lab:Screen:build:deep; no primeiro Choreographer#doFrame da nova tela,
 * traversal → measure muito longo. Na Actual Timeline, um frame enorme na abertura.
 * Pergunta: o tempo está na criação das views (build) ou no measure?
 */
fun ex08TelaComplexa(lab: FrozenLabActivity) = listOf(
    LabCase("8 · Abrir tela complexa") {
        openComplexScreen(lab, ComplexScreenActivity.MODE_DEEP)
    },
)

internal fun openComplexScreen(lab: FrozenLabActivity, mode: String) = trace("Lab:OpenScreen:$mode") {
    lab.startActivity(
        Intent(lab, ComplexScreenActivity::class.java).putExtra(ComplexScreenActivity.EXTRA_MODE, mode)
    )
}
