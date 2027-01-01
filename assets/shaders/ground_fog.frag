// Low fog over the Swamp's water (world.GroundFog, docs/ART_DIRECTION.md, "The fog of the Swamp"). Written for this game.
// The batch's texture is a tiling noise (effects.FogNoise, COLUMNS x ROWS). It is read twice, at two scales that drift apart:
// their sum moves aside and changes its shape, and the two offsets, each wrapped on its own period in Java, never grow.
#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

varying vec2 v_texCoords;

uniform sampler2D u_texture;
uniform vec2 uCells;     // the bank's size in art pixels
uniform vec4 uOffsets;   // where the two readings start, in noise textures
uniform vec4 uScales;    // the noise textures one art pixel takes, of each reading
uniform vec4 uFog;       // its colour, and the alpha of its thickest step

const float STEPS = 5.0;
const float BROAD = 0.62;    // the share of the first, larger reading
const float THICKEST = 0.36; // the noise above which fog lies where the bank is at its thickest
const float RISEN = 0.65;    // down the bank: where it has reached its thickest
const float SINKS = 0.72;    // and from where it thins to its foot
const float SPREAD = 0.30;   // from there to its strongest step

void main() {
    // One value for a whole art pixel: read at its middle.
    vec2 cell = floor(v_texCoords * uCells) + 0.5;
    float noise = BROAD * texture2D(u_texture, uOffsets.xy + cell * uScales.xy).r
        + (1.0 - BROAD) * texture2D(u_texture, uOffsets.zw + cell * uScales.zw).r;
    // Nothing at the bank's top and foot: there only the noise's peaks would reach, so no edge runs straight.
    float y = cell.y / uCells.y;
    float body = smoothstep(0.0, RISEN, y) * (1.0 - smoothstep(SINKS, 1.0, y));
    float density = clamp((noise - mix(1.0, THICKEST, body)) / SPREAD, 0.0, 1.0);
    gl_FragColor = vec4(uFog.rgb, uFog.a * floor(density * STEPS + 0.5) / STEPS);
}
