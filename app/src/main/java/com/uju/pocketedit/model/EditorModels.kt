package com.uju.pocketedit.model

import android.graphics.Bitmap
import java.util.UUID

enum class TailSide(val label: String) {
    LEFT("Kiri"),
    CENTER("Tengah"),
    RIGHT("Kanan")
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
    override val normY: Float = 0.2f,
    override val scale: Float = 1f,
    override val rotationDeg: Float = 0f,
    val fillColor: Int = 0xFFFFFFFF.toInt(),
    val strokeColor: Int = 0xFF000000.toInt(),
    val strokeWidthRatio: Float = 0.14f
) : EditorLayer

data class BalloonLayer(
    override val id: String = UUID.randomUUID().toString(),
    val text: String,
    val tailSide: TailSide = TailSide.LEFT,
    override val normX: Float = 0.5f,
    override val normY: Float = 0.4f,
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

data class EditorUiState(
    val baseBitmap: Bitmap? = null,
    val layers: List<EditorLayer> = emptyList(),
    val selectedLayerId: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isSaving: Boolean = false,
    val message: String? = null
)
