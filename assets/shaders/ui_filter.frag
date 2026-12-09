// The HUD, text and menus under the #905 video modes: the same palette and scanlines as the scene, without the parts that
// would break a 12 px glyph (no dither, bloom, mask or curvature). Drawn through quad.vert as the SpriteBatch shader of the UI pass.
// The picture position comes from gl_FragCoord, not from the vertex: text is drawn through a Y-up projection.
#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

varying vec4 v_color;
varying vec2 v_texCoords;

uniform sampler2D u_texture;
uniform vec2  uRes;
uniform vec2  uViewOrigin; // the picture's lower-left corner in backbuffer pixels
uniform float uViewScale;  // backbuffer pixels per logical pixel
uniform float uCga;
uniform float uCrt;
uniform float uScan;
uniform float uScanRows;
uniform float uScanShift;
uniform float uVig;
uniform float uLift;
uniform int   uPalN;
uniform vec3  uPal[16];
uniform int   uTextLevel;  // effects.VideoText: 0 untouched (not bound then), 1 palette, 2 + scanlines, 3 + vignette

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

void main() {
    vec4 t = v_color * texture2D(u_texture, v_texCoords);
    vec3 c = t.rgb;
    vec2 p = (gl_FragCoord.xy - uViewOrigin) / uViewScale;
    if (uCga > 0.5 && uTextLevel >= 1) c = nearestPal(pow(c, vec3(uLift)));
    if (uCrt > 0.5 && uTextLevel >= 2) { // the scene's scanlines, row for row
        float row = mod(floor(gl_FragCoord.y - uViewOrigin.y), uScanRows);
        c *= 1.0 - uScan + uScan * sin(3.14159265 * (row + uScanShift) / uScanRows);
    }
    if (uCrt > 0.5 && uTextLevel >= 3) {
        vec2 uv = p / uRes;
        vec2 v = uv * (1.0 - uv);
        c *= mix(1.0, pow(16.0 * max(v.x * v.y, 0.0), 0.25), uVig);
    }
    gl_FragColor = vec4(c, t.a);
}
