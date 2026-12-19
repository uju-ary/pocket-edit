package com.uju.pocketedit.state

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uju.pocketedit.graphics.BitmapExporter
import com.uju.pocketedit.graphics.ImageEffects
import com.uju.pocketedit.model.AdjustType
import com.uju.pocketedit.model.BalloonLayer
import com.uju.pocketedit.model.BalloonStyle
import com.uju.pocketedit.model.EditorLayer
import com.uju.pocketedit.model.EditorUiState
import com.uju.pocketedit.model.EffectType
import com.uju.pocketedit.model.ImageLayer
import com.uju.pocketedit.model.TailSide
import com.uju.pocketedit.model.TitleLayer
import com.uju.pocketedit.model.withTransform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class HistorySnapshot(
    val baseBitmap: Bitmap?,
    val layers: List<EditorLayer>
)

class EditorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<HistorySnapshot>()
    private val redoStack = ArrayDeque<HistorySnapshot>()
    private var isTransforming = false

    fun setBaseBitmap(bitmap: Bitmap) {
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                baseBitmap = bitmap,
                originalBitmap = bitmap,
                layers = emptyList(),
                selectedLayerId = null,
                canUndo = false,
                canRedo = false
            )
        }
    }

    fun newBlankPicture(width: Int = 1080, height: Int = 1080) {
        setBaseBitmap(ImageEffects.createBlankBitmap(width, height))
    }

    fun addOrUpdateTitle(
        editId: String?,
        text: String,
        fillColor: Int,
        strokeColor: Int,
        strokeWidthRatio: Float
    ) {
        if (text.isBlank()) return
        saveUndoSnapshot()
        if (editId == null) {
            val newLayer = TitleLayer(
                text = text.trim(),
                fillColor = fillColor,
                strokeColor = strokeColor,
                strokeWidthRatio = strokeWidthRatio
            )
            _uiState.update {
                it.copy(
                    layers = it.layers + newLayer,
                    selectedLayerId = newLayer.id,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    layers = state.layers.map { layer ->
                        if (layer is TitleLayer && layer.id == editId) {
                            layer.copy(
                                text = text.trim(),
                                fillColor = fillColor,
                                strokeColor = strokeColor,
                                strokeWidthRatio = strokeWidthRatio
                            )
                        } else layer
                    },
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    fun addOrUpdateBalloon(
        editId: String?,
        text: String,
        style: BalloonStyle,
        tailSide: TailSide
    ) {
        if (text.isBlank()) return
        saveUndoSnapshot()
        if (editId == null) {
            val newLayer = BalloonLayer(
                text = text.trim(),
                style = style,
                tailSide = tailSide
            )
            _uiState.update {
                it.copy(
                    layers = it.layers + newLayer,
                    selectedLayerId = newLayer.id,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    layers = state.layers.map { layer ->
                        if (layer is BalloonLayer && layer.id == editId) {
                            layer.copy(
                                text = text.trim(),
                                style = style,
                                tailSide = tailSide
                            )
                        } else layer
                    },
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    fun addOverlayImage(bitmap: Bitmap) {
        saveUndoSnapshot()
        val layer = ImageLayer(bitmap = bitmap)
        _uiState.update {
            it.copy(
                layers = it.layers + layer,
                selectedLayerId = layer.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun applyAdjust(type: AdjustType, value: Float) {
        val base = _uiState.value.baseBitmap ?: return
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val result = ImageEffects.applyAdjust(base, type, value)
            saveUndoSnapshot()
            _uiState.update {
                it.copy(
                    baseBitmap = result,
                    isProcessing = false,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    fun applyEffect(effect: EffectType) {
        val base = _uiState.value.baseBitmap ?: return
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val result = ImageEffects.applyEffect(base, effect)
            saveUndoSnapshot()
            _uiState.update {
                it.copy(
                    baseBitmap = result,
                    isProcessing = false,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    fun rotateBase(clockwise: Boolean) {
        val base = _uiState.value.baseBitmap ?: return
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val result = ImageEffects.rotate90(base, clockwise)
            saveUndoSnapshot()
            _uiState.update {
                it.copy(
                    baseBitmap = result,
                    isProcessing = false,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    fun flipBaseHorizontal() {
        val base = _uiState.value.baseBitmap ?: return
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val result = ImageEffects.flipHorizontal(base)
            saveUndoSnapshot()
            _uiState.update {
                it.copy(
                    baseBitmap = result,
                    isProcessing = false,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    fun resetToOriginal() {
        val original = _uiState.value.originalBitmap ?: return
        saveUndoSnapshot()
        _uiState.update {
            it.copy(
                baseBitmap = original,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                message = "Photo reset to original"
            )
        }
    }

    fun selectLayer(id: String?) {
        _uiState.update { it.copy(selectedLayerId = id) }
    }

    fun bringSelectedToFront() {
        val id = _uiState.value.selectedLayerId ?: return
        val target = _uiState.value.layers.firstOrNull { it.id == id } ?: return
        saveUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.filterNot { it.id == id } + target,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun deleteSelectedLayer() {
        val selectedId = _uiState.value.selectedLayerId ?: return
        saveUndoSnapshot()
        _uiState.update { state ->
            val updated = state.layers.filterNot { it.id == selectedId }
            state.copy(
                layers = updated,
                selectedLayerId = updated.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun transformSelectedLayer(
        panX: Float,
        panY: Float,
        zoom: Float,
        rotationDelta: Float,
        canvasW: Float,
        canvasH: Float
    ) {
        if (canvasW <= 0f || canvasH <= 0f) return
        val selectedId = _uiState.value.selectedLayerId ?: return

        if (!isTransforming) {
            saveUndoSnapshot()
            isTransforming = true
        }

        _uiState.update { state ->
            val updated = state.layers.map { layer ->
                if (layer.id != selectedId) return@map layer
                layer.withTransform(
                    normX = (layer.normX + panX / canvasW).coerceIn(0f, 1f),
                    normY = (layer.normY + panY / canvasH).coerceIn(0f, 1f),
                    scale = (layer.scale * zoom).coerceIn(0.2f, 5f),
                    rotationDeg = (layer.rotationDeg + rotationDelta) % 360f
                )
            }
            state.copy(
                layers = updated,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun endGesture() {
        isTransforming = false
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value
        redoStack.addLast(HistorySnapshot(current.baseBitmap, current.layers))
        val prev = undoStack.removeLast()
        _uiState.update {
            it.copy(
                baseBitmap = prev.baseBitmap,
                layers = prev.layers,
                selectedLayerId = prev.layers.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value
        undoStack.addLast(HistorySnapshot(current.baseBitmap, current.layers))
        val next = redoStack.removeLast()
        _uiState.update {
            it.copy(
                baseBitmap = next.baseBitmap,
                layers = next.layers,
                selectedLayerId = next.layers.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun exportImage(context: Context, shareAfter: Boolean = false) {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        if (state.isSaving) return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = BitmapExporter.saveToGallery(context, base, state.layers)
            val uri = result.getOrNull()
            if (shareAfter && uri != null) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share picture via"))
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    message = if (result.isSuccess) {
                        "Saved to Pictures/PocketEdit"
                    } else {
                        "Save failed: ${result.exceptionOrNull()?.localizedMessage}"
                    }
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun saveUndoSnapshot() {
        val state = _uiState.value
        undoStack.addLast(HistorySnapshot(state.baseBitmap, state.layers))
        if (undoStack.size > 20) undoStack.removeFirst()
        redoStack.clear()
    }
}
