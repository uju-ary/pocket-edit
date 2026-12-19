package com.uju.pocketedit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.uju.pocketedit.model.AdjustType
import com.uju.pocketedit.model.BalloonStyle
import com.uju.pocketedit.model.TailSide
import kotlin.math.roundToInt

private val TitleColors = listOf(
    0xFFFFFFFF.toInt(),
    0xFF000000.toInt(),
    0xFFFFEB3B.toInt(),
    0xFFF44336.toInt(),
    0xFF007AFF.toInt(),
    0xFF4CAF50.toInt()
)

data class MenuEntry(
    val title: String,
    val subtitle: String? = null,
    val isHeader: Boolean = false,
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
                                .height(26.dp)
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
                                .padding(horizontal = 14.dp, vertical = 13.dp)
                        ) {
                            Text(entry.title, color = Color.White, fontSize = 18.sp)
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
fun AddTitleDialog(
    initialText: String = "",
    initialFill: Int = 0xFFFFFFFF.toInt(),
    initialStroke: Int = 0xFF000000.toInt(),
    initialStrokeRatio: Float = 0.14f,
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (text: String, fillColor: Int, strokeColor: Int, strokeRatio: Float) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var fillColor by remember { mutableIntStateOf(initialFill) }
    var strokeColor by remember { mutableIntStateOf(initialStroke) }
    var strokeRatio by remember { mutableFloatStateOf(initialStrokeRatio) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF444444))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (isEditing) "Edit Title" else "New Title",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Enter your text here", color = Color.Gray) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Fill Color", color = Color(0xFFBEBEBE), fontSize = 12.sp)
            ColorSwatchRow(TitleColors, fillColor) { fillColor = it }
            Text("Outline Color", color = Color(0xFFBEBEBE), fontSize = 12.sp)
            ColorSwatchRow(TitleColors, strokeColor) { strokeColor = it }
            Text("Outline Size", color = Color(0xFFBEBEBE), fontSize = 12.sp)
            Slider(
                value = strokeRatio,
                onValueChange = { strokeRatio = it },
                valueRange = 0f..0.28f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF007AFF),
                    activeTrackColor = Color(0xFF007AFF)
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFBEBEBE)) }
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = { onConfirm(text, fillColor, strokeColor, strokeRatio) }
                ) {
                    Text(if (isEditing) "Save" else "Done", color = Color(0xFF33B5E5))
                }
            }
        }
    }
}

@Composable
fun AddBalloonDialog(
    initialText: String = "",
    initialStyle: BalloonStyle = BalloonStyle.SPEECH,
    initialTail: TailSide = TailSide.LEFT,
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (text: String, style: BalloonStyle, tailSide: TailSide) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var style by remember { mutableStateOf(initialStyle) }
    var tailSide by remember { mutableStateOf(initialTail) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF444444))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (isEditing) "Edit Word Balloon" else "New Word Balloon",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Enter your text here", color = Color.Gray) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Balloon Style", color = Color(0xFFBEBEBE), fontSize = 12.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BalloonStyle.entries.forEach { s ->
                    val selected = style == s
                    Box(
                        modifier = Modifier
                            .background(if (selected) Color(0xFF007AFF) else Color(0xFF333333))
                            .border(1.dp, if (selected) Color(0xFF33B5E5) else Color(0xFF555555))
                            .clickable { style = s }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(s.label, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
            Text("Pointer", color = Color(0xFFBEBEBE), fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TailSide.entries.forEach { side ->
                    val selected = tailSide == side
                    Box(
                        modifier = Modifier
                            .background(if (selected) Color(0xFF007AFF) else Color(0xFF333333))
                            .border(1.dp, if (selected) Color(0xFF33B5E5) else Color(0xFF555555))
                            .clickable { tailSide = side }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(side.label, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFBEBEBE)) }
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = { onConfirm(text, style, tailSide) }
                ) {
                    Text(if (isEditing) "Save" else "Done", color = Color(0xFF33B5E5))
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    colors: List<Int>,
    selectedColor: Int,
    onSelect: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEach { argb ->
            val selected = argb == selectedColor
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(Color(argb), RoundedCornerShape(2.dp))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) Color(0xFF007AFF) else Color(0xFF777777)
                    )
                    .clickable { onSelect(argb) }
            )
        }
    }
}
