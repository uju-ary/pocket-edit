package com.uju.pocketedit.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.uju.pocketedit.graphics.LayerRenderer
import com.uju.pocketedit.model.EditorLayer

@Composable
fun EditorCanvas(
    baseBitmap: Bitmap,
    layers: List<EditorLayer>,
    selectedLayerId: String?,
    onTransform: (Float, Float, Float, Float, Float, Float) -> Unit,
    onGestureEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val boxW = constraints.maxWidth.toFloat()
        val boxH = constraints.maxHeight.toFloat()
        if (boxW <= 0f || boxH <= 0f || baseBitmap.height <= 0) return@BoxWithConstraints

        val imgRatio = baseBitmap.width.toFloat() / baseBitmap.height.toFloat()
        val boxRatio = boxW / boxH
        val fittedW: Float
        val fittedH: Float
        if (imgRatio > boxRatio) {
            fittedW = boxW
            fittedH = boxW / imgRatio
        } else {
            fittedH = boxH
            fittedW = boxH * imgRatio
        }

        val density = LocalDensity.current
        val widthDp = with(density) { fittedW.toDp() }
        val heightDp = with(density) { fittedH.toDp() }

        Canvas(
            modifier = Modifier
                .size(widthDp, heightDp)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.none { it.pressed }) {
                                onGestureEnd()
                            }
                        }
                    }
                }
                .pointerInput(selectedLayerId, fittedW, fittedH) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        if (selectedLayerId != null) {
                            onTransform(pan.x, pan.y, zoom, rotation, fittedW, fittedH)
                        }
                    }
                }
        ) {
            LayerRenderer.drawAll(
                canvas = drawContext.canvas.nativeCanvas,
                baseBitmap = baseBitmap,
                layers = layers,
                selectedLayerId = selectedLayerId,
                width = size.width,
                height = size.height,
                showSelection = true
            )
        }
    }
}
