package com.ababilx.guard.ui

import com.ababilx.guard.R
import com.ababilx.guard.log.Category

/** The Hugeicons line icon for each kind of data. */
object CategoryIcons {
    fun of(category: Category): Int = when (category) {
        Category.LOCATION -> R.drawable.ic_location
        Category.MICROPHONE -> R.drawable.ic_mic
        Category.CAMERA -> R.drawable.ic_camera
        Category.CONTACTS -> R.drawable.ic_contacts
        Category.SMS -> R.drawable.ic_sms
        Category.CALL_LOG -> R.drawable.ic_call_log
        Category.CLIPBOARD -> R.drawable.ic_clipboard
        Category.NOTIFICATIONS -> R.drawable.ic_notification
    }
}
