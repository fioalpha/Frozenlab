package com.example.frozenlab.cases

import android.content.Context
import android.os.Process
import android.os.SystemClock
import androidx.tracing.trace
import com.example.frozenlab.ComplexScreenActivity
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

/**
 * Exercício 10 — Solução: gravar com commit() numa thread de background.
 *
 * commit() é síncrono, mas roda na thread Lab-Prefs: nada fica na fila do QueuedWork, então o onStop
 * não tem o que esperar. No trace: o activityStop do lab fica curto e o I/O aparece em Lab-Prefs.
 *
 * Em produção: DataStore (assíncrono por natureza) e nunca SharedPreferences como banco de dados.
 * Dados grandes vão para arquivo ou Room.
 */
fun ex10Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("10 · solução · commit() em background + trocar de tela") {
        val big = "x".repeat(100_000)
        val appContext = lab.applicationContext
        thread(name = "Lab-Prefs") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            trace("Lab:Prefs:commitInBackground") {
                repeat(20) { f ->
                    val prefs = appContext.getSharedPreferences("lab_prefs_$f", Context.MODE_PRIVATE)
                    val editor = prefs.edit()
                    repeat(3) { k -> editor.putString("k$k", big + SystemClock.uptimeMillis()) }
                    editor.commit()
                }
            }
        }
        openComplexScreen(lab, ComplexScreenActivity.MODE_BLANK)
    },
)
