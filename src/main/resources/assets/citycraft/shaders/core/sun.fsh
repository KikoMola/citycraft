#version 150

// Alumbra la escena ya dibujada: por cada pixel, donde esta en el mundo, hacia donde mira y si le da el sol.
// Lo que sale multiplica al color que hay: 0.5 lo deja igual.

uniform sampler2D Near;
uniform sampler2D Far;
uniform sampler2D Shade; // rojo: hasta que altura llega la sombra; verde: la altura de la columna
uniform sampler2D Glow;  // el color de las farolas, y a que altura estan

uniform mat4 Inverse;
uniform vec3 Eye;
uniform vec3 Toward;
uniform vec3 Direct;
uniform vec3 Ambient;
uniform vec2 Texel;
uniform float Side;
uniform vec2 Corner;
uniform float Shadows;
uniform float Lamps;

in vec2 uv;

out vec4 fragColor;

vec3 place(vec2 at, bool far) {
    float depth = far ? texture(Far, at).r : texture(Near, at).r;
    vec4 point = Inverse * vec4(vec3(at, depth) * 2.0 - 1.0, 1.0);
    return point.xyz / point.w;
}

vec3 shorter(vec3 a, vec3 b) {
    return dot(a, a) < dot(b, b) ? a : b;
}

void main() {
    bool far = texture(Near, uv).r >= 1.0;
    if (far && texture(Far, uv).r >= 1.0) {
        fragColor = vec4((Ambient + Direct * 0.6) * 0.5, 1.0);
        return;
    }
    vec3 here = place(uv, far);
    vec3 across = shorter(place(uv + vec2(Texel.x, 0.0), far) - here, here - place(uv - vec2(Texel.x, 0.0), far));
    vec3 along = shorter(place(uv + vec2(0.0, Texel.y), far) - here, here - place(uv - vec2(0.0, Texel.y), far));
    vec3 normal = normalize(cross(across, along));
    normal = dot(normal, here) > 0.0 ? -normal : normal;
    vec3 size = abs(normal);
    // Los bloques ya vienen con sus caras mas oscuras segun el lado: aqui se deshace, para que mande el sol.
    float baked = 1.0;
    if (size.x > 0.85) {
        normal = vec3(sign(normal.x), 0.0, 0.0);
        baked = 1.45;
    } else if (size.z > 0.85) {
        normal = vec3(0.0, 0.0, sign(normal.z));
        baked = 1.12;
    } else if (size.y > 0.85) {
        normal = vec3(0.0, sign(normal.y), 0.0);
    }
    vec3 world = here + Eye;
    vec2 column = (world.xz - Corner + normal.xz * 0.6) / Side;
    float lit = 1.0;
    if (Shadows > 0.5 && column.x > 0.0 && column.y > 0.0 && column.x < 1.0 && column.y < 1.0) {
        vec2 top = texture(Shade, column).rg;
        float slack = far ? 1.8 : 0.35;
        lit = smoothstep(-0.7, 0.5, world.y + slack - top.r);
        if (!far && normal.y > 0.5) {
            lit *= smoothstep(-2.6, -1.4, world.y - top.g); // bajo un puente o una marquesina
        }
    }
    vec3 light = Ambient + Direct * lit * max(0.0, dot(normal, Toward)) * 1.15;
    if (Lamps > 0.0 && column.x > 0.0 && column.y > 0.0 && column.x < 1.0 && column.y < 1.0) {
        vec4 glow = texture(Glow, column);
        light += glow.rgb * Lamps * (1.0 - smoothstep(3.0, 11.0, abs(world.y - glow.a * 160.0)));
    }
    fragColor = vec4(clamp(light * baked * 0.5, 0.0, 1.0), 1.0);
}
