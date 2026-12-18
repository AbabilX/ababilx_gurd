package com.ababilx.guard.adb

import android.content.Context
import org.conscrypt.Conscrypt
import java.security.Security

/** Pairs with this phone's Wireless debugging, connects, runs the one grant command, disconnects. */
object SelfGrant {

    sealed class Result {
        object Done : Result()
        data class Failed(val why: String) : Result()
    }

    private const val CONNECT_TIMEOUT_MS = 10_000L
    private const val READ_TIMEOUT_MS = 15_000L

    fun run(context: Context, pairingPort: Int, code: String): Result {
        val command = SelfGrantRules.commandOrNull(context.packageName) ?: return Result.Failed("Unexpected app name")
        // Pairing uses TLS 1.3 key export, which Android's built-in TLS does not offer to apps.
        if (Security.getProvider("Conscrypt") == null) Security.insertProviderAt(Conscrypt.newProvider(), 1)
        val adb = GuardAdb.get(context)
        return try {
            if (!adb.pair("127.0.0.1", pairingPort, code)) return Result.Failed("Pairing was refused. Check the code.")
            if (!adb.connectTls(context, CONNECT_TIMEOUT_MS)) return Result.Failed("Paired, but could not connect. Keep Wireless debugging on and try again.")
            val output = readAll(adb, command)
            if (SelfGrantRules.succeeded(output)) Result.Done else Result.Failed("Android refused the grant: ${output.take(120)}")
        } catch (e: Exception) {
            Result.Failed(e.message ?: e.javaClass.simpleName)
        } finally {
            runCatching { adb.disconnect() }
        }
    }

    /** Runs [command] and reads what it prints, giving up after a few seconds. */
    private fun readAll(adb: GuardAdb, command: String): String {
        val stream = adb.openStream("shell:$command")
        val out = StringBuilder()
        val buffer = ByteArray(1024)
        val until = System.currentTimeMillis() + READ_TIMEOUT_MS
        stream.use {
            val input = it.openInputStream()
            while (System.currentTimeMillis() < until) {
                val n = runCatching { input.read(buffer) }.getOrDefault(-1)
                if (n < 0) break
                out.append(String(buffer, 0, n))
                if (SelfGrantRules.succeeded(out.toString())) break
            }
        }
        return out.toString()
    }
}
