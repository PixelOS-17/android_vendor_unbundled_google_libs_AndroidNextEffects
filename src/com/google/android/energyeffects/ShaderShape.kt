/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects

/** The signed distance function of the effect's outline, as AGSL source. */
@JvmInline
value class ShaderShape(val sdf: String) {
    /** The name of the AGSL function [sdf] declares. */
    val name: String
        get() =
            when (this) {
                RoundedBox -> "sdRoundedBox"
                Pill -> "sdPill"
                Cookie4 -> "sdCookie4"
                Cookie9 -> "sdCookie9"
                WearEdgeButton -> "sdWearEdgeButton"
                else -> "NON_EXISTENT_SHAPE"
            }

    override fun toString(): String =
        when (this) {
            RoundedBox -> "Rounded Box"
            Pill -> "Pill"
            Cookie4 -> "4 sided Cookie"
            Cookie9 -> "9 sided Cookie"
            WearEdgeButton -> "Edge Button (for Wear)"
            else -> "??? (non existent shape)"
        }

    // ??? Names of the shapes and of the list.
    companion object {
        val RoundedBox =
            ShaderShape(
                """
                    float sdRoundedBox(in vec2 p, in vec2 b, in vec4 r) {
                        r.xy = (p.x > 0.0) ? r.xy : r.zw;
                        r.x = (p.y > 0.0) ? r.x : r.y;
                        vec2 q = abs(p) - b + r.x;
                        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r.x;
                    }
                """
            )

        val Pill =
            ShaderShape(
                """
                    float sdPill(vec2 p, vec2 size, vec4 r) {
                        float2 d = abs(p) - float2(0, size.y * 0.2);
                        return length(max(d, 0)) + min(max(d.x, d.y), 0) - size.y;
                    }
                """
            )

        val Cookie4 =
            ShaderShape(
                """
                    float sdCookie4(vec2 pos, vec2 size, vec4 rad) {
                        const float k = 0.15;
                        pos = pos / (size.y * 0.6);
                        pos = abs(pos);
                        pos = float2(abs(pos.x-pos.y),1.0-pos.x-pos.y)/sqrt(2.0);

                        float p = (k-pos.y-0.25/k)/(6.0*k);
                        float q = pos.x/(k*k*16.0);
                        float h = q*q - p*p*p;

                        float x;
                        if( h>0.0 ) { float r = sqrt(h); x = pow(q+r,1.0/3.0)-pow(abs(q-r),1.0/3.0)*sign(r-q); }
                        else        { float r = sqrt(p); x = 2.0*r*cos(acos(q/(p*r))/3.0); }
                        x = min(x,sqrt(2.0)/2.0);

                        float2 z = float2(x,k*(1.0-2.0*x*x)) - pos;
                        return (length(z) * sign(z.y) - 0.9) * size.y;
                    }
                """
            )

        val Cookie9 =
            ShaderShape(
                """
                    float sdCookie9(float2 p, float2 size, float4 rad) {
                        // fast atan approximation, and atan approximates a smooth, curved edge shape
                        bool a = abs(p.y) < abs(p.x);
                        float i = a ? (p.y * (1/(p.x))) : (p.x * (1/(p.y)));
                        i = i * (1.0584 + abs(i) * -0.273);
                        float piadd = p.y > 0.0 ? 3.141592 : -3.141592;
                        float angle = a ? (p.x < 0.0 ? piadd : 0.0) + i : 0.5 * piadd - i;

                        p = p / (size.y * 0.6);
                        float r = length(p);
                        float cosWave = cos(angle * 9);
                        float normalised = cosWave * 0.4 + 0.5;
                        return (r - 2.0 + normalised * 0.25) * size.y;
                    }
                """
            )

        val WearEdgeButton =
            ShaderShape(
                """float sdWearEdgeButton(vec2 pIn, vec2 size, vec4 rad) {
    float buttonHeight = (size.y - 2) / size.x;
    vec2 coords = vec2(pIn.x / (size.x * 2), pIn.y / (size.x * 2) - buttonHeight * 0.5);
    //// NORMALIZED CONFIG (Based on 512px width)
    float extraSmallHeight = 0.179;
    float extraSmallEllipsisHeight = 0.226;
    float buttonToEllipsisRatio = 1.46;

    //// Compute the shape using normalized units
    // finalFadeProgress is a ratio, so it remains the same
    float finalFadeProgress = max(0.0, 1.0 - buttonHeight / extraSmallHeight);

    float ellipsisHeight = mix(
      extraSmallEllipsisHeight + (buttonHeight - extraSmallHeight) * buttonToEllipsisRatio,
    buttonHeight,
    finalFadeProgress
    );

    // buttonWidth is now a ratio of the screenWidth (1.0)
    // Logic: sqrt(h * 1.0) / 1.0 simplified
    float buttonWidth = min(sqrt(ellipsisHeight) - 0.025, 1.0);
    vec2 ellipsisRadius = vec2(buttonWidth, ellipsisHeight * 0.95) / 2.0;
    float pillRadius = buttonHeight - ellipsisRadius.y;

    float ellipsisCutAngle = finalFadeProgress * PI / 2.0;

    vec2 epDist = vec2(ellipsisRadius.x * cos(ellipsisCutAngle),
    ellipsisRadius.y * sin(ellipsisCutAngle));

    vec2 tangent = normalize(vec2(
      ellipsisRadius.x * sin(ellipsisCutAngle),
      -ellipsisRadius.y * cos(ellipsisCutAngle)
    ));

    float circleRadius = (epDist.y + pillRadius) / (1.0 + tangent.x);

    vec2 tangentRotated = vec2(-tangent.y, tangent.x);
    vec2 circleCenter = epDist - tangentRotated * circleRadius;

    // Normalized Coordinates from the "center"
    // Assuming input coords are -0.5 to 0.5 for horizontal centering
    vec2 inShapeCoords = vec2(abs(coords.x), coords.y + ellipsisRadius.y);

    vec2 p = inShapeCoords - circleCenter;
    vec2 e = epDist - circleCenter;

    float sdf;
    if (inShapeCoords.x >= circleCenter.x && atan(p.y, p.x) < atan(e.y, e.x)) {
        // Return distance;
        sdf = length(p) - circleRadius;
    } else {
        if (inShapeCoords.y < 0.0) {
            sdf = -inShapeCoords.y - pillRadius;
        } else {
            // sdEllipsis
            p = abs(vec2(coords.x, coords.y + ellipsisRadius.y));
            bool s = dot(p / ellipsisRadius, p / ellipsisRadius) > 1.0;
            float w = atan(p.y * ellipsisRadius.x, p.x * ellipsisRadius.y);
            if(!s) w=(ellipsisRadius.x * (p.x - ellipsisRadius.x) < ellipsisRadius.y * (p.y - ellipsisRadius.y)) ? 1.570796327 : 0.0;

            for(int i=0; i<4; i++) {
                vec2 cs = vec2(cos(w), sin(w));
                vec2 u = ellipsisRadius*vec2( cs.x, cs.y);
                vec2 v = ellipsisRadius*vec2(-cs.y, cs.x);
                w = w + dot(p - u, v) / (dot(p - u, u) + dot(v, v));
            }
            vec2 q = ellipsisRadius*vec2(cos(w),sin(w));
            sdf = length(p-q) * (s?1.0:-1.0);
        }
    }
    return sdf * size.x + 3;
}"""
            )

        val all = listOf(RoundedBox, Pill, Cookie4, Cookie9, WearEdgeButton)
    }
}
