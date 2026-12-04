package com.example.frozenlab.cases

import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import com.example.frozenlab.LeakNode
import com.example.frozenlab.LeakyCache
import kotlin.concurrent.thread

/**
 * Exercício 7 — Heap no limite.
 *
 * Um "cache" singleton que só cresce (leak) enche o heap com milhões de objetos pequenos até a fração
 * pedida de Runtime.maxMemory(). Depois o main thread faz uma rajada de alocações comuns e de vida curta.
 *
 * No trace:
 *  - Lab-LeakFiller: Lab:HeapLimit:fill (alguns segundos, em background — ainda não é frozen).
 *  - HeapTaskDaemon: GCs cada vez mais longos (cada GC percorre milhões de objetos vivos).
 *  - Main thread: Lab:HeapLimit:mainAlloc com "GC: Wait For Completion" dentro = alocação esperando o GC.
 *  - Logcat: procure "WaitForGcToComplete" e "Waiting for a blocking GC".
 *
 * Cuidado: em aparelhos com heap pequeno pode dar OutOfMemoryError. Use "liberar" entre as tentativas,
 * ou troque 0.80 por 0.70.
 */
fun ex07Heap(lab: FrozenLabActivity) = listOf(
    LabCase("7 · Heap no limite (milhões de objetos vivos)") {
        fillHeapThenAllocate(lab, fraction = 0.80, section = "Lab:HeapLimit:fill")
    },
    LabCase("7 · Liberar o cache") {
        trace("Lab:HeapLimit:release") {
            LeakyCache.chunks.clear()
            lab.status.text = "Cache liberado"
        }
    },
)

/** Enche o LeakyCache até [fraction] do heap e depois aloca no main thread. */
internal fun fillHeapThenAllocate(lab: FrozenLabActivity, fraction: Double, section: String) {
    lab.status.text = "Enchendo o heap em background..."
    thread(name = "Lab-LeakFiller") {
        val rt = Runtime.getRuntime()
        val target = (rt.maxMemory() * fraction).toLong()
        trace(section) {
            var id = 0
            while (rt.totalMemory() - rt.freeMemory() < target) {
                val chunk = arrayOfNulls<Any>(10_000)
                var prev: LeakNode? = null
                for (i in chunk.indices) {
                    prev = LeakNode(id++, prev)
                    chunk[i] = prev
                }
                LeakyCache.chunks += chunk
            }
        }
        lab.runOnUiThread {
            trace("Lab:HeapLimit:mainAlloc") {
                var keep = 0
                repeat(300_000) { i ->
                    val tmp = "item-$i".toByteArray() // alocação "inocente" de vida curta
                    keep += tmp.size
                }
                val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
                lab.status.text = "Heap em $usedMb MB de ${rt.maxMemory() / (1024 * 1024)} MB ($keep)"
            }
        }
    }
}
