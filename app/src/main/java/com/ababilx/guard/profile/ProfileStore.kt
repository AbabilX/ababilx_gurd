package com.ababilx.guard.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import com.ababilx.guard.lock.PinStore
import com.ababilx.guard.perms.PermChecks
import java.io.File

/** Name, age and photo, kept only on this phone (private app storage). */
class ProfileStore(context: Context) {

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("guard_profile", Context.MODE_PRIVATE)
    private val photo = File(app.filesDir, "profile.jpg")

    val name: String get() = prefs.getString("name", "").orEmpty()
    val age: Int get() = prefs.getInt("age", 0)

    fun isDone(): Boolean = age > 0

    fun save(name: String, age: Int) {
        prefs.edit().putString("name", ProfileRules.name(name)).putInt("age", age).apply()
    }

    /** Copies the picked picture in, shrunk to at most 512px, so the original stays untouched. */
    fun savePhoto(uri: Uri): Boolean = runCatching {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver, uri)) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_PX) {
                val scale = MAX_PX.toFloat() / longest
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        true
    }.getOrDefault(false)

    fun photo(): Bitmap? = if (photo.exists()) BitmapFactory.decodeFile(photo.path) else null

    private companion object { const val MAX_PX = 512 }
}

/** Setup is finished when there is a profile (with age), a PIN, and every permission. */
object SetupGate {
    fun done(context: Context): Boolean =
        ProfileStore(context).isDone() && PinStore(context).hasPin() && PermChecks.allGranted(context)
}
