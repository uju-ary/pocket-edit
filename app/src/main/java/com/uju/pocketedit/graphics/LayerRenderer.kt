package com.uju.pocketedit.graphics

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.uju.pocketedit.model.BalloonLayer
import com.uju.pocketedit.model.BalloonStyle
import com.uju.pocketedit.model.EditorLayer
import com.uju.pocketedit.model.ImageLayer
import com.uju.pocketedit.model.LayerBlendMode
import com.uju.pocketedit.model.TailSide
import com.uju.pocketedit.model.TitleAlign
import com.uju.pocketedit.model.TitleLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object LayerRenderer {

    private val baseBitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun drawAll(
        canvas: Canvas,
        baseBitmap: Bitmap,
        layers: List<EditorLayer>,
        selectedLayerId: String?,
        width: Float,
        height: Float,
        showSelection: Boolean,
        stickersVisible: Boolean = true
    ) {
        val dst = RectF(0f, 0f, width, height)
        canvas.drawBitmap(baseBitmap, null, dst, baseBitmapPaint)

        if (!stickersVisible) return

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
            showSelection = false,
            stickersVisible = true
        )
        return out
    }

    fun renderSingleLayerOnto(baseBitmap: Bitmap, layer: EditorLayer): Bitmap {
        val out = Bitmap.createBitmap(
            baseBitmap.width,
            baseBitmap.height,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(out)
        drawAll(
            canvas = canvas,
            baseBitmap = baseBitmap,
            layers = listOf(layer),
            selectedLayerId = null,
            width = out.width.toFloat(),
            height = out.height.toFloat(),
            showSelection = false,
            stickersVisible = true
        )
        return out
    }

    fun hitTestLayer(
        layers: List<EditorLayer>,
        touchX: Float,
        touchY: Float,
        canvasW: Float,
        canvasH: Float
    ): String? {
        if (canvasW <= 0f || canvasH <= 0f) return null
        val touchPad = max(18f, canvasW * 0.025f)
        for (i in layers.lastIndex downTo 0) {
            val layer = layers[i]
            val dx = touchX - layer.normX * canvasW
            val dy = touchY - layer.normY * canvasH
            val rad = Math.toRadians(-layer.rotationDeg.toDouble())
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            val localX = dx * cosR - dy * sinR
            val localY = dx * sinR + dy * cosR

            val bounds = computeLocalBounds(layer, canvasW) ?: continue
            val expanded = RectF(
                bounds.left - touchPad,
                bounds.top - touchPad,
                bounds.right + touchPad,
                bounds.bottom + touchPad
            )
            if (expanded.contains(localX, localY)) {
                return layer.id
            }
        }
        return null
    }

    fun drawTitlePreview(canvas: Canvas, layer: TitleLayer, width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val previewLayer = layer.copy(
            text = layer.text.ifBlank { "Sample Title" },
            scale = 1f,
            rotationDeg = 0f,
            normX = 0.5f,
            normY = 0.5f
        )
        val refW = max(width, 360f)
        val bounds = computeTitleBounds(previewLayer, refW) ?: return
        val bw = bounds.width().coerceAtLeast(1f)
        val bh = bounds.height().coerceAtLeast(1f)
        val fitScale = min((width * 0.86f) / bw, (height * 0.78f) / bh).coerceIn(0.15f, 1.8f)

        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.scale(fitScale, fitScale)
        canvas.translate(-bounds.centerX(), -bounds.centerY())
        drawTitleLocal(canvas, previewLayer, refW, isSelected = false)
        canvas.restore()
    }

    fun drawBalloonPreview(canvas: Canvas, layer: BalloonLayer, width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val previewLayer = layer.copy(
            text = layer.text.ifBlank { "Hello!" },
            scale = 1f,
            rotationDeg = 0f,
            normX = 0.5f,
            normY = 0.5f
        )
        val refW = 420f
        val bounds = computeBalloonBounds(previewLayer, refW) ?: return
        val bw = bounds.width().coerceAtLeast(1f)
        val bh = bounds.height().coerceAtLeast(1f)
        val fitScale = min((width * 0.84f) / bw, (height * 0.82f) / bh).coerceIn(0.15f, 2.0f)

        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.scale(fitScale, fitScale)
        canvas.translate(-bounds.centerX(), -bounds.centerY())
        drawBalloonLocal(canvas, previewLayer, refW, isSelected = false)
        canvas.restore()
    }

    private fun computeLocalBounds(layer: EditorLayer, canvasW: Float): RectF? = when (layer) {
        is TitleLayer -> computeTitleBounds(layer, canvasW)
        is BalloonLayer -> computeBalloonBounds(layer, canvasW)
        is ImageLayer -> {
            val drawW = canvasW * 0.38f * layer.scale.coerceIn(0.15f, 5f)
            val aspect = layer.bitmap.height.toFloat() / layer.bitmap.width.coerceAtLeast(1).toFloat()
            val drawH = drawW * aspect
            RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
        }
    }

    private fun drawTitle(
        canvas: Canvas,
        layer: TitleLayer,
        canvasW: Float,
        canvasH: Float,
        isSelected: Boolean
    ) {
        if (layer.text.isBlank()) return
        canvas.save()
        canvas.translate(layer.normX * canvasW, layer.normY * canvasH)
        canvas.rotate(layer.rotationDeg)
        drawTitleLocal(canvas, layer, canvasW, isSelected)
        canvas.restore()
    }

    private fun computeTitleBounds(layer: TitleLayer, canvasW: Float): RectF? {
        if (layer.text.isBlank()) return null
        val textSize = canvasW * 0.085f * layer.scale.coerceIn(0.2f, 5f)
        val typeface = FontManager.resolveTypeface(layer.fontKey, layer.customFontPath)
        val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            this.typeface = typeface
        }
        val lines = layer.text.split("\n")
        val lineHeight = measurePaint.fontSpacing * layer.lineHeightMultiplier.coerceIn(0.65f, 2.2f)
        val totalHeight = lineHeight * lines.size
        val maxLineW = lines.maxOfOrNull { measurePaint.measureText(it) } ?: 0f
        val extraStroke = textSize * (layer.strokeWidthRatio + (if (layer.stroke2Color != null) layer.stroke2WidthRatio else 0f))
        val sx = if (layer.shadowColor != null) abs(layer.shadowOffsetX) * textSize else 0f
        val sy = if (layer.shadowColor != null) abs(layer.shadowOffsetY) * textSize else 0f
        val padX = textSize * 0.25f + extraStroke * 0.6f + sx
        val padY = textSize * 0.25f + extraStroke * 0.6f + sy

        return if (abs(layer.curveAmount) < 0.02f) {
            RectF(
                -maxLineW / 2f - padX,
                -totalHeight / 2f - padY,
                maxLineW / 2f + padX,
                totalHeight / 2f + padY
            )
        } else {
            val c = layer.curveAmount.coerceIn(-1f, 1f)
            val sweepDeg = (abs(c) * 200f).coerceIn(4f, 200f)
            val sweepRad = Math.toRadians(sweepDeg.toDouble()).toFloat()
            val arcLen = max(maxLineW * 1.18f, textSize * 2.5f)
            val baseRadius = (arcLen / sweepRad).coerceAtLeast(textSize * 1.2f)
            val halfAngle = min(sweepRad / 2f, (PI / 2.0).toFloat())
            val halfW = max(maxLineW / 2f, baseRadius * sin(halfAngle)) + textSize * 0.3f
            val sagitta = baseRadius * (1f - cos(sweepRad / 2f))
            if (c > 0f) {
                RectF(
                    -halfW - padX,
                    -totalHeight / 2f - textSize * 0.45f - padY,
                    halfW + padX,
                    totalHeight / 2f + sagitta + textSize * 0.45f + padY
                )
            } else {
                RectF(
                    -halfW - padX,
                    -totalHeight / 2f - sagitta - textSize * 0.45f - padY,
                    halfW + padX,
                    totalHeight / 2f + textSize * 0.45f + padY
                )
            }
        }
    }

    private fun drawTitleLocal(
        canvas: Canvas,
        layer: TitleLayer,
        canvasW: Float,
        isSelected: Boolean
    ) {
        val textSize = canvasW * 0.085f * layer.scale.coerceIn(0.2f, 5f)
        val typeface = FontManager.resolveTypeface(layer.fontKey, layer.customFontPath)
        val paintAlign = when (layer.alignment) {
            TitleAlign.LEFT -> Paint.Align.LEFT
            TitleAlign.CENTER -> Paint.Align.CENTER
            TitleAlign.RIGHT -> Paint.Align.RIGHT
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            this.typeface = typeface
            this.textAlign = paintAlign
            this.style = Paint.Style.FILL
            this.color = layer.fillColor
        }

        val lines = layer.text.split("\n")
        val lineHeight = fillPaint.fontSpacing * layer.lineHeightMultiplier.coerceIn(0.65f, 2.2f)
        val totalHeight = lineHeight * lines.size
        val maxLineW = lines.maxOfOrNull { fillPaint.measureText(it) } ?: 0f
        val bounds = computeTitleBounds(layer, canvasW) ?: return

        val gradTop = bounds.top + textSize * 0.2f
        val gradBottom = bounds.bottom - textSize * 0.2f
        if (layer.secondFillColor != null) {
            fillPaint.shader = LinearGradient(
                0f, gradTop, 0f, max(gradTop + 1f, gradBottom),
                layer.fillColor, layer.secondFillColor,
                Shader.TileMode.CLAMP
            )
        }

        val stroke1Paint = if (layer.strokeWidthRatio > 0.005f) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                this.typeface = typeface
                this.textAlign = paintAlign
                this.style = Paint.Style.STROKE
                this.strokeJoin = Paint.Join.ROUND
                this.strokeCap = Paint.Cap.ROUND
                this.strokeWidth = textSize * layer.strokeWidthRatio
                this.color = layer.strokeColor
            }
        } else null

        val stroke2Paint = if (layer.stroke2Color != null && layer.stroke2WidthRatio > 0.005f) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                this.typeface = typeface
                this.textAlign = paintAlign
                this.style = Paint.Style.STROKE
                this.strokeJoin = Paint.Join.ROUND
                this.strokeCap = Paint.Cap.ROUND
                this.strokeWidth = textSize * (layer.strokeWidthRatio + layer.stroke2WidthRatio)
                this.color = layer.stroke2Color
            }
        } else null

        val hasShadow = layer.shadowColor != null &&
            (abs(layer.shadowOffsetX) > 0.001f || abs(layer.shadowOffsetY) > 0.001f)
        val shadowPaint = if (hasShadow) {
            val baseShadowWidth = when {
                stroke2Paint != null -> stroke2Paint.strokeWidth
                stroke1Paint != null -> stroke1Paint.strokeWidth
                else -> 0f
            }
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                this.typeface = typeface
                this.textAlign = paintAlign
                this.style = if (baseShadowWidth > 0f) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL
                this.strokeJoin = Paint.Join.ROUND
                this.strokeCap = Paint.Cap.ROUND
                this.strokeWidth = baseShadowWidth
                this.color = layer.shadowColor!!
            }
        } else null

        val layerBounds = RectF(
            bounds.left - textSize * 0.5f,
            bounds.top - textSize * 0.5f,
            bounds.right + textSize * 0.5f,
            bounds.bottom + textSize * 0.5f
        )

        withCompositeLayer(canvas, layerBounds, layer.opacity, layer.blendMode) { useReplaceDirect ->
            if (useReplaceDirect) {
                val replaceMode = PorterDuffXfermode(PorterDuff.Mode.SRC)
                listOfNotNull(shadowPaint, stroke2Paint, stroke1Paint, fillPaint).forEach { p ->
                    p.xfermode = replaceMode
                    p.alpha = (p.alpha * layer.opacity.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
                }
            }

            canvas.save()
            if (layer.flipX || layer.flipY) {
                canvas.scale(if (layer.flipX) -1f else 1f, if (layer.flipY) -1f else 1f)
            }

            if (abs(layer.curveAmount) < 0.02f) {
                val xAnchor = when (layer.alignment) {
                    TitleAlign.LEFT -> -maxLineW / 2f
                    TitleAlign.CENTER -> 0f
                    TitleAlign.RIGHT -> maxLineW / 2f
                }
                val firstBaseline = -totalHeight / 2f + lineHeight / 2f -
                    (fillPaint.descent() + fillPaint.ascent()) / 2f
                val sx = layer.shadowOffsetX * textSize
                val sy = layer.shadowOffsetY * textSize

                if (shadowPaint != null) {
                    lines.forEachIndexed { idx, line ->
                        canvas.drawText(line, xAnchor + sx, firstBaseline + idx * lineHeight + sy, shadowPaint)
                    }
                }
                if (stroke2Paint != null) {
                    lines.forEachIndexed { idx, line ->
                        canvas.drawText(line, xAnchor, firstBaseline + idx * lineHeight, stroke2Paint)
                    }
                }
                if (stroke1Paint != null) {
                    lines.forEachIndexed { idx, line ->
                        canvas.drawText(line, xAnchor, firstBaseline + idx * lineHeight, stroke1Paint)
                    }
                }
                lines.forEachIndexed { idx, line ->
                    canvas.drawText(line, xAnchor, firstBaseline + idx * lineHeight, fillPaint)
                }
            } else {
                val c = layer.curveAmount.coerceIn(-1f, 1f)
                val sweepDeg = (abs(c) * 200f).coerceIn(4f, 200f)
                val sweepRad = Math.toRadians(sweepDeg.toDouble()).toFloat()
                val arcLen = max(maxLineW * 1.18f, textSize * 2.5f)
                val baseRadius = (arcLen / sweepRad).coerceAtLeast(textSize * 1.2f)
                val vOffset = -(fillPaint.ascent() + fillPaint.descent()) / 2f
                val hOffset = when (layer.alignment) {
                    TitleAlign.LEFT -> textSize * 0.2f
                    TitleAlign.CENTER -> 0f
                    TitleAlign.RIGHT -> -textSize * 0.2f
                }
                val sx = layer.shadowOffsetX * textSize
                val sy = layer.shadowOffsetY * textSize

                val linePaths = lines.mapIndexed { idx, _ ->
                    Path().apply {
                        if (c > 0f) {
                            val centerY = baseRadius - totalHeight / 2f
                            val r = (baseRadius - idx * lineHeight).coerceAtLeast(textSize * 0.7f)
                            addArc(
                                RectF(-r, centerY - r, r, centerY + r),
                                -90f - sweepDeg / 2f,
                                sweepDeg
                            )
                        } else {
                            val centerY = -baseRadius + totalHeight / 2f
                            val r = (baseRadius - (lines.size - 1 - idx) * lineHeight).coerceAtLeast(textSize * 0.7f)
                            addArc(
                                RectF(-r, centerY - r, r, centerY + r),
                                90f + sweepDeg / 2f,
                                -sweepDeg
                            )
                        }
                    }
                }

                if (shadowPaint != null) {
                    canvas.save()
                    canvas.translate(sx, sy)
                    lines.forEachIndexed { idx, line ->
                        canvas.drawTextOnPath(line, linePaths[idx], hOffset, vOffset, shadowPaint)
                    }
                    canvas.restore()
                }
                if (stroke2Paint != null) {
                    lines.forEachIndexed { idx, line ->
                        canvas.drawTextOnPath(line, linePaths[idx], hOffset, vOffset, stroke2Paint)
                    }
                }
                if (stroke1Paint != null) {
                    lines.forEachIndexed { idx, line ->
                        canvas.drawTextOnPath(line, linePaths[idx], hOffset, vOffset, stroke1Paint)
                    }
                }
                lines.forEachIndexed { idx, line ->
                    canvas.drawTextOnPath(line, linePaths[idx], hOffset, vOffset, fillPaint)
                }
            }
            canvas.restore()
        }

        if (isSelected) {
            drawSelectionBox(canvas, bounds, canvasW)
        }
    }

    private fun drawBalloon(
        canvas: Canvas,
        layer: BalloonLayer,
        canvasW: Float,
        canvasH: Float,
        isSelected: Boolean
    ) {
        if (layer.text.isBlank()) return
        canvas.save()
        canvas.translate(layer.normX * canvasW, layer.normY * canvasH)
        canvas.rotate(layer.rotationDeg)
        drawBalloonLocal(canvas, layer, canvasW, isSelected)
        canvas.restore()
    }

    private data class BalloonGeometry(
        val textSize: Float,
        val layout: StaticLayout,
        val maxTextW: Int,
        val textH: Float,
        val bubbleRect: RectF,
        val tailHeight: Float,
        val tailAnchorX: Float,
        val tailTipX: Float,
        val tailOnTop: Boolean,
        val showTail: Boolean,
        val combinedPath: Path,
        val bounds: RectF
    )

    private fun buildBalloonGeometry(layer: BalloonLayer, canvasW: Float): BalloonGeometry? {
        if (layer.text.isBlank()) return null
        val safeScale = layer.scale.coerceIn(0.3f, 4f)
        val textSize = canvasW * 0.048f * safeScale
        val typeface = FontManager.resolveTypeface(layer.fontKey, layer.customFontPath)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            this.color = layer.textColor
            this.typeface = typeface
        }

        val layoutAlign = when (layer.alignment) {
            TitleAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TitleAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            TitleAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }

        val maxTextW = (canvasW * 0.46f * safeScale).toInt().coerceAtLeast(90)
        val layout = StaticLayout.Builder
            .obtain(layer.text, 0, layer.text.length, textPaint, maxTextW)
            .setAlignment(layoutAlign)
            .setLineSpacing(0f, layer.lineHeightMultiplier.coerceIn(0.7f, 2.2f))
            .build()

        val textW = (0 until layout.lineCount).maxOfOrNull { layout.getLineWidth(it) } ?: 0f
        val textH = layout.height.toFloat()
        val padX = textSize * 0.88f
        val padY = textSize * 0.58f

        val bubbleRect = RectF(
            -(textW / 2f + padX),
            -(textH / 2f + padY),
            (textW / 2f + padX),
            (textH / 2f + padY)
        )

        val tailOnTop = layer.flipY
        val showTail = layer.style != BalloonStyle.CAPTION && layer.tailSide != TailSide.NONE
        val tailHeight = if (showTail) textSize * 1.1f else 0f
        val tailHalfBase = textSize * 0.44f
        val tailAnchorX = when (layer.tailSide) {
            TailSide.LEFT -> bubbleRect.left + bubbleRect.width() * 0.30f
            TailSide.CENTER -> 0f
            TailSide.RIGHT -> bubbleRect.right - bubbleRect.width() * 0.30f
            TailSide.NONE -> 0f
        }
        val tailTipX = when (layer.tailSide) {
            TailSide.LEFT -> tailAnchorX - tailHalfBase * 1.15f
            TailSide.CENTER -> 0f
            TailSide.RIGHT -> tailAnchorX + tailHalfBase * 1.15f
            TailSide.NONE -> 0f
        }

        val combinedPath = when (layer.style) {
            BalloonStyle.CAPTION -> Path().apply {
                addRect(bubbleRect, Path.Direction.CW)
            }
            BalloonStyle.RECTANGLE -> Path().apply {
                addRect(bubbleRect, Path.Direction.CW)
                if (showTail) {
                    val tail = buildTailTriangle(bubbleRect, tailAnchorX, tailTipX, tailHalfBase, tailHeight, tailOnTop, 2f)
                    op(tail, Path.Op.UNION)
                }
            }
            BalloonStyle.SCREAM -> createStarburstPath(bubbleRect, textSize * 0.72f)
            BalloonStyle.THOUGHT -> Path().apply {
                val r = minOf(bubbleRect.width(), bubbleRect.height()) * 0.48f
                addRoundRect(bubbleRect, r, r, Path.Direction.CW)
            }
            BalloonStyle.SPEECH, BalloonStyle.ROUNDED, BalloonStyle.WHISPER -> Path().apply {
                val r = if (layer.style == BalloonStyle.ROUNDED) {
                    minOf(bubbleRect.width(), bubbleRect.height()) * 0.5f
                } else {
                    minOf(bubbleRect.width(), bubbleRect.height()) * 0.32f
                }
                addRoundRect(bubbleRect, r, r, Path.Direction.CW)
                if (showTail) {
                    val tail = buildTailTriangle(bubbleRect, tailAnchorX, tailTipX, tailHalfBase, tailHeight, tailOnTop, padY * 0.35f)
                    op(tail, Path.Op.UNION)
                }
            }
        }

        val extraSpike = if (layer.style == BalloonStyle.SCREAM) textSize * 0.72f else 0f
        val strokePad = textSize * layer.strokeWidthRatio
        val shadowX = if (layer.shadowColor != null) abs(layer.shadowOffsetX) * textSize else 0f
        val shadowY = if (layer.shadowColor != null) abs(layer.shadowOffsetY) * textSize else 0f
        val topExtra = (if (showTail && tailOnTop) tailHeight else 0f) + extraSpike + strokePad + shadowY
        val bottomExtra = (if (showTail && !tailOnTop) tailHeight else 0f) + extraSpike + strokePad + shadowY
        val bounds = RectF(
            bubbleRect.left - extraSpike - strokePad - shadowX,
            bubbleRect.top - topExtra,
            bubbleRect.right + extraSpike + strokePad + shadowX,
            bubbleRect.bottom + bottomExtra
        )

        return BalloonGeometry(
            textSize = textSize,
            layout = layout,
            maxTextW = maxTextW,
            textH = textH,
            bubbleRect = bubbleRect,
            tailHeight = tailHeight,
            tailAnchorX = tailAnchorX,
            tailTipX = tailTipX,
            tailOnTop = tailOnTop,
            showTail = showTail,
            combinedPath = combinedPath,
            bounds = bounds
        )
    }

    private fun buildTailTriangle(
        bubbleRect: RectF,
        anchorX: Float,
        tipX: Float,
        halfBase: Float,
        tailHeight: Float,
        onTop: Boolean,
        overlap: Float
    ): Path = Path().apply {
        if (onTop) {
            val baseY = bubbleRect.top + overlap
            moveTo(anchorX - halfBase, baseY)
            lineTo(tipX, bubbleRect.top - tailHeight)
            lineTo(anchorX + halfBase, baseY)
        } else {
            val baseY = bubbleRect.bottom - overlap
            moveTo(anchorX - halfBase, baseY)
            lineTo(tipX, bubbleRect.bottom + tailHeight)
            lineTo(anchorX + halfBase, baseY)
        }
        close()
    }

    private fun computeBalloonBounds(layer: BalloonLayer, canvasW: Float): RectF? {
        return buildBalloonGeometry(layer, canvasW)?.bounds
    }

    private fun drawBalloonLocal(
        canvas: Canvas,
        layer: BalloonLayer,
        canvasW: Float,
        isSelected: Boolean
    ) {
        val geo = buildBalloonGeometry(layer, canvasW) ?: return
        val textSize = geo.textSize

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = layer.fillColor
            if (layer.secondFillColor != null) {
                shader = LinearGradient(
                    0f, geo.bubbleRect.top,
                    0f, geo.bubbleRect.bottom,
                    layer.fillColor, layer.secondFillColor,
                    Shader.TileMode.CLAMP
                )
            }
        }

        val strokePaint = if (layer.strokeWidthRatio > 0.005f) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(2f, textSize * layer.strokeWidthRatio)
                strokeJoin = Paint.Join.ROUND
                color = layer.strokeColor
                if (layer.style == BalloonStyle.WHISPER) {
                    pathEffect = DashPathEffect(floatArrayOf(textSize * 0.45f, textSize * 0.28f), 0f)
                }
            }
        } else null

        val hasShadow = layer.shadowColor != null &&
            (abs(layer.shadowOffsetX) > 0.001f || abs(layer.shadowOffsetY) > 0.001f)
        val shadowPaint = if (hasShadow) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = layer.shadowColor!!
            }
        } else null

        val layerBounds = RectF(
            geo.bounds.left - textSize * 0.6f,
            geo.bounds.top - textSize * 0.6f,
            geo.bounds.right + textSize * 0.6f,
            geo.bounds.bottom + textSize * 0.6f
        )

        withCompositeLayer(canvas, layerBounds, layer.opacity, layer.blendMode) { useReplaceDirect ->
            if (useReplaceDirect) {
                val replaceMode = PorterDuffXfermode(PorterDuff.Mode.SRC)
                listOfNotNull(shadowPaint, fillPaint, strokePaint).forEach { p ->
                    p.xfermode = replaceMode
                    p.alpha = (p.alpha * layer.opacity.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
                }
            }

            val sx = layer.shadowOffsetX * textSize
            val sy = layer.shadowOffsetY * textSize

            if (shadowPaint != null) {
                canvas.save()
                canvas.translate(sx, sy)
                canvas.drawPath(geo.combinedPath, shadowPaint)
                if (layer.style == BalloonStyle.THOUGHT && geo.showTail) {
                    drawThoughtDots(canvas, geo, shadowPaint, null)
                }
                canvas.restore()
            }

            canvas.drawPath(geo.combinedPath, fillPaint)
            if (strokePaint != null) {
                canvas.drawPath(geo.combinedPath, strokePaint)
            }

            if (layer.style == BalloonStyle.THOUGHT && geo.showTail) {
                drawThoughtDots(canvas, geo, fillPaint, strokePaint)
            }

            canvas.save()
            val textOffsetX = when (layer.alignment) {
                TitleAlign.LEFT -> geo.bubbleRect.left + textSize * 0.88f
                TitleAlign.CENTER -> -geo.maxTextW / 2f
                TitleAlign.RIGHT -> geo.bubbleRect.right - textSize * 0.88f - geo.maxTextW
            }
            canvas.translate(textOffsetX, -geo.textH / 2f)
            if (useReplaceDirect) {
                geo.layout.paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC)
                geo.layout.paint.alpha = (Color.alpha(layer.textColor) * layer.opacity.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
            }
            geo.layout.draw(canvas)
            canvas.restore()
        }

        if (isSelected) {
            val pad = textSize * 0.2f
            val box = RectF(
                geo.bounds.left - pad,
                geo.bounds.top - pad,
                geo.bounds.right + pad,
                geo.bounds.bottom + pad
            )
            drawSelectionBox(canvas, box, canvasW)
        }
    }

    private fun drawThoughtDots(
        canvas: Canvas,
        geo: BalloonGeometry,
        fillPaint: Paint,
        strokePaint: Paint?
    ) {
        val r1 = geo.textSize * 0.27f
        val r2 = geo.textSize * 0.16f
        val y1 = if (geo.tailOnTop) geo.bubbleRect.top - r1 * 1.4f else geo.bubbleRect.bottom + r1 * 1.4f
        val y2 = if (geo.tailOnTop) y1 - r1 * 1.6f else y1 + r1 * 1.6f
        canvas.drawCircle(geo.tailAnchorX, y1, r1, fillPaint)
        if (strokePaint != null) canvas.drawCircle(geo.tailAnchorX, y1, r1, strokePaint)
        canvas.drawCircle(geo.tailTipX, y2, r2, fillPaint)
        if (strokePaint != null) canvas.drawCircle(geo.tailTipX, y2, r2, strokePaint)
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

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
            applyBlendMode(this, layer.blendMode)
        }

        canvas.save()
        if (layer.flipX || layer.flipY) {
            canvas.scale(if (layer.flipX) -1f else 1f, if (layer.flipY) -1f else 1f)
        }
        canvas.drawBitmap(layer.bitmap, null, dst, paint)
        canvas.restore()

        if (isSelected) {
            drawSelectionBox(canvas, dst, canvasW)
        }
        canvas.restore()
    }

    private fun applyBlendMode(paint: Paint, mode: LayerBlendMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            paint.blendMode = when (mode) {
                LayerBlendMode.NORMAL -> BlendMode.SRC_OVER
                LayerBlendMode.ADD -> BlendMode.PLUS
                LayerBlendMode.MULTIPLY -> BlendMode.MULTIPLY
                LayerBlendMode.REPLACE -> BlendMode.SRC
            }
        } else {
            paint.xfermode = when (mode) {
                LayerBlendMode.NORMAL -> null
                LayerBlendMode.ADD -> PorterDuffXfermode(PorterDuff.Mode.ADD)
                LayerBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                LayerBlendMode.REPLACE -> PorterDuffXfermode(PorterDuff.Mode.SRC)
            }
        }
    }

    private inline fun withCompositeLayer(
        canvas: Canvas,
        bounds: RectF,
        opacity: Float,
        blendMode: LayerBlendMode,
        block: (useReplaceDirect: Boolean) -> Unit
    ) {
        val clamped = opacity.coerceIn(0f, 1f)
        if (clamped >= 0.999f && blendMode == LayerBlendMode.NORMAL) {
            block(false)
            return
        }
        if (blendMode == LayerBlendMode.REPLACE) {
            block(true)
            return
        }
        val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (clamped * 255f).toInt().coerceIn(0, 255)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                this.blendMode = when (blendMode) {
                    LayerBlendMode.NORMAL -> BlendMode.SRC_OVER
                    LayerBlendMode.ADD -> BlendMode.PLUS
                    LayerBlendMode.MULTIPLY -> BlendMode.MULTIPLY
                    LayerBlendMode.REPLACE -> BlendMode.SRC_OVER
                }
            } else if (blendMode == LayerBlendMode.ADD) {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            }
        }
        val saveId = canvas.saveLayer(bounds, layerPaint)
        block(false)
        canvas.restoreToCount(saveId)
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
