package com.uju.pocketedit.ui.components

import android.graphics.Color as AndroidColor
import android.util.TypedValue
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.uju.pocketedit.data.PhraseStore
import com.uju.pocketedit.graphics.FontManager
import com.uju.pocketedit.graphics.FontOption
import com.uju.pocketedit.model.AdjustType
import com.uju.pocketedit.model.LayerBlendMode
import kotlin.math.roundToInt

val EditorColorPalette: List<Int> = listOf(
    0xFFFFFFFF.toInt(),
    0xFF000000.toInt(),
    0xFFBEBEBE.toInt(),
    0xFF555555.toInt(),
    0xFFFFEB3B.toInt(),
    0xFFFFC107.toInt(),
    0xFFFF9800.toInt(),
    0xFFF44336.toInt(),
    0xFFE91E63.toInt(),
    0xFF9C27B0.toInt(),
    0xFF3F51B5.toInt(),
    0xFF007AFF.toInt(),
    0xFF33B5E5.toInt(),
    0xFF009688.toInt(),
    0xFF4CAF50.toInt(),
    0xFF8BC34A.toInt()
)

data class MenuEntry(
    val title: String,
    val subtitle: String? = null,
    val isHeader: Boolean = false,
    val textColor: Color = Color.White,
    val onClick: () -> Unit = {}
)

@Composable
fun ClassicMenuDialog(
    title: String,
    entries: List<MenuEntry>,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 560.dp)
                .background(Color(0xEE181818))
                .border(1.dp, Color(0xFF444444))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF222222))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "CLOSE",
                    color = Color(0xFF33B5E5),
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onDismiss() }
                )
            }
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF007AFF))
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                entries.forEach { entry ->
                    if (entry.isHeader) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(25.dp)
                                .background(Color(0xFF2A2A2A))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                entry.title.uppercase(),
                                color = Color(0xFFBEBEBE),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    entry.onClick()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(entry.title, color = entry.textColor, fontSize = 18.sp)
                            if (entry.subtitle != null) {
                                Text(entry.subtitle, color = Color(0xFFBEBEBE), fontSize = 12.sp)
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF333333))
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Apply",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF444444))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(message, color = Color(0xFFDCDCDC), fontSize = 14.sp, lineHeight = 20.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFBEBEBE)) }
                TextButton(onClick = {
                    onDismiss()
                    onConfirm()
                }) {
                    Text(confirmLabel, color = Color(0xFF33B5E5), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AdjustValueDialog(
    type: AdjustType,
    onDismiss: () -> Unit,
    onApply: (Float) -> Unit
) {
    var value by remember { mutableFloatStateOf(type.default) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF444444))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(type.label, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (type == AdjustType.BRIGHTNESS || type == AdjustType.TEMPERATURE) {
                    "${value.roundToInt()}"
                } else {
                    "${(value * 100).roundToInt()}%"
                },
                color = Color(0xFF33B5E5),
                fontSize = 15.sp
            )
            Slider(
                value = value,
                onValueChange = { value = it },
                valueRange = type.min..type.max,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF007AFF),
                    activeTrackColor = Color(0xFF007AFF)
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFBEBEBE)) }
                TextButton(onClick = { onApply(value) }) { Text("Apply", color = Color(0xFF33B5E5)) }
            }
        }
    }
}

@Composable
fun LayerBlendDialog(
    initialOpacity: Float,
    initialBlendMode: LayerBlendMode,
    onDismiss: () -> Unit,
    onApply: (Float, LayerBlendMode) -> Unit
) {
    var opacity by remember { mutableFloatStateOf(initialOpacity) }
    var blendMode by remember { mutableStateOf(initialBlendMode) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF444444))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Opacity & Blend Mode", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Opacity", color = Color(0xFFBEBEBE), fontSize = 13.sp)
                Text("${(opacity * 100).roundToInt()}%", color = Color(0xFF33B5E5), fontSize = 13.sp)
            }
            Slider(
                value = opacity,
                onValueChange = { opacity = it },
                valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF007AFF),
                    activeTrackColor = Color(0xFF007AFF)
                )
            )
            Text("Blend Mode", color = Color(0xFFBEBEBE), fontSize = 13.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LayerBlendMode.entries.forEach { mode ->
                    val selected = mode == blendMode
                    Box(
                        modifier = Modifier
                            .background(if (selected) Color(0xFF007AFF) else Color(0xFF333333))
                            .border(1.dp, if (selected) Color(0xFF33B5E5) else Color(0xFF555555))
                            .clickable { blendMode = mode }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(mode.label, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFBEBEBE)) }
                TextButton(onClick = { onApply(opacity, blendMode) }) {
                    Text("Apply", color = Color(0xFF33B5E5), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ColorPickerSection(
    label: String,
    selectedColor: Int?,
    allowNone: Boolean = false,
    onSelect: (Int?) -> Unit
) {
    var showCustom by remember { mutableStateOf(false) }
    val base = selectedColor ?: 0xFFFFFFFF.toInt()
    var r by remember(base, showCustom) { mutableIntStateOf(AndroidColor.red(base)) }
    var g by remember(base, showCustom) { mutableIntStateOf(AndroidColor.green(base)) }
    var b by remember(base, showCustom) { mutableIntStateOf(AndroidColor.blue(base)) }
    var a by remember(base, showCustom) { mutableIntStateOf(AndroidColor.alpha(base)) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color(0xFFBEBEBE), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedColor != null) {
                    Text(
                        String.format("#%06X", 0xFFFFFF and selectedColor),
                        color = Color(0xFF9E9E9E),
                        fontSize = 11.sp
                    )
                } else {
                    Text("None", color = Color(0xFF9E9E9E), fontSize = 11.sp)
                }
                Text(
                    if (showCustom) "Hide RGB" else "RGB...",
                    color = Color(0xFF33B5E5),
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { showCustom = !showCustom }
                )
            }
        }

        val items = buildList<Int?> {
            if (allowNone) add(null)
            addAll(EditorColorPalette)
        }
        val row1 = items.take(9)
        val row2 = items.drop(9)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row1.forEach { argb ->
                ColorSwatchCell(argb, selectedColor == argb) { onSelect(argb) }
            }
        }
        if (row2.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row2.forEach { argb ->
                    ColorSwatchCell(argb, selectedColor == argb) { onSelect(argb) }
                }
            }
        }

        if (showCustom) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF242424))
                    .border(1.dp, Color(0xFF444444))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                RgbChannelSlider("R", r, Color(0xFFEF5350)) {
                    r = it; onSelect(AndroidColor.argb(a, r, g, b))
                }
                RgbChannelSlider("G", g, Color(0xFF66BB6A)) {
                    g = it; onSelect(AndroidColor.argb(a, r, g, b))
                }
                RgbChannelSlider("B", b, Color(0xFF42A5F5)) {
                    b = it; onSelect(AndroidColor.argb(a, r, g, b))
                }
                RgbChannelSlider("A", a, Color(0xFFBEBEBE)) {
                    a = it; onSelect(AndroidColor.argb(a, r, g, b))
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchCell(argb: Int?, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .background(
                color = if (argb != null) Color(argb) else Color(0xFF2A2A2A),
                shape = RoundedCornerShape(2.dp)
            )
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color(0xFF007AFF) else Color(0xFF666666),
                shape = RoundedCornerShape(2.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (argb == null) {
            Text("✕", color = Color(0xFFEF5350), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RgbChannelSlider(label: String, value: Int, tint: Color, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(16.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f).height(34.dp),
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint)
        )
        Text("$value", color = Color.White, fontSize = 11.sp, modifier = Modifier.width(28.dp))
    }
}

@Composable
fun FontPickerDialog(
    selectedKey: String,
    selectedCustomPath: String?,
    onSelect: (FontOption) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var fonts by remember { mutableStateOf(FontManager.getAllFonts(context)) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val fontImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = FontManager.importFontFromUri(context, uri)
            res.onSuccess { opt ->
                fonts = FontManager.getAllFonts(context)
                statusMsg = "Imported: ${opt.displayName}"
                onSelect(opt)
                onDismiss()
            }.onFailure { err ->
                statusMsg = err.localizedMessage ?: "Failed to import font"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 560.dp)
                .background(Color.White)
                .border(1.dp, Color(0xFF444444))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF222222))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Font", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "CLOSE",
                    color = Color(0xFF33B5E5),
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onDismiss() }
                )
            }
            // Extra panel styled after list_fonts_extrapanel_background (#A8D3EB)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFA8D3EB))
                    .clickable {
                        fontImporter.launch(
                            arrayOf(
                                "font/*",
                                "application/x-font-ttf",
                                "application/x-font-opentype",
                                "application/octet-stream",
                                "*/*"
                            )
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    "+ Import Custom Font (.ttf / .otf)",
                    color = Color(0xFF111111),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Or place fonts inside device storage /Fonts folder",
                    color = Color(0xFF333333),
                    fontSize = 11.sp
                )
            }
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF2691CC))
            if (statusMsg != null) {
                Text(
                    statusMsg!!,
                    color = Color(0xFFB71C1C),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                fonts.forEach { option ->
                    val isSelected = if (option.customPath != null) {
                        option.customPath == selectedCustomPath
                    } else {
                        selectedCustomPath == null && option.key == selectedKey
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) Color(0xFFE3F2FD) else Color.White)
                            .clickable {
                                onSelect(option)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AndroidView(
                                factory = { ctx ->
                                    TextView(ctx).apply {
                                        setTextColor(AndroidColor.BLACK)
                                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                                    }
                                },
                                update = { tv ->
                                    tv.text = option.displayName
                                    tv.typeface = FontManager.resolveTypeface(option.key, option.customPath)
                                }
                            )
                            Text(
                                when {
                                    option.isImported -> "Imported custom font"
                                    option.customPath != null -> "Device /Fonts file"
                                    else -> "System font"
                                },
                                color = Color(0xFF666666),
                                fontSize = 11.sp
                            )
                        }
                        if (option.isImported) {
                            IconButton(
                                onClick = {
                                    FontManager.deleteImportedFont(context, option)
                                    fonts = FontManager.getAllFonts(context)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete Font",
                                    tint = Color(0xFFC62828),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = Color(0xFFDDDDDD))
                }
            }
        }
    }
}

@Composable
fun InsertTextDialog(
    onInsert: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0 = Phrases, 1 = Date & Time
    var customPhrases by remember { mutableStateOf(PhraseStore.getCustomPhrases(context)) }
    var newPhraseInput by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 520.dp)
                .background(Color(0xEE181818))
                .border(1.dp, Color(0xFF444444))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF222222))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Insert Text", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "CLOSE",
                    color = Color(0xFF33B5E5),
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onDismiss() }
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2A2A2A))
            ) {
                listOf("Common Phrase", "Date and Time").forEachIndexed { idx, label ->
                    val selected = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (selected) Color(0xFF007AFF) else Color.Transparent)
                            .clickable { tab = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = Color(0xFF444444))

            if (tab == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF222222))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = newPhraseInput,
                        onValueChange = { newPhraseInput = it },
                        placeholder = { Text("New Phrase...", color = Color.Gray, fontSize = 13.sp) },
                        singleLine = true,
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
                            .background(Color(0xFF007AFF))
                            .clickable {
                                if (newPhraseInput.isNotBlank()) {
                                    customPhrases = PhraseStore.addCustomPhrase(context, newPhraseInput)
                                    newPhraseInput = ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Text("Add", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (customPhrases.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF2A2A2A))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("CUSTOM PHRASES", color = Color(0xFFBEBEBE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        customPhrases.forEach { phrase ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onInsert(phrase)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(phrase, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { customPhrases = PhraseStore.removeCustomPhrase(context, phrase) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF5350), modifier = Modifier.size(16.dp))
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF333333))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF2A2A2A))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("PHRASES", color = Color(0xFFBEBEBE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    PhraseStore.defaultPhrases.forEach { phrase ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onInsert(phrase)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(phrase, color = Color.White, fontSize = 16.sp)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF333333))
                    }
                }
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    PhraseStore.timeFormatPatterns.forEach { pattern ->
                        val preview = PhraseStore.formatNow(pattern)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onInsert(preview)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp)
                        ) {
                            Text(preview, color = Color.White, fontSize = 18.sp)
                            Text(pattern.replace("'", ""), color = Color(0xFF9E9E9E), fontSize = 11.sp)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF333333))
                    }
                }
            }
        }
    }
}
