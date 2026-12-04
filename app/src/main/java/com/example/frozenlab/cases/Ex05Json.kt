package com.example.frozenlab.cases

import androidx.tracing.trace
import com.example.frozenlab.FrozenLabActivity
import com.example.frozenlab.LabAssets
import com.example.frozenlab.LabCase
import com.example.frozenlab.Product
import org.json.JSONArray

/**
 * Exercício 5 — Resposta grande de serviço (JSON de ~12 MB) tratada no main thread.
 *
 * O jeito "ingênuo", em 3 etapas com slice próprio:
 *  1. bodyString: equivale a response.body.string(), uma String de ~12 MB de uma vez.
 *  2. parseTree: JSONArray monta a árvore inteira (JSONObject, HashMap, Strings), 5–10x o tamanho do JSON.
 *  3. mapModels: copia a árvore para data classes, alocando tudo de novo.
 *
 * Ligue na captura: atrace "dalvik" e linux.process_stats com proc_stats_poll_ms (já estão em
 * perfetto/frozenlab.pbtx).
 *
 * No trace: main thread Running na maior parte; "GC: Wait For Completion" quando o heap encosta no
 * limite; HeapTaskDaemon em rajada; counter mem.rss.anon subindo em degrau.
 * Pergunta: qual das 3 etapas pesa mais, e quanto o RSS sobe?
 */
fun ex05Json(lab: FrozenLabActivity) = listOf(
    LabCase("5 · JSON grande no main thread") {
        trace("Lab:Json") {
            val body = LabAssets.jsonBody
            if (body == null) {
                lab.status.text = "Ainda preparando JSON..."
            } else {
                val text = trace("Lab:Json:bodyString") { String(body, Charsets.UTF_8) }
                val tree = trace("Lab:Json:parseTree") { JSONArray(text) }
                val products = trace("Lab:Json:mapModels") {
                    List(tree.length()) { i ->
                        val o = tree.getJSONObject(i)
                        val tagsJson = o.getJSONArray("tags")
                        Product(
                            id = o.getInt("id"),
                            name = o.getString("name"),
                            price = o.getDouble("price"),
                            tags = List(tagsJson.length()) { t -> tagsJson.getString(t) },
                        )
                    }
                }
                lab.status.text = "JSON no main: ${products.size} produtos"
            }
        }
    },
)
