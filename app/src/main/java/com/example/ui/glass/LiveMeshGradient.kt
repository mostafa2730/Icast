package com.example.ui.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import com.example.ui.theme.ArtworkColors
import kotlin.math.cos
import kotlin.math.sin

private const val MESH_GRADIENT_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform half4 uColor1;
uniform half4 uColor2;
uniform half4 uColor3;
uniform half4 uBase;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0));
    float t = iTime * 0.28;

    float2 p1 = float2(0.25 + 0.22 * sin(t * 1.1), 0.28 + 0.18 * cos(t * 0.8));
    float2 p2 = float2(0.76 + 0.18 * cos(t * 0.9), 0.42 + 0.22 * sin(t * 1.2));
    float2 p3 = float2(0.45 + 0.26 * sin(t * 0.7 + 1.4), 0.78 + 0.15 * cos(t * 1.0));

    float d1 = length(uv - p1);
    float d2 = length(uv - p2);
    float d3 = length(uv - p3);

    float w1 = exp(-d1 * d1 * 2.8);
    float w2 = exp(-d2 * d2 * 2.5);
    float w3 = exp(-d3 * d3 * 2.9);

    half4 col = uBase;
    col = mix(col, uColor1, clamp(w1 * 0.92, 0.0, 1.0));
    col = mix(col, uColor2, clamp(w2 * 0.85, 0.0, 1.0));
    col = mix(col, uColor3, clamp(w3 * 0.80, 0.0, 1.0));

    // Gentle organic grain damping to avoid banding
    float vignette = smoothstep(1.35, 0.15, length(uv - float2(0.5, 0.45)));
    col.rgb *= (0.72 + 0.35 * vignette);
    return half4(col.rgb, 1.0);
}
"""

@Composable
fun LiveMeshGradientBackground(
    colors: ArtworkColors,
    animate: Boolean,
    modifier: Modifier = Modifier,
    baseColor: Color = Color(0xFF06080C),
) {
    val time = if (animate) {
        val transition = rememberInfiniteTransition(label = "mesh_time")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 62.831855f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 48_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "mesh_phase",
        )
        value
    } else {
        1.4f
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(MESH_GRADIENT_AGSL) }
        Box(
            modifier = modifier
                .fillMaxSize()
                .drawWithCache {
                    shader.setFloatUniform("iResolution", size.width, size.height)
                    shader.setColorUniform("uColor1", android.graphics.Color.valueOf(colors.primary.red, colors.primary.green, colors.primary.blue, 1f))
                    shader.setColorUniform("uColor2", android.graphics.Color.valueOf(colors.secondary.red, colors.secondary.green, colors.secondary.blue, 1f))
                    shader.setColorUniform("uColor3", android.graphics.Color.valueOf(colors.tertiary.red, colors.tertiary.green, colors.tertiary.blue, 1f))
                    shader.setColorUniform("uBase", android.graphics.Color.valueOf(baseColor.red, baseColor.green, baseColor.blue, 1f))
                    val brush = ShaderBrush(shader)
                    onDrawBehind {
                        shader.setFloatUniform("iTime", time)
                        drawRect(brush = brush)
                    }
                }
        )
    } else {
        Canvas(modifier = modifier.fillMaxSize().background(baseColor)) {
            val t = time * 0.25f
            val c1 = Offset(size.width * (0.28f + 0.18f * sin(t)), size.height * (0.28f + 0.15f * cos(t * 0.8f)))
            val c2 = Offset(size.width * (0.74f + 0.14f * cos(t * 0.9f)), size.height * (0.45f + 0.16f * sin(t * 1.1f)))
            val c3 = Offset(size.width * (0.45f + 0.20f * sin(t * 0.7f)), size.height * (0.78f + 0.12f * cos(t)))
            val radius = maxOf(size.width, size.height) * 0.72f
            drawCircle(
                brush = Brush.radialGradient(listOf(colors.primary.copy(alpha = 0.78f), Color.Transparent), c1, radius),
                radius = radius,
                center = c1,
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(colors.secondary.copy(alpha = 0.72f), Color.Transparent), c2, radius),
                radius = radius,
                center = c2,
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(colors.tertiary.copy(alpha = 0.65f), Color.Transparent), c3, radius),
                radius = radius,
                center = c3,
            )
        }
    }
}
