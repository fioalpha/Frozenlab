package com.example.frozenlab

import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Tela única do FrozenLab: um botão por caso, mais as áreas que alguns exercícios usam
 * (imagem, galeria e lista).
 *
 * Cada exercício vive em `cases/` e entra no app por uma linha em [LabCases]. Cada tag do git
 * adiciona um exercício (exNN-...) ou a sua solução (exNN-solucao).
 *
 * No Perfetto, os slices "Lab:*" marcam onde cada caso começa.
 */
class FrozenLabActivity : Activity() {

    lateinit var status: TextView
        private set
    lateinit var image: ImageView
        private set
    lateinit var gallery: GridLayout
        private set

    /** Adapter da lista usada no exercício 9. */
    val rvAdapter = HeavyBindAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            text = "Preparando dados do lab..."
            textSize = 18f
        }
        image = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(600, 600)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        gallery = GridLayout(this).apply { columnCount = 6 }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(status)
            LabCases.all(this@FrozenLabActivity).forEach { case ->
                addView(Button(context).apply {
                    text = case.label
                    isAllCaps = false
                    setOnClickListener { case.action() }
                })
            }
            addView(image)
            addView(gallery)
            addView(RecyclerView(context).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 600)
                layoutManager = GridLayoutManager(context, 5)
                adapter = rvAdapter
            })
        }
        setContentView(ScrollView(this).apply { addView(root) })

        // Dados pesados (PNG da galeria, JSON do serviço) são gerados em background,
        // para não contaminar os casos.
        LabAssets.prepare(this) { status.text = "Pronto" }
    }

    /** Mostra bitmaps na galeria em 150x150 px (exercício 4). */
    fun showGallery(bitmaps: List<Bitmap>) {
        gallery.removeAllViews()
        bitmaps.forEach { bmp ->
            gallery.addView(ImageView(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 150
                    height = 150
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageBitmap(bmp)
            })
        }
    }
}
