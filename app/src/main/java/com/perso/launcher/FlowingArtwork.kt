package com.perso.launcher

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/*
 * Fond « Pochette animée », repris de Tashu Player : la pochette réduite et floutée une fois par morceau est déformée
 * par un bruit simplex, ses couleurs coulent et se mélangent. Au changement de morceau, les deux pochettes se fondent
 * dans le shader. Calculé au tiers de la résolution : l'image est floue de toute façon.
 */

private const val FLOW_ART_PX = 128
private const val FLOW_ART_RADIUS = 11
private const val FLOW_RENDER_DIVISOR = 3f
// Tashu règle la vitesse sur l'énergie du son ; le launcher n'y a pas accès : vitesse d'un passage moyen.
private const val FLOW_SPEED = 2f
// Entre deux morceaux, la pochette manque un instant : on garde l'ancienne avant de passer aux couleurs de secours.
private const val FLOW_NO_ART_DELAY_MS = 1500L

// Bruit simplex 2D (Ashima Arts / Stefan Gustavson, licence MIT) et déformation de domaine.
private const val FLOW_SHADER = """
uniform shader image;
uniform shader previous;
uniform float iBlend;
uniform float2 iResolution;
uniform float iTime;
uniform float iSaturation;
uniform float iBrightness;

float3 mod289(float3 x) { return x - floor(x * (1.0 / 289.0)) * 289.0; }
float2 mod289(float2 x) { return x - floor(x * (1.0 / 289.0)) * 289.0; }
float3 permute(float3 x) { return mod289(((x * 34.0) + 1.0) * x); }

float snoise(float2 v) {
    const float4 C = float4(0.211324865405187, 0.366025403784439, -0.577350269189626, 0.024390243902439);
    float2 i = floor(v + dot(v, C.yy));
    float2 x0 = v - i + dot(i, C.xx);
    float2 i1 = (x0.x > x0.y) ? float2(1.0, 0.0) : float2(0.0, 1.0);
    float4 x12 = x0.xyxy + C.xxzz;
    x12.xy -= i1;
    i = mod289(i);
    float3 p = permute(permute(i.y + float3(0.0, i1.y, 1.0)) + i.x + float3(0.0, i1.x, 1.0));
    float3 m = max(0.5 - float3(dot(x0, x0), dot(x12.xy, x12.xy), dot(x12.zw, x12.zw)), 0.0);
    m = m * m; m = m * m;
    float3 x = 2.0 * fract(p * C.www) - 1.0;
    float3 h = abs(x) - 0.5;
    float3 ox = floor(x + 0.5);
    float3 a0 = x - ox;
    m *= 1.79284291400159 - 0.85373472095314 * (a0 * a0 + h * h);
    float3 g;
    g.x = a0.x * x0.x + h.x * x0.y;
    g.yz = a0.yz * x12.xz + h.yz * x12.yw;
    return 130.0 * dot(m, g);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / iResolution;
    float t = iTime * 0.05;
    float2 v = uv - 0.5;
    float edge = 1.0 - smoothstep(0.0, 0.7, length(v));
    // Grandes formes lentes, puis détail.
    float n1 = snoise(uv * 0.35 + float2(t, t * 0.7));
    float n2 = snoise(uv * 0.35 + float2(-t * 0.8, t * 0.5) + float2(50.0, 50.0));
    float n3 = snoise(uv * 0.9 + float2(t * 1.2, -t) + float2(100.0, 0.0));
    float n4 = snoise(uv * 0.9 + float2(-t, t * 1.1) + float2(0.0, 100.0));
    float2 warp = float2(n1 * 0.65 + n3 * 0.35, n2 * 0.65 + n4 * 0.35) * edge;
    float2 w = clamp(uv + warp, 0.0, 1.0);
    half3 col = mix(previous.eval(w * iResolution).rgb, image.eval(w * iResolution).rgb, iBlend);
    col *= 1.0 - dot(v, v) * 0.3;
    float gray = dot(col, half3(0.299, 0.587, 0.114));
    col = mix(half3(gray), col, iSaturation) * iBrightness;
    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""

private fun flowShaderOf(bitmap: Bitmap) =
    BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }

private class FlowCovers(val current: BitmapShader, val previous: BitmapShader)

private fun fallbackCover(): ImageBitmap {
    val n = CloudFallback.size
    val px = IntArray(n * n) { CloudFallback[(it / n + it % n) % n].toArgb() }
    return softArt(Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888), FLOW_ART_PX, FLOW_ART_RADIUS)
}

@Composable
fun FlowingArtwork(art: ImageBitmap?, running: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
    var time by remember { mutableFloatStateOf(0f) }
    var covers by remember { mutableStateOf<FlowCovers?>(null) }
    val blend = remember { Animatable(1f) }
    val shader = remember { RuntimeShader(FLOW_SHADER) }
    val brush = remember(shader) { ShaderBrush(shader) }
    val matrix = remember { Matrix() }

    LaunchedEffect(art) {
        val shown = covers
        if (art == null && shown != null) delay(FLOW_NO_ART_DELAY_MS)
        val next = withContext(Dispatchers.Default) {
            flowShaderOf((art?.let { softArt(it.asAndroidBitmap(), FLOW_ART_PX, FLOW_ART_RADIUS) } ?: fallbackCover()).asAndroidBitmap())
        }
        blend.snapTo(if (shown == null) 1f else 0f)
        covers = FlowCovers(next, shown?.current ?: next)
        blend.animateTo(1f, tween(1200))
    }
    CloudClock(running) { dt -> time += dt * FLOW_SPEED }

    BoxWithConstraints(modifier.fillMaxSize().background(cloudBase(dark))) {
        val density = LocalDensity.current
        val w = with(density) { (constraints.maxWidth / FLOW_RENDER_DIVISOR).toDp() }
        val h = with(density) { (constraints.maxHeight / FLOW_RENDER_DIVISOR).toDp() }
        Canvas(
            Modifier.size(w, h).graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = FLOW_RENDER_DIVISOR
                scaleY = FLOW_RENDER_DIVISOR
            },
        ) {
            val shown = covers ?: return@Canvas
            if (size.minDimension < 1f) return@Canvas
            matrix.setScale(size.width / FLOW_ART_PX, size.height / FLOW_ART_PX)
            shown.current.setLocalMatrix(matrix)
            shown.previous.setLocalMatrix(matrix)
            shader.setInputShader("image", shown.current)
            shader.setInputShader("previous", shown.previous)
            shader.setFloatUniform("iBlend", blend.value)
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", time)
            shader.setFloatUniform("iSaturation", if (dark) 3f else 2.2f)
            shader.setFloatUniform("iBrightness", if (dark) 0.62f else 1f)
            drawRect(brush)
        }
        Box(Modifier.fillMaxSize().cloudVeil(dark))
        // Couleurs vives et texte sombre : voile clair en plus, pour lire les petits textes.
        if (!dark) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.3f)))
    }
}
