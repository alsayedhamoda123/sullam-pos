package com.sullam.sullumpos.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.net.URLEncoder

object ShareUtils {
    fun shareText(context: Context, text: String, title: String = "مشاركة") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّر فتح قائمة المشاركة", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsAppMessage(context: Context, phone: String?, message: String) {
        val cleanPhone = phone?.let { MoneyUtils.toWesternDigits(it).replace(Regex("[^0-9+]"), "") }.orEmpty()
        val normalizedPhone = when {
            cleanPhone.startsWith("+") -> cleanPhone.substring(1)
            cleanPhone.startsWith("00") -> cleanPhone.substring(2)
            cleanPhone.startsWith("01") && cleanPhone.length == 11 -> "20${cleanPhone.substring(1)}"
            else -> cleanPhone
        }
        val encodedMsg = try {
            URLEncoder.encode(message, "UTF-8")
        } catch (_: Exception) {
            message
        }
        val url = if (normalizedPhone.isNotEmpty()) {
            "https://api.whatsapp.com/send?phone=$normalizedPhone&text=$encodedMsg"
        } else {
            "https://api.whatsapp.com/send?text=$encodedMsg"
        }
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        try {
            context.startActivity(waIntent)
        } catch (_: Exception) {
            // Fallback to system share sheet if WhatsApp isn't installed
            shareText(context, message, "مشاركة عبر تطبيق آخر")
        }
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = MoneyUtils.toWesternDigits(phone).replace(Regex("[^0-9+]"), "")
        if (clean.isEmpty()) {
            Toast.makeText(context, "مفيش رقم تليفون مسجل", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّر فتح الاتصال", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String = "مشاركة الملف") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّر مشاركة الملف", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareFileToWhatsApp(context: Context, file: File, mimeType: String, caption: String = "") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption.isNotEmpty()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(waIntent)
        } catch (_: Exception) {
            shareFile(context, file, mimeType, "مشاركة عبر تطبيق آخر")
        }
    }
}
