package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.CustomMapConverter
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.OceanCard
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary

@Composable
fun CreateMapDialog(
    onCreateMap: (
        name: String,
        themePreset: String,
        cityDensity: String,
        goldMultiplier: Double,
        dangerBoost: Double,
        selectImmediately: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var mapName by remember { mutableStateOf("") }
    var selectedTheme by remember { mutableStateOf(CustomMapConverter.ThemePreset.EMERALD) }
    var selectedDensity by remember { mutableStateOf("METROPOLIS") }
    var selectedDifficulty by remember { mutableStateOf(1) } // 0 = Tranquilo, 1 = Equilibrado, 2 = Extremo

    val (goldMult, dangerBoost) = when (selectedDifficulty) {
        0 -> 1.2 to 0.9
        2 -> 2.8 to 1.65
        else -> 1.8 to 1.15
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = OceanCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.6.dp, selectedTheme.previewColor.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth(0.84f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AddLocationAlt, contentDescription = null, tint = selectedTheme.previewColor)
                        Text(
                            text = "CREADOR DE MAPAS INFINITOS",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                    // Left column: Name + Theme Presets
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = mapName,
                            onValueChange = { if (it.length <= 28) mapName = it },
                            label = { Text("Nombre del océano") },
                            placeholder = { Text("Ej: Ciudad Neón") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = selectedTheme.previewColor,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("create_map_name_input")
                        )

                        Text("TEMA VISUAL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CustomMapConverter.ThemePreset.entries) { preset ->
                                val active = preset == selectedTheme
                                Surface(
                                    color = if (active) preset.previewColor.copy(alpha = 0.24f) else AbyssDeep.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) preset.previewColor else Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clickable { selectedTheme = preset }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(preset.previewColor)
                                        )
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right column: City Density + Difficulty/Gold
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("DENSIDAD DE CIUDADES", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("BAJA" to "Baja", "MEDIA" to "Media", "METROPOLIS" to "Metrópolis").forEach { (key, label) ->
                                val active = selectedDensity == key
                                Surface(
                                    color = if (active) BioCyan.copy(alpha = 0.24f) else AbyssDeep.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, if (active) BioCyan else Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { selectedDensity = key }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White)
                                    }
                                }
                            }
                        }

                        Text("RECOMPENSA Y PELIGRO", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                Triple(0, "Chill", EmeraldHealth),
                                Triple(1, "Oro x1.8", SunGold),
                                Triple(2, "Extremo x2.8", CoralDanger)
                            ).forEach { (idx, label, accent) ->
                                val active = selectedDifficulty == idx
                                Surface(
                                    color = if (active) accent.copy(alpha = 0.24f) else AbyssDeep.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, if (active) accent else Color.White.copy(alpha = 0.2f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { selectedDifficulty = idx }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = if (active) accent else Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onCreateMap(mapName, selectedTheme.key, selectedDensity, goldMult, dangerBoost, false)
                        },
                        enabled = mapName.trim().length >= 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Solo Guardar", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            onCreateMap(mapName, selectedTheme.key, selectedDensity, goldMult, dangerBoost, true)
                        },
                        enabled = mapName.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = selectedTheme.previewColor, contentColor = AbyssDeep),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("confirm_create_map_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CREAR Y EQUIPAR", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
