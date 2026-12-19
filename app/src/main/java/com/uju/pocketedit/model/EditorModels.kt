package com.uju.pocketedit.model

import android.graphics.Bitmap
import java.util.UUID

enum class TailSide(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class BalloonStyle(val label: String) {
    SPEECH("Speech"),
    ROUNDED("Rounded"),
    RECTANGLE("Rectangle"),
    THOUGHT("Thought"),
    SCREAM("Scream"),
    WHISPER("Whisper")
}

sealed interface EditorLayer {
    val id: String
    val normX: Float
    val normY: Float
    val scale: Float
    val rotationDeg: Float
}

data class TitleLayer(
    override val id: String = UUID.randomUUID().toString(),
    val text: String,
    override val normX: Float = 0.5f,
    override val normY: Float = 0.22f,
    override val scale: Float = 1f,
    override val rotationDeg: Float = 0f,
    val fillColor: Int = 0xFFFFFFFF.toInt(),
    val strokeColor: Int = 0xFF000000.toInt(),
    val strokeWidthRatio: Float = 0.14f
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
    val strokeColor: Int = 0xFF000000.toInt(),
    val textColor: Int = 0xFF000000.toInt()
) : EditorLayer

data class ImageLayer(
    override val id: String = UUID.randomUUID().toString(),
    val bitmap: Bitmap,
    override val normX: Float = 0.5f,
    override val normY: Float = 0.5f,
    override val scale: Float = 1f,
    override val rotationDeg: Float = 0f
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
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val isProcessing: Boolean = false,
    val message: String? = null
)
