package com.uju.pocketedit.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.uju.pocketedit.graphics.BitmapExporter
import com.uju.pocketedit.model.BalloonLayer
import com.uju.pocketedit.model.ImageLayer
import com.uju.pocketedit.model.TitleLayer
import com.uju.pocketedit.state.EditorViewModel
import com.uju.pocketedit.ui.components.AddBalloonDialog
import com.uju.pocketedit.ui.components.AddTitleDialog
import com.uju.pocketedit.ui.components.EditorCanvas
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(viewModel: EditorViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showTitleDialog by remember { mutableStateOf(false) }
    var showBalloonDialog by remember { mutableStateOf(false) }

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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("PocketEdit") },
                actions = {
                    IconButton(onClick = viewModel::undo, enabled = state.canUndo) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = viewModel::redo, enabled = state.canRedo) {
                        Icon(Icons.Default.Redo, contentDescription = "Redo")
                    }
                    if (state.isSaving) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    } else {
                        IconButton(
                            onClick = { viewModel.exportImage(context) },
                            enabled = state.baseBitmap != null
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Export")
                        }
                    }
                }
            )
        },
        bottomBar = {
            BottomAppBar {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ToolButton(
                        icon = Icons.Default.PhotoLibrary,
                        label = "Foto",
                        onClick = { basePhotoPicker.launch(imageRequest) }
                    )
                    ToolButton(
                        icon = Icons.Default.Title,
                        label = "Title",
                        enabled = state.baseBitmap != null,
                        onClick = { showTitleDialog = true }
                    )
                    ToolButton(
                        icon = Icons.Default.ChatBubbleOutline,
                        label = "Balloon",
                        enabled = state.baseBitmap != null,
                        onClick = { showBalloonDialog = true }
                    )
                    ToolButton(
                        icon = Icons.Default.AddPhotoAlternate,
                        label = "Insert",
                        enabled = state.baseBitmap != null,
                        onClick = { overlayPhotoPicker.launch(imageRequest) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF161616))
        ) {
            val baseBmp = state.baseBitmap
            if (baseBmp == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Pilih foto untuk mulai mengedit",
                            color = Color.LightGray,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Button(onClick = { basePhotoPicker.launch(imageRequest) }) {
                            Text("Pilih Foto")
                        }
                    }
                }
            } else {
                EditorCanvas(
                    baseBitmap = baseBmp,
                    layers = state.layers,
                    selectedLayerId = state.selectedLayerId,
                    onTransform = viewModel::transformSelectedLayer,
                    onGestureEnd = viewModel::endGesture,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(12.dp)
                )

                if (state.layers.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF202020))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.layers.forEachIndexed { idx, layer ->
                                val label = when (layer) {
                                    is TitleLayer -> "Teks ${idx + 1}"
                                    is BalloonLayer -> "Balon ${idx + 1}"
                                    is ImageLayer -> "Gambar ${idx + 1}"
                                }
                                FilterChip(
                                    selected = layer.id == state.selectedLayerId,
                                    onClick = { viewModel.selectLayer(layer.id) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        IconButton(
                            onClick = viewModel::deleteSelectedLayer,
                            enabled = state.selectedLayerId != null
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Hapus layer",
                                tint = Color(0xFFEF5350)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTitleDialog) {
        AddTitleDialog(
            onDismiss = { showTitleDialog = false },
            onConfirm = { text, fill, stroke ->
                viewModel.addTitle(text, fill, stroke)
                showTitleDialog = false
            }
        )
    }

    if (showBalloonDialog) {
        AddBalloonDialog(
            onDismiss = { showBalloonDialog = false },
            onConfirm = { text, tailSide ->
                viewModel.addBalloon(text, tailSide)
                showBalloonDialog = false
            }
        )
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, enabled = enabled) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
