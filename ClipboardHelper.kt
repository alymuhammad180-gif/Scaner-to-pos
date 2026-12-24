package com.kedailampung.floatscan

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast

object ClipboardHelper {
    fun copy(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Barcode", text))
        Toast.makeText(context, "Tersalin: $text", Toast.LENGTH_SHORT).show()
    }
}
