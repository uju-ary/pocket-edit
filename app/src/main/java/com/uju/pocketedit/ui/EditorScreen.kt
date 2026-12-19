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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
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
import com.uju.pocketedit.model.ImageLayer
import com.uju.pocketedit.model.TitleLayer
import com.uju.pocketedit.state.EditorViewModel
import com.uju.pocketedit.ui.components.AddBalloonDialog
import com.uju.pocketedit.ui.components.AddTitleDialog
import com.uju.pocketedit.ui.components.AdjustValueDialog
import com.uju.pocketedit.ui.components.ClassicMenuDialog
import com.uju.pocketedit.ui.components.EditorCanvas
import com.uju.pocketedit.ui.components.MenuEntry
import kotlinx.coroutines.launch

private enum class ActivePopup {
    NONE, GET_PICTURE, ADJUST, EFFECT, STICKER, EXPORT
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
                    if (state.layers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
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
                                    val label = when (layer) {
                                        is TitleLayer -> "Title ${idx + 1}"
                                        is BalloonLayer -> "Balloon ${idx + 1}"
                                        is ImageLayer -> "Image ${idx + 1}"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(if (selected) Color(0xFF007AFF) else Color(0xFF333333))
                                            .clickable { viewModel.selectLayer(layer.id) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(label, color = Color.White, fontSize = 12.sp)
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
                                    onClick = viewModel::bringSelectedToFront,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Bring to Front", tint = Color.White, modifier = Modifier.size(18.dp))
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
                        }
                        if (state.isSaving || state.isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 12.dp).size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF33B5E5)
                            )
                        } else if (state.selectedLayerId != null) {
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
        ActivePopup.STICKER -> ClassicMenuDialog(
            title = "Sticker",
            entries = listOf(
                MenuEntry("Title", "Add styled outline text") {
                    editingTitle = null
                    showTitleDialog = true
                },
                MenuEntry("Word Balloon", "Speech, thought, scream & more") {
                    editingBalloon = null
                    showBalloonDialog = true
                },
                MenuEntry("Insert Picture", "Add photo or sticker layer") {
                    overlayPhotoPicker.launch(imageRequest)
                }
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
        val current = editingTitle
        AddTitleDialog(
            initialText = current?.text ?: "",
            initialFill = current?.fillColor ?: 0xFFFFFFFF.toInt(),
            initialStroke = current?.strokeColor ?: 0xFF000000.toInt(),
            initialStrokeRatio = current?.strokeWidthRatio ?: 0.14f,
            isEditing = current != null,
            onDismiss = {
                showTitleDialog = false
                editingTitle = null
            },
            onConfirm = { text, fill, stroke, ratio ->
                viewModel.addOrUpdateTitle(current?.id, text, fill, stroke, ratio)
                showTitleDialog = false
                editingTitle = null
            }
        )
    }

    if (showBalloonDialog) {
        val current = editingBalloon
        AddBalloonDialog(
            initialText = current?.text ?: "",
            initialStyle = current?.style ?: com.uju.pocketedit.model.BalloonStyle.SPEECH,
            initialTail = current?.tailSide ?: com.uju.pocketedit.model.TailSide.LEFT,
            isEditing = current != null,
            onDismiss = {
                showBalloonDialog = false
                editingBalloon = null
            },
            onConfirm = { text, style, tail ->
                viewModel.addOrUpdateBalloon(current?.id, text, style, tail)
                showBalloonDialog = false
                editingBalloon = null
            }
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomBarTab(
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
