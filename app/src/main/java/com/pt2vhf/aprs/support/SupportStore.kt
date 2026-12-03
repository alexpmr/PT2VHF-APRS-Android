package com.pt2vhf.aprs.support

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Estado contra retrocesso de versão e recuo entre tentativas. Tempos em segundos (UTC). */
data class SupportState(
    val maxVersion: Long = 0,
    val maxSha256: String = "",
    val fetchedAt: Long = 0,
    val blocked: Boolean = false,
    val blockedCode: String = "",
    val failures: Long = 0,
    val lastAttempt: Long = 0,
)

/**
 * Cache local da configuração assinada e estado (porta de `store.py` do Mesh Analyzer), em `files/support/` do app.
 *
 * `support.json` e `support.json.sig` guardam os bytes baixados, sem alteração, e são validados de novo (assinatura
 * incluída) toda vez que são lidos. Toda gravação é atômica: arquivo temporário na mesma pasta e troca de uma vez.
 * Um `state.json` ilegível vale como estado zerado, e com isso o cache deixa de ser aceito.
 */
class SupportStore(private val directory: File) {
    companion object {
        const val CONFIG_FILE = "support.json"
        const val SIGNATURE_FILE = "support.json.sig"
        const val STATE_FILE = "state.json"
        private const val MAX_FILE = 64 * 1024
        private val SHA256 = Regex("([0-9a-f]{64})?")
        private val CODE = Regex("[a-z_]{0,32}")
    }

    private fun read(name: String): ByteArray? = try {
        val file = File(directory, name)
        if (!file.isFile || file.length() > MAX_FILE) null else file.readBytes()
    } catch (e: IOException) {
        null
    }

    fun atomicWrite(name: String, data: ByteArray) {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("mkdirs")
        val temporary = File.createTempFile(".tmp-", ".part", directory)
        try {
            FileOutputStream(temporary).use { stream ->
                stream.write(data)
                stream.flush()
                try { stream.fd.sync() } catch (e: IOException) { /* melhor esforço */ }
            }
            Files.move(temporary.toPath(), File(directory, name).toPath(),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            temporary.delete()
        }
    }

    fun loadState(): SupportState {
        val raw = read(STATE_FILE) ?: return SupportState()
        return try {
            val m = StrictJson.parse(raw, MAX_FILE, maxInt = Long.MAX_VALUE)
            require(m.keys == setOf("max_version", "max_sha256", "fetched_at", "blocked", "blocked_code", "failures", "last_attempt"))
            val state = SupportState(
                maxVersion = m["max_version"] as Long, maxSha256 = m["max_sha256"] as String,
                fetchedAt = m["fetched_at"] as Long, blocked = m["blocked"] as Boolean,
                blockedCode = m["blocked_code"] as String, failures = m["failures"] as Long,
                lastAttempt = m["last_attempt"] as Long,
            )
            require(state.maxVersion >= 0 && state.failures >= 0 && SHA256.matches(state.maxSha256) && CODE.matches(state.blockedCode))
            state
        } catch (e: Exception) { // SupportSecurityException, ClassCastException, IllegalArgumentException
            SupportState()
        }
    }

    fun saveState(state: SupportState) {
        require(SHA256.matches(state.maxSha256) && CODE.matches(state.blockedCode))
        val json = "{\n \"max_version\": ${state.maxVersion},\n \"max_sha256\": \"${state.maxSha256}\",\n" +
            " \"fetched_at\": ${state.fetchedAt},\n \"blocked\": ${state.blocked},\n" +
            " \"blocked_code\": \"${state.blockedCode}\",\n \"failures\": ${state.failures},\n" +
            " \"last_attempt\": ${state.lastAttempt}\n}"
        atomicWrite(STATE_FILE, json.toByteArray())
    }

    fun loadCache(): Pair<ByteArray, ByteArray>? {
        val config = read(CONFIG_FILE) ?: return null
        val signature = read(SIGNATURE_FILE) ?: return null
        return config to signature
    }

    fun saveCache(config: ByteArray, signature: ByteArray) {
        atomicWrite(CONFIG_FILE, config)
        atomicWrite(SIGNATURE_FILE, signature)
    }

    fun clearCache() {
        File(directory, CONFIG_FILE).delete()
        File(directory, SIGNATURE_FILE).delete()
    }
}
