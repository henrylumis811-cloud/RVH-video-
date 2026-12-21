package com.rvh.video.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rvh.video.ui.theme.RvhType

private val equalizerPresets = listOf("Flat", "Bass Boost", "Vocal", "Rock", "Classical", "Cinema", "Custom")

@Composable
fun EqualizerSheet(
    selectedPreset: String,
    enabled: Boolean,
    onPresetSelected: (String) -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
    customBands: List<Int>,
    onCustomBandsChanged: (List<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.9f)
                .background(Color(0xF20A1118), RoundedCornerShape(26.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("AUDIO EQUALIZER", style = RvhType.Meta, color = Color(0xFFB9A2E8))
            Text("Shape your sound", style = RvhType.ScreenTitle, color = Color.White)
            Text(
                "Listening presets adjust the service-owned audio session. Device support can vary by manufacturer.",
                style = RvhType.Body, color = Color(0xFF94A3B8),
            )
            Row(
                Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(15.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(if (enabled) "Equalizer enabled" else "Equalizer disabled", style = RvhType.CardTitle, color = Color.White)
                Switch(checked = enabled, onCheckedChange = onEnabledChanged)
            }
            equalizerPresets.chunked(2).forEach { rowPresets ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    rowPresets.forEach { preset ->
                        val selected = preset == selectedPreset
                        Text(
                            preset,
                            modifier = Modifier.weight(1f)
                                .background(if (selected) Color(0xFF51416F) else Color.White.copy(alpha = 0.055f), RoundedCornerShape(13.dp))
                                .clickable { onPresetSelected(preset) }
                                .padding(horizontal = 10.dp, vertical = 14.dp),
                            style = RvhType.CardTitle,
                            color = if (selected) Color.White else Color(0xFFB7C1CC),
                        )
                    }
                    if (rowPresets.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                }
            }
            if (selectedPreset == "Custom") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("FREQUENCY BANDS", style = RvhType.Meta, color = Color(0xFFB9A2E8))
                    Text("RESET", modifier = Modifier.clickable { onCustomBandsChanged(listOf(0, 0, 0, 0, 0)) }.padding(6.dp), style = RvhType.Meta, color = Color(0xFFB9A2E8))
                }
                val labels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
                labels.forEachIndexed { index, label ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, style = RvhType.Meta, color = Color(0xFFB7C1CC))
                            Text("${customBands.getOrElse(index) { 0 }} dB", style = RvhType.Meta, color = Color.White)
                        }
                        Slider(
                            value = customBands.getOrElse(index) { 0 }.toFloat(),
                            onValueChange = { value -> onCustomBandsChanged(customBands.toMutableList().also { it[index] = value.toInt() }) },
                            valueRange = -12f..12f,
                            steps = 23,
                        )
                    }
                }
            }
            Text("Presets are starting points; final sound also depends on your phone, headphones and speakers.", style = RvhType.Meta, color = Color(0xFF8492A3))
        }
    }
}
