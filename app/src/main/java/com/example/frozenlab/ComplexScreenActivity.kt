package com.example.frozenlab

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.tracing.trace

/**
 * Tela aberta pelos exercícios 8 (DEEP e FLAT) e 10 (BLANK).
 */
class ComplexScreenActivity : Activity() {

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_DEEP = "deep"
        const val MODE_FLAT = "flat"
        const val MODE_BLANK = "blank"

        /** 2^8 = 256 folhas. Suba para 9 se o aparelho for rápido; desça para 7 se demorar demais. */
        const val DEPTH = 8
    }

    private var leafId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_DEEP
        val content = trace("Lab:Screen:build:$mode") {
            when (mode) {
                MODE_DEEP -> deepWeighted(DEPTH, vertical = true)
                MODE_FLAT -> flatGrid(1 shl DEPTH)
                else -> TextView(this).apply {
                    text = "Tela vazia do exercício 10. Volte para o lab."
                    textSize = 18f
                    setPadding(48, 96, 48, 48)
                }
            }
        }
        setContentView(content)
    }

    /** Anti-padrão: weight + wrap_content aninhado. Cada nível força duas medições dos filhos. */
    private fun deepWeighted(depth: Int, vertical: Boolean): View {
        if (depth == 0) return leaf()
        return LinearLayout(this).apply {
            orientation = if (vertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            repeat(2) {
                val lp = if (vertical) {
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                } else {
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                }
                addView(deepWeighted(depth - 1, !vertical), lp)
            }
        }
    }

    /** Correção: hierarquia rasa, sem weight. Em produção: ConstraintLayout ou Compose com layout plano. */
    private fun flatGrid(count: Int): View = GridLayout(this).apply {
        columnCount = 16
        repeat(count) { addView(leaf()) }
    }

    private fun leaf() = TextView(this).apply {
        text = "Item ${leafId++}"
        textSize = 8f
    }
}
