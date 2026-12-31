package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object UrlValidator {
    private val validIdRegex = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    private val validSlugRegex = Regex("^[a-z0-9_\\-]{1,60}$")

    fun isValidHttpsUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val trimmed = url.trim()
        if (trimmed.length > 2000) return false
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
    }

    fun sanitizeHttpsOrEmpty(url: String?): String {
        val trimmed = url?.trim().orEmpty()
        return if (isValidHttpsUrl(trimmed)) trimmed else ""
    }

    fun sanitizeDocId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { "item_${System.currentTimeMillis()}" }
    }

    fun isValidDocId(id: String): Boolean = validIdRegex.matches(id)

    fun sanitizeSlug(raw: String): String {
        return raw.trim().lowercase()
            .replace(Regex("[^a-z0-9_\\-]"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
            .take(60)
            .ifBlank { "category" }
    }

    fun isValidSlug(slug: String): Boolean = validSlugRegex.matches(slug)

    fun openExternalHttpsUrl(context: Context, rawUrl: String): Boolean {
        if (!isValidHttpsUrl(rawUrl)) {
            Toast.makeText(context, "Invalid or unsafe link.", Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl.trim())).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No browser found to open link.", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun shareTitle(context: Context, title: String, subtitle: String, url: String?) {
        val text = buildString {
            append(title)
            if (subtitle.isNotBlank()) append(" ($subtitle)")
            append("\nDiscovered on SECRET CINEMA")
            if (isValidHttpsUrl(url)) {
                append("\n")
                append(url!!.trim())
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Share $title").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
