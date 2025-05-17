package com.jmiranda.td_app.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * Función para copiar texto al portapapeles
 */
fun copyToClipboard(context: Context, text: String): Boolean {
    return try {
        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboardManager != null) {
            val clipData = ClipData.newPlainText("Dirección", text)
            clipboardManager.setPrimaryClip(clipData)
            true
        } else {
            false
        }
    } catch (e: Exception) {
        false
    }
}