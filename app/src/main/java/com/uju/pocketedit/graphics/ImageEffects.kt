package com.uju.pocketedit.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.uju.pocketedit.model.AdjustType
import com.uju.pocketedit.model.EffectType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageEffects {

    suspend fun applyAdjust(
        src: Bitmap,
        type: AdjustType,
        value: Float
    ): Bitmap = withContext(Dispatchers.Default) {
        val cm = ColorMatrix()
        when (type) {
            AdjustType.BRIGHTNESS -> {
                cm.set(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, value,
                        0f, 1f, 0f, 0f, value,
                        0f, 0f, 1f, 0f, value,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            AdjustType.CONTRAST -> {
                val t = (-0.5f * value + 0.5f) * 255f
                cm.set(
                    floatArrayOf(
                        value, 0f, 0f, 0f, t,
                        0f, value, 0f, 0f, t,
                        0f, 0f, value, 0f, t,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            AdjustType.SATURATION -> {
                cm.setSaturation(value)
            }
            AdjustType.EXPOSURE -> {
                cm.set(
                    floatArrayOf(
                        value, 0f, 0f, 0f, 0f,
                        0f, value, 0f, 0f, 0f,
                        0f, 0f, value, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            AdjustType.TEMPERATURE -> {
                cm.set(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, value,
                        0f, 1f, 0f, 0f, value * 0.25f,
                        0f, 0f, 1f, 0f, -value,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
        }
        drawWithMatrix(src, cm)
    }

    suspend fun applyEffect(
        src: Bitmap,
        effect: EffectType
    ): Bitmap = withContext(Dispatchers.Default) {
        when (effect) {
            EffectType.BLACK_WHITE -> {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                drawWithMatrix(src, cm)
            }
            EffectType.SEPIA -> {
                val cm = ColorMatrix(
                    floatArrayOf(
                        0.393f, 0.769f, 0.189f, 0f, 0f,
                        0.349f, 0.686f, 0.168f, 0f, 0f,
                        0.272f, 0.534f, 0.131f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                drawWithMatrix(src, cm)
            }
            EffectType.INVERT -> {
                val cm = ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                drawWithMatrix(src, cm)
            }
            EffectType.VIGNETTE -> {
                val out = src.copy(Bitmap.Config.ARGB_8888, true)
                val canvas = Canvas(out)
                val cx = out.width / 2f
                val cy = out.height / 2f
                val radius = maxOf(out.width, out.height) * 0.72f
                val gradient = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(0x00000000, 0x00000000, 0xC8000000.toInt()),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = gradient }
                canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), paint)
                out
            }
            EffectType.PIXELIZE -> {
                val smallW = (src.width / 28).coerceAtLeast(16)
                val smallH = (src.height / 28).coerceAtLeast(16)
                val small = Bitmap.createScaledBitmap(src, smallW, smallH, false)
                Bitmap.createScaledBitmap(small, src.width, src.height, false)
            }
        }
    }

    suspend fun rotate90(src: Bitmap, clockwise: Boolean): Bitmap = withContext(Dispatchers.Default) {
        val matrix = Matrix().apply { postRotate(if (clockwise) 90f else -90f) }
        Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    suspend fun flipHorizontal(src: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val matrix = Matrix().apply { postScale(-1f, 1f, src.width / 2f, src.height / 2f) }
        Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    fun createBlankBitmap(width: Int = 1080, height: Int = 1080, color: Int = 0xFFFFFFFF.toInt()): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(color)
        return bmp
    }

    private fun drawWithMatrix(src: Bitmap, cm: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
