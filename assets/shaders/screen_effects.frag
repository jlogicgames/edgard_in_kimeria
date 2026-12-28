// Full-screen blit of the offscreen world, with an optional effect of its own (as Rust's screen_effects.wgsl has it): the coin-pickup
// ripple. The scene is sampled at a UV pushed radially in and out around an expanding ring (Dart's ripple.frag / Rust's ripple_offset).
// It is off when its strength uniform is 0, which leaves a straight copy.
// Last come the two optional video modes of #905 (CGA and ZX Spectrum colours, CRT monitor), applied to the finished picture.
#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

varying vec2 v_texCoords;

uniform sampler2D u_texture;

uniform vec2 uRippleCenter;   // ring origin, in v_texCoords space
uniform float uRippleAspect;  // width / height
uniform float uRippleTime;    // drives the travelling wave phase
uniform float uRippleProgress; // 0..1
uniform float uRippleMaxRadius; // in uv units (relative to the view width)
uniform float uRippleStrength;  // in uv units, already faded by (1 - progress); 0 = off
uniform float uRippleFrequency;
uniform float uRippleDecay;
uniform float uRippleGuard;     // uv units; above 0 the push fades out near the centre and the picture's edges (a strong wave, #1167)

// ---- #905 video modes: uniforms are set on every frame by effects.VideoFilter ----
uniform vec2  uRes;     // the logical picture, 640 x 360
uniform vec2  uPx;      // the scene buffer in pixels
uniform float uCga;     // 0 or 1
uniform int   uPalN;    // colours in uPal: 4, 15 or 16
uniform vec3  uPal[16];
uniform float uLift;    // gamma below 1 lifts the dark-blue forest before the palette picks its colours
uniform float uDither;  // ordered-dither amplitude; 0 is a hard posterize
uniform float uCrt;     // 0 or 1
uniform float uScan;    // scanline depth
uniform float uScanRows;  // pixel rows per scanline, a whole number: VideoFilter.scanRows
uniform float uScanShift; // where in its row the profile is read: VideoFilter.scanShift
uniform float uMask;    // RGB triad strength; 0 when a logical pixel is under 3 screen pixels
uniform float uBleed;   // horizontal bloom, in logical pixels
uniform float uVig;     // vignette strength

float bayer4(vec2 p) {
    vec2 q = mod(floor(p), 4.0);
    float a = mod(q.x, 2.0), b = mod(q.y, 2.0);
    float c = floor(q.x * 0.5), d = floor(q.y * 0.5);
    return (8.0 * abs(a - b) + 4.0 * b + 2.0 * abs(c - d) + d) / 16.0;
}

vec3 nearestPal(vec3 c) {
    vec3 best = uPal[0];
    float bd = 10.0;
    for (int i = 0; i < 16; i++) {
        if (i >= uPalN) break;
        vec3 d = c - uPal[i];
        float dist = dot(d * d, vec3(0.30, 0.59, 0.11));
        if (dist < bd) { bd = dist; best = uPal[i]; }
    }
    return best;
}

vec3 cga(vec3 c, vec2 uv) {
    c = pow(c, vec3(uLift));
    c += (bayer4(uv * uRes) - 0.5) * uDither;
    return nearestPal(clamp(c, 0.0, 1.0));
}

// Counted in whole pixel rows, not in logical ones: at a fractional scale logical rows would beat against the pixels.
float scanline(float pixelRow) {
    return 1.0 - uScan + uScan * sin(3.14159265 * (mod(floor(pixelRow), uScanRows) + uScanShift) / uScanRows);
}

vec3 crt(vec3 c, vec2 uv) {
    c *= scanline(uv.y * uPx.y);
    float col = mod(floor(uv.x * uPx.x), 3.0);
    vec3 tri = vec3(step(col, 0.5), step(0.5, col) * step(col, 1.5), step(1.5, col));
    c *= (1.0 - uMask + uMask * 1.5 * tri) * (1.0 + 0.5 * uMask);
    vec2 v = uv * (1.0 - uv);
    c *= mix(1.0, pow(16.0 * v.x * v.y, 0.25), uVig);
    return c;
}

vec2 rippleOffset(vec2 uv) {
    vec2 p = uv - uRippleCenter;
    p.x *= uRippleAspect;
    float dist = length(p);
    float radius = uRippleMaxRadius * uRippleProgress;
    float d = dist - radius; // signed distance from the ring
    float wave = sin(d * uRippleFrequency - uRippleTime * 6.0);
    float env = exp(-abs(d) * uRippleDecay); // strongest at the ring, fades either side
    float disp = uRippleStrength * wave * env;
    if (uRippleGuard > 0.0) {
        disp *= clamp(dist / uRippleGuard, 0.0, 1.0); // near the centre a strong push would mirror the picture
    }
    vec2 dir = dist > 0.0001 ? p / dist : vec2(0.0);
    vec2 offset = dir * disp;
    offset.x /= uRippleAspect; // back into uv space
    if (uRippleGuard > 0.0) { // no sample leaves the picture, so its edges are never smeared
        offset.x *= clamp(min(uv.x, 1.0 - uv.x) * uRippleAspect / uRippleGuard, 0.0, 1.0);
        offset.y *= clamp(min(uv.y, 1.0 - uv.y) / uRippleGuard, 0.0, 1.0);
    }
    return offset;
}

void main() {
    vec2 uv = v_texCoords;
    if (uRippleStrength > 0.0) {
        uv = clamp(uv + rippleOffset(uv), 0.0, 1.0);
    }

    vec3 c = texture2D(u_texture, uv).rgb;
    if (uCrt > 0.5) {
        float d = uBleed / uRes.x;
        vec3 side = texture2D(u_texture, vec2(uv.x - d, uv.y)).rgb
                  + texture2D(u_texture, vec2(uv.x + d, uv.y)).rgb;
        c = 0.5 * c + 0.25 * side;
    }
    if (uCga > 0.5) c = cga(c, uv);
    if (uCrt > 0.5) c = crt(c, uv);
    gl_FragColor = vec4(c, 1.0);
}
