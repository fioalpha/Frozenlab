package com.example.frozenlab.cases

import android.os.Process
import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

/**
 * Exercício 2 — Solução: o mesmo trabalho, fora do main thread.
 *
 * A UI mostra "rodando" na hora e recebe o resultado por callback. O custo não sumiu:
 * ele aparece na thread Lab-Worker, com o mesmo thread state de antes, enquanto a
 * Actual Timeline do app fica verde.
 *
 * Em produção: coroutines (Dispatchers.Default para CPU, Dispatchers.IO para disco e binder)
 * e a tela observando um estado.
 */
fun ex02Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("2 · solução · CPU em background") {
        runInBackground(lab, "Lab:CPU:background") { cpuWork() }
    },
    LabCase("2 · solução · I/O em background") {
        runInBackground(lab, "Lab:IO:background") { diskWork(lab.filesDir) }
    },
    LabCase("2 · solução · Binder em background") {
        runInBackground(lab, "Lab:Binder:background") { binderWork(lab) }
    },
)

private fun runInBackground(lab: FrozenLabActivity, section: String, work: () -> String) {
    lab.status.text = "Rodando em background..."
    thread(name = "Lab-Worker") {
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
        val result = trace(section) { work() }
        lab.runOnUiThread { lab.status.text = result }
    }
}
