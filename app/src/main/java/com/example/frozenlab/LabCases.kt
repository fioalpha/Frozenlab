package com.example.frozenlab

import com.example.frozenlab.cases.ex01Base

/**
 * Registro dos exercícios: cada tag do git acrescenta uma linha aqui (exercício ou solução).
 * A ordem das linhas é a ordem dos botões na tela.
 */
object LabCases {
    fun all(lab: FrozenLabActivity): List<LabCase> = buildList {
        addAll(ex01Base(lab))
    }
}
