package com.uju.pocketedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.uju.pocketedit.graphics.BitmapExporter
import com.uju.pocketedit.model.AdjustType
import com.uju.pocketedit.model.BalloonLayer
import com.uju.pocketedit.model.EffectType
import com.uju.pocketedit.model.TitleLayer
import com.uju.pocketedit.model.shortLabel
import com.uju.pocketedit.state.EditorViewModel
import com.uju.pocketedit.ui.components.AdjustValueDialog
import com.uju.pocketedit.ui.components.BalloonEditorDialog
import com.uju.pocketedit.ui.components.ClassicMenuDialog
import com.uju.pocketedit.ui.components.ConfirmDialog
import com.uju.pocketedit.ui.components.EditorCanvas
import com.uju.pocketedit.ui.components.LayerBlendDialog
import com.uju.pocketedit.ui.components.MenuEntry
import com.uju.pocketedit.ui.components.TitleEditorDialog
import kotlinx.coroutines.launch

private enum class ActivePopup {
    NONE, GET_PICTURE, ADJUST, EFFECT, STICKER, LAYER_ACTIONS, ARRANGE, EXPORT
}

@Composable
fun EditorScreen(viewModel: EditorViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activePopup by remember { mutableStateOf(ActivePopup.NONE) }
    var activeAdjust by remember { mutableStateOf<AdjustType?>(null) }
    var showTitleDialog by remember { mutableStateOf(false) }
    var editingTitle by remember { mutableStateOf<TitleLayer?>(null) }
    var showBalloonDialog by remember { mutableStateOf(false) }
    var editingBalloon by remember { mutableStateOf<BalloonLayer?>(null) }
    var showBlendDialog by remember { mutableStateOf(false) }
    var showFlattenConfirm by remember { mutableStateOf(false) }

    val basePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = BitmapExporter.decodeBitmap(context, uri, maxDimension = 1600)
                if (bmp != null) viewModel.setBaseBitmap(bmp)
            }
        }
    }

    val overlayPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = BitmapExporter.decodeBitmap(context, uri, maxDimension = 1024)
                if (bmp != null) viewModel.addOverlayImage(bmp)
            }
        }
    }

    LaunchedEffect(state.message) {
        val msg = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    val imageRequest = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    val selectedLayer = state.layers.firstOrNull { it.id == state.selectedLayerId }

    Scaffold(
        containerColor = Color(0xFF111111),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (state.baseBitmap != null) {
                Column(modifier = Modifier.background(Color(0xFF222222))) {
                    if (state.layers.isNotEmpty() && !state.stickersVisible) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF2F2F2F))
                                .clickable { viewModel.toggleStickersVisible() }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Stickers hidden (${state.layers.size}) — Tap to Show",
                                color = Color(0xFF33B5E5),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else if (state.layers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .background(Color(0xFF1A1A1A))
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                state.layers.forEachIndexed { idx, layer ->
                                    val selected = layer.id == state.selectedLayerId
                                    Box(
                                        modifier = Modifier
                                            .background(if (selected) Color(0xFF007AFF) else Color(0xFF333333))
                                            .clickable {
                                                if (selected) {
                                                    activePopup = ActivePopup.LAYER_ACTIONS
                                                } else {
                                                    viewModel.selectLayer(layer.id)
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(layer.shortLabel(idx + 1), color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                            if (selectedLayer is TitleLayer || selectedLayer is BalloonLayer) {
                                IconButton(
                                    onClick = {
                                        if (selectedLayer is TitleLayer) {
                                            editingTitle = selectedLayer
                                            showTitleDialog = true
                                        } else if (selectedLayer is BalloonLayer) {
                                            editingBalloon = selectedLayer
                                            showBalloonDialog = true
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (selectedLayer != null) {
                                IconButton(
                                    onClick = { activePopup = ActivePopup.LAYER_ACTIONS },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "More Actions", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = viewModel::deleteSelectedLayer,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF5350), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = Color(0xFF333333))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(Color(0xFF222222)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomBarTab("Adjust") { activePopup = ActivePopup.ADJUST }
                        BottomBarDivider()
                        BottomBarTab("Effect") { activePopup = ActivePopup.EFFECT }
                        BottomBarDivider()
                        BottomBarTab("Sticker") { activePopup = ActivePopup.STICKER }
                        BottomBarDivider()
                        BottomBarTab("Export") { activePopup = ActivePopup.EXPORT }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF111111))
        ) {
            val baseBmp = state.baseBitmap
            if (baseBmp == null) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "PocketEdit",
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .background(Color(0xFF222222))
                            .border(1.dp, Color(0xFF007AFF))
                            .clickable { activePopup = ActivePopup.GET_PICTURE }
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = Color(0xFF33B5E5)
                        )
                        Text("Get a Picture", color = Color.White, fontSize = 18.sp)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(Color(0xCC111111))
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { activePopup = ActivePopup.GET_PICTURE },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = "Get Picture", tint = Color(0xFFBEBEBE), modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = viewModel::undo,
                                enabled = state.canUndo,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Default.Undo, contentDescription = "Undo", tint = if (state.canUndo) Color.White else Color(0xFF555555), modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = viewModel::redo,
                                enabled = state.canRedo,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Default.Redo, contentDescription = "Redo", tint = if (state.canRedo) Color.White else Color(0xFF555555), modifier = Modifier.size(20.dp))
                            }
                            if (state.layers.isNotEmpty()) {
                                IconButton(
                                    onClick = viewModel::toggleStickersVisible,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        if (state.stickersVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (state.stickersVisible) "Hide Stickers" else "Show Stickers",
                                        tint = if (state.stickersVisible) Color(0xFFBEBEBE) else Color(0xFF33B5E5),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        if (state.isSaving || state.isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 12.dp).size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF33B5E5)
                            )
                        } else if (state.selectedLayerId != null && state.stickersVisible) {
                            IconButton(
                                onClick = { viewModel.selectLayer(null) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Done", tint = Color(0xFF4CAF50))
                            }
                        }
                    }

                    EditorCanvas(
                        baseBitmap = baseBmp,
                        layers = state.layers,
                        selectedLayerId = state.selectedLayerId,
                        stickersVisible = state.stickersVisible,
                        showGuideX = state.showGuideX,
                        showGuideY = state.showGuideY,
                        onTap = viewModel::handleCanvasTap,
                        onDoubleTap = { x, y, w, h ->
                            when (val hit = viewModel.findLayerAt(x, y, w, h)) {
                                is TitleLayer -> {
                                    viewModel.selectLayer(hit.id)
                                    editingTitle = hit
                                    showTitleDialog = true
                                }
                                is BalloonLayer -> {
                                    viewModel.selectLayer(hit.id)
                                    editingBalloon = hit
                                    showBalloonDialog = true
                                }
                                else -> Unit
                            }
                        },
                        onTransform = viewModel::transformSelectedLayer,
                        onGestureEnd = viewModel::endGesture,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(6.dp)
                    )
                }
            }
        }
    }

    when (activePopup) {
        ActivePopup.GET_PICTURE -> ClassicMenuDialog(
            title = "Get Picture from",
            entries = listOf(
                MenuEntry("Photo", "Choose from gallery") {
                    basePhotoPicker.launch(imageRequest)
                },
                MenuEntry("New Blank Picture", "1080 × 1080 white canvas") {
                    viewModel.newBlankPicture(1080, 1080)
                }
            ),
            onDismiss = { activePopup = ActivePopup.NONE }
        )
        ActivePopup.ADJUST -> ClassicMenuDialog(
            title = "Adjust",
            entries = listOf(
                MenuEntry("Color Adjustments", isHeader = true),
                MenuEntry("Brightness") { activeAdjust = AdjustType.BRIGHTNESS },
                MenuEntry("Contrast") { activeAdjust = AdjustType.CONTRAST },
                MenuEntry("Saturation") { activeAdjust = AdjustType.SATURATION },
                MenuEntry("Exposure") { activeAdjust = AdjustType.EXPOSURE },
                MenuEntry("Temperature") { activeAdjust = AdjustType.TEMPERATURE },
                MenuEntry("Transform Picture", isHeader = true),
                MenuEntry("Rotate 90° Right") { viewModel.rotateBase(clockwise = true) },
                MenuEntry("Rotate 90° Left") { viewModel.rotateBase(clockwise = false) },
                MenuEntry("Flip Horizontal") { viewModel.flipBaseHorizontal() },
                MenuEntry("Reset to Original") { viewModel.resetToOriginal() }
            ),
            onDismiss = { activePopup = ActivePopup.NONE }
        )
        ActivePopup.EFFECT -> ClassicMenuDialog(
            title = "Effect",
            entries = listOf(
                MenuEntry("Photo Effects", isHeader = true),
                MenuEntry("Black & White") { viewModel.applyEffect(EffectType.BLACK_WHITE) },
                MenuEntry("Sepia Toning") { viewModel.applyEffect(EffectType.SEPIA) },
                MenuEntry("Vignette") { viewModel.applyEffect(EffectType.VIGNETTE) },
                MenuEntry("Artistic & Misc", isHeader = true),
                MenuEntry("Invert") { viewModel.applyEffect(EffectType.INVERT) },
                MenuEntry("Pixelize") { viewModel.applyEffect(EffectType.PIXELIZE) },
                MenuEntry("Insert Picture", "Add image layer on top") {
                    overlayPhotoPicker.launch(imageRequest)
                }
            ),
            onDismiss = { activePopup = ActivePopup.NONE }
        )
        ActivePopup.STICKER -> {
            val entries = buildList {
                add(MenuEntry("Add", isHeader = true))
                add(MenuEntry("Title", "Styled text, fonts, gradient, curve & outline") {
                    editingTitle = null
                    showTitleDialog = true
                })
                add(MenuEntry("Word Balloon", "Speech, thought, scream, whisper & caption") {
                    editingBalloon = null
                    showBalloonDialog = true
                })
                add(MenuEntry("Insert Picture", "Add photo or sticker layer") {
                    overlayPhotoPicker.launch(imageRequest)
                })
                add(MenuEntry("View & Guides", isHeader = true))
                if (state.layers.isNotEmpty()) {
                    add(
                        MenuEntry(if (state.stickersVisible) "Hide Stickers" else "Show Stickers") {
                            viewModel.toggleStickersVisible()
                        }
                    )
                }
                add(
                    MenuEntry(
                        title = "Title Guides: ${if (state.titleGuidesEnabled) "On" else "Off"}",
                        subtitle = "Snap stickers to center guides"
                    ) {
                        viewModel.toggleTitleGuides()
                    }
                )
                if (selectedLayer != null && state.stickersVisible) {
                    add(MenuEntry("Selected Sticker", isHeader = true))
                    add(MenuEntry("Sticker Options…", "Edit, arrange, flip, duplicate & blend") {
                        activePopup = ActivePopup.LAYER_ACTIONS
                    })
                }
            }
            ClassicMenuDialog(
                title = "Sticker",
                entries = entries,
                onDismiss = { activePopup = ActivePopup.NONE }
            )
        }
        ActivePopup.LAYER_ACTIONS -> {
            if (selectedLayer != null) {
                val entries = buildList {
                    if (selectedLayer is TitleLayer) {
                        add(MenuEntry("Edit Title", "Text, style, colors, font & curve") {
                            editingTitle = selectedLayer
                            showTitleDialog = true
                        })
                    } else if (selectedLayer is BalloonLayer) {
                        add(MenuEntry("Edit Word Balloon", "Text, shape, pointer, colors & font") {
                            editingBalloon = selectedLayer
                            showBalloonDialog = true
                        })
                    }
                    add(MenuEntry("Duplicate") { viewModel.duplicateSelectedLayer() })
                    add(MenuEntry("Arrange", isHeader = true))
                    add(MenuEntry("Arrange…", "Front, forward, backward, back") {
                        activePopup = ActivePopup.ARRANGE
                    })
                    add(MenuEntry("Transform & Blend", isHeader = true))
                    add(
                        MenuEntry(
                            if (selectedLayer is BalloonLayer) "Flip Pointer Horizontal" else "Flip Horizontal"
                        ) { viewModel.flipSelectedHorizontal() }
                    )
                    add(
                        MenuEntry(
                            if (selectedLayer is BalloonLayer) "Flip Pointer Top / Bottom" else "Flip Vertical"
                        ) { viewModel.flipSelectedVertical() }
                    )
                    add(MenuEntry("Opacity & Blend Mode") { showBlendDialog = true })
                    add(MenuEntry("Blend with Background", "Merge permanently onto picture") {
                        showFlattenConfirm = true
                    })
                    add(MenuEntry("Delete", textColor = Color(0xFFEF5350)) {
                        viewModel.deleteSelectedLayer()
                    })
                }
                ClassicMenuDialog(
                    title = "Sticker Options",
                    entries = entries,
                    onDismiss = { activePopup = ActivePopup.NONE }
                )
            } else {
                activePopup = ActivePopup.NONE
            }
        }
        ActivePopup.ARRANGE -> ClassicMenuDialog(
            title = "Arrange",
            entries = listOf(
                MenuEntry("Bring to Front") { viewModel.bringSelectedToFront() },
                MenuEntry("Bring Forward") { viewModel.bringSelectedForward() },
                MenuEntry("Send Backward") { viewModel.sendSelectedBackward() },
                MenuEntry("Send to Back") { viewModel.sendSelectedToBack() }
            ),
            onDismiss = { activePopup = ActivePopup.NONE }
        )
        ActivePopup.EXPORT -> ClassicMenuDialog(
            title = "Export",
            entries = listOf(
                MenuEntry("Save picture to album", "Pictures/PocketEdit (JPEG)") {
                    viewModel.exportImage(context, shareAfter = false)
                },
                MenuEntry("Share picture via", "Save & open share sheet") {
                    viewModel.exportImage(context, shareAfter = true)
                }
            ),
            onDismiss = { activePopup = ActivePopup.NONE }
        )
        ActivePopup.NONE -> Unit
    }

    val adjustType = activeAdjust
    if (adjustType != null) {
        AdjustValueDialog(
            type = adjustType,
            onDismiss = { activeAdjust = null },
            onApply = { value ->
                viewModel.applyAdjust(adjustType, value)
                activeAdjust = null
            }
        )
    }

    if (showTitleDialog) {
        TitleEditorDialog(
            initial = editingTitle,
            onDismiss = {
                showTitleDialog = false
                editingTitle = null
            },
            onConfirm = { spec ->
                viewModel.addOrUpdateTitle(editingTitle?.id, spec)
                showTitleDialog = false
                editingTitle = null
            }
        )
    }

    if (showBalloonDialog) {
        BalloonEditorDialog(
            initial = editingBalloon,
            onDismiss = {
                showBalloonDialog = false
                editingBalloon = null
            },
            onConfirm = { spec ->
                viewModel.addOrUpdateBalloon(editingBalloon?.id, spec)
                showBalloonDialog = false
                editingBalloon = null
            }
        )
    }

    if (showBlendDialog && selectedLayer != null) {
        LayerBlendDialog(
            initialOpacity = selectedLayer.opacity,
            initialBlendMode = selectedLayer.blendMode,
            onDismiss = { showBlendDialog = false },
            onApply = { opacity, mode ->
                viewModel.updateSelectedStyle(opacity, mode)
                showBlendDialog = false
            }
        )
    }

    if (showFlattenConfirm && selectedLayer != null) {
        ConfirmDialog(
            title = "Blend with Background",
            message = "When applied, the sticker will be a part of the background picture so you will no longer be able to move or edit it afterwards.",
            confirmLabel = "Blend",
            onConfirm = { viewModel.blendSelectedWithBackground() },
            onDismiss = { showFlattenConfirm = false }
        )
    }
}

@Composable
private fun RowScope.BottomBarTab(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BottomBarDivider() {
    Box(
        modifier = Modifier
            .fillMaxHeight(0.55f)
            .background(Color(0xFF444444))
            .size(width = 1.dp, height = 24.dp)
    )
}
