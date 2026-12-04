package com.example.frozenlab.cases

import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import java.io.File

/**
 * Exercício 2 — Trabalho ou espera?
 *
 * Três frozen frames com a mesma duração (~1 s) e causas diferentes, todos no main thread.
 * Pergunta: só pelo thread state do main thread, qual é CPU e quais são espera? Espera pelo quê?
 *
 *  - CPU: thread state Running o tempo todo dentro de Lab:CPU.
 *  - I/O: Running alternando com Uninterruptible Sleep (D), com io_wait e blocked_function.
 *  - Binder: Sleeping (S) em vários "binder transaction"; siga o flow até o system_server.
 *    (No mundo real costuma ser UMA transação longa; aqui são muitas curtas somando ~1 s.)
 */
fun ex02TrabalhoOuEspera(lab: FrozenLabActivity) = listOf(
    LabCase("2 · CPU no main thread") {
        trace("Lab:CPU") { lab.status.text = cpuWork() }
    },
    LabCase("2 · I/O no main thread") {
        trace("Lab:IO") { lab.status.text = diskWork(lab.filesDir) }
    },
    LabCase("2 · Binder síncrono no main thread") {
        trace("Lab:Binder") { lab.status.text = binderWork(lab) }
    },
)

/** ~1,2 s de CPU pura. */
internal fun cpuWork(): String {
    val end = SystemClock.uptimeMillis() + 1_200
    var x = 0.0
    while (SystemClock.uptimeMillis() < end) x += Math.sqrt(x + 1)
    return "CPU pronto (${x.toInt() % 10})"
}

/** Grava 64 MB com fsync a cada 1 MB: força ida ao disco. */
internal fun diskWork(dir: File): String {
    val file = File(dir, "lab.bin")
    val chunk = ByteArray(1 shl 20)
    file.outputStream().use { out ->
        repeat(64) {
            out.write(chunk)
            out.fd.sync()
        }
    }
    file.delete()
    return "I/O pronto"
}

/** ~1 s de chamadas binder ao PackageManager. */
internal fun binderWork(context: Context): String {
    val end = SystemClock.uptimeMillis() + 1_000
    var calls = 0
    while (SystemClock.uptimeMillis() < end) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_ACTIVITIES)
        calls++
    }
    return "Binder pronto ($calls chamadas)"
}
