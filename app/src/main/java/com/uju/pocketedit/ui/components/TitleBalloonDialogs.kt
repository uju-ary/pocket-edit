package com.uju.pocketedit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.uju.pocketedit.graphics.FontManager
import com.uju.pocketedit.graphics.LayerRenderer
import com.uju.pocketedit.model.BalloonLayer
import com.uju.pocketedit.model.BalloonStyle
import com.uju.pocketedit.model.LayerBlendMode
import com.uju.pocketedit.model.TailSide
import com.uju.pocketedit.model.TitleAlign
import com.uju.pocketedit.model.TitleLayer
import kotlin.math.roundToInt

private val TitlePresets: List<TitleLayer> = listOf(
    TitleLayer(text = "Aa", fillColor = 0xFFFFFFFF.toInt(), strokeColor = 0xFF000000.toInt(), strokeWidthRatio = 0.14f, shadowColor = 0xAA000000.toInt()),
    TitleLayer(text = "Aa", fillColor = 0xFFFFEB3B.toInt(), secondFillColor = 0xFFFF9800.toInt(), strokeColor = 0xFF000000.toInt(), strokeWidthRatio = 0.15f, shadowColor = 0xCC000000.toInt()),
    TitleLayer(text = "Aa", fillColor = 0xFFFFFFFF.toInt(), secondFillColor = 0xFF33B5E5.toInt(), strokeColor = 0xFF003B73.toInt(), strokeWidthRatio = 0.13f, stroke2Color = 0xFFFFFFFF.toInt(), stroke2WidthRatio = 0.06f),
    TitleLayer(text = "Aa", fillColor = 0xFFFF5252.toInt(), secondFillColor = 0xFF9C0000.toInt(), strokeColor = 0xFFFFFFFF.toInt(), strokeWidthRatio = 0.12f, stroke2Color = 0xFF000000.toInt(), stroke2WidthRatio = 0.06f),
    TitleLayer(text = "Aa", fillColor = 0xFF00E5FF.toInt(), strokeColor = 0xFF002F3A.toInt(), strokeWidthRatio = 0.14f, shadowColor = 0xCC00E5FF.toInt(), shadowOffsetX = 0f, shadowOffsetY = 0.04f),
    TitleLayer(text = "Aa", fillColor = 0xFFFFF59D.toInt(), secondFillColor = 0xFFC79100.toInt(), strokeColor = 0xFF3E2723.toInt(), strokeWidthRatio = 0.14f, shadowColor = 0xCC000000.toInt(), shadowOffsetX = 0.08f, shadowOffsetY = 0.08f),
    TitleLayer(text = "Aa", fillColor = 0xFF76FF03.toInt(), secondFillColor = 0xFF1B5E20.toInt(), strokeColor = 0xFF000000.toInt(), strokeWidthRatio = 0.15f),
    TitleLayer(text = "Aa", fillColor = 0xFFFF4081.toInt(), secondFillColor = 0xFF7B1FA2.toInt(), strokeColor = 0xFFFFFFFF.toInt(), strokeWidthRatio = 0.14f),
    TitleLayer(text = "Aa", fillColor = 0xFF111111.toInt(), strokeColor = 0xFFFFFFFF.toInt(), strokeWidthRatio = 0.16f, shadowColor = null),
    TitleLayer(text = "Aa", fillColor = 0xFFFF8A65.toInt(), secondFillColor = 0xFFE91E63.toInt(), strokeColor = 0xFF21050F.toInt(), strokeWidthRatio = 0.13f, stroke2Color = 0xFFFFEB3B.toInt(), stroke2WidthRatio = 0.05f),
    TitleLayer(text = "Aa", fillColor = 0xFFFFFFFF.toInt(), strokeColor = 0xFF007AFF.toInt(), strokeWidthRatio = 0.16f, shadowColor = 0x99000000.toInt(), shadowOffsetX = 0.07f, shadowOffsetY = 0.07f),
    TitleLayer(text = "Aa", fillColor = 0xFFE0E0E0.toInt(), secondFillColor = 0xFF757575.toInt(), strokeColor = 0xFF111111.toInt(), strokeWidthRatio = 0.14f, shadowColor = 0xCC000000.toInt())
)

private val BalloonPresets: List<BalloonLayer> = listOf(
    BalloonLayer(text = "Hi!", style = BalloonStyle.SPEECH, fillColor = 0xFFFFFFFF.toInt(), strokeColor = 0xFF000000.toInt(), textColor = 0xFF000000.toInt()),
    BalloonLayer(text = "Hi!", style = BalloonStyle.ROUNDED, fillColor = 0xFFFFFFFF.toInt(), strokeColor = 0xFF000000.toInt(), textColor = 0xFF000000.toInt()),
    BalloonLayer(text = "Hi!", style = BalloonStyle.THOUGHT, fillColor = 0xFFFDF6E3.toInt(), strokeColor = 0xFF333333.toInt(), textColor = 0xFF222222.toInt()),
    BalloonLayer(text = "WOW!", style = BalloonStyle.SCREAM, fillColor = 0xFFFFEB3B.toInt(), secondFillColor = 0xFFFF9800.toInt(), strokeColor = 0xFF000000.toInt(), textColor = 0xFFB71C1C.toInt()),
    BalloonLayer(text = "psst", style = BalloonStyle.WHISPER, fillColor = 0xFFE8F5E9.toInt(), strokeColor = 0xFF2E7D32.toInt(), textColor = 0xFF1B5E20.toInt()),
    BalloonLayer(text = "Cap", style = BalloonStyle.CAPTION, fillColor = 0xFFFFF59D.toInt(), strokeColor = 0xFF000000.toInt(), textColor = 0xFF000000.toInt()),
    BalloonLayer(text = "Hi!", style = BalloonStyle.RECTANGLE, fillColor = 0xFF222222.toInt(), strokeColor = 0xFF33B5E5.toInt(), textColor = 0xFFFFFFFF.toInt()),
    BalloonLayer(text = "Hi!", style = BalloonStyle.SPEECH, fillColor = 0xFFE1F5FE.toInt(), secondFillColor = 0xFF81D4FA.toInt(), strokeColor = 0xFF01579B.toInt(), textColor = 0xFF01579B.toInt()),
    BalloonLayer(text = "Hi!", style = BalloonStyle.SPEECH, fillColor = 0xFFFCE4EC.toInt(), secondFillColor = 0xFFF48FB1.toInt(), strokeColor = 0xFF880E4F.toInt(), textColor = 0xFF4A0025.toInt()),
    BalloonLayer(text = "Note", style = BalloonStyle.CAPTION, fillColor = 0xDD111111.toInt(), strokeColor = 0xFFFFFFFF.toInt(), textColor = 0xFFFFFFFF.toInt())
)

@Composable
fun TitleEditorDialog(
    initial: TitleLayer?,
    onDismiss: () -> Unit,
    onConfirm: (TitleLayer) -> Unit
) {
    var draft by remember {
        mutableStateOf(
            initial ?: TitleLayer(
                text = "",
                fillColor = 0xFFFFFFFF.toInt(),
                strokeColor = 0xFF000000.toInt(),
                strokeWidthRatio = 0.14f,
                shadowColor = 0xAA000000.toInt()
            )
        )
    }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Style, 1 = Colors, 2 = Font & More
    var showFontPicker by remember { mutableStateOf(false) }
    var showInsertText by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = 680.dp)
                .background(Color(0xFF161616))
                .border(1.dp, Color(0xFF444444))
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF222222))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Cancel",
                    color = Color(0xFFBEBEBE),
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                )
                Text(
                    if (initial != null) "Edit Title" else "New Title",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                val enabled = draft.text.isNotBlank()
                Text(
                    if (initial != null) "Save" else "Done",
                    color = if (enabled) Color(0xFF4CAF50) else Color(0xFF555555),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable(enabled = enabled) { onConfirm(draft) }
                        .padding(4.dp)
                )
            }

            // Live Preview Box (dialog_title.xml style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(Color(0xFF1E1E1E))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                CheckerboardCanvas(modifier = Modifier.matchParentSize())
                Canvas(modifier = Modifier.matchParentSize()) {
                    LayerRenderer.drawTitlePreview(
                        drawContext.canvas.nativeCanvas,
                        draft,
                        size.width,
                        size.height
                    )
                }
            }

            // Text Input + Plus Button (Insert Text)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1A1A))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = draft.text,
                    onValueChange = { draft = draft.copy(text = it) },
                    placeholder = { Text("Enter your text here", color = Color.Gray, fontSize = 14.sp) },
                    maxLines = 3,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFF333333))
                        .border(1.dp, Color(0xFF555555))
                        .clickable { showInsertText = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Insert Text", tint = Color.White)
                }
            }

            // Preset Styles Strip
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B2B2B))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(TitlePresets) { preset ->
                    Box(
                        modifier = Modifier
                            .size(width = 64.dp, height = 42.dp)
                            .background(Color(0xFF3A3A3A))
                            .border(1.dp, Color(0xFF666666))
                            .clickable {
                                draft = draft.copy(
                                    fillColor = preset.fillColor,
                                    secondFillColor = preset.secondFillColor,
                                    strokeColor = preset.strokeColor,
                                    strokeWidthRatio = preset.strokeWidthRatio,
                                    stroke2Color = preset.stroke2Color,
                                    stroke2WidthRatio = preset.stroke2WidthRatio,
                                    shadowColor = preset.shadowColor,
                                    shadowOffsetX = preset.shadowOffsetX,
                                    shadowOffsetY = preset.shadowOffsetY
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            LayerRenderer.drawTitlePreview(
                                drawContext.canvas.nativeCanvas,
                                preset.copy(fontKey = draft.fontKey, customFontPath = draft.customFontPath),
                                size.width,
                                size.height
                            )
                        }
                    }
                }
            }

            // Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF222222))
            ) {
                listOf("Style", "Colors", "Font & More").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (selected) Color(0xFF007AFF) else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF444444))

            // Controls Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        LabeledSlider(
                            label = "Outline Size",
                            valueText = "${(draft.strokeWidthRatio * 100).roundToInt()}%",
                            value = draft.strokeWidthRatio,
                            range = 0f..0.30f
                        ) { draft = draft.copy(strokeWidthRatio = it) }

                        if (draft.stroke2Color != null) {
                            LabeledSlider(
                                label = "Outline2 Size",
                                valueText = "${(draft.stroke2WidthRatio * 100).roundToInt()}%",
                                value = draft.stroke2WidthRatio,
                                range = 0f..0.28f
                            ) { draft = draft.copy(stroke2WidthRatio = it) }
                        }

                        LabeledSlider(
                            label = "Circular Wrap",
                            valueText = "${(draft.curveAmount * 100).roundToInt()}%",
                            value = draft.curveAmount,
                            range = -1f..1f,
                            onReset = { draft = draft.copy(curveAmount = 0f) }
                        ) { draft = draft.copy(curveAmount = it) }

                        LabeledSlider(
                            label = "Line Height",
                            valueText = "${(draft.lineHeightMultiplier * 100).roundToInt()}%",
                            value = draft.lineHeightMultiplier,
                            range = 0.7f..2.0f,
                            onReset = { draft = draft.copy(lineHeightMultiplier = 1.1f) }
                        ) { draft = draft.copy(lineHeightMultiplier = it) }

                        Text("Alignment", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TitleAlign.entries.forEach { al ->
                                OptionChip(al.label, draft.alignment == al) {
                                    draft = draft.copy(alignment = al)
                                }
                            }
                        }

                        LabeledSlider(
                            label = "Text Size",
                            valueText = "${(draft.scale * 100).roundToInt()}%",
                            value = draft.scale,
                            range = 0.3f..3.5f,
                            onReset = { draft = draft.copy(scale = 1f) }
                        ) { draft = draft.copy(scale = it) }
                    }
                    1 -> {
                        ColorPickerSection("Fill Color", draft.fillColor) { c ->
                            if (c != null) draft = draft.copy(fillColor = c)
                        }
                        ColorPickerSection("Second Fill Color (Gradient)", draft.secondFillColor, allowNone = true) { c ->
                            draft = draft.copy(secondFillColor = c)
                        }
                        ColorPickerSection("Outline Color", draft.strokeColor) { c ->
                            if (c != null) draft = draft.copy(strokeColor = c)
                        }
                        ColorPickerSection("Second Outline Color", draft.stroke2Color, allowNone = true) { c ->
                            draft = draft.copy(stroke2Color = c)
                        }
                        ColorPickerSection("Shadow Color", draft.shadowColor, allowNone = true) { c ->
                            draft = draft.copy(shadowColor = c)
                        }
                        if (draft.shadowColor != null) {
                            LabeledSlider(
                                label = "Shadow X",
                                valueText = "${(draft.shadowOffsetX * 100).roundToInt()}",
                                value = draft.shadowOffsetX,
                                range = -0.25f..0.25f,
                                onReset = { draft = draft.copy(shadowOffsetX = 0f) }
                            ) { draft = draft.copy(shadowOffsetX = it) }
                            LabeledSlider(
                                label = "Shadow Y",
                                valueText = "${(draft.shadowOffsetY * 100).roundToInt()}",
                                value = draft.shadowOffsetY,
                                range = -0.25f..0.25f,
                                onReset = { draft = draft.copy(shadowOffsetY = 0f) }
                            ) { draft = draft.copy(shadowOffsetY = it) }
                        }
                    }
                    2 -> {
                        Text("Font", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF282828))
                                .border(1.dp, Color(0xFF555555))
                                .clickable { showFontPicker = true }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                FontManager.resolveDisplayName(draft.fontKey, draft.customFontPath),
                                color = Color.White,
                                fontSize = 15.sp
                            )
                            Text("Choose Font…", color = Color(0xFF33B5E5), fontSize = 13.sp)
                        }

                        LabeledSlider(
                            label = "Opacity",
                            valueText = "${(draft.opacity * 100).roundToInt()}%",
                            value = draft.opacity,
                            range = 0.05f..1f
                        ) { draft = draft.copy(opacity = it) }

                        Text("Blend Mode", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LayerBlendMode.entries.forEach { mode ->
                                OptionChip(mode.label, draft.blendMode == mode) {
                                    draft = draft.copy(blendMode = mode)
                                }
                            }
                        }

                        Text("Flip", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OptionChip("Flip Horizontal", draft.flipX) {
                                draft = draft.copy(flipX = !draft.flipX)
                            }
                            OptionChip("Flip Vertical", draft.flipY) {
                                draft = draft.copy(flipY = !draft.flipY)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFontPicker) {
        FontPickerDialog(
            selectedKey = draft.fontKey,
            selectedCustomPath = draft.customFontPath,
            onSelect = { opt ->
                draft = draft.copy(fontKey = opt.key, customFontPath = opt.customPath)
            },
            onDismiss = { showFontPicker = false }
        )
    }

    if (showInsertText) {
        InsertTextDialog(
            onInsert = { snippet ->
                val updated = if (draft.text.isBlank()) snippet else "${draft.text} $snippet"
                draft = draft.copy(text = updated)
            },
            onDismiss = { showInsertText = false }
        )
    }
}

@Composable
fun BalloonEditorDialog(
    initial: BalloonLayer?,
    onDismiss: () -> Unit,
    onConfirm: (BalloonLayer) -> Unit
) {
    var draft by remember {
        mutableStateOf(
            initial ?: BalloonLayer(
                text = "",
                style = BalloonStyle.SPEECH,
                tailSide = TailSide.LEFT
            )
        )
    }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Shape, 1 = Colors, 2 = Font & More
    var showFontPicker by remember { mutableStateOf(false) }
    var showInsertText by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = 680.dp)
                .background(Color(0xFF161616))
                .border(1.dp, Color(0xFF444444))
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF222222))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Cancel",
                    color = Color(0xFFBEBEBE),
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                )
                Text(
                    if (initial != null) "Edit Word Balloon" else "New Word Balloon",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                val enabled = draft.text.isNotBlank()
                Text(
                    if (initial != null) "Save" else "Done",
                    color = if (enabled) Color(0xFF4CAF50) else Color(0xFF555555),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable(enabled = enabled) { onConfirm(draft) }
                        .padding(4.dp)
                )
            }

            // Live Preview Box with right-side Flip button (dialog_wordballoon.xml)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(Color(0xFF1E1E1E))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                CheckerboardCanvas(modifier = Modifier.matchParentSize())
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(end = 56.dp)
                ) {
                    LayerRenderer.drawBalloonPreview(
                        drawContext.canvas.nativeCanvas,
                        draft,
                        size.width,
                        size.height
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .background(Color(0xCC2A2A2A))
                        .border(1.dp, Color(0xFF555555))
                        .clickable {
                            val nextTail = when (draft.tailSide) {
                                TailSide.LEFT -> TailSide.RIGHT
                                TailSide.RIGHT -> TailSide.LEFT
                                TailSide.CENTER -> TailSide.RIGHT
                                TailSide.NONE -> TailSide.LEFT
                            }
                            draft = draft.copy(tailSide = nextTail)
                        }
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Flip Pointer", tint = Color.White, modifier = Modifier.size(22.dp))
                    Text("FLIP", color = Color(0xFF33B5E5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Text Input + Plus Button (Insert Text)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1A1A))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = draft.text,
                    onValueChange = { draft = draft.copy(text = it) },
                    placeholder = { Text("Enter your text here", color = Color.Gray, fontSize = 14.sp) },
                    maxLines = 3,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFF333333))
                        .border(1.dp, Color(0xFF555555))
                        .clickable { showInsertText = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Insert Text", tint = Color.White)
                }
            }

            // Preset Balloon Styles Strip
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2B2B2B))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(BalloonPresets) { preset ->
                    Box(
                        modifier = Modifier
                            .size(width = 68.dp, height = 46.dp)
                            .background(Color(0xFF3A3A3A))
                            .border(1.dp, Color(0xFF666666))
                            .clickable {
                                draft = draft.copy(
                                    style = preset.style,
                                    fillColor = preset.fillColor,
                                    secondFillColor = preset.secondFillColor,
                                    strokeColor = preset.strokeColor,
                                    textColor = preset.textColor
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            LayerRenderer.drawBalloonPreview(
                                drawContext.canvas.nativeCanvas,
                                preset,
                                size.width,
                                size.height
                            )
                        }
                    }
                }
            }

            // Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF222222))
            ) {
                listOf("Shape", "Colors", "Font & More").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (selected) Color(0xFF007AFF) else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF444444))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        Text("Balloon Style", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BalloonStyle.entries.forEach { s ->
                                OptionChip(s.label, draft.style == s) {
                                    draft = draft.copy(style = s)
                                }
                            }
                        }

                        if (draft.style != BalloonStyle.CAPTION) {
                            Text("Pointer", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TailSide.entries.forEach { side ->
                                    OptionChip(side.label, draft.tailSide == side) {
                                        draft = draft.copy(tailSide = side)
                                    }
                                }
                            }
                            if (draft.tailSide != TailSide.NONE) {
                                Text("Pointer Position", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OptionChip("Bottom", !draft.flipY) { draft = draft.copy(flipY = false) }
                                    OptionChip("Top", draft.flipY) { draft = draft.copy(flipY = true) }
                                }
                            }
                        }

                        LabeledSlider(
                            label = "Outline Size",
                            valueText = "${(draft.strokeWidthRatio * 100).roundToInt()}%",
                            value = draft.strokeWidthRatio,
                            range = 0f..0.24f
                        ) { draft = draft.copy(strokeWidthRatio = it) }

                        Text("Alignment", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TitleAlign.entries.forEach { al ->
                                OptionChip(al.label, draft.alignment == al) {
                                    draft = draft.copy(alignment = al)
                                }
                            }
                        }

                        LabeledSlider(
                            label = "Line Height",
                            valueText = "${(draft.lineHeightMultiplier * 100).roundToInt()}%",
                            value = draft.lineHeightMultiplier,
                            range = 0.8f..1.9f,
                            onReset = { draft = draft.copy(lineHeightMultiplier = 1.15f) }
                        ) { draft = draft.copy(lineHeightMultiplier = it) }
                    }
                    1 -> {
                        ColorPickerSection("Fill Color", draft.fillColor) { c ->
                            if (c != null) draft = draft.copy(fillColor = c)
                        }
                        ColorPickerSection("Second Fill Color (Gradient)", draft.secondFillColor, allowNone = true) { c ->
                            draft = draft.copy(secondFillColor = c)
                        }
                        ColorPickerSection("Outline Color", draft.strokeColor) { c ->
                            if (c != null) draft = draft.copy(strokeColor = c)
                        }
                        ColorPickerSection("Text Color", draft.textColor) { c ->
                            if (c != null) draft = draft.copy(textColor = c)
                        }
                        ColorPickerSection("Shadow Color", draft.shadowColor, allowNone = true) { c ->
                            draft = draft.copy(shadowColor = c)
                        }
                        if (draft.shadowColor != null) {
                            LabeledSlider(
                                label = "Shadow X",
                                valueText = "${(draft.shadowOffsetX * 100).roundToInt()}",
                                value = draft.shadowOffsetX,
                                range = -0.25f..0.25f,
                                onReset = { draft = draft.copy(shadowOffsetX = 0f) }
                            ) { draft = draft.copy(shadowOffsetX = it) }
                            LabeledSlider(
                                label = "Shadow Y",
                                valueText = "${(draft.shadowOffsetY * 100).roundToInt()}",
                                value = draft.shadowOffsetY,
                                range = -0.25f..0.25f,
                                onReset = { draft = draft.copy(shadowOffsetY = 0f) }
                            ) { draft = draft.copy(shadowOffsetY = it) }
                        }
                    }
                    2 -> {
                        Text("Font", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF282828))
                                .border(1.dp, Color(0xFF555555))
                                .clickable { showFontPicker = true }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                FontManager.resolveDisplayName(draft.fontKey, draft.customFontPath),
                                color = Color.White,
                                fontSize = 15.sp
                            )
                            Text("Choose Font…", color = Color(0xFF33B5E5), fontSize = 13.sp)
                        }

                        LabeledSlider(
                            label = "Balloon Size",
                            valueText = "${(draft.scale * 100).roundToInt()}%",
                            value = draft.scale,
                            range = 0.4f..3.0f,
                            onReset = { draft = draft.copy(scale = 1f) }
                        ) { draft = draft.copy(scale = it) }

                        LabeledSlider(
                            label = "Opacity",
                            valueText = "${(draft.opacity * 100).roundToInt()}%",
                            value = draft.opacity,
                            range = 0.05f..1f
                        ) { draft = draft.copy(opacity = it) }

                        Text("Blend Mode", color = Color(0xFFBEBEBE), fontSize = 12.sp)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LayerBlendMode.entries.forEach { mode ->
                                OptionChip(mode.label, draft.blendMode == mode) {
                                    draft = draft.copy(blendMode = mode)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFontPicker) {
        FontPickerDialog(
            selectedKey = draft.fontKey,
            selectedCustomPath = draft.customFontPath,
            onSelect = { opt ->
                draft = draft.copy(fontKey = opt.key, customFontPath = opt.customPath)
            },
            onDismiss = { showFontPicker = false }
        )
    }

    if (showInsertText) {
        InsertTextDialog(
            onInsert = { snippet ->
                val updated = if (draft.text.isBlank()) snippet else "${draft.text} $snippet"
                draft = draft.copy(text = updated)
            },
            onDismiss = { showInsertText = false }
        )
    }
}

@Composable
private fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(if (selected) Color(0xFF007AFF) else Color(0xFF333333))
            .border(1.dp, if (selected) Color(0xFF33B5E5) else Color(0xFF555555))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onReset: (() -> Unit)? = null,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color(0xFFBEBEBE), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onReset != null) {
                    Text(
                        "Reset",
                        color = Color(0xFF888888),
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { onReset() }
                    )
                }
                Text(valueText, color = Color(0xFF33B5E5), fontSize = 12.sp)
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF007AFF),
                activeTrackColor = Color(0xFF007AFF)
            )
        )
    }
}

@Composable
private fun CheckerboardCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tile = 14.dp.toPx()
        val c1 = Color(0xFF282828)
        val c2 = Color(0xFF343434)
        var y = 0f
        var row = 0
        while (y < size.height) {
            var x = 0f
            var col = 0
            while (x < size.width) {
                drawRect(
                    color = if ((row + col) % 2 == 0) c1 else c2,
                    topLeft = Offset(x, y),
                    size = Size(tile, tile)
                )
                x += tile
                col++
            }
            y += tile
            row++
        }
    }
}
