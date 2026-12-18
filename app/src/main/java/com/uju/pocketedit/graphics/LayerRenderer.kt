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
import com.uju.pocketedit.model.EditorLayer
import com.uju.pocketedit.model.ImageLayer
import com.uju.pocketedit.model.TailSide
import com.uju.pocketedit.model.TitleLayer
import kotlin.math.max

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
        val padX = textSize * 0.85f
        val padY = textSize * 0.55f

        val bubbleRect = RectF(
            -(textW / 2f + padX),
            -(textH / 2f + padY),
            (textW / 2f + padX),
            (textH / 2f + padY)
        )
        val radius = minOf(bubbleRect.width(), bubbleRect.height()) * 0.35f
        val bubblePath = Path().apply {
            addRoundRect(bubbleRect, radius, radius, Path.Direction.CW)
        }

        val tailHeight = textSize * 1.15f
        val tailHalfBase = textSize * 0.48f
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
        val overlapY = bubbleRect.bottom - padY * 0.35f
        val tailPath = Path().apply {
            moveTo(tailAnchorX - tailHalfBase, overlapY)
            lineTo(tailTipX, bubbleRect.bottom + tailHeight)
            lineTo(tailAnchorX + tailHalfBase, overlapY)
            close()
        }

        val combinedPath = Path(bubblePath).apply {
            op(tailPath, Path.Op.UNION)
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
        }

        canvas.save()
        canvas.translate(layer.normX * canvasW, layer.normY * canvasH)
        canvas.rotate(layer.rotationDeg)

        canvas.drawPath(combinedPath, fillPaint)
        canvas.drawPath(combinedPath, strokePaint)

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
            color = 0xFF00E5FF.toInt()
            strokeWidth = max(2f, canvasW * 0.0045f)
            pathEffect = DashPathEffect(floatArrayOf(dash, dash * 0.7f), 0f)
        }
        canvas.drawRect(rect, selectPaint)
    }
}
