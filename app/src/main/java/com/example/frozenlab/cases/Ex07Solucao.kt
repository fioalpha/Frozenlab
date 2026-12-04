package com.example.frozenlab.cases

import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import com.example.frozenlab.LeakyCache

/**
 * Exercício 7 — Solução: cache com limite.
 *
 * Mesmo fluxo do exercício, mas o "cache" para em 20% do heap (como um LruCache com tamanho em bytes).
 * A rajada de alocações no main thread é a mesma, e agora o GC tem folga: sem "GC: Wait For Completion".
 *
 * Grave o exercício e a solução no mesmo trace (com "liberar" entre os dois) e compare o counter de heap.
 * Em produção: LruCache com sizeOf em bytes, nenhum Context de Activity em singletons, LeakCanary e heap dump
 * para achar o que fica preso.
 */
fun ex07Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("7 · solução · cache com limite (20% do heap)") {
        trace("Lab:HeapLimit:releaseBeforeBounded") { LeakyCache.chunks.clear() }
        fillHeapThenAllocate(lab, fraction = 0.20, section = "Lab:HeapBounded:fill")
    },
)
