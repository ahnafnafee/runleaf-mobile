package ai.opencode.feature.settings.onboarding

/**
 * The field's ground: paper or black, a whisper of light pooled under the mark, the failure's
 * ember, and a step of dither. Premultiplied; [ground] fades it out over the camera.
 */
internal const val ResonanceGroundShaderSource = """
uniform float k;
uniform float2 mc;
uniform float dark;
uniform float wc;
uniform float we;
uniform float vis;
uniform float ground;
uniform float3 paper;
uniform float3 ember;

float ign(float2 p) {
    return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715))));
}

half4 main(float2 fragCoord) {
    float2 p = fragCoord / k;
    float rm = length(p - mc);
    float pool = exp(-rm * rm / (165.0 * 165.0)) * vis;
    float3 col = paper;
    col += mix(float3(0.03, 0.03, 0.028), float3(0.040, 0.040, 0.046), dark) * pool * (1.0 + 0.5 * wc);
    col = mix(col, ember, we * pool * mix(0.05, 0.035, dark));
    col += float3((ign(fragCoord) + ign(fragCoord + float2(47.0, 17.0)) - 1.0) / 255.0);
    return half4(half3(clamp(col, 0.0, 1.0) * ground), half(ground));
}
"""

/**
 * The Runleaf mark in units of mu (a leaf 5 across with a terminal prompt on it), with the bloom it throws once lit and the low glow of a failure, as one premultiplied
 * layer drawn over the needles.
 */
internal const val ResonanceMarkShaderSource = """
uniform float k;
uniform float2 mc;
uniform float mu;
uniform float dark;
uniform float wp;
uniform float wc;
uniform float we;
uniform float vis;
uniform float tc;
uniform float te;
uniform float phase;
uniform float breath;
uniform float alpha;
uniform float3 ember;

float sat(float x) { return clamp(x, 0.0, 1.0); }

float sdBox(float2 p, float2 b) {
    float2 d = abs(p) - b;
    return length(max(d, float2(0.0))) + min(max(d.x, d.y), 0.0);
}

float leaf(float2 p, float s) {
    float d = sdBox(p, float2(s));
    float2 a = p - float2(0.5 * s);
    float2 b = -p - float2(0.5 * s);
    if (a.x < 0.0 && a.y < 0.0) d = max(d, length(a) - 1.5 * s);
    if (b.x < 0.0 && b.y < 0.0) d = max(d, length(b) - 1.5 * s);
    return d;
}

float stroke(float2 p, float2 a, float2 b, float w) {
    float2 pa = p - a;
    float2 ba = b - a;
    return length(pa - ba * clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0)) - w;
}

float ign(float2 p) {
    return fract(52.9829189 * fract(dot(p, float2(0.06711056, 0.00583715))));
}

float4 over(float4 layer, float3 color, float a) {
    return float4(color * a, a) + layer * (1.0 - a);
}

half4 main(float2 fragCoord) {
    float2 p = fragCoord / k;
    float uu = mu * (1.0 + 0.03 * wc * exp(-tc * 6.0) * sin(tc * 15.0));
    float2 q = p - mc - float2(we * 3.0 * exp(-te * 7.0) * sin(te * 36.0), 0.0);
    float s = 2.5 * uu;
    float od = leaf(q, s);
    float fd = od;
    float bd = min(stroke(q, float2(-0.36, -0.36) * s, float2(0.0) * s, 0.1 * s),
                   stroke(q, float2(0.0) * s, float2(-0.46, 0.46) * s, 0.1 * s));
    bd = min(bd, sdBox(q - float2(0.26, 0.46) * s, float2(0.24, 0.1) * s));
    float away = max(od, 0.0);

    float4 layer = float4(0.0);
    float flash = exp(-tc * 1.4);
    float bloom = wc * (0.085 + 0.2 * flash) * exp(-away / (1.5 * uu));
    layer = over(layer, mix(float3(1.0), float3(0.92, 0.93, 1.0), dark), sat(bloom) * vis);
    layer = over(layer, ember, we * 0.12 * exp(-away / (1.3 * uu)) * vis);
    layer = over(layer, float3(1.0, 1.0, 1.0), 0.05 * exp(-away / 7.0) * dark * vis);

    float ty = sat(q.y / (5.0 * uu) + 0.5);
    float3 frame = mix(float3(0.882, 1.0, 0.45), float3(0.80, 0.94, 0.36), ty);

    float3 rest = float3(0.067, 0.086, 0.075) * (1.0 + 0.05 * sin(breath));
    float3 silver = float3(0.36, 0.48, 0.18);
    float pbreath = 0.48 + 0.42 * (0.5 + 0.5 * sin(phase * 1.1));
    float3 lit = float3(0.067, 0.086, 0.075);
    float3 block = mix(rest, silver, wp * pbreath);
    block = mix(block, lit, wc);
    block = mix(block, ember * (0.94 + 0.06 * sin(breath * 1.6)), we);
    layer = over(layer, frame, sat(0.5 - fd * k) * vis);
    layer = over(layer, block, sat(0.5 - bd * k) * vis);

    float3 dither = float3((ign(fragCoord) + ign(fragCoord + float2(47.0, 17.0)) - 1.0) / 255.0);
    layer.rgb = clamp(layer.rgb + dither * layer.a, 0.0, layer.a);
    return half4(layer * alpha);
}
"""
