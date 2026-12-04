package com.example.frozenlab.cases

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Process
import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabAssets
import com.example.frozenlab.LabCase
import kotlin.concurrent.thread

/**
 * Exercício 4 — Solução.
 *
 *  - Editar foto: o mesmo editPhoto() numa thread de background; só o resultado volta para a UI.
 *  - Galeria: decodifica em background, com inSampleSize = 4 (direto em 256x256, perto do tamanho exibido)
 *    e Bitmap.Config.HARDWARE (API 26+), em que os pixels já ficam na GPU: sem "Upload ... Texture"
 *    no RenderThread.
 *
 * Compare com o exercício: main thread livre, Actual Timeline verde e memória de pixels ~16x menor.
 * Em produção, Coil ou Glide fazem isso por você (tamanho do alvo, cache e background).
 */
fun ex04Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("4 · solução · editar bitmap em background") {
        lab.status.text = "Editando em background..."
        thread(name = "Lab-Editor") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            val (scaled, kb) = trace("Lab:BigEdit:background") { editPhoto() }
            lab.runOnUiThread {
                lab.image.setImageBitmap(scaled)
                lab.status.text = "Edição pronta em background (JPEG $kb KB)"
            }
        }
    },
    LabCase("4 · solução · galeria em background, no tamanho certo") {
        val png = LabAssets.galleryPng
        if (png == null) {
            lab.status.text = "Ainda preparando imagens..."
        } else {
            lab.status.text = "Carregando em background..."
            thread(name = "Lab-Decoder") {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = 4
                    if (Build.VERSION.SDK_INT >= 26) inPreferredConfig = Bitmap.Config.HARDWARE
                }
                val bitmaps = trace("Lab:ManyFixed:decodeAll") {
                    List(24) { BitmapFactory.decodeByteArray(png, 0, png.size, opts) }
                }
                lab.runOnUiThread {
                    trace("Lab:ManyFixed:show") { lab.showGallery(bitmaps) }
                    lab.status.text = "Galeria carregada em background"
                }
            }
        }
    },
)
