package com.example.frozenlab.cases

import android.content.Context
import android.os.SystemClock
import androidx.tracing.trace
import com.example.frozenlab.ComplexScreenActivity
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase

/**
 * Exercício 10 — "apply() é assíncrono"... até a tela parar.
 *
 * 20 arquivos de SharedPreferences recebem gravações grandes via apply() e, logo em seguida, abrimos outra
 * tela. No onStop da tela do lab, o ActivityThread chama QueuedWork.waitToFinish() e o main thread só segue
 * quando TODAS as gravações pendentes chegaram ao disco (com fsync).
 *
 * No trace:
 *  - Lab:Prefs:applyBurst é rápido (só agenda) e, depois, o activityStop do lab é longo, com o main thread
 *    em D (I/O) e Running gravando arquivos.
 *  - Com callstack sampling, aparece QueuedWork.waitToFinish dentro do handleStopActivity.
 *  - Bônus: o primeiro getSharedPreferences de cada arquivo espera a leitura do disco no primeiro edit().
 * Pergunta: por que o tempo aparece no activityStop, e não no clique?
 */
fun ex10OnStop(lab: FrozenLabActivity) = listOf(
    LabCase("10 · apply() em massa + trocar de tela") {
        trace("Lab:Prefs:applyBurst") {
            val big = "x".repeat(100_000)
            repeat(20) { f ->
                val prefs = lab.getSharedPreferences("lab_prefs_$f", Context.MODE_PRIVATE)
                repeat(3) { k ->
                    prefs.edit().putString("k$k", big + SystemClock.uptimeMillis()).apply()
                }
            }
        }
        openComplexScreen(lab, ComplexScreenActivity.MODE_BLANK)
    },
)
