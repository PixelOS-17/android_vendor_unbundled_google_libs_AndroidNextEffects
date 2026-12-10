/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.shader

import android.graphics.RuntimeShader
import com.google.android.energyeffects.DEFAULT_IMPLEMENTATION
import com.google.android.energyeffects.DotsImplementation
import com.google.android.energyeffects.EnergyShaderConfig

/** The energy effect shader, compiled with only the layers [config] enables. */
class EnergyShader(config: EnergyShaderConfig) : RuntimeShader(buildShader(config)) {
    init {
        config.dots?.let { dots ->
            val internalConfig = dots.internalDotsConfig
            setFloatUniform(
                "inDotsMotionNoiseScale",
                internalConfig.motionNoiseScaleX,
                internalConfig.motionNoiseScaleY,
            )
            setFloatUniform(
                "inDotsMotionNoiseSpeed",
                internalConfig.motionNoiseSpeedX,
                internalConfig.motionNoiseSpeedY,
                internalConfig.motionNoiseSpeedZ,
            )
            setFloatUniform(
                "inDotsSizeNoiseScale",
                internalConfig.sizeNoiseScaleX,
                internalConfig.sizeNoiseScaleY,
            )
            setFloatUniform("inDotsThresholdMin", internalConfig.thresholdMin)
            setFloatUniform("inDotsThresholdMax", internalConfig.thresholdMax)
            setFloatUniform("inDotsBlurRadius", internalConfig.blurRadius)
            setFloatUniform("inDotsMoveStrength", internalConfig.moveStrength)
            setFloatUniform("inDotsNoiseRotationSpeed", internalConfig.noiseRotationSpeed)
            setFloatUniform("inDotsNoiseSpatialScale", internalConfig.noiseSpatialScale)
            setFloatUniform("inDotsNoiseManhattanLimit", internalConfig.noiseManhattanLimit)
        }
    }

    companion object {
        // ??? Names of the AGSL constants below.
        private const val UNIFORMS =
            """
            uniform float inTime;
            uniform float inCenterX;
            uniform float inCenterY;
            uniform float inHeight;
            uniform float inWidth;
            uniform vec4 inCornerRadii;
            uniform float inSpread;
            uniform vec4 inMargins;
            uniform float inScrimAlpha;
            layout(color) uniform vec4 inScrimColor;
            uniform float inOutlineAlpha;
            layout(color) uniform vec4 inOutlineColor;
            uniform float inOutlineStrokeWidth;
            """

        private const val PANEL_UNIFORMS =
            """
            uniform float inPanelAlpha;
            uniform float inPanelTopBlurRadius;
            uniform float inPanelBottomBlurRadius;
            uniform float inPanelHdrBoost;
            layout(color) uniform vec4 inPanelColor;
            """

        private const val RADIAL_GRADIENT_UNIFORMS =
            """
            uniform int inRadialGradientDirection;
            uniform float inRadialGradientRatio;
            uniform float inRadialGradientRadius;
            layout(color) uniform vec4 inRadialGradientInnerColor;
            layout(color) uniform vec4 inRadialGradientOuterColor;
            """

        private const val SPOT_LIGHT_UNIFORMS =
            """
            uniform float inSpotLightAlpha;
            uniform float inSpotLightTopBlurRadius;
            uniform float inSpotLightBottomBlurRadius;
            uniform float inSpotLightHdrBoost;
            """

        private const val DOTS_UNIFORMS =
            """
            uniform half2 inResolution;

            uniform float inDotsAlpha;
            uniform float inDotsMaxRadius;
            uniform float inDotsMinRadius;
            uniform float inDotsBlurRadius;
            layout(color) uniform vec4 inDotsColor;
            uniform float inDotsGridSize;
            uniform float inDotsMoveStrength;
            uniform float inDotsHdrBoost;

            uniform float inDotsYGradientWeight;
            uniform float inDotsMaskInnerStrokeWidth;
            uniform float inDotsMaskOuterStrokeWidth;
            uniform float inDotsWaveFrequency;
            uniform float inDotsWaveAmplitude;
            uniform float inDotsWaveSpeed;


            uniform vec2 inDotsMotionNoiseScale;
            uniform vec3 inDotsMotionNoiseSpeed;
            uniform vec2 inDotsSizeNoiseScale;
            uniform float inDotsThresholdMin;
            uniform float inDotsThresholdMax;


            uniform float inDotsNoiseRotationSpeed;
            uniform float inDotsNoiseSpatialScale;
            uniform float inDotsNoiseManhattanLimit;

            uniform shader inCachedNoiseTexture;
            """

        private const val COMMON_FUNCTIONS =
            """
            const float PI = 3.14159265359;
            const float TWO_PI = 6.28318530718;

            vec3 applyHdrBoost(vec3 color, float hdrBoost) {
                return color * hdrBoost;
            }

            vec4 normalBlendPreMulti(vec4 back, vec4 front) {
                return front + back * (1.0 - front.a);
            }

            float remap(float value, float inMin, float inMax, float outMin, float outMax) {
                return outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin);
            }

            vec3 remapToVec3(float value, float inMin, float inMax, vec3 outMin, vec3 outMax) {
                return outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin);
            }

            // Modified blurredPanel to not depend on inPanel* uniforms directly
            float calculateBlur(float yFract, float topBlur, float bottomBlur) {
                return mix(topBlur, bottomBlur, yFract);
            }

            float smoothpeak(float v0, float peak, float v1, float v) {
                const float EPS = 0.0001;
                float safe_v0 = min(v0, peak - EPS);
                float safe_v1 = max(v1, peak + EPS);
                float rising = smoothstep(safe_v0, peak, v);
                float falling = 1.0 - smoothstep(peak, safe_v1, v);
                return mix(rising, falling, step(peak, v));
            }
            float sdCircle(in vec2 p, in float r) {
                return length(p) - r;
            }

            mat2 rotate2d(float angle) {
                float s = sin(angle);
                float c = cos(angle);
                return mat2(c, - s, s, c);
            }

            float sdBox(in vec2 p, in vec2 b) {
                vec2 d = abs(p) - b;
                return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
            }

            float dots(vec2 p, float r, float blur) {
                float dot = sdBox(p, vec2(r));
                float safeBlur = max(blur, 0.0001);
                dot = 1.0 - smoothstep(- safeBlur, safeBlur, dot);
                return dot;
            }

            float sinWaves(float x) {
                return sin(x * 2.0) + sin((x + 0.2) * 12.0) * 0.12 + sin((x + 13.0) * 2.555) * 0.28;
            }

            float rotatingDistortionMask(vec2 p, vec2 center, float amp, float freq, float speed) {
                float rotationAngle = - inTime * speed;
                mat2 rotationMatrix = rotate2d(rotationAngle);
                vec2 rotatedUv = rotationMatrix * p + center;

                float sinX = sinWaves(rotatedUv.x * freq);
                float sinY = sinWaves(rotatedUv.y * freq);

                float combined = length(vec2(sinX, sinY));
                float remapped = combined / 1.41421356237;  // sqrt(2.0)
                return amp * remapped;
            }

            float yFract(float pY, float sizeY) {
                return saturate(remap(pY, - sizeY / 2.0, sizeY / 2.0, 0.0, 1.0));
            }
            """

        private const val HDR_OUTPUT_FUNCTIONS =
            """
            vec3 linearToOutputSrgb(vec3 linearPreMultiRGB, float alpha) {
                if(alpha <= 0.0) return vec3(0.0);
                vec3 unpremultiplied = linearPreMultiRGB / alpha;
                vec3 srgb = fromLinearSrgb(unpremultiplied);
                return srgb * alpha;
            }
            """

        private const val ROTATION_FUNCTIONS =
            """
            vec2 calculateRotation(vec2 p) {
                return p;
            }
            
            vec2 calculateRotationEnergy(vec2 p) {
                return p;
            }
            """

        private const val OFFSET_AND_BLUR_FUNCTIONS =
            """
            float calculateYFloat() {
                return 0;
            }
            
            float calculatePulse() {
                return 1;
            }
            
            half4 calculateBackgroundBlur(half4 inColor, float yFract, float mainSdf, vec4
                panelColor) {
                return inColor;
            }
            
            half4 calculateReveal(half4 finalColor, vec2 fragCoord) {
                return finalColor;
            }
            
            float calculateYFractEnergy(vec2 p, float sizeY) {
                return yFract(p.y, sizeY);
            }
            """

        private const val PANEL_FUNCTIONS =
            """
            half4 calculatePanel(half4 inColor, float blurredSdfMask, float yFract, float mainSdf,
                vec4 panelColor) {
                // background blur depends on panel
                float panelMask = blurredSdfMask * inPanelAlpha;
                half4 colorWithBackgroundBlur = calculateBackgroundBlur(inColor, yFract, mainSdf,
                    panelColor) *
                    inPanelAlpha;
                vec3 panelRgb = applyHdrBoost(panelColor.rgb, inPanelHdrBoost);
                vec4 coloredPanel = vec4(panelRgb * blurredSdfMask, blurredSdfMask);
                return normalBlendPreMulti(colorWithBackgroundBlur, coloredPanel * inPanelAlpha);
            }
            
            half calculatePanelBlurRadius(float yFract) {
                return calculateBlur(yFract, inPanelTopBlurRadius * calculatePulse(),
                    inPanelBottomBlurRadius);
            }
            """

        private const val NO_PANEL_FUNCTIONS =
            """
            half4 calculatePanel(half4 inColor, float blurredSdfMask, float yFract, float mainSdf,
                vec4 panelColor) {
                return inColor;
            }
            
            half calculatePanelBlurRadius(float yFract) {
                return 0;
            }
            """

        private const val GRADIENT_COLOR_FUNCTION =
            """
            vec4 calculateGradientColor(vec2 size, vec2 center, vec2 fragCoord, float yFract, vec4
                innerColor, vec4 outerColor) {
                float radialGradientDirection = float(inRadialGradientDirection);
                vec2 radialGradientCenter = center + vec2(0.0, radialGradientDirection * size.y /
                    2.0);
                float radialGradientMask;
                if(radialGradientDirection != 0) {
                    float radialGradientCircle = sdCircle(((fragCoord - radialGradientCenter) *
                        vec2(inRadialGradientRatio, 1.0)), inRadialGradientRadius);
                    radialGradientMask = saturate(smoothstep(1.0, - inRadialGradientRadius,
                        radialGradientCircle));
                } else {
                    // rotating radial gradient
                    radialGradientMask = 1 - smoothstep(0, inRadialGradientRadius, yFract * size.y);
                }
                return vec4(remapToVec3(radialGradientMask, 1.0, 0.0,
                    innerColor.rgb,
                    outerColor.rgb), 1.0) *
                    radialGradientMask;
            }

            """

        private const val NO_GRADIENT_COLOR_FUNCTION =
            """
            vec4 calculateGradientColor(vec2 size, vec2 center, vec2 fragCoord, float yFract, vec4
                innerColor, vec4 outerColor) {
                return vec4(1);
            }

            """

        private const val RIPPLE_LIGHT_FUNCTIONS =
            """
            half4 calculateRippleLight(half4 inColor, float ripple, float blurredSdfMask, vec4
                rippleColor) {
                return inColor;
            }
            
            half calculaterRippleBlurRadius(vec2 center, vec2 fragCoord, out float ripple) {
                ripple = 1;
                return 0;
            }
            """

        private const val RIM_LIGHT_FUNCTION =
            """
            half4 calculateRimLight(half4 inColor, float mainSdf, vec2 fragCoord, vec2 center, vec2
                size, vec4 cornerRadius, vec2 p, vec4 radialGradientColor, float blurredSdfMask) {
                return inColor;
            }
            """

        private const val SPOT_LIGHT_FUNCTION =
            """
            half4 calculateSpotLight(half4 inColor, float mainSdf, float yFract, vec4
                radialGradientColor, float blurredSdfMask) {
                vec4 spotLight = half4(0);
                float spotBlur = calculateBlur(yFract, inSpotLightTopBlurRadius,
                    inSpotLightBottomBlurRadius);
                float spotLightMask = smoothstep(1.0 + spotBlur, - 1.0 - spotBlur, mainSdf);
                vec3 spotRgb = applyHdrBoost(radialGradientColor.rgb, inSpotLightHdrBoost);
                spotLight = vec4(spotRgb, radialGradientColor.a) *
                    spotLightMask * blurredSdfMask * calculatePulse();
                return normalBlendPreMulti(inColor, spotLight * inSpotLightAlpha);
            }
            """

        private const val NO_SPOT_LIGHT_FUNCTION =
            """
            half4 calculateSpotLight(half4 inColor, float mainSdf, float yFract, vec4
                radialGradientColor, float blurredSdfMask) {
                return inColor;
            }
            """

        private const val BORDER_LIGHT_FUNCTION =
            """
            half4 calculateBorderLight(
                half4 inColor,
                float mainSdf,
                vec2 center,
                float yFract,
                vec2 p,
                float blurredSdfMask,
                float alpha,
                float topBlur,
                float bottomBlur,
                float topIntensity,
                float bottomIntensity,
                float strokeWidth,
                float speed,
                float freq,
                float amp,
                vec4 color,
                float hdrBoost
                ) {
                vec4 borderLight = half4(0);
                float distortionOffset = rotatingDistortionMask(p, center, amp, freq, speed);
                float borderBlur = calculateBlur(yFract, topBlur, bottomBlur);
                float borderIntensity = calculateBlur(yFract, topIntensity, bottomIntensity);
                float internalDistance = borderBlur + strokeWidth / 2.0 + distortionOffset;
                float centerDistance = 0.0;
                float externalDistance = borderBlur + strokeWidth / 2.0;
                float borderSdf = smoothpeak(- internalDistance, centerDistance, externalDistance,
                    mainSdf);
                float borderMask = borderSdf * borderIntensity;
                float totalBorderMask = borderMask * blurredSdfMask * alpha;
                vec3 borderRgb = applyHdrBoost(color.rgb, hdrBoost);
                borderLight = vec4(borderRgb, color.a) * borderMask * blurredSdfMask;
                return normalBlendPreMulti(inColor, borderLight * alpha);
            }
            """

        private const val GOOGLE_COLORS_FUNCTION =
            """
            half4 calculateGoogleColors(
                half4 inColor,
                float mainSdf,
                vec2 pRotatedEnergy,
                float2 fragCoord,
                vec2 center,
                vec2 size,
                float yFractEnergy,
                float blurredSdfMask
                ) {
                return inColor;
            }
            """

        private const val DOTS_MASK_FUNCTION =
            """
            float calculateDotsMask(vec2 fragCoord, float yFract, float mainSdf, float
                blurredSdfMask, vec2 pMain) {
                float sinX = inDotsWaveAmplitude * sinWaves((fragCoord.x + inTime * inDotsWaveSpeed)
                    *
                    inDotsWaveFrequency);
                float dotsMask =
                    dotsMask(blurredSdfMask, pMain);
                // TODO(b/481599215): Refine dotAreaMask
                return clamp(1.0 - max(0.0, inDotsYGradientWeight) +
                    inDotsYGradientWeight * yFract, 0.0, 1.0) *
                    smoothpeak(- inDotsMaskInnerStrokeWidth - sinX, 0.0,
                    inDotsMaskOuterStrokeWidth, mainSdf) * dotsMask;
            }
            """

        private const val MIX_DOTS_COLOR_FUNCTION =
            """
            half4 mixDotsColor(vec2 fragCoord, vec2 center, float mask, float dotAreaMask, float
                layerHdr, vec4 dotsColor) {
                vec3 dotsRgb = applyHdrBoost(dotsColor.rgb, layerHdr);
                return mask * dotAreaMask * half4(dotsRgb, dotsColor.a);
            }
            """

        private const val SIMPLEX_BUFFERED_DOTS_FUNCTION =
            """
            half4 calculateDots(half4 inColor, float mainSdf, vec2 fragCoord, vec2 center, float
                yFract, vec2 pMain, float blurredSdfMask, vec4 dotsColor) {
                half4 coloredDots = half4(0);
                float dotAreaMask = calculateDotsMask(fragCoord, yFract, mainSdf, blurredSdfMask,
                    pMain);
                if(dotAreaMask > 0.0) {
                    float mask = 0.0;
                    vec2 dotsP = (rotate2d(PI / 4.0) * (fragCoord - center)) + center;
                    vec2 scaleUv = dotsP / inDotsGridSize;
                    vec2 gv = fract(scaleUv);
                    vec2 id = floor(scaleUv);
                    for(float y = 0.0; y <= 2; y ++) {
                        for(float x = 0.0; x <= 2; x ++) {
                            vec2 neighborOffset = vec2(x, y);
                            vec2 neighborId = id + neighborOffset;
                            half3 noise = inCachedNoiseTexture.eval(neighborId).xyz;
                            half normalizedNoise = noise.z;
                            half noiseMask = normalizedNoise * dotAreaMask;
                            half radius = inDotsMaxRadius * noiseMask;
                            half blur = inDotsBlurRadius * noiseMask;
                            vec2 pos = - vec2(noise.x, noise.y) * inDotsMoveStrength;
                            vec2 boundedPos = clamp(pos, vec2(- (2 - radius - blur)),
                                vec2(0.0));
                            vec2 relPos = gv - (neighborOffset + boundedPos);
                            mask += smoothstep(0.02, inDotsMaxRadius, radius) * dots(relPos, radius,
                                blur);
                        }
                    }
                    half4 coloredDots = mixDotsColor(fragCoord, center, mask, dotAreaMask,
                        inDotsHdrBoost, dotsColor);
                    return normalBlendPreMulti(inColor, coloredDots * inDotsAlpha);
                }
                return inColor;
            }
            """

        private const val VALUE_GRADIENT_DOTS_FUNCTIONS =
            """
            const vec3 hash_multiplier = vec3(0.0113, 0.00991, 769.9829189);
            const vec3 trig_hash_multiplier = vec3(12.9898, 78.233, 43758.5453);
            float simple_value_hash(vec2 uv) {
                return fract(hash_multiplier.z * fract(dot(uv, hash_multiplier.yx)));
            }

            float trig_value_hash(vec2 uv) {
                return fract(sin(dot(uv, trig_hash_multiplier.xy)) * trig_hash_multiplier.z);
            }

            // value noise with gradients: returns vec3(value, d/dx, d/dy)
            half3 value_gradient_noise(in vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);

                // Cubic Hermite spline and its derivative
                vec2 u = f * f * (3.0 - 2.0 * f);
                vec2 du = 6.0 * f * (1.0 - f);

                // Four corner hashes
                float a = trig_value_hash(i + vec2(0, 0));
                float b = trig_value_hash(i + vec2(1, 0));
                float c = trig_value_hash(i + vec2(0, 1));
                float d = trig_value_hash(i + vec2(1, 1));

                // polinomial constants:
                float k0 = a;
                float k1 = b - a;
                float k2 = c - a;
                float k3 = a - b - c + d;

                // The noise value
                float value = k0 + k1 * u.x + k2 * u.y + k3 * u.x * u.y;

                // The analytical gradient
                vec2 gradient = du * vec2(k1 + k3 * u.y, k2 + k3 * u.x);

                return half3(value, gradient);
            }

            half4 calculateDots(half4 inColor, float mainSdf, vec2 fragCoord, vec2 center, float
    yFract, vec2 pMain, float blurredSdfMask, vec4 dotsColor) {

    // An array of offsets to sample around a tile for the dot generation
    half2 offsets[5];
    offsets[0] = half2(0, 0);
    offsets[1] = half2(1, 0);
    offsets[2] = half2(- 1, 0);
    offsets[3] = half2(0, 1);
    offsets[4] = half2(0, - 1);
    half4 coloredDots = half4(0);

    float dotAreaMask = calculateDotsMask(fragCoord, yFract, mainSdf, blurredSdfMask,
        pMain);

    if(dotAreaMask > 0.0) {
        half2 uv = fragCoord - 0.5 * inResolution.xy;
        uv = 0.70710678118 * half2(uv.x - uv.y, uv.x + uv.y);
        half2 p = uv / inDotsGridSize;
        half2 i = floor(p);
        half2 f = fract(p);

        half mask = 0.0;
        half3 finalColor = half3(0.0);

        // We will visit a total of 5 tiles to generate a single dot. This replaces the
        // nested loops that visited 9 tiles per dot. From a geometric perspective, this
        // sampling skips the corners of the 3x3 grid that surrounds a tile.
        for(int k = 0; k < 5; k ++) {

            half2 neighborDir = offsets[k];
            half2 neighborID = i + neighborDir;
            half2 cellCenterUV = (vec2(neighborID) + 0.5) * inDotsGridSize;

            vec2 drift = inTime * vec2(inDotsMotionNoiseSpeed.xy);

            vec2 basePos = vec2(cellCenterUV) * inDotsNoiseSpatialScale;
            vec2 transformedID = rotate2d(PI * sin(inTime * inDotsNoiseRotationSpeed)) *
                basePos + drift;

            half3 n = value_gradient_noise(transformedID);
            half noiseVal = n.x;
            half2 noiseGrad = n.yz;

            half theta = TWO_PI * (noiseVal + inTime * 0.2) * inDotsMotionNoiseSpeed.z;
            half2 displacement = rotate2d(theta) * (noiseGrad *
                inDotsMotionNoiseScale);

            half manhattanDist = abs(displacement.x) + abs(displacement.y);
            displacement = displacement / (1.0 + manhattanDist /
                inDotsNoiseManhattanLimit);

            half2 circleCenter = neighborDir + displacement * inDotsMoveStrength;
            half2 relPos = f - (0.5 + circleCenter);
            half blur = inDotsBlurRadius * noiseVal;
            float radius = mix(inDotsMinRadius, inDotsMaxRadius, noiseVal);
            half circle = dots(relPos, radius, blur);
            if(circle > 0.0) {
                mask = max(mask, circle);
            }
        }
        half4 coloredDots = mixDotsColor(fragCoord, center, mask, dotAreaMask,
            inDotsHdrBoost, dotsColor);
        return normalBlendPreMulti(inColor, coloredDots * inDotsAlpha);
    }
    return inColor;
}"""

        private const val NO_DOTS_FUNCTION =
            """
            half4 calculateDots(half4 inColor, float mainSdf, vec2 fragCoord, vec2 center, float
                yFract, vec2 pMain, float blurredSdfMask, vec4 dotsColor) {
                return inColor;
            }
            """

        private const val NOISE_FUNCTIONS =
            """
        const float PI = 3.1415926535897932384626;
        int imod(int a, int b) {
            return a - (b * (a / b));
        }

        ivec3 imod(ivec3 a, int b) {
            return ivec3(imod(a.x, b), imod(a.y, b), imod(a.z, b));
        }

        // Integer based hash function with the return range of [-1, 1].
        vec3 hash(vec3 p) {
            ivec3 v = ivec3(p);
            v = v * 1671731 + 10139267;

            v.x += v.y * v.z;
            v.y += v.z * v.x;
            v.z += v.x * v.y;

            ivec3 v2 = v / 65536; // v >> 16
            v = imod((10 - imod((v + v2), 10)), 10); // v ^ v2

            v.x += v.y * v.z;
            v.y += v.z * v.x;
            v.z += v.x * v.y;

            // Use sin and cos to map the range to [-1, 1].
            return vec3(sin(float(v.x)), cos(float(v.y)), sin(float(v.z)));
        }

        // Skew factors (non-uniform).
        const half SKEW = 0.3333333;  // 1/3
        const half UNSKEW = 0.1666667;  // 1/6

        // Return range roughly [-1,1].
        // It's because the hash function (that returns a random gradient vector) returns
        // different magnitude of vectors. Noise doesn't have to be in the precise range thus
        // skipped normalize.
        half simplex3d(vec3 p) {
            // Skew the input coordinate, so that we get squashed cubical grid
            vec3 s = floor(p + (p.x + p.y + p.z) * SKEW);

            // Unskew back
            vec3 u = s - (s.x + s.y + s.z) * UNSKEW;

            // Unskewed coordinate that is relative to p, to compute the noise contribution
            // based on the distance.
            vec3 c0 = p - u;

            // We have six simplices (in this case tetrahedron, since we are in 3D) that we
            // could possibly in.
            // Here, we are finding the correct tetrahedron (simplex shape), and traverse its
            // four vertices (c0..3) when computing noise contribution.
            // The way we find them is by comparing c0's x,y,z values.
            // For example in 2D, we can find the triangle (simplex shape in 2D) that we are in
            // by comparing x and y values. i.e. x>y lower, x<y, upper triangle.
            // Same applies in 3D.
            //
            // Below indicates the offsets (or offset directions) when c0=(x0,y0,z0)
            // x0>y0>z0: (1,0,0), (1,1,0), (1,1,1)
            // x0>z0>y0: (1,0,0), (1,0,1), (1,1,1)
            // z0>x0>y0: (0,0,1), (1,0,1), (1,1,1)
            // z0>y0>x0: (0,0,1), (0,1,1), (1,1,1)
            // y0>z0>x0: (0,1,0), (0,1,1), (1,1,1)
            // y0>x0>z0: (0,1,0), (1,1,0), (1,1,1)
            //
            // The rule is:
            // * For offset1, set 1 at the max component, otherwise 0.
            // * For offset2, set 0 at the min component, otherwise 1.
            // * For offset3, set 1 for all.
            //
            // Encode x0-y0, y0-z0, z0-x0 in a vec3
            vec3 en = c0 - c0.yzx;
            // Each represents whether x0>y0, y0>z0, z0>x0
            en = step(vec3(0.), en);
            // en.zxy encodes z0>x0, x0>y0, y0>x0
            vec3 offset1 = en * (1. - en.zxy); // find max
            vec3 offset2 = 1. - en.zxy * (1. - en); // 1-(find min)
            vec3 offset3 = vec3(1.);

            vec3 c1 = c0 - offset1 + UNSKEW;
            vec3 c2 = c0 - offset2 + UNSKEW * 2.;
            vec3 c3 = c0 - offset3 + UNSKEW * 3.;

            // Kernel summation: dot(max(0, r^2-d^2))^4, noise contribution)
            //
            // First compute d^2, squared distance to the point.
            vec4 w; // w = max(0, r^2 - d^2))
            w.x = dot(c0, c0);
            w.y = dot(c1, c1);
            w.z = dot(c2, c2);
            w.w = dot(c3, c3);

            // Noise contribution should decay to zero before they cross the simplex boundary.
            // Usually r^2 is 0.5 or 0.6;
            // 0.5 ensures continuity but 0.6 increases the visual quality for the application
            // where discontinuity isn't noticeable.
            w = max(0.6 - w, 0.);

            // Noise contribution from each point.
            vec4 nc;
            nc.x = dot(hash(s), c0);
            nc.y = dot(hash(s + offset1), c1);
            nc.z = dot(hash(s + offset2), c2);
            nc.w = dot(hash(s + offset3), c3);

            nc *= w*w*w*w;

            // Add all the noise contributions.
            // Should multiply by the possible max contribution to adjust the range in [-1,1].
            return dot(vec4(32.), nc);
        }

        float remap(float value, float inMin, float inMax, float outMin, float outMax) {
            return outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin);
        }
    """

        /**
         * Renders the dots noise into the cache texture of [DotsImplementation.SimplexBuffered].
         */
        const val NOISE_CACHE_SHADER =
            UNIFORMS +
                NOISE_FUNCTIONS +
                DOTS_UNIFORMS +
                """
                half4 main(vec2 fragCoord) {
                    float t = inTime * 0.05;
                    vec2 id = fragCoord;
                    float noiseX = simplex3d(vec3(id * inDotsMotionNoiseScale.x + t *
                        inDotsMotionNoiseSpeed.x, 0));
                    float noiseY = simplex3d(vec3(id * inDotsMotionNoiseScale.y + vec2(1.2133,
                        0.235) +
                        t * inDotsMotionNoiseSpeed.y, t * inDotsMotionNoiseSpeed.z));
                    float noiseZ = simplex3d(vec3(id * inDotsSizeNoiseScale + vec2(1.2133, 0.235),
                        inTime * 0.5));
                    float normalizedNoiseZ = smoothstep(inDotsThresholdMin, inDotsThresholdMax,
                        noiseZ);
                    return half4(remap(noiseX, - 1, 1, 0, 1), remap(noiseY, - 1, 1, 0, 1),
                        normalizedNoiseZ, 1);
                }
                """

        // ??? Name: R8 inlined it into EnergyShaderDrawable's constructor.
        private fun buildShader(config: EnergyShaderConfig): String {
            val layout = config.layout
            val panel = config.panel
            val radialGradient = config.radialGradient
            val spotLight = config.spotLight
            val borderLight = config.borderLight
            val borderLight2 = config.borderLight2
            val dots = config.dots
            val useHdr =
                (panel?.hdrBoost ?: 1f) > 1f ||
                    (spotLight?.hdrBoost ?: 1f) > 1f ||
                    (borderLight?.hdrBoost ?: 1f) > 1f ||
                    (borderLight2?.hdrBoost ?: 1f) > 1f ||
                    (dots?.hdrBoost ?: 1f) > 1f
            val hasSpotLight = spotLight != null && radialGradient != null
            val shader = StringBuilder(UNIFORMS)
            if (panel != null) shader.append(PANEL_UNIFORMS)
            if (radialGradient != null || spotLight != null) {
                shader.append(RADIAL_GRADIENT_UNIFORMS)
            }
            if (spotLight != null) shader.append(SPOT_LIGHT_UNIFORMS)
            borderLight?.let { shader.append(getBorderLightUniformDeclarations(it.id)) }
            borderLight2?.let { shader.append(getBorderLightUniformDeclarations(it.id)) }
            if (dots != null) shader.append(DOTS_UNIFORMS)
            shader.append(COMMON_FUNCTIONS)
            if (useHdr) shader.append(HDR_OUTPUT_FUNCTIONS)
            shader.append(ROTATION_FUNCTIONS)
            shader.append(
                """
            ${layout.shape.sdf}
            float calculateShape(vec2 p, vec2 size, vec4 cornerRadius) {
                return ${layout.shape.name}(calculateRotation(p), size / 2.0, cornerRadius);
            }
            """
            )
            shader.append(OFFSET_AND_BLUR_FUNCTIONS)
            shader.append(if (panel != null) PANEL_FUNCTIONS else NO_PANEL_FUNCTIONS)
            shader.append(
                if (spotLight != null) GRADIENT_COLOR_FUNCTION else NO_GRADIENT_COLOR_FUNCTION
            )
            shader.append(RIPPLE_LIGHT_FUNCTIONS)
            shader.append(RIM_LIGHT_FUNCTION)
            shader.append(if (hasSpotLight) SPOT_LIGHT_FUNCTION else NO_SPOT_LIGHT_FUNCTION)
            if (borderLight != null || borderLight2 != null) shader.append(BORDER_LIGHT_FUNCTION)
            shader.append(GOOGLE_COLORS_FUNCTION)
            if (dots != null) {
                shader.append(
                    """
            float dotsMask(float blurredSdfMask, vec2 p) {
                ${dots.mask.code}
            }
        """
                        .trimIndent()
                )
                shader.append(DOTS_MASK_FUNCTION)
                shader.append(MIX_DOTS_COLOR_FUNCTION)
                if (DEFAULT_IMPLEMENTATION == DotsImplementation.SimplexBuffered) {
                    shader.append(SIMPLEX_BUFFERED_DOTS_FUNCTION)
                } else {
                    shader.append(VALUE_GRADIENT_DOTS_FUNCTIONS)
                }
            } else {
                shader.append(NO_DOTS_FUNCTION)
            }
            val colorDeclarations = buildColorDeclarations(config, useHdr)
            val borderLightCalls = buildString {
                borderLight?.let {
                    appendCalculateBorderLightCall(this, it.id, "yFract", "pRotated")
                }
                borderLight2?.let {
                    appendCalculateBorderLightCall(this, it.id, "yFract", "pRotated")
                }
            }
            val returnStatement =
                if (useHdr) {
                    "return vec4(linearToOutputSrgb(finalColor.rgb, finalColor.a), finalColor.a);"
                } else {
                    "return finalColor;"
                }
            shader.append(
                """
            half4 main(vec2 fragCoord) {
                $colorDeclarations
                    vec2 center = vec2(inCenterX, inCenterY + calculateYFloat());
                vec2 size = vec2(inWidth, inHeight);
                vec4 cornerRadius = vec4(inCornerRadii);
                vec2 p = fragCoord - center;
                vec2 pRotated = calculateRotation(p);
                vec2 pRotatedEnergy = calculateRotationEnergy(p);
                float mainSdf = calculateShape(p, size, cornerRadius);
                float yFract = yFract(pRotated.y, size.y);
                float yFractEnergy = calculateYFractEnergy(p, size.y);
                float panelBlurRadius = calculatePanelBlurRadius(yFract);
                float ripple;
                float rippleBlurRadius = calculaterRippleBlurRadius(center, fragCoord, ripple);
                half4 finalColor = half4(0.0);
                half4 gradientColor = calculateGradientColor(size, center, fragCoord, yFractEnergy,
                    radialGradientInnerColor, radialGradientOuterColor);

                float blurRadius = panelBlurRadius + rippleBlurRadius;
                float blurredSdfMask = smoothstep(blurRadius + 1, - blurRadius - 1, mainSdf);
                finalColor = calculatePanel(finalColor, blurredSdfMask, yFractEnergy, mainSdf,
                    panelColor);
                finalColor = calculateRippleLight(finalColor, ripple, blurredSdfMask, rippleColor);
                finalColor = calculateRimLight(finalColor, mainSdf, fragCoord, center, size,
                    cornerRadius, pRotated, gradientColor, blurredSdfMask);
                finalColor = calculateSpotLight(finalColor, mainSdf,
                    yFractEnergy, gradientColor, blurredSdfMask);
                $borderLightCalls
                    finalColor = calculateDots(finalColor, mainSdf, fragCoord, center, yFract,
                    pRotated,
                    blurredSdfMask,
                    dotsColor);
                finalColor = calculateGoogleColors(
                    finalColor, mainSdf, pRotatedEnergy, fragCoord, center, size, yFractEnergy,
                    blurredSdfMask);
                finalColor = normalBlendPreMulti(finalColor, scrimColor * (inScrimAlpha *
                    blurredSdfMask));

                float smoothness = 0.01;
                float outlineUpperBound = 1.0 - smoothstep(- smoothness, smoothness, mainSdf);
                float outlineLowerBound = smoothstep(- inOutlineStrokeWidth - smoothness, -
                    inOutlineStrokeWidth + smoothness, mainSdf);
                float outlineMask = outlineUpperBound * outlineLowerBound;
                finalColor = normalBlendPreMulti(finalColor, outlineColor * (inOutlineAlpha *
                    outlineMask));
                finalColor *= smoothstep(1.0 + inSpread, 0.0, mainSdf);
                finalColor = calculateReveal(finalColor, fragCoord);
                $returnStatement
                }
            """
                    .trimIndent()
            )
            return shader.toString()
        }

        private fun buildColorDeclarations(config: EnergyShaderConfig, useHdr: Boolean): String =
            buildList {
                    fun addColor(name: String, uniformName: String, enabled: Boolean) {
                        val value =
                            when {
                                !enabled -> "vec4(0.0)"
                                useHdr -> "vec4(toLinearSrgb($uniformName.rgb), $uniformName.a)"
                                else -> uniformName
                            }
                        add("    vec4 $name = $value;")
                    }

                    val hasRadialGradient =
                        config.radialGradient != null || config.spotLight != null
                    addColor("panelColor", "inPanelColor", config.panel != null)
                    addColor(
                        "radialGradientInnerColor",
                        "inRadialGradientInnerColor",
                        hasRadialGradient,
                    )
                    addColor(
                        "radialGradientOuterColor",
                        "inRadialGradientOuterColor",
                        hasRadialGradient,
                    )
                    // ??? Conditions of the ripple, scrim and outline colors: R8 folded them to
                    // false.
                    addColor("rippleColor", "inRippleColor", false)
                    config.borderLight?.let {
                        addColor("borderLightColor${it.id}", "inBorderLightColor${it.id}", true)
                    }
                    config.borderLight2?.let {
                        addColor("borderLightColor${it.id}", "inBorderLightColor${it.id}", true)
                    }
                    addColor("dotsColor", "inDotsColor", config.dots != null)
                    addColor("scrimColor", "inScrimColor", false)
                    addColor("outlineColor", "inOutlineColor", false)
                }
                .joinToString("\n")

        private fun appendCalculateBorderLightCall(
            shader: StringBuilder,
            id: String,
            yFract: String,
            p: String,
        ) {
            shader.append(
                """
                finalColor = calculateBorderLight(finalColor, mainSdf, center, $yFract,
                    $p, blurredSdfMask * ripple,
                    inBorderLightAlpha$id, inBorderLightTopBlurRadius$id,
                    inBorderLightBottomBlurRadius$id,
                    inBorderLightTopIntensity$id, inBorderLightBottomIntensity$id,
                    inBorderLightStrokeWidth$id,
                    inBorderLightDistortionSpeed$id, inBorderLightDistortionFrequency$id,
                    inBorderLightDistortionAmplitude$id,
                    borderLightColor$id,
                    inBorderLightHdrBoost$id);
                """
                    .trimIndent()
            )
            shader.append('\n')
        }

        private fun getBorderLightUniformDeclarations(id: String): String =
            """
            uniform float inBorderLightAlpha$id;
            uniform float inBorderLightTopBlurRadius$id;
            uniform float inBorderLightBottomBlurRadius$id;
            uniform float inBorderLightTopIntensity$id;
            uniform float inBorderLightBottomIntensity$id;
            uniform float inBorderLightStrokeWidth$id;
            uniform float inBorderLightDistortionSpeed$id;
            uniform float inBorderLightDistortionFrequency$id;
            uniform float inBorderLightDistortionAmplitude$id;
            uniform float inBorderLightHdrBoost$id;
            layout(color) uniform vec4 inBorderLightColor$id;

            """
                .trimIndent()
    }
}
