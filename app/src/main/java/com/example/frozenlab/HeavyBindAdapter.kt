package com.example.frozenlab

import android.os.SystemClock
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.tracing.trace

/**
 * Adapter com bind caro de propósito (exercício 9).
 * O custo simula formatação pesada no onBindViewHolder (spans, datas, regex, decode de placeholder).
 */
class HeavyBindAdapter : RecyclerView.Adapter<HeavyBindAdapter.VH>() {

    var items: List<String> = emptyList()

    class VH(val text: TextView) : RecyclerView.ViewHolder(text)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        TextView(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 110)
            textSize = 11f
        }
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) = trace("Lab:RV:bind") {
        val end = SystemClock.uptimeMillis() + BIND_COST_MS
        var h = position
        while (SystemClock.uptimeMillis() < end) h = h * 31 + 7
        holder.text.text = items[position]
    }

    companion object {
        /** Ajuste se o aparelho for muito rápido ou lento: ~30 itens visíveis x 25 ms ≈ 750 ms. */
        const val BIND_COST_MS = 25L
    }
}
