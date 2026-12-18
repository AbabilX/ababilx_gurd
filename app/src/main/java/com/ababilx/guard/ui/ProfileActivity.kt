package com.ababilx.guard.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Outline
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.ababilx.guard.R
import com.ababilx.guard.profile.ProfileRules
import com.ababilx.guard.profile.ProfileStore

/** Setup step 1: photo (optional), name (optional), age (required). */
class ProfileActivity : Activity() {

    private val ui by lazy { PageKit(this) }
    private val store by lazy { ProfileStore(this) }
    private val photo by lazy { ImageView(this) }
    private val name by lazy { field("Your name", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS) }
    private val age by lazy { field("Your age (required)", InputType.TYPE_CLASS_NUMBER) }
    private val next by lazy { TextView(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeChoice.ensure(this)
        window.protectContent()
        photo.apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundResource(R.drawable.pill)
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) = outline.setOval(0, 0, view.width, view.height)
            }
            clipToOutline = true
            contentDescription = "Profile photo, tap to choose"
            setOnClickListener { startActivityForResult(Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"), PICK) }
        }
        showPhoto()
        name.setText(store.name)
        if (store.age > 0) age.setText(store.age.toString())
        age.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = paintNext()
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
        })
        next.apply {
            gravity = Gravity.CENTER
            textSize = 16f
            fontVariationSettings = "'wght' 600"
            setOnClickListener { save() }
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(ui.brand())
            addView(ui.title("About you"))
            addView(ui.text("Stays on this phone. Only your age is required.", 13f, R.color.ink_soft), ui.gapAbove(4))
            addView(photo, LinearLayout.LayoutParams(ui.dp(104), ui.dp(104)).apply { topMargin = ui.dp(22); gravity = Gravity.CENTER_HORIZONTAL })
            addView(ui.text("Tap to add a photo", 12f, R.color.ink_soft).apply { gravity = Gravity.CENTER }, ui.gapAbove(8))
            addView(name, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(52)).apply { topMargin = ui.dp(22) })
            addView(age, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(52)).apply { topMargin = ui.dp(10) })
            addView(next, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(54)).apply { topMargin = ui.dp(24) })
        }
        val root = ScrollView(this).apply { setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(24)); addView(body) }
        setContentView(root)
        keepClearOfSystemBars(root)
        paintNext()
    }

    private fun field(hint: String, type: Int) = EditText(this).apply {
        this.hint = hint
        inputType = type
        isSingleLine = true
        textSize = 15f
        setTextColor(getColor(R.color.ink))
        setHintTextColor(getColor(R.color.ink_soft))
        setBackgroundResource(R.drawable.search_box)
        setPadding(ui.dp(16), 0, ui.dp(16), 0)
    }

    private fun paintNext() {
        val ok = ProfileRules.age(age.text.toString()) != null
        next.text = if (ok) "Next" else "Enter your age to continue"
        next.setBackgroundResource(if (ok) R.drawable.pill_on else R.drawable.pill)
        next.setTextColor(getColor(if (ok) R.color.on_accent else R.color.ink_soft))
    }

    private fun save() {
        val years = ProfileRules.age(age.text.toString()) ?: return toast("Age must be a number from 5 to 120")
        store.save(name.text.toString(), years)
        finish()
    }

    private fun showPhoto() {
        val bitmap = store.photo()
        if (bitmap != null) { photo.setImageBitmap(bitmap); photo.imageTintList = null; photo.setPadding(0, 0, 0, 0) } else {
            photo.setImageResource(R.drawable.ic_contacts)
            photo.imageTintList = getColorStateList(R.color.ink_soft)
            photo.setPadding(ui.dp(30), ui.dp(30), ui.dp(30), ui.dp(30))
        }
    }

    @Deprecated("Activity API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val uri = data?.data
        if (requestCode == PICK && resultCode == RESULT_OK && uri != null) {
            if (store.savePhoto(uri)) showPhoto() else toast("Could not use that picture")
        }
    }

    /** Back leaves the app: setup must be finished first. */
    @Deprecated("Activity API")
    override fun onBackPressed() { finishAffinity() }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private companion object { const val PICK = 7 }
}
