package com.uju.pocketedit.state

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uju.pocketedit.graphics.BitmapExporter
import com.uju.pocketedit.graphics.ImageEffects
import com.uju.pocketedit.graphics.LayerRenderer
import com.uju.pocketedit.model.AdjustType
import com.uju.pocketedit.model.BalloonLayer
import com.uju.pocketedit.model.EditorLayer
import com.uju.pocketedit.model.EditorUiState
import com.uju.pocketedit.model.EffectType
import com.uju.pocketedit.model.ImageLayer
import com.uju.pocketedit.model.LayerBlendMode
import com.uju.pocketedit.model.TitleLayer
import com.uju.pocketedit.model.duplicateOffset
import com.uju.pocketedit.model.withFlipToggleHorizontal
import com.uju.pocketedit.model.withFlipToggleVertical
import com.uju.pocketedit.model.withStyle
import com.uju.pocketedit.model.withTransform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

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
    private var rawDragX = 0.5f
    private var rawDragY = 0.5f

    fun setBaseBitmap(bitmap: Bitmap) {
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
            it.copy(
                baseBitmap = bitmap,
                originalBitmap = bitmap,
                layers = emptyList(),
                selectedLayerId = null,
                stickersVisible = true,
                showGuideX = false,
                showGuideY = false,
                canUndo = false,
                canRedo = false
            )
        }
    }

    fun newBlankPicture(width: Int = 1080, height: Int = 1080) {
        setBaseBitmap(ImageEffects.createBlankBitmap(width, height))
    }

    fun addOrUpdateTitle(editId: String?, spec: TitleLayer) {
        if (spec.text.isBlank()) return
        saveUndoSnapshot()
        if (editId == null) {
            val newLayer = spec.copy(
                id = UUID.randomUUID().toString(),
                text = spec.text.trim(),
                normX = 0.5f,
                normY = 0.22f
            )
            _uiState.update {
                it.copy(
                    layers = it.layers + newLayer,
                    selectedLayerId = newLayer.id,
                    stickersVisible = true,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    layers = state.layers.map { layer ->
                        if (layer is TitleLayer && layer.id == editId) {
                            spec.copy(
                                id = editId,
                                text = spec.text.trim(),
                                normX = layer.normX,
                                normY = layer.normY,
                                rotationDeg = layer.rotationDeg
                            )
                        } else layer
                    },
                    stickersVisible = true,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        }
    }

    fun addOrUpdateBalloon(editId: String?, spec: BalloonLayer) {
        if (spec.text.isBlank()) return
        saveUndoSnapshot()
        if (editId == null) {
            val newLayer = spec.copy(
                id = UUID.randomUUID().toString(),
                text = spec.text.trim(),
                normX = 0.5f,
                normY = 0.42f
            )
            _uiState.update {
                it.copy(
                    layers = it.layers + newLayer,
                    selectedLayerId = newLayer.id,
                    stickersVisible = true,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty()
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    layers = state.layers.map { layer ->
                        if (layer is BalloonLayer && layer.id == editId) {
                            spec.copy(
                                id = editId,
                                text = spec.text.trim(),
                                normX = layer.normX,
                                normY = layer.normY,
                                rotationDeg = layer.rotationDeg
                            )
                        } else layer
                    },
                    stickersVisible = true,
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
                stickersVisible = true,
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

    fun toggleStickersVisible() {
        _uiState.update {
            val next = !it.stickersVisible
            it.copy(
                stickersVisible = next,
                showGuideX = false,
                showGuideY = false,
                message = if (next) "Stickers shown" else "Stickers hidden"
            )
        }
    }

    fun toggleTitleGuides() {
        _uiState.update {
            val next = !it.titleGuidesEnabled
            it.copy(
                titleGuidesEnabled = next,
                showGuideX = false,
                showGuideY = false,
                message = if (next) "Title guides enabled" else "Title guides disabled"
            )
        }
    }

    fun duplicateSelectedLayer() {
        val selectedId = _uiState.value.selectedLayerId ?: return
        val target = _uiState.value.layers.firstOrNull { it.id == selectedId } ?: return
        saveUndoSnapshot()
        val copy = target.duplicateOffset()
        _uiState.update { state ->
            state.copy(
                layers = state.layers + copy,
                selectedLayerId = copy.id,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                message = "Sticker duplicated"
            )
        }
    }

    fun bringSelectedToFront() {
        val id = _uiState.value.selectedLayerId ?: return
        val target = _uiState.value.layers.firstOrNull { it.id == id } ?: return
        if (_uiState.value.layers.lastOrNull()?.id == id) return
        saveUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.filterNot { it.id == id } + target,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun bringSelectedForward() {
        val id = _uiState.value.selectedLayerId ?: return
        val list = _uiState.value.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0 || idx >= list.lastIndex) return
        saveUndoSnapshot()
        val item = list.removeAt(idx)
        list.add(idx + 1, item)
        _uiState.update {
            it.copy(layers = list, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    fun sendSelectedBackward() {
        val id = _uiState.value.selectedLayerId ?: return
        val list = _uiState.value.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx <= 0) return
        saveUndoSnapshot()
        val item = list.removeAt(idx)
        list.add(idx - 1, item)
        _uiState.update {
            it.copy(layers = list, canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
    }

    fun sendSelectedToBack() {
        val id = _uiState.value.selectedLayerId ?: return
        val target = _uiState.value.layers.firstOrNull { it.id == id } ?: return
        if (_uiState.value.layers.firstOrNull()?.id == id) return
        saveUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = listOf(target) + state.layers.filterNot { it.id == id },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun flipSelectedHorizontal() {
        val id = _uiState.value.selectedLayerId ?: return
        saveUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { layer ->
                    if (layer.id == id) layer.withFlipToggleHorizontal() else layer
                },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun flipSelectedVertical() {
        val id = _uiState.value.selectedLayerId ?: return
        saveUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { layer ->
                    if (layer.id == id) layer.withFlipToggleVertical() else layer
                },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun updateSelectedStyle(opacity: Float, blendMode: LayerBlendMode) {
        val id = _uiState.value.selectedLayerId ?: return
        saveUndoSnapshot()
        _uiState.update { state ->
            state.copy(
                layers = state.layers.map { layer ->
                    if (layer.id == id) layer.withStyle(opacity, blendMode) else layer
                },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun blendSelectedWithBackground() {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        val id = state.selectedLayerId ?: return
        val target = state.layers.firstOrNull { it.id == id } ?: return

        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val merged = withContext(Dispatchers.Default) {
                LayerRenderer.renderSingleLayerOnto(base, target)
            }
            saveUndoSnapshot()
            _uiState.update { current ->
                val remaining = current.layers.filterNot { it.id == id }
                current.copy(
                    baseBitmap = merged,
                    layers = remaining,
                    selectedLayerId = remaining.lastOrNull()?.id,
                    isProcessing = false,
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                    message = "Blended with background"
                )
            }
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

    fun handleCanvasTap(x: Float, y: Float, canvasW: Float, canvasH: Float) {
        val state = _uiState.value
        if (!state.stickersVisible) return
        val hitId = LayerRenderer.hitTestLayer(state.layers, x, y, canvasW, canvasH)
        _uiState.update { it.copy(selectedLayerId = hitId) }
    }

    fun findLayerAt(x: Float, y: Float, canvasW: Float, canvasH: Float): EditorLayer? {
        val state = _uiState.value
        if (!state.stickersVisible) return null
        val hitId = LayerRenderer.hitTestLayer(state.layers, x, y, canvasW, canvasH) ?: return null
        return state.layers.firstOrNull { it.id == hitId }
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
        val stateSnapshot = _uiState.value
        if (!stateSnapshot.stickersVisible) return
        val selectedId = stateSnapshot.selectedLayerId ?: return
        val currentLayer = stateSnapshot.layers.firstOrNull { it.id == selectedId } ?: return

        if (!isTransforming) {
            saveUndoSnapshot()
            isTransforming = true
            rawDragX = currentLayer.normX
            rawDragY = currentLayer.normY
        }

        rawDragX = (rawDragX + panX / canvasW).coerceIn(0f, 1f)
        rawDragY = (rawDragY + panY / canvasH).coerceIn(0f, 1f)

        val snapThreshold = 0.018f
        val snapX = stateSnapshot.titleGuidesEnabled && abs(rawDragX - 0.5f) < snapThreshold
        val snapY = stateSnapshot.titleGuidesEnabled && abs(rawDragY - 0.5f) < snapThreshold
        val targetX = if (snapX) 0.5f else rawDragX
        val targetY = if (snapY) 0.5f else rawDragY

        _uiState.update { state ->
            val updated = state.layers.map { layer ->
                if (layer.id != selectedId) return@map layer
                layer.withTransform(
                    normX = targetX,
                    normY = targetY,
                    scale = (layer.scale * zoom).coerceIn(0.2f, 5f),
                    rotationDeg = (layer.rotationDeg + rotationDelta) % 360f
                )
            }
            state.copy(
                layers = updated,
                showGuideX = snapX,
                showGuideY = snapY,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun endGesture() {
        isTransforming = false
        if (_uiState.value.showGuideX || _uiState.value.showGuideY) {
            _uiState.update { it.copy(showGuideX = false, showGuideY = false) }
        }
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
                showGuideX = false,
                showGuideY = false,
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
                showGuideX = false,
                showGuideY = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun exportImage(context: Context, shareAfter: Boolean = false) {
        val state = _uiState.value
        val base = state.baseBitmap ?: return
        if (state.isSaving) return

        val layersToExport = if (state.stickersVisible) state.layers else emptyList()
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = BitmapExporter.saveToGallery(context, base, layersToExport)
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
                        if (!state.stickersVisible && state.layers.isNotEmpty()) {
                            "Saved to Pictures/PocketEdit (stickers were hidden)"
                        } else {
                            "Saved to Pictures/PocketEdit"
                        }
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
