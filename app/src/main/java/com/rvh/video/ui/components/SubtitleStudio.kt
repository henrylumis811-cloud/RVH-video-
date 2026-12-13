package com.rvh.video.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.Typeface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.rvh.video.ui.theme.AccentTeal
import com.rvh.video.ui.theme.RvhType
import com.rvh.video.ui.theme.TextSecondary

/** Persisted subtitle presentation preferences shared by movie and music-video players. */
data class SubtitleStyle(
    val size: Float = 0.055f,
    val foreground: Int = android.graphics.Color.WHITE,
    val backgroundAlpha: Float = 0.62f,
    val edgeType: Int = CaptionStyleCompat.EDGE_TYPE_OUTLINE,
) {
    companion object {
        private const val PREFS = "rvh_subtitle_preferences"
        fun load(context: Context): SubtitleStyle {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return SubtitleStyle(
                size = p.getFloat("size", 0.055f).coerceIn(0.035f, 0.09f),
                foreground = p.getInt("foreground", android.graphics.Color.WHITE),
                backgroundAlpha = p.getFloat("background_alpha", 0.62f).coerceIn(0f, 1f),
                edgeType = p.getInt("edge_type", CaptionStyleCompat.EDGE_TYPE_OUTLINE),
            )
        }
        fun save(context: Context, style: SubtitleStyle) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putFloat("size", style.size)
                .putInt("foreground", style.foreground)
                .putFloat("background_alpha", style.backgroundAlpha)
                .putInt("edge_type", style.edgeType)
                .apply()
        }
    }
}

fun PlayerView.applyRvhSubtitleStyle(style: SubtitleStyle) {
    subtitleView?.apply {
        val bg = ColorUtils.setAlphaComponent(android.graphics.Color.BLACK, (style.backgroundAlpha * 255).toInt())
        setStyle(CaptionStyleCompat(style.foreground, bg, android.graphics.Color.TRANSPARENT, style.edgeType, android.graphics.Color.BLACK, Typeface.DEFAULT))
        setFractionalTextSize(style.size)
        setApplyEmbeddedStyles(false)
        setApplyEmbeddedFontSizes(false)
    }
}

@Composable
fun SubtitleStudioSheet(
    context: Context,
    mediaUri: String?,
    onDismiss: () -> Unit,
    onImportSubtitle: () -> Unit,
    onSaveOffset: (Long) -> Unit,
) {
    val initial = remember { SubtitleStyle.load(context) }
    var size by remember { mutableFloatStateOf(initial.size) }
    var background by remember { mutableFloatStateOf(initial.backgroundAlpha) }
    var foreground by remember { mutableIntStateOf(initial.foreground) }
    var edge by remember { mutableIntStateOf(initial.edgeType) }
    val offsetPrefs = remember(mediaUri) { context.getSharedPreferences("rvh_external_subtitles", Context.MODE_PRIVATE) }
    var offsetMs by remember(mediaUri) {
        mutableFloatStateOf(mediaUri?.let { offsetPrefs.getLong("${it.hashCode()}_offset_ms", 0L).toFloat() } ?: 0f)
    }
    val colors = listOf(android.graphics.Color.WHITE, 0xFFFFE08A.toInt(), 0xFF9FE7FF.toInt(), 0xFFFFB4C8.toInt())

    RvhDialog(
        onDismissRequest = onDismiss,
        title = { Text("Subtitle Studio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("TEXT SIZE  ·  ${(size * 100).toInt()}%", style = RvhType.Meta, color = TextSecondary)
                Slider(value = size, onValueChange = { size = it }, valueRange = 0.035f..0.09f)
                Text("BACKGROUND  ·  ${(background * 100).toInt()}%", style = RvhType.Meta, color = TextSecondary)
                Slider(value = background, onValueChange = { background = it }, valueRange = 0f..1f)
                Text("TEXT COLOUR", style = RvhType.Meta, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.forEach { color ->
                        TextButton(
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(color)),
                            onClick = { foreground = color },
                        ) { Text(if (foreground == color) "●" else "○") }
                    }
                }
                Text("TEXT EDGE", style = RvhType.Meta, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(CaptionStyleCompat.EDGE_TYPE_NONE to "None", CaptionStyleCompat.EDGE_TYPE_OUTLINE to "Outline", CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW to "Shadow").forEach { (value, label) ->
                        TextButton(onClick = { edge = value }, colors = ButtonDefaults.textButtonColors(contentColor = if (edge == value) AccentTeal else TextSecondary)) { Text(label) }
                    }
                }
                Text("SUBTITLE SYNCHRONISATION  ·  ${if (offsetMs > 0f) "+" else ""}${(offsetMs / 1000f).let { String.format(java.util.Locale.US, "%.1f", it) }}s", style = RvhType.Meta, color = TextSecondary)
                Slider(value = offsetMs, onValueChange = { offsetMs = (it / 100f).toInt() * 100f }, valueRange = -5000f..5000f, steps = 99)
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { offsetMs = 0f }, colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)) { Text("Reset") }
                    Text("−5s                         +5s", style = RvhType.Meta, color = TextSecondary)
                }
                Text("Positive values delay subtitles; negative values bring them forward. Adjust in 100 ms steps.", color = TextSecondary, style = RvhType.Meta)
                Text("EXTERNAL SUBTITLE", style = RvhType.Meta, color = TextSecondary)
                TextButton(onClick = onImportSubtitle, colors = ButtonDefaults.textButtonColors(contentColor = AccentTeal)) { Text("Import .SRT / .VTT / .TTML / .ASS") }
                Text("Choose a subtitle file from your device. RVH keeps access to the selected file for future playback where Android permits it.", color = TextSecondary, style = RvhType.Meta)
                Text("Applies to supported subtitle tracks. Embedded styling is overridden so your preferences stay consistent.", color = TextSecondary, style = RvhType.Meta)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                SubtitleStyle.save(context, SubtitleStyle(size, foreground, background, edge))
                mediaUri?.let { offsetPrefs.edit().putLong("${it.hashCode()}_offset_ms", offsetMs.toLong()).apply() }
                onSaveOffset(offsetMs.toLong())
                onDismiss()
            }, colors = ButtonDefaults.textButtonColors(contentColor = AccentTeal)) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)) { Text("Cancel") }
        },
    )
}

/** Resolve only formats supported by the Media3 text renderers used by RVH. */
fun resolveExternalSubtitle(context: Context, uri: Uri): Pair<String, String>? {
    val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: uri.lastPathSegment.orEmpty()
    val extension = displayName.substringAfterLast('.', "").lowercase()
    val mime = when (extension) {
        "srt" -> "application/x-subrip"
        "vtt" -> "text/vtt"
        "ttml", "dfxp" -> "application/ttml+xml"
        "ass", "ssa" -> "text/x-ssa"
        else -> return null
    }
    return mime to displayName
}
