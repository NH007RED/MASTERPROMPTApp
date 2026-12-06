package com.nh.typemotion.engine

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.nh.typemotion.model.CustomFontInfo
import com.nh.typemotion.model.Project
import java.io.File
import java.util.UUID

class FontManager(private val context: Context) {

    private val fontsDir = File(context.filesDir, "fonts").apply { mkdirs() }
    private val cache = mutableMapOf<String, Typeface>()

    fun resolveTypeface(
        fontId: String,
        fontFilePath: String?,
        isBold: Boolean,
        isItalic: Boolean
    ): Typeface {
        val style = when {
            isBold && isItalic -> Typeface.BOLD_ITALIC
            isBold -> Typeface.BOLD
            isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        if (!fontFilePath.isNullOrBlank()) {
            val file = File(fontFilePath)
            if (file.exists() && file.canRead()) {
                val cached = cache[fontFilePath] ?: runCatching {
                    Typeface.createFromFile(file)
                }.getOrNull()?.also { cache[fontFilePath] = it }
                if (cached != null) {
                    return Typeface.create(cached, style)
                }
            }
        }
        val base = when (fontId) {
            "serif_classic" -> Typeface.SERIF
            "mono_tech" -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
        return Typeface.create(base, style)
    }

    fun importFontFromUri(uri: Uri): Result<CustomFontInfo> {
        return runCatching {
            val originalName = queryDisplayName(uri) ?: "CustomFont_${System.currentTimeMillis()}.ttf"
            val lower = originalName.lowercase()
            if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
                error("Only TTF and OTF font files are supported.")
            }
            val id = "font_${UUID.randomUUID()}"
            val ext = if (lower.endsWith(".otf")) "otf" else "ttf"
            val destFile = File(fontsDir, "$id.$ext")

            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to read selected font file.")

            // Validate font can be loaded by Android Skia/FreeType
            val tf = runCatching { Typeface.createFromFile(destFile) }.getOrNull()
            if (tf == null || destFile.length() < 128L) {
                destFile.delete()
                error("Invalid or corrupted font file.")
            }
            cache[destFile.absolutePath] = tf

            val cleanName = originalName.substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .ifBlank { "Imported Font" }

            CustomFontInfo(
                id = id,
                displayName = cleanName,
                familyName = cleanName,
                filePath = destFile.absolutePath,
                isSystemBuiltIn = false,
                licenseNote = "User imported font — verify redistribution rights before commercial distribution."
            )
        }
    }

    fun findMissingFonts(project: Project): List<String> {
        val missing = mutableListOf<String>()
        for (layer in project.layers) {
            val path = layer.textProps?.fontFilePath
            if (!path.isNullOrBlank() && !File(path).exists()) {
                missing.add(layer.textProps.fontFamilyName)
            }
        }
        return missing.distinct()
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        return uri.lastPathSegment
    }
}
