package com.uju.pocketedit.model

import android.graphics.Bitmap
import java.util.UUID

enum class LayerBlendMode(val label: String) {
    NORMAL("Normal"),
    ADD("Add"),
    MULTIPLY("Multiply"),
    REPLACE("Replace")
}

enum class TitleAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class TailSide(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
    NONE("None")
}

enum class BalloonStyle(val label: String) {
    SPEECH("Speech"),
    THOUGHT("Thought"),
    WHISPER("Whisper"),
    SCREAM("Scream"),
    ROUNDED("Rounded"),
    RECTANGLE("Rectangle"),
    CAPTION("Caption...")
}

sealed interface EditorLayer {
    val id: String
    val normX: Float
    val normY: Float
    val scale: Float
    val rotationDeg: Float
    val opacity: Float
    val blendMode: LayerBlendMode
    val flipX: Boolean
    val flipY: Boolean
}

data class TitleLayer(
    override val id: String = UUID.randomUUID().toString(),
    val text: String,
    override val normX: Float = 0.5f,
    override val normY: Float = 0.22f,
    override val scale: Float = 1f,
    override val rotationDeg: Float = 0f,
    val fillColor: Int = 0xFFFFFFFF.toInt(),
    val secondFillColor: Int? = null,
    val strokeColor: Int = 0xFF000000.toInt(),
    val strokeWidthRatio: Float = 0.14f,
    val stroke2Color: Int? = null,
    val stroke2WidthRatio: Float = 0.08f,
    val shadowColor: Int? = 0xAA000000.toInt(),
    val shadowOffsetX: Float = 0.05f,
    val shadowOffsetY: Float = 0.05f,
    val fontKey: String = "sans_bold",
    val customFontPath: String? = null,
    val alignment: TitleAlign = TitleAlign.CENTER,
    val lineHeightMultiplier: Float = 1.1f,
    val curveAmount: Float = 0f,
    override val opacity: Float = 1f,
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val flipX: Boolean = false,
    override val flipY: Boolean = false
) : EditorLayer

data class BalloonLayer(
    override val id: String = UUID.randomUUID().toString(),
    val text: String,
    val style: BalloonStyle = BalloonStyle.SPEECH,
    val tailSide: TailSide = TailSide.LEFT,
    override val normX: Float = 0.5f,
    override val normY: Float = 0.42f,
    override val scale: Float = 1f,
    override val rotationDeg: Float = 0f,
    val fillColor: Int = 0xFFFFFFFF.toInt(),
    val secondFillColor: Int? = null,
    val strokeColor: Int = 0xFF000000.toInt(),
    val strokeWidthRatio: Float = 0.11f,
    val textColor: Int = 0xFF000000.toInt(),
    val shadowColor: Int? = 0x66000000.toInt(),
    val shadowOffsetX: Float = 0.05f,
    val shadowOffsetY: Float = 0.06f,
    val fontKey: String = "sans_bold",
    val customFontPath: String? = null,
    val alignment: TitleAlign = TitleAlign.CENTER,
    val lineHeightMultiplier: Float = 1.15f,
    override val opacity: Float = 1f,
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val flipX: Boolean = false,
    override val flipY: Boolean = false
) : EditorLayer

data class ImageLayer(
    override val id: String = UUID.randomUUID().toString(),
    val bitmap: Bitmap,
    override val normX: Float = 0.5f,
    override val normY: Float = 0.5f,
    override val scale: Float = 1f,
    override val rotationDeg: Float = 0f,
    override val opacity: Float = 1f,
    override val blendMode: LayerBlendMode = LayerBlendMode.NORMAL,
    override val flipX: Boolean = false,
    override val flipY: Boolean = false
) : EditorLayer

fun EditorLayer.withTransform(
    normX: Float = this.normX,
    normY: Float = this.normY,
    scale: Float = this.scale,
    rotationDeg: Float = this.rotationDeg
): EditorLayer = when (this) {
    is TitleLayer -> copy(normX = normX, normY = normY, scale = scale, rotationDeg = rotationDeg)
    is BalloonLayer -> copy(normX = normX, normY = normY, scale = scale, rotationDeg = rotationDeg)
    is ImageLayer -> copy(normX = normX, normY = normY, scale = scale, rotationDeg = rotationDeg)
}

fun EditorLayer.withStyle(
    opacity: Float = this.opacity,
    blendMode: LayerBlendMode = this.blendMode
): EditorLayer = when (this) {
    is TitleLayer -> copy(opacity = opacity.coerceIn(0.05f, 1f), blendMode = blendMode)
    is BalloonLayer -> copy(opacity = opacity.coerceIn(0.05f, 1f), blendMode = blendMode)
    is ImageLayer -> copy(opacity = opacity.coerceIn(0.05f, 1f), blendMode = blendMode)
}

fun EditorLayer.withFlipToggleHorizontal(): EditorLayer = when (this) {
    is TitleLayer -> copy(flipX = !flipX)
    is ImageLayer -> copy(flipX = !flipX)
    is BalloonLayer -> {
        val nextTail = when (tailSide) {
            TailSide.LEFT -> TailSide.RIGHT
            TailSide.RIGHT -> TailSide.LEFT
            TailSide.CENTER -> TailSide.CENTER
            TailSide.NONE -> TailSide.NONE
        }
        copy(tailSide = nextTail, flipX = !flipX)
    }
}

fun EditorLayer.withFlipToggleVertical(): EditorLayer = when (this) {
    is TitleLayer -> copy(flipY = !flipY)
    is ImageLayer -> copy(flipY = !flipY)
    is BalloonLayer -> copy(flipY = !flipY)
}

fun EditorLayer.duplicateOffset(dx: Float = 0.04f, dy: Float = 0.04f): EditorLayer {
    val nx = (normX + dx).coerceIn(0.05f, 0.95f)
    val ny = (normY + dy).coerceIn(0.05f, 0.95f)
    val newId = UUID.randomUUID().toString()
    return when (this) {
        is TitleLayer -> copy(id = newId, normX = nx, normY = ny)
        is BalloonLayer -> copy(id = newId, normX = nx, normY = ny)
        is ImageLayer -> copy(id = newId, normX = nx, normY = ny)
    }
}

fun EditorLayer.shortLabel(index: Int): String = when (this) {
    is TitleLayer -> {
        val clean = text.replace('\n', ' ').trim()
        val preview = if (clean.length > 9) clean.take(9) + "…" else clean
        if (preview.isEmpty()) "Title $index" else "T: $preview"
    }
    is BalloonLayer -> {
        val clean = text.replace('\n', ' ').trim()
        val preview = if (clean.length > 9) clean.take(9) + "…" else clean
        if (preview.isEmpty()) "Balloon $index" else "B: $preview"
    }
    is ImageLayer -> "Image $index"
}

enum class AdjustType(
    val label: String,
    val min: Float,
    val max: Float,
    val default: Float
) {
    BRIGHTNESS("Brightness", -100f, 100f, 0f),
    CONTRAST("Contrast", 0.5f, 2f, 1f),
    SATURATION("Saturation", 0f, 2f, 1f),
    EXPOSURE("Exposure", 0.5f, 2f, 1f),
    TEMPERATURE("Temperature", -50f, 50f, 0f)
}

enum class EffectType(val label: String) {
    BLACK_WHITE("Black & White"),
    SEPIA("Sepia Toning"),
    INVERT("Invert"),
    VIGNETTE("Vignette"),
    PIXELIZE("Pixelize")
}

data class EditorUiState(
    val baseBitmap: Bitmap? = null,
    val originalBitmap: Bitmap? = null,
    val layers: List<EditorLayer> = emptyList(),
    val selectedLayerId: String? = null,
    val stickersVisible: Boolean = true,
    val titleGuidesEnabled: Boolean = true,
    val showGuideX: Boolean = false,
    val showGuideY: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val isProcessing: Boolean = false,
    val message: String? = null
)
