package com.example.frozenlab.cases

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabAssets
import com.example.frozenlab.LabCase
import java.io.ByteArrayOutputStream
import kotlin.random.Random

/**
 * Exercício 4 — Bitmaps: main thread ou RenderThread?
 *
 *  - Bitmap gigante: "Upload 4096x4096 Texture" dentro de DrawFrames no RenderThread; o main thread
 *    fica esperando o sync. Em aparelho rápido pode dar só slow frame: teste num aparelho fraco.
 *  - Editar bitmap grande: Lab:BigEdit com 5 filhos (create, getPixels, pixels, scale, compress), quase tudo
 *    Running. O IntArray de 12 M pixels (~48 MB) vai para o heap Java: veja o GC no HeapTaskDaemon.
 *  - Galeria: 24 imagens 1024x1024 decodificadas no main thread para exibir em 150x150 px.
 *    24 slices Lab:Many:decode e, no DrawFrames seguinte, vários "Upload 1024x1024 Texture" no mesmo frame.
 *
 * Pergunta: em cada caso, o tempo está no main thread ou no RenderThread? Quanto de memória a galeria usa?
 */
fun ex04Bitmaps(lab: FrozenLabActivity) = listOf(
    LabCase("4 · Bitmap gigante (RenderThread)") {
        trace("Lab:Bitmap") {
            val bmp = Bitmap.createBitmap(4096, 4096, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.rgb(Random.nextInt(256), Random.nextInt(256), Random.nextInt(256)))
            lab.image.setImageBitmap(bmp)
            lab.status.text = "Bitmap enviado"
        }
    },
    LabCase("4 · Editar bitmap grande no main thread") {
        trace("Lab:BigEdit") {
            val (scaled, kb) = editPhoto()
            lab.image.setImageBitmap(scaled)
            lab.status.text = "Edição pronta (JPEG $kb KB)"
        }
    },
    LabCase("4 · Galeria: vários bitmaps no main thread") {
        trace("Lab:ManyFrozen") {
            val png = LabAssets.galleryPng
            if (png == null) {
                lab.status.text = "Ainda preparando imagens..."
            } else {
                val bitmaps = List(24) { i ->
                    trace("Lab:Many:decode $i") { BitmapFactory.decodeByteArray(png, 0, png.size) }
                }
                lab.showGallery(bitmaps)
                lab.status.text = "Galeria carregada no main thread"
            }
        }
    },
)

/**
 * "Editar foto": cria uma imagem 4000x3000, aplica tons de cinza pixel a pixel, reduz e comprime em JPEG.
 * Devolve o bitmap reduzido e o tamanho do JPEG em KB.
 */
internal fun editPhoto(): Pair<Bitmap, Int> {
    val w = 4000
    val h = 3000
    val src = trace("Lab:BigEdit:create") { LabAssets.noiseBitmap(w, h, shapes = 3_000) }
    val pixels = trace("Lab:BigEdit:getPixels") {
        IntArray(w * h).also { src.getPixels(it, 0, w, 0, 0, w, h) }
    }
    trace("Lab:BigEdit:pixels") {
        for (i in pixels.indices) {
            val c = pixels[i]
            val g = ((c shr 16 and 0xFF) * 30 + (c shr 8 and 0xFF) * 59 + (c and 0xFF) * 11) / 100
            pixels[i] = (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
        src.setPixels(pixels, 0, w, 0, 0, w, h)
    }
    val scaled = trace("Lab:BigEdit:scale") { Bitmap.createScaledBitmap(src, 2000, 1500, true) }
    val jpegBytes = trace("Lab:BigEdit:compress") {
        ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.size()
        }
    }
    src.recycle()
    return scaled to jpegBytes / 1024
}
