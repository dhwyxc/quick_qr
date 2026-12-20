package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

/**
 * Hardware-accelerated AGSL shaders (Android 13+ / API 33+) implementing refined Soft Glass
 * optics modeled after modern iOS smoked liquid glass:
 *  1. Silky Gaussian optical diffusion + gentle SDF edge refraction (ZERO rainbow RGB tearing)
 *  2. Luma-preserving natural color richness when colorful content scrolls beneath the glass
 *  3. Whisper-thin diagonal Fresnel specular hairline rim (no thick neon/purple/cyan halos)
 *  4. Physically valid premultiplied-alpha composition so smoked dark glass never washes milky white
 */
object LiquidGlassShaders {

    /**
     * Live backdrop-sampling AGSL shader (`RenderEffect.createRuntimeShaderEffect`) for the
     * Floating Soft Glass Capsule Navigation Bar.
     * Chained after a smooth Gaussian blur so underlying colors bleed softly into the smoked
     * capsule with gentle convex edge refraction and a razor-thin specular rim — zero RGB fringing.
     */
    const val BACKDROP_REFRACTION_AGSL: String = """
        uniform shader content;
        uniform float2 resolution;
        uniform float cornerRadius;
        uniform float bezelWidth;
        uniform float refractionStrength;
        uniform float rimWidthPx;
        uniform float2 lightDir;
        uniform half4 tintColor;
        uniform half4 rimColor;
        uniform float isDark;

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        float2 calcNormal(float2 p, float2 b, float r) {
            float e = 1.0;
            float dx = sdRoundedBox(p + float2(e, 0.0), b, r) - sdRoundedBox(p - float2(e, 0.0), b, r);
            float dy = sdRoundedBox(p + float2(0.0, e), b, r) - sdRoundedBox(p - float2(0.0, e), b, r);
            float len = max(length(float2(dx, dy)), 0.0001);
            return float2(dx, dy) / len;
        }

        half3 boostVibrancy(half3 c, float amount) {
            half luma = dot(c, half3(0.299, 0.587, 0.114));
            return clamp(mix(half3(luma), c, half(amount)), half3(0.0), half3(1.0));
        }

        half4 main(float2 fragCoord) {
            float2 halfSize = resolution * 0.5;
            float r = min(cornerRadius, min(halfSize.x, halfSize.y));
            float2 p = fragCoord - halfSize;

            float d = sdRoundedBox(p, halfSize, r);
            if (d > 0.5) {
                return half4(0.0);
            }

            float edgeDist = max(-d, 0.0);
            float2 n = calcNormal(p, halfSize, r);

            // Gentle convex SDF edge refraction (softly curves underlying diffused colors into rim)
            float t = clamp(1.0 - edgeDist / max(bezelWidth, 1.0), 0.0, 1.0);
            float lensProfile = pow(t, 2.2);
            float lensBend = lensProfile * refractionStrength;

            float2 minUv = float2(1.0, 1.0);
            float2 maxUv = max(resolution - float2(1.0, 1.0), float2(2.0, 2.0));
            float2 sampleUv = clamp(fragCoord - n * lensBend, minUv, maxUv);

            // Pure single-channel optical sample — ZERO rainbow RGB chromatic aberration
            half3 refracted = content.eval(sampleUv).rgb;

            // Subtle luma-preserving vibrancy so colors behind smoked glass glow smoothly
            half3 vibrant = boostVibrancy(refracted, isDark > 0.5 ? 1.18 : 1.08);
            half3 glassRgb = mix(vibrant, tintColor.rgb, tintColor.a);

            // Tilt-reactive directional lighting for soft natural glass sheen
            float2 lDir = normalize(lightDir);
            float ndotl = dot(n, lDir);
            float keyLight = max(ndotl, 0.0);
            float bounceLight = max(-ndotl, 0.0);

            // Whisper-soft inner lens curvature near the outer bezel (no thick white fog)
            float softBevel = pow(t, 3.2) * (0.04 + keyLight * 0.14 + bounceLight * 0.08);
            glassRgb += rimColor.rgb * half(softBevel * (isDark > 0.5 ? 0.55 : 0.72));

            // Razor-thin, refined Fresnel specular hairline hugging the curved arcs
            float rimMask = smoothstep(max(rimWidthPx, 1.2), 0.0, edgeDist);
            float arcWeight = 0.14 + pow(keyLight, 1.65) * 0.62 + pow(bounceLight, 1.95) * 0.36;
            glassRgb = mix(glassRgb, rimColor.rgb, half(clamp(rimMask * arcWeight * float(rimColor.a), 0.0, 0.85)));

            float aa = clamp(0.5 - d, 0.0, 1.0);
            return half4(clamp(glassRgb, half3(0.0), half3(1.0)) * half(aa), half(aa));
        }
    """

    /**
     * Standalone AGSL Soft Glass Surface shader (used via ShaderBrush on the Popup shell,
     * in-app cards, keypad keys, and pills).
     * Renders clean smoked/frosted translucent glass with a subtle internal glass curve and
     * a whisper-thin diagonal specular hairline — zero neon rims, zero fake RGB colors,
     * and zero milky-white over-brightening.
     */
    const val SURFACE_OPTICS_AGSL: String = """
        uniform float2 resolution;
        uniform float cornerRadius;
        uniform float bezelWidth;
        uniform float rimWidthPx;
        uniform float2 lightDir;
        uniform half4 fillTop;
        uniform half4 fillBottom;
        uniform half4 rimColor;
        uniform half4 accentRim;
        uniform float highlightBoost;
        uniform float isDark;

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + float2(r);
            return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
        }

        float2 calcNormal(float2 p, float2 b, float r) {
            float e = 1.0;
            float dx = sdRoundedBox(p + float2(e, 0.0), b, r) - sdRoundedBox(p - float2(e, 0.0), b, r);
            float dy = sdRoundedBox(p + float2(0.0, e), b, r) - sdRoundedBox(p - float2(0.0, e), b, r);
            float len = max(length(float2(dx, dy)), 0.0001);
            return float2(dx, dy) / len;
        }

        half4 main(float2 fragCoord) {
            float2 halfSize = resolution * 0.5;
            float r = min(cornerRadius, min(halfSize.x, halfSize.y));
            float2 p = fragCoord - halfSize;

            float d = sdRoundedBox(p, halfSize, r);
            if (d > 0.5) {
                return half4(0.0);
            }

            float edgeDist = max(-d, 0.0);
            float2 n = calcNormal(p, halfSize, r);
            float2 lDir = normalize(lightDir);

            // Smooth vertical translucent glass body gradient
            float gradT = clamp((fragCoord.y / max(resolution.y, 1.0)) * 0.85 +
                                (fragCoord.x / max(resolution.x, 1.0)) * 0.15, 0.0, 1.0);
            half4 baseFill = mix(fillTop, fillBottom, half(gradT));

            // Subtle curved edge thickness (gentle internal bevel, zero white fog band)
            float t = clamp(1.0 - edgeDist / max(bezelWidth, 1.0), 0.0, 1.0);
            float ndotl = dot(n, lDir);
            float keyLight = max(ndotl, 0.0);
            float bounceLight = max(-ndotl, 0.0);

            // Only apply subtle surface glint when card has a tinted body; keep transparent cards crystal clear
            float2 normPos = p / max(halfSize, float2(1.0));
            float tiltSweep = clamp(dot(normPos, lDir) * 0.5 + 0.5, 0.0, 1.0);
            float surfaceGlint = pow(tiltSweep, 3.6) * (isDark > 0.5 ? 0.03 : 0.08) * smoothstep(0.0, 0.08, float(baseFill.a));

            // Ultra-smooth edge meniscus right beside the curved rim (zero inner step line)
            float innerBevel = pow(t, 4.2) * (0.02 + keyLight * 0.10 + bounceLight * 0.06);

            // Whisper-thin diagonal specular hairline (matches Soft Glass reference screenshots)
            float outerRim = smoothstep(max(rimWidthPx, 1.2), 0.0, edgeDist);
            float rimWeight = outerRim * (0.14 + pow(keyLight, 1.65) * 0.62 + pow(bounceLight, 1.95) * 0.36);
            half3 effectiveRim = mix(rimColor.rgb, accentRim.rgb, half(highlightBoost));
            float rimContrib = clamp(rimWeight * float(rimColor.a), 0.0, 0.82);

            // Clean premultiplied-alpha optical composition (preserves 100% transparent interior)
            half bodyA = baseFill.a;
            half3 premul = baseFill.rgb * bodyA;
            premul += rimColor.rgb * half(surfaceGlint);
            premul += rimColor.rgb * half(innerBevel * (isDark > 0.5 ? 0.40 : 0.52));
            premul += effectiveRim * half(rimContrib * 0.72);

            float opticalAlpha = float(bodyA)
                + surfaceGlint * 0.30
                + innerBevel * 0.28
                + rimContrib * 0.68;
            half finalA = half(clamp(opticalAlpha, 0.0, 0.96));

            premul = min(premul, half3(finalA));
            half aa = half(clamp(0.5 - d, 0.0, 1.0));
            return half4(premul * aa, finalA * aa);
        }
    """

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createBackdropRefractionRenderEffect(
        widthPx: Float,
        heightPx: Float,
        cornerRadiusPx: Float,
        bezelWidthPx: Float,
        refractionStrengthPx: Float,
        rimWidthPx: Float,
        blurRadiusPx: Float,
        lightDir: TiltLightVector,
        tintColor: Color,
        rimColor: Color,
        isDark: Boolean
    ): ComposeRenderEffect? {
        if (widthPx <= 2f || heightPx <= 2f) return null
        return runCatching {
            val shader = RuntimeShader(BACKDROP_REFRACTION_AGSL).apply {
                setFloatUniform("resolution", widthPx, heightPx)
                setFloatUniform("cornerRadius", cornerRadiusPx)
                setFloatUniform("bezelWidth", bezelWidthPx)
                setFloatUniform("refractionStrength", refractionStrengthPx)
                setFloatUniform("rimWidthPx", rimWidthPx)
                setFloatUniform("lightDir", lightDir.x, lightDir.y)
                setFloatUniform("tintColor", tintColor.red, tintColor.green, tintColor.blue, tintColor.alpha)
                setFloatUniform("rimColor", rimColor.red, rimColor.green, rimColor.blue, rimColor.alpha)
                setFloatUniform("isDark", if (isDark) 1f else 0f)
            }
            val refractionEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
            val combined = if (blurRadiusPx > 0.5f) {
                val blurEffect = RenderEffect.createBlurEffect(
                    blurRadiusPx,
                    blurRadiusPx,
                    Shader.TileMode.CLAMP
                )
                RenderEffect.createChainEffect(refractionEffect, blurEffect)
            } else {
                refractionEffect
            }
            combined.asComposeRenderEffect()
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createSurfaceOpticsShader(
        widthPx: Float,
        heightPx: Float,
        cornerRadiusPx: Float,
        bezelWidthPx: Float,
        rimWidthPx: Float,
        lightDir: TiltLightVector,
        fillTop: Color,
        fillBottom: Color,
        rimColor: Color,
        accentRim: Color,
        highlightBoost: Float,
        isDark: Boolean
    ): RuntimeShader? {
        if (widthPx <= 2f || heightPx <= 2f) return null
        return runCatching {
            RuntimeShader(SURFACE_OPTICS_AGSL).apply {
                setFloatUniform("resolution", widthPx, heightPx)
                setFloatUniform("cornerRadius", cornerRadiusPx)
                setFloatUniform("bezelWidth", bezelWidthPx)
                setFloatUniform("rimWidthPx", rimWidthPx)
                setFloatUniform("lightDir", lightDir.x, lightDir.y)
                setFloatUniform("fillTop", fillTop.red, fillTop.green, fillTop.blue, fillTop.alpha)
                setFloatUniform("fillBottom", fillBottom.red, fillBottom.green, fillBottom.blue, fillBottom.alpha)
                setFloatUniform("rimColor", rimColor.red, rimColor.green, rimColor.blue, rimColor.alpha)
                setFloatUniform("accentRim", accentRim.red, accentRim.green, accentRim.blue, accentRim.alpha)
                setFloatUniform("highlightBoost", highlightBoost)
                setFloatUniform("isDark", if (isDark) 1f else 0f)
            }
        }.getOrNull()
    }
}
