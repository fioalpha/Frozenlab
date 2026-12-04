package com.example.frozenlab.cases

import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

private val sharedLock = Any()

/**
 * Exercício 3 — Quem acordou o main thread?
 *
 * Uma thread de background entra num synchronized e faz um trabalho lento (simula rede ou disco)
 * segurando o lock. 50 ms depois, o main thread precisa do mesmo lock.
 *
 * No trace:
 *  - Main thread: "Lock contention on a monitor lock (owner tid: N)" + Sleeping (S) por quase 1 s.
 *  - Clique no fim do Sleeping: o Waker é a thread Lab-Owner, no instante em que sai do synchronized.
 *  - Lab-Owner: Lab:OwnerHoldsLock mostra o que ela fazia segurando o lock.
 */
fun ex03QuemAcordou(lab: FrozenLabActivity) = listOf(
    LabCase("3 · Lock contention") {
        thread(name = "Lab-Owner") {
            synchronized(sharedLock) {
                trace("Lab:OwnerHoldsLock") { Thread.sleep(1_000) }
            }
        }
        lab.status.postDelayed({
            trace("Lab:MainWantsLock") {
                synchronized(sharedLock) { lab.status.text = "Lock obtido" }
            }
        }, 50)
    },
)
