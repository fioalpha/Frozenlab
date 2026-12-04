package com.example.frozenlab.cases

import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase

private var listVersion = 0

/** 200 itens; a cada chamada só o item 3 muda de texto. */
internal fun nextListItems(): List<String> {
    listVersion++
    return List(200) { i -> if (i == 3) "Item $i v$listVersion" else "Item $i" }
}

/**
 * Exercício 9 — Lista: muda UM item e avisa a RecyclerView com notifyDataSetChanged().
 *
 * Todos os itens visíveis (~30) são religados, e cada bind custa ~25 ms (formatação pesada simulada
 * em HeavyBindAdapter).
 * No trace: "RV FullInvalidate" e ~30 Lab:RV:bind seguidos dentro do doFrame → frozen.
 *
 * O primeiro toque é a carga inicial da lista (também religa tudo). Toque de novo para o caso real.
 * Pergunta: quantos binds aconteceram para mudar um item só?
 */
fun ex09Lista(lab: FrozenLabActivity) = listOf(
    LabCase("9 · Lista: notifyDataSetChanged") {
        trace("Lab:RV:notifyAll") {
            lab.rvAdapter.items = nextListItems()
            lab.rvAdapter.notifyDataSetChanged()
        }
    },
)
