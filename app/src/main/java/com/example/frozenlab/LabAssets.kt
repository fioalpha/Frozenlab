package com.example.frozenlab

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.tracing.trace
import java.io.ByteArrayOutputStream
import kotlin.concurrent.thread
import kotlin.random.Random

/** Produto da "resposta do serviço" usada no exercício 5. */
data class Product(val id: Int, val name: String, val price: Double, val tags: List<String>)

/**
 * Dados de entrada pesados do lab, gerados uma vez em background:
 *  - [galleryPng]: PNG 1024x1024 que simula imagens vindas do disco ou da rede (exercício 4).
 *  - [jsonBody]: ~12 MB de JSON em UTF-8 que simula a resposta de um serviço (exercício 5).
 */
object LabAssets {

    @Volatile
    var galleryPng: ByteArray? = null
        private set

    @Volatile
    var jsonBody: ByteArray? = null
        private set

    fun prepare(activity: Activity, onReady: () -> Unit) {
        if (galleryPng != null && jsonBody != null) {
            onReady()
            return
        }
        thread(name = "Lab-Prepare") {
            galleryPng = trace("Lab:PrepareAssets") {
                val bmp = noiseBitmap(1024, 1024, shapes = 1_500)
                ByteArrayOutputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    bmp.recycle()
                    out.toByteArray()
                }
            }
            jsonBody = trace("Lab:PrepareJson") { buildJsonBody() }
            activity.runOnUiThread { onReady() }
        }
    }

    /** Bitmap com retângulos aleatórios: comprime mal, então decodificar custa de verdade. */
    fun noiseBitmap(w: Int, h: Int, shapes: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()
        repeat(shapes) {
            paint.color = Color.rgb(Random.nextInt(256), Random.nextInt(256), Random.nextInt(256))
            val x = Random.nextInt(w).toFloat()
            val y = Random.nextInt(h).toFloat()
            canvas.drawRect(x, y, x + Random.nextInt(8, w / 8), y + Random.nextInt(8, h / 8), paint)
        }
        return bmp
    }

    /** ~60 mil produtos, ~200 bytes cada (~12 MB). Ajuste COUNT se o aparelho for muito rápido ou muito fraco. */
    private fun buildJsonBody(): ByteArray {
        val count = 60_000
        val sb = StringBuilder(count * 210)
        sb.append('[')
        for (i in 0 until count) {
            if (i > 0) sb.append(',')
            sb.append("{\"id\":").append(i)
                .append(",\"name\":\"Produto ").append(i).append('"')
                .append(",\"price\":").append(Random.nextInt(100, 99_999) / 100.0)
                .append(",\"tags\":[\"tag").append(i % 7).append("\",\"cat").append(i % 13).append("\",\"promo\"]")
                .append(",\"description\":\"Descricao longa do produto ").append(i)
                .append(" para simular um payload realista vindo de um servico REST\"}")
        }
        sb.append(']')
        return sb.toString().toByteArray(Charsets.UTF_8)
    }
}
