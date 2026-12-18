package com.uju.pocketedit.state

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uju.pocketedit.graphics.BitmapExporter
import com.uju.pocketedit.model.BalloonLayer
import com.uju.pocketedit.model.EditorLayer
import com.uju.pocketedit.model.EditorUiState
import com.uju.pocketedit.model.ImageLayer
import com.uju.pocketedit.model.TailSide
import com.uju.pocketedit.model.TitleLayer
import com.uju.pocketedit.model.withTransform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EditorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<List<EditorLayer>>()
    private val redoStack = ArrayDeque<List<EditorLayer>>()
    private var isTransforming = false

    fun setBaseBitmap(bitmap: Bitmap) {
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                baseBitmap = bitmap,
                layers = emptyList(),
                selectedLayerId = null,
                canUndo = false,
                canRedo = false
            )
        }
    }

    fun addTitle(text: String, fillColor: Int, strokeColor: Int) {
        if (text.isBlank()) return
        val newLayer = TitleLayer(
            text = text.trim(),
            fillColor = fillColor,
            strokeColor = strokeColor
        )
        pushLayer(newLayer)
    }

    fun addBalloon(text: String, tailSide: TailSide) {
        if (text.isBlank()) return
        val newLayer = BalloonLayer(
            text = text.trim(),
            tailSide = tailSide
        )
        pushLayer(newLayer)
    }

    fun addOverlayImage(bitmap: Bitmap) {
        pushLayer(ImageLayer(bitmap = bitmap))
    }

    fun selectLayer(id: String?) {
        _uiState.update { it.copy(selectedLayerId = id) }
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
        val current = _uiState.value.layers
        redoStack.addLast(current)
        val previous = undoStack.removeLast()
        _uiState.update {
            it.copy(
                layers = previous,
                selectedLayerId = previous.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value.layers
        undoStack.addLast(current)
        val next = redoStack.removeLast()
        _uiState.update {
            it.copy(
                layers = next,
                selectedLayerId = next.lastOrNull()?.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun exportImage(context: Context) {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        if (state.isSaving) return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = BitmapExporter.saveToGallery(context, base, state.layers)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    message = if (result.isSuccess) {
                        "Berhasil disimpan ke Pictures/PocketEdit"
                    } else {
                        "Gagal menyimpan: ${result.exceptionOrNull()?.localizedMessage}"
                    }
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun pushLayer(layer: EditorLayer) {
        saveUndoSnapshot()
        _uiState.update {
            it.copy(
                layers = it.layers + layer,
                selectedLayerId = layer.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    private fun saveUndoSnapshot() {
        undoStack.addLast(_uiState.value.layers)
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
    }
}
