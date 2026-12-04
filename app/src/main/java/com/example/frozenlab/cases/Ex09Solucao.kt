package com.example.frozenlab.cases

import androidx.recyclerview.widget.DiffUtil
import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

/**
 * Exercício 9 — Solução: diff calculado em background e despachado no main thread.
 *
 * Só o item que mudou é religado. Em produção, ListAdapter/AsyncListDiffer fazem isso por você,
 * e o trabalho pesado do bind (spans, datas) é pré-calculado fora do main thread.
 * No trace: Lab:RV:diff na thread Lab-Diff, poucos Lab:RV:bind, Actual Timeline verde.
 */
fun ex09Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("9 · solução · Lista com DiffUtil em background") {
        val old = lab.rvAdapter.items
        val new = nextListItems()
        thread(name = "Lab-Diff") {
            val diff = trace("Lab:RV:diff") {
                DiffUtil.calculateDiff(object : DiffUtil.Callback() {
                    override fun getOldListSize() = old.size
                    override fun getNewListSize() = new.size
                    override fun areItemsTheSame(oldPos: Int, newPos: Int) = oldPos == newPos // id = posição
                    override fun areContentsTheSame(oldPos: Int, newPos: Int) = old[oldPos] == new[newPos]
                })
            }
            lab.runOnUiThread {
                trace("Lab:RV:dispatch") {
                    lab.rvAdapter.items = new
                    diff.dispatchUpdatesTo(lab.rvAdapter)
                }
            }
        }
    },
)
