package com.example.frozenlab.cases

import android.os.Process
import android.util.JsonReader
import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabAssets
import com.example.frozenlab.LabCase
import com.example.frozenlab.Product
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import kotlin.concurrent.thread

/**
 * Exercício 5 — Solução: o mesmo JSON, em streaming e em background.
 *
 *  - Thread com prioridade BACKGROUND (não disputa CPU de igual para igual com a UI).
 *  - JsonReader lendo direto do stream de bytes: sem String gigante, sem árvore intermediária.
 *  - Ignora o campo "description", que a tela não usa.
 *  - Só o resultado final vai para o main thread.
 *
 * Em produção: Moshi ou kotlinx.serialization lendo o BufferedSource/InputStream do OkHttp, com adapters
 * gerados em compilação, e paginação no serviço.
 * No trace: Lab:JsonStream:parse na thread Lab-JsonStream, main thread livre, RSS subindo bem menos.
 */
fun ex05Solucao(lab: FrozenLabActivity) = listOf(
    LabCase("5 · solução · JSON em streaming e background") {
        val body = LabAssets.jsonBody
        if (body == null) {
            lab.status.text = "Ainda preparando JSON..."
        } else {
            lab.status.text = "Parse em streaming..."
            thread(name = "Lab-JsonStream") {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
                val products = trace("Lab:JsonStream:parse") {
                    JsonReader(InputStreamReader(ByteArrayInputStream(body), Charsets.UTF_8)).use { reader ->
                        val list = ArrayList<Product>()
                        reader.beginArray()
                        while (reader.hasNext()) list += readProduct(reader)
                        reader.endArray()
                        list
                    }
                }
                lab.runOnUiThread {
                    trace("Lab:JsonStream:show") { lab.status.text = "JSON em streaming: ${products.size} produtos" }
                }
            }
        }
    },
)

private fun readProduct(reader: JsonReader): Product {
    var id = 0
    var name = ""
    var price = 0.0
    val tags = ArrayList<String>(3)
    reader.beginObject()
    while (reader.hasNext()) {
        when (reader.nextName()) {
            "id" -> id = reader.nextInt()
            "name" -> name = reader.nextString()
            "price" -> price = reader.nextDouble()
            "tags" -> {
                reader.beginArray()
                while (reader.hasNext()) tags += reader.nextString()
                reader.endArray()
            }
            else -> reader.skipValue()
        }
    }
    reader.endObject()
    return Product(id, name, price, tags)
}
