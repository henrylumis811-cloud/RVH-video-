package com.rvh.video.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rvh.video.R
import com.rvh.video.ui.theme.AccentTeal
import com.rvh.video.ui.theme.DedicationFontFamily
import kotlinx.coroutines.delay
import kotlin.math.min

/**
 * RVH's branded launch moment: a lightweight, fully local Compose mark with
 * the complete supplied RVH emblem, a subtle breathing ring, wordmark and dedication.
 * It reuses the app's selected wallpaper (or its built-in cinematic background) so
 * the dedication moment feels continuous with the rest of RVH Video.
 */
@Composable
fun DedicationScreen(backgroundUri: String?, onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(true) }
    val transition = rememberInfiniteTransition(label = "rvhSplash")
    val pulse by transition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val glowAlpha by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    LaunchedEffect(Unit) {
        delay(2600)
        visible = false
        delay(600)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(450)),
        exit = fadeOut(animationSpec = tween(600)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (backgroundUri != null) {
                coil.compose.AsyncImage(
                    model = android.net.Uri.parse(backgroundUri),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.rvh_hero_car),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            // Dim the complete selected wallpaper evenly; the emblem asset has
            // a transparent outer canvas, so no rectangular backing is visible.
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.46f))
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(292.dp)) {
                    Image(
                        painter = painterResource(R.drawable.rvh_splash_icon),
                        contentDescription = "RVH Video",
                        modifier = Modifier
                            .size(268.dp)
                            .shadow(18.dp, RoundedCornerShape(72.dp), clip = false)
                    )
                    Canvas(modifier = Modifier.size(292.dp)) {
                        val radius = min(size.width, size.height) * 0.34f * pulse
                        drawCircle(
                            color = AccentTeal.copy(alpha = glowAlpha),
                            radius = radius + 16.dp.toPx(),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = AccentTeal.copy(alpha = 0.78f),
                            radius = radius,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = "RVH VIDEO",
                    style = TextStyle(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp,
                        color = Color.White
                    )
                )

                Spacer(Modifier.height(7.dp))

                Text(
                    text = "Your media. Your world.",
                    style = TextStyle(
                        fontSize = 13.sp,
                        letterSpacing = 0.5.sp,
                        color = Color.White.copy(alpha = 0.62f)
                    )
                )

                Spacer(Modifier.height(30.dp))

                Text(
                    text = "In dedication to Hellen",
                    style = TextStyle(
                        fontFamily = DedicationFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 19.sp,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                )
            }
        }
    }
}
