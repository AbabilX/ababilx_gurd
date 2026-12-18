package com.ababilx.guard.lock

import android.content.Context
import android.util.Base64

/** Keeps the PIN's salted hash and the wrong-try counter. The PIN itself is never saved. */
class PinStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("eye_lock", Context.MODE_PRIVATE)

    fun hasPin(): Boolean = prefs.contains(HASH)

    fun setPin(pin: String) {
        require(PinPolicy.isValidPin(pin))
        val salt = PinHash.newSalt()
        prefs.edit()
            .putString(SALT, encode(salt))
            .putString(HASH, encode(PinHash.hash(pin, salt)))
            .putInt(MISSES, 0)
            .putLong(LOCKED_UNTIL, 0)
            .apply()
    }

    /** Milliseconds left before another try is allowed; 0 = try now. */
    fun waitLeft(nowMillis: Long): Long = (prefs.getLong(LOCKED_UNTIL, 0) - nowMillis).coerceAtLeast(0)

    /** Checks a PIN. Wrong tries are counted and slow down the next one. */
    fun check(pin: String, nowMillis: Long): Boolean {
        if (waitLeft(nowMillis) > 0) return false
        val salt = decode(prefs.getString(SALT, null)) ?: return false
        val hash = decode(prefs.getString(HASH, null)) ?: return false
        if (PinPolicy.isValidPin(pin) && PinHash.matches(pin, salt, hash)) {
            prefs.edit().putInt(MISSES, 0).putLong(LOCKED_UNTIL, 0).apply()
            return true
        }
        val misses = prefs.getInt(MISSES, 0) + 1
        prefs.edit()
            .putInt(MISSES, misses)
            .putLong(LOCKED_UNTIL, nowMillis + PinPolicy.lockoutMillis(misses))
            .apply()
        return false
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(text: String?) = text?.let { Base64.decode(it, Base64.NO_WRAP) }

    private companion object {
        const val SALT = "salt"
        const val HASH = "hash"
        const val MISSES = "misses"
        const val LOCKED_UNTIL = "locked_until"
    }
}

/** Unlocked for this app process only; leaving the app for 30 s locks it again. */
object Session {
    private const val RELOCK_AFTER_MS = 30_000L
    private var unlocked = false
    private var leftAt = 0L

    fun unlock() { unlocked = true }

    fun onLeave(nowMillis: Long) { leftAt = nowMillis }

    fun isUnlocked(nowMillis: Long): Boolean {
        if (unlocked && leftAt > 0 && nowMillis - leftAt > RELOCK_AFTER_MS) unlocked = false
        leftAt = 0
        return unlocked
    }
}
