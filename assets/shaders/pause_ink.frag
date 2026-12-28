// The paused frame as an ink drawing on the left leaf of the book (D326, ui.PauseBook). The texture is the scene buffer, linear, its
// alpha 1 where Edgard stands: he alone keeps his colours. The drawing is made in cells of one logical pixel of the page, so its grain
// is the page's own; the bare paper is transparent and the leaf shows through. uInk runs from 0, the frame as it was, to 1.
#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

varying vec2 v_texCoords;

uniform sampler2D u_texture;
uniform vec4 uPart;   // the part of the buffer that is drawn: u and v of its top left corner, its span in u and v
uniform vec2 uSize;   // the picture on the page, in logical pixels
uniform float uInk;   // 0 the frame, 1 the drawing
uniform vec4 uCurve;  // gamma, tones per unit of light, their offset, the light above which a line is grey: a night room or a bright page
uniform float uShade; // the frame's brightness: below 1 when the game was paused under a fade; the drawing is never dark

const float LINE = 0.25;  // how much lighter than its neighbours a cell is where a line is drawn
const float RAGGED = 6.0; // the uneven edge bites up to this many pixels less one into the drawing

vec2 bufferAt(vec2 cell) {
    return uPart.xy + clamp(cell / uSize, 0.0, 1.0) * uPart.zw;
}

// The mean of the four art pixels of a cell; its alpha is how much of the cell is the hero.
vec4 mean(vec2 cell) {
    return texture2D(u_texture, bufferAt(cell + 0.5));
}

float light(vec4 c) {
    return pow(dot(c.rgb, vec3(0.299, 0.587, 0.114)), uCurve.x);
}

float bite(float block, float side) {
    return floor(fract(sin((block + side) * 127.1) * 43758.5453) * RAGGED) * uInk;
}

void main() {
    vec2 at = (v_texCoords - uPart.xy) / uPart.zw * uSize;
    vec2 cell = floor(at);

    // Five tones: a two by two dither softens the steps and a line is drawn where light meets dark.
    vec4 centre = mean(cell);
    vec4 right = mean(cell + vec2(1.0, 0.0)), left = mean(cell - vec2(1.0, 0.0));
    vec4 below = mean(cell + vec2(0.0, 1.0)), above = mean(cell - vec2(0.0, 1.0));
    float here = light(centre);
    float line = 4.0 * here - light(right) - light(left) - light(below) - light(above);
    float grain = (mod(cell.x, 2.0) * 2.0 + mod(cell.y, 2.0)) * 0.25;
    float tone = clamp(floor(here * uCurve.y + grain * 0.6 + uCurve.z), 0.0, 4.0);
    if (line > LINE) tone = here < uCurve.w ? 0.0 : max(0.0, tone - 1.0);

    vec3 ink = vec3(0.227, 0.141, 0.110);
    ink = mix(ink, vec3(0.376, 0.275, 0.204), step(0.5, tone));
    ink = mix(ink, vec3(0.518, 0.416, 0.306), step(1.5, tone));
    ink = mix(ink, vec3(0.627, 0.533, 0.392), step(2.5, tone));
    ink = mix(ink, vec3(0.722, 0.635, 0.486), step(3.5, tone));
    float cover = 1.0 - step(3.5, tone);

    vec4 a = texture2D(u_texture, bufferAt(cell + vec2(0.25, 0.25)));
    vec4 b = texture2D(u_texture, bufferAt(cell + vec2(0.75, 0.25)));
    vec4 c = texture2D(u_texture, bufferAt(cell + vec2(0.25, 0.75)));
    vec4 d = texture2D(u_texture, bufferAt(cell + vec2(0.75, 0.75)));
    float hero = a.a + b.a + c.a + d.a;
    if (max(max(right.a, left.a), max(below.a, above.a)) >= 0.5) cover = 0.0; // bare paper round him, as an engraver leaves it
    if (hero >= 2.0) {
        ink = (a.rgb * a.a + b.rgb * b.a + c.rgb * c.a + d.rgb * d.a) / hero;
        cover = 1.0;
    }

    vec2 rows = floor(at / 5.0);
    vec2 far = uSize - at;
    float inside = step(0.0, min(min(at.x - bite(rows.y, 3.0), far.x - bite(rows.y, 71.0)),
                                 min(at.y - bite(rows.x, 131.0), far.y - bite(rows.x, 197.0))));

    vec3 frame = texture2D(u_texture, v_texCoords).rgb * uShade;
    gl_FragColor = vec4(mix(frame, ink, uInk), inside * mix(1.0, cover, uInk));
}
