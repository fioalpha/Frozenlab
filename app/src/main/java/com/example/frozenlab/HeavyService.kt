package com.example.frozenlab

import androidx.tracing.trace
import java.io.File
import java.security.MessageDigest

/**
 * Serviço caro de construir, como um cliente de rede + banco + config + crypto montados juntos
 * (exercícios 6 e 12). Todo o custo está no construtor, que é justamente o anti-padrão.
 */
class HeavyService(dir: File) {

    var registrySize = 0
        private set

    init {
        trace("Lab:HeavyService.<init>") {
            registrySize = trace("Lab:HeavyService:registry") {
                // CPU em código do próprio app: monta um "registro" grande (adapters, rotas, mapeamentos...)
                val map = HashMap<String, Int>()
                for (i in 0 until 300_000) map["endpoint/$i/v${i % 5}"] = i
                map.size
            }
            trace("Lab:HeavyService:config") {
                // I/O: grava e relê um arquivo de config com fsync (thread state D)
                val file = File(dir, "heavy-config.bin")
                val chunk = ByteArray(1 shl 20)
                file.outputStream().use { out -> repeat(16) { out.write(chunk); out.fd.sync() } }
                file.inputStream().use { input -> while (input.read(chunk) > 0) Unit }
                file.delete()
            }
            trace("Lab:HeavyService:crypto") {
                // CPU: "aquece" crypto (ex.: chaves, certificados pinados)
                val md = MessageDigest.getInstance("SHA-256")
                val data = ByteArray(1 shl 20)
                repeat(40) { md.update(data) }
                md.digest()
            }
        }
    }
}

/**
 * Singleton com double-checked locking (o mesmo padrão que o `by lazy` usa por baixo).
 * reset() existe só para o lab poder repetir os casos sem reiniciar o processo.
 */
object HeavyServiceHolder {

    @Volatile
    private var instance: HeavyService? = null

    fun get(dir: File): HeavyService =
        instance ?: synchronized(this) {
            instance ?: HeavyService(dir).also { instance = it }
        }

    fun reset() {
        synchronized(this) { instance = null }
    }
}
