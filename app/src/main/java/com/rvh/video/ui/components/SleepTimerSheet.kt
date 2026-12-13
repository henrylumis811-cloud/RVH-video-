package com.rvh.video.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rvh.video.ui.theme.RvhType

@Composable
fun SleepTimerSheet(
    remainingMs: Long?,
    onStart: (Int) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.88f).background(Color(0xF20A1118), RoundedCornerShape(26.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("SLEEP TIMER", style = RvhType.Meta, color = Color(0xFFB9A2E8))
            Text("Wind down on your terms", style = RvhType.ScreenTitle, color = Color.White)
            Text(
                remainingMs?.let { "Active · ${((it + 59_999L) / 60_000L)} min remaining" }
                    ?: "Pause playback automatically after a set time.",
                style = RvhType.Body, color = Color(0xFF94A3B8),
            )
            listOf(15, 30, 45, 60, 90).forEach { minutes ->
                Row(
                    Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.045f), RoundedCornerShape(14.dp))
                        .clickable { onStart(minutes); onDismiss() }.padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("$minutes minutes", style = RvhType.CardTitle, color = Color.White)
                }
            }
            if (remainingMs != null) {
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF4A2228), RoundedCornerShape(14.dp))
                        .clickable { onCancel(); onDismiss() }.padding(horizontal = 15.dp, vertical = 13.dp),
                ) { Text("Cancel timer", style = RvhType.CardTitle, color = Color.White) }
            }
        }
    }
}
