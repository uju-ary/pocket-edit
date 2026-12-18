package com.uju.pocketedit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.uju.pocketedit.model.TailSide

private val TitleColors = listOf(
    0xFFFFFFFF.toInt(),
    0xFF000000.toInt(),
    0xFFFFEB3B.toInt(),
    0xFFF44336.toInt(),
    0xFF00E5FF.toInt()
)

@Composable
fun AddTitleDialog(
    onDismiss: () -> Unit,
    onConfirm: (text: String, fillColor: Int, strokeColor: Int) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var fillColor by remember { mutableIntStateOf(0xFFFFFFFF.toInt()) }
    var strokeColor by remember { mutableIntStateOf(0xFF000000.toInt()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Title") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Teks judul") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Warna teks", style = MaterialTheme.typography.labelMedium)
                ColorSwatchRow(
                    colors = TitleColors,
                    selectedColor = fillColor,
                    onSelect = { fillColor = it }
                )
                Text("Warna outline", style = MaterialTheme.typography.labelMedium)
                ColorSwatchRow(
                    colors = TitleColors,
                    selectedColor = strokeColor,
                    onSelect = { strokeColor = it }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = { onConfirm(text, fillColor, strokeColor) }
            ) {
                Text("Tambahkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun AddBalloonDialog(
    onDismiss: () -> Unit,
    onConfirm: (text: String, tailSide: TailSide) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var tailSide by remember { mutableStateOf(TailSide.LEFT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Word Balloon") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Isi balon dialog") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Arah ekor balon", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TailSide.entries.forEach { side ->
                        FilterChip(
                            selected = tailSide == side,
                            onClick = { tailSide = side },
                            label = { Text(side.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = text.isNotBlank(),
                onClick = { onConfirm(text, tailSide) }
            ) {
                Text("Tambahkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun ColorSwatchRow(
    colors: List<Int>,
    selectedColor: Int,
    onSelect: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { argb ->
            val selected = argb == selectedColor
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) Color(0xFF00E5FF) else Color.Gray,
                        shape = CircleShape
                    )
                    .clickable { onSelect(argb) }
            )
        }
    }
}
