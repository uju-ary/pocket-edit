package com.uju.pocketedit.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.uju.pocketedit.model.BalloonLayer
import com.uju.pocketedit.model.BalloonStyle
import com.uju.pocketedit.model.EditorLayer
import com.uju.pocketedit.model.ImageLayer
import com.uju.pocketedit.model.TailSide
import com.uju.pocketedit.model.TitleLayer
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object LayerRenderer {

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun drawAll(
        canvas: Canvas,
        baseBitmap: Bitmap,
        layers: List<EditorLayer>,
        selectedLayerId: String?,
        width: Float,
        height: Float,
        showSelection: Boolean
    ) {
        val dst = RectF(0f, 0f, width, height)
        canvas.drawBitmap(baseBitmap, null, dst, bitmapPaint)

        for (layer in layers) {
            val isSelected = showSelection && layer.id == selectedLayerId
            when (layer) {
                is TitleLayer -> drawTitle(canvas, layer, width, height, isSelected)
                is BalloonLayer -> drawBalloon(canvas, layer, width, height, isSelected)
                is ImageLayer -> drawImage(canvas, layer, width, height, isSelected)
            }
        }
    }

    fun renderToBitmap(baseBitmap: Bitmap, layers: List<EditorLayer>): Bitmap {
        val out = Bitmap.createBitmap(
            baseBitmap.width,
            baseBitmap.height,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(out)
        drawAll(
            canvas = canvas,
            baseBitmap = baseBitmap,
            layers = layers,
            selectedLayerId = null,
            width = out.width.toFloat(),
            height = out.height.toFloat(),
            showSelection = false
        )
        return out
    }

    private fun drawTitle(
        canvas: Canvas,
        layer: TitleLayer,
        canvasW: Float,
        canvasH: Float,
        isSelected: Boolean
    ) {
        if (layer.text.isBlank()) return
        val textSize = canvasW * 0.085f * layer.scale.coerceIn(0.2f, 5f)
        val typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            strokeWidth = textSize * layer.strokeWidthRatio
            color = layer.strokeColor
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
            color = layer.fillColor
        }

        val lines = layer.text.split("\n")
        val lineHeight = fillPaint.fontSpacing
        val totalHeight = lineHeight * lines.size
        val firstBaseline = -totalHeight / 2f + lineHeight / 2f -
            (fillPaint.descent() + fillPaint.ascent()) / 2f
        val maxLineW = lines.maxOfOrNull { fillPaint.measureText(it) } ?: 0f

        canvas.save()
        canvas.translate(layer.normX * canvasW, layer.normY * canvasH)
        canvas.rotate(layer.rotationDeg)

        lines.forEachIndexed { idx, line ->
            val y = firstBaseline + idx * lineHeight
            canvas.drawText(line, 0f, y, strokePaint)
            canvas.drawText(line, 0f, y, fillPaint)
        }

        if (isSelected) {
            val pad = textSize * 0.2f
            val box = RectF(
                -maxLineW / 2f - pad,
                -totalHeight / 2f - pad,
                maxLineW / 2f + pad,
                totalHeight / 2f + pad
            )
            drawSelectionBox(canvas, box, canvasW)
        }
        canvas.restore()
    }

    private fun drawBalloon(
        canvas: Canvas,
        layer: BalloonLayer,
        canvasW: Float,
        canvasH: Float,
        isSelected: Boolean
    ) {
        if (layer.text.isBlank()) return
        val safeScale = layer.scale.coerceIn(0.3f, 4f)
        val textSize = canvasW * 0.048f * safeScale

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            color = layer.textColor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val maxTextW = (canvasW * 0.45f * safeScale).toInt().coerceAtLeast(100)
        val layout = StaticLayout.Builder
            .obtain(layer.text, 0, layer.text.length, textPaint, maxTextW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        val textW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: 0f
        val textH = layout.height.toFloat()
        val padX = textSize * 0.9f
        val padY = textSize * 0.6f

        val bubbleRect = RectF(
            -(textW / 2f + padX),
            -(textH / 2f + padY),
            (textW / 2f + padX),
            (textH / 2f + padY)
        )

        val tailHeight = textSize * 1.1f
        val tailHalfBase = textSize * 0.46f
        val tailAnchorX = when (layer.tailSide) {
            TailSide.LEFT -> bubbleRect.left + bubbleRect.width() * 0.32f
            TailSide.CENTER -> 0f
            TailSide.RIGHT -> bubbleRect.right - bubbleRect.width() * 0.32f
        }
        val tailTipX = when (layer.tailSide) {
            TailSide.LEFT -> tailAnchorX - tailHalfBase * 1.2f
            TailSide.CENTER -> 0f
            TailSide.RIGHT -> tailAnchorX + tailHalfBase * 1.2f
        }

        val combinedPath = when (layer.style) {
            BalloonStyle.RECTANGLE -> Path().apply {
                addRect(bubbleRect, Path.Direction.CW)
                val overlapY = bubbleRect.bottom - 2f
                val tail = Path().apply {
                    moveTo(tailAnchorX - tailHalfBase, overlapY)
                    lineTo(tailTipX, bubbleRect.bottom + tailHeight)
                    lineTo(tailAnchorX + tailHalfBase, overlapY)
                    close()
                }
                op(tail, Path.Op.UNION)
            }
            BalloonStyle.SCREAM -> createStarburstPath(bubbleRect, tailHeight * 0.65f)
            BalloonStyle.THOUGHT -> Path().apply {
                val r = minOf(bubbleRect.width(), bubbleRect.height()) * 0.48f
                addRoundRect(bubbleRect, r, r, Path.Direction.CW)
            }
            BalloonStyle.SPEECH, BalloonStyle.ROUNDED, BalloonStyle.WHISPER -> Path().apply {
                val r = if (layer.style == BalloonStyle.ROUNDED) {
                    minOf(bubbleRect.width(), bubbleRect.height()) * 0.5f
                } else {
                    minOf(bubbleRect.width(), bubbleRect.height()) * 0.34f
                }
                addRoundRect(bubbleRect, r, r, Path.Direction.CW)
                val overlapY = bubbleRect.bottom - padY * 0.35f
                val tail = Path().apply {
                    moveTo(tailAnchorX - tailHalfBase, overlapY)
                    lineTo(tailTipX, bubbleRect.bottom + tailHeight)
                    lineTo(tailAnchorX + tailHalfBase, overlapY)
                    close()
                }
                op(tail, Path.Op.UNION)
            }
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = layer.fillColor
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(3f, textSize * 0.11f)
            strokeJoin = Paint.Join.ROUND
            color = layer.strokeColor
            if (layer.style == BalloonStyle.WHISPER) {
                pathEffect = DashPathEffect(floatArrayOf(textSize * 0.45f, textSize * 0.3f), 0f)
            }
        }

        canvas.save()
        canvas.translate(layer.normX * canvasW, layer.normY * canvasH)
        canvas.rotate(layer.rotationDeg)

        canvas.drawPath(combinedPath, fillPaint)
        canvas.drawPath(combinedPath, strokePaint)

        if (layer.style == BalloonStyle.THOUGHT) {
            val r1 = textSize * 0.28f
            val r2 = textSize * 0.16f
            val y1 = bubbleRect.bottom + r1 * 1.4f
            val y2 = y1 + r1 * 1.6f
            canvas.drawCircle(tailAnchorX, y1, r1, fillPaint)
            canvas.drawCircle(tailAnchorX, y1, r1, strokePaint)
            canvas.drawCircle(tailTipX, y2, r2, fillPaint)
            canvas.drawCircle(tailTipX, y2, r2, strokePaint)
        }

        canvas.save()
        canvas.translate(-maxTextW / 2f, -textH / 2f)
        layout.draw(canvas)
        canvas.restore()

        if (isSelected) {
            val pad = textSize * 0.25f
            val box = RectF(
                bubbleRect.left - pad,
                bubbleRect.top - pad,
                bubbleRect.right + pad,
                bubbleRect.bottom + tailHeight + pad
            )
            drawSelectionBox(canvas, box, canvasW)
        }
        canvas.restore()
    }

    private fun createStarburstPath(rect: RectF, spike: Float): Path {
        val path = Path()
        val points = 16
        val rx = rect.width() / 2f + spike
        val ry = rect.height() / 2f + spike
        val innerRx = rect.width() / 2f * 0.9f
        val innerRy = rect.height() / 2f * 0.9f
        for (i in 0 until points * 2) {
            val angle = i * Math.PI / points
            val x = (if (i % 2 == 0) rx else innerRx) * cos(angle).toFloat()
            val y = (if (i % 2 == 0) ry else innerRy) * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun drawImage(
        canvas: Canvas,
        layer: ImageLayer,
        canvasW: Float,
        canvasH: Float,
        isSelected: Boolean
    ) {
        val drawW = canvasW * 0.38f * layer.scale.coerceIn(0.15f, 5f)
        val aspect = layer.bitmap.height.toFloat() / layer.bitmap.width.coerceAtLeast(1).toFloat()
        val drawH = drawW * aspect
        val dst = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)

        canvas.save()
        canvas.translate(layer.normX * canvasW, layer.normY * canvasH)
        canvas.rotate(layer.rotationDeg)

        canvas.drawBitmap(layer.bitmap, null, dst, bitmapPaint)

        if (isSelected) {
            drawSelectionBox(canvas, dst, canvasW)
        }
        canvas.restore()
    }

    private fun drawSelectionBox(canvas: Canvas, rect: RectF, canvasW: Float) {
        val dash = max(10f, canvasW * 0.015f)
        val selectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0xFF007AFF.toInt()
            strokeWidth = max(2f, canvasW * 0.005f)
            pathEffect = DashPathEffect(floatArrayOf(dash, dash * 0.65f), 0f)
        }
        canvas.drawRect(rect, selectPaint)
    }
}
