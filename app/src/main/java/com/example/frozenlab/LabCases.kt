package com.example.frozenlab

import com.example.frozenlab.cases.ex01Base
import com.example.frozenlab.cases.ex02Solucao
import com.example.frozenlab.cases.ex02TrabalhoOuEspera
import com.example.frozenlab.cases.ex03QuemAcordou
import com.example.frozenlab.cases.ex03Solucao
import com.example.frozenlab.cases.ex04Bitmaps
import com.example.frozenlab.cases.ex04Solucao
import com.example.frozenlab.cases.ex05Json
import com.example.frozenlab.cases.ex05Solucao
import com.example.frozenlab.cases.ex06Singleton
import com.example.frozenlab.cases.ex06Solucao
import com.example.frozenlab.cases.ex07Heap
import com.example.frozenlab.cases.ex07Solucao
import com.example.frozenlab.cases.ex08Solucao
import com.example.frozenlab.cases.ex08TelaComplexa
import com.example.frozenlab.cases.ex09Lista
import com.example.frozenlab.cases.ex09Solucao
import com.example.frozenlab.cases.ex10OnStop
import com.example.frozenlab.cases.ex10Solucao
import com.example.frozenlab.cases.ex11CpuDisputada
import com.example.frozenlab.cases.ex11Solucao

/**
 * Registro dos exercícios: cada tag do git acrescenta uma linha aqui (exercício ou solução).
 * A ordem das linhas é a ordem dos botões na tela.
 */
object LabCases {
    fun all(lab: FrozenLabActivity): List<LabCase> = buildList {
        addAll(ex01Base(lab))
        addAll(ex02TrabalhoOuEspera(lab))
        addAll(ex02Solucao(lab))
        addAll(ex03QuemAcordou(lab))
        addAll(ex03Solucao(lab))
        addAll(ex04Bitmaps(lab))
        addAll(ex04Solucao(lab))
        addAll(ex05Json(lab))
        addAll(ex05Solucao(lab))
        addAll(ex06Singleton(lab))
        addAll(ex06Solucao(lab))
        addAll(ex07Heap(lab))
        addAll(ex07Solucao(lab))
        addAll(ex08TelaComplexa(lab))
        addAll(ex08Solucao(lab))
        addAll(ex09Lista(lab))
        addAll(ex09Solucao(lab))
        addAll(ex10OnStop(lab))
        addAll(ex10Solucao(lab))
        addAll(ex11CpuDisputada(lab))
        addAll(ex11Solucao(lab))
    }
}
