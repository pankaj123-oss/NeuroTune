package com.pro.neurotune.ui.views.song_screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pro.neurotune.service.AudioEffectsManager

@Composable
fun EqualizerDialog(
    audioEffectsManager: AudioEffectsManager?,
    onDismiss: () -> Unit
) {
    var bassStrength by remember(audioEffectsManager) {
        mutableStateOf(audioEffectsManager?.getBassBoostStrength()?.toFloat() ?: 0f)
    }
    var virtualizerStrength by remember(audioEffectsManager) {
        mutableStateOf(audioEffectsManager?.getVirtualizerStrength()?.toFloat() ?: 0f)
    }

    val numBands = audioEffectsManager?.getNumberOfBands() ?: 0
    val bandLevels = remember(audioEffectsManager) {
        mutableStateMapOf<Short, Float>().apply {
            if (audioEffectsManager != null) {
                for (i in 0 until numBands) {
                    val band = i.toShort()
                    this[band] = audioEffectsManager.getBandLevel(band).toFloat()
                }
            }
        }
    }

    val bandRange = audioEffectsManager?.getBandLevelRange() ?: shortArrayOf(-1500, 1500)
    val minLevel = bandRange[0].toFloat()
    val maxLevel = bandRange[1].toFloat()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF23253B),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Audio Equalizer & Effects",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (audioEffectsManager == null) {
                    item {
                        Text(
                            "Audio effects are unavailable for the current player session.",
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }
                // Bass Boost
                item {
                    Column {
                        Text("Bass Boost", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Slider(
                            value = bassStrength,
                            enabled = audioEffectsManager != null,
                            onValueChange = {
                                bassStrength = it
                                audioEffectsManager?.setBassBoostStrength(it.toInt().toShort())
                            },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF2F80ED),
                                activeTrackColor = Color(0xFF2F80ED),
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                    }
                }

                // Virtualizer
                item {
                    Column {
                        Text("Virtualizer", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Slider(
                            value = virtualizerStrength,
                            enabled = audioEffectsManager != null,
                            onValueChange = {
                                virtualizerStrength = it
                                audioEffectsManager?.setVirtualizerStrength(it.toInt().toShort())
                            },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF2F80ED),
                                activeTrackColor = Color(0xFF2F80ED),
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                    }
                }

                // Equalizer Bands
                items(numBands.toInt()) { index ->
                    val band = index.toShort()
                    val bandName = audioEffectsManager?.getBandName(band) ?: "Band $band"
                    val currentLevel = bandLevels[band] ?: 0f

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = bandName, color = Color.White.copy(alpha = 0.8f))
                            Text(text = "${(currentLevel / 100).toInt()} dB", color = Color.White.copy(alpha = 0.6f))
                        }
                        Slider(
                            value = currentLevel,
                            enabled = audioEffectsManager != null,
                            onValueChange = {
                                bandLevels[band] = it
                                audioEffectsManager?.setEqualizerBandLevel(band, it.toInt().toShort())
                            },
                            valueRange = minLevel..maxLevel,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF56CCF2),
                                activeTrackColor = Color(0xFF56CCF2),
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = Color(0xFF2F80ED))
            }
        }
    )
}
