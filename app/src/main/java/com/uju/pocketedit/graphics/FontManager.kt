package com.uju.pocketedit.graphics

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class FontOption(
    val key: String,
    val displayName: String,
    val customPath: String? = null,
    val isImported: Boolean = false
)

object FontManager {

    private val cache = ConcurrentHashMap<String, Typeface>()

    val builtInFonts: List<FontOption> = listOf(
        FontOption("sans", "Sans Serif"),
        FontOption("sans_bold", "Sans Serif Bold"),
        FontOption("sans_italic", "Sans Serif Italic"),
        FontOption("sans_bold_italic", "Sans Serif Bold Italic"),
        FontOption("serif", "Serif"),
        FontOption("serif_bold", "Serif Bold"),
        FontOption("serif_italic", "Serif Italic"),
        FontOption("serif_bold_italic", "Serif Bold Italic"),
        FontOption("mono", "Monospace"),
        FontOption("mono_bold", "Monospace Bold"),
        FontOption("condensed", "Condensed"),
        FontOption("condensed_bold", "Condensed Bold"),
        FontOption("heavy", "Black / Heavy"),
        FontOption("light", "Light"),
        FontOption("casual", "Casual"),
        FontOption("cursive", "Cursive")
    )

    fun resolveDisplayName(key: String, customPath: String?): String {
        if (!customPath.isNullOrBlank()) {
            return File(customPath).nameWithoutExtension.ifBlank { "Custom Font" }
        }
        return builtInFonts.firstOrNull { it.key == key }?.displayName ?: "Sans Serif Bold"
    }

    fun resolveTypeface(fontKey: String, customFontPath: String?): Typeface {
        if (!customFontPath.isNullOrBlank()) {
            val cacheKey = "path:$customFontPath"
            cache[cacheKey]?.let { return it }
            val loaded = runCatching {
                val file = File(customFontPath)
                if (file.exists() && file.canRead() && file.length() > 0L) {
                    Typeface.createFromFile(file)
                } else {
                    null
                }
            }.getOrNull()
            if (loaded != null) {
                cache[cacheKey] = loaded
                return loaded
            }
        }

        val cacheKey = "builtin:$fontKey"
        cache[cacheKey]?.let { return it }
        val tf = when (fontKey) {
            "sans" -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            "sans_bold" -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            "sans_italic" -> Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            "sans_bold_italic" -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
            "serif" -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            "serif_bold" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            "serif_italic" -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            "serif_bold_italic" -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            "mono" -> Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            "mono_bold" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            "condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            "condensed_bold" -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
            "heavy" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
            "light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            "casual" -> Typeface.create("casual", Typeface.NORMAL)
            "cursive" -> Typeface.create("cursive", Typeface.NORMAL)
            else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        cache[cacheKey] = tf
        return tf
    }

    fun getAllFonts(context: Context): List<FontOption> {
        val result = mutableListOf<FontOption>()
        val seenNames = mutableSetOf<String>()

        val importedDir = File(context.filesDir, "fonts")
        if (importedDir.exists() && importedDir.isDirectory) {
            val files = importedDir.listFiles()
                ?.filter { isFontFile(it) }
                ?.sortedBy { it.name.lowercase() }
                .orEmpty()
            for (file in files) {
                seenNames.add(file.name.lowercase())
                result.add(
                    FontOption(
                        key = "custom:${file.name}",
                        displayName = file.nameWithoutExtension,
                        customPath = file.absolutePath,
                        isImported = true
                    )
                )
            }
        }

        // Optional scan of device /sdcard/Fonts folder (graceful on scoped storage)
        runCatching {
            val extDir = File("/storage/emulated/0/Fonts")
            if (extDir.exists() && extDir.isDirectory && extDir.canRead()) {
                val files = extDir.listFiles()
                    ?.filter { isFontFile(it) && !seenNames.contains(it.name.lowercase()) }
                    ?.sortedBy { it.name.lowercase() }
                    .orEmpty()
                for (file in files) {
                    result.add(
                        FontOption(
                            key = "ext:${file.name}",
                            displayName = file.nameWithoutExtension,
                            customPath = file.absolutePath,
                            isImported = false
                        )
                    )
                }
            }
        }

        result.addAll(builtInFonts)
        return result
    }

    fun importFontFromUri(context: Context, uri: Uri): Result<FontOption> = runCatching {
        val rawName = queryDisplayName(context, uri) ?: "custom_${System.currentTimeMillis()}.ttf"
        val cleanBase = rawName
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .trim()
            .ifBlank { "custom_${System.currentTimeMillis()}.ttf" }
        val fileName = if (cleanBase.lowercase().endsWith(".ttf") || cleanBase.lowercase().endsWith(".otf")) {
            cleanBase
        } else {
            "$cleanBase.ttf"
        }

        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val dest = File(dir, fileName)

        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Cannot open selected font file")

        if (!dest.exists() || dest.length() == 0L) {
            dest.delete()
            error("Font file is empty")
        }

        val testTypeface = runCatching { Typeface.createFromFile(dest) }.getOrNull()
        if (testTypeface == null) {
            dest.delete()
            error("Invalid .ttf / .otf font file")
        }

        cache["path:${dest.absolutePath}"] = testTypeface
        FontOption(
            key = "custom:${dest.name}",
            displayName = dest.nameWithoutExtension,
            customPath = dest.absolutePath,
            isImported = true
        )
    }

    fun deleteImportedFont(context: Context, option: FontOption): Boolean {
        val path = option.customPath ?: return false
        val importedDir = File(context.filesDir, "fonts").canonicalPath
        val target = File(path)
        return runCatching {
            if (target.canonicalPath.startsWith(importedDir) && target.exists()) {
                cache.remove("path:${target.absolutePath}")
                target.delete()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun isFontFile(file: File): Boolean {
        if (!file.isFile || !file.canRead() || file.length() <= 0L) return false
        val lower = file.name.lowercase()
        return lower.endsWith(".ttf") || lower.endsWith(".otf")
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }
}
