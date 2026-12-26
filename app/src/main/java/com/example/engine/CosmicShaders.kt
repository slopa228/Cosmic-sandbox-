package com.example.engine

object CosmicShaders {

    const val MAX_DENTS = 20

    const val PLANET_VERT = """
        const int MAX_DENTS = 20;
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform vec4 uDents[MAX_DENTS];
        uniform float uDentRad[MAX_DENTS];
        uniform int uDentCount;
        attribute vec3 aPos;
        attribute vec3 aNorm;
        attribute vec2 aTex;
        varying vec3 vNormal;
        varying vec3 vWorldPos;
        varying vec2 vTex;
        varying float vDentDepth;
        varying float vDentRim;

        void main() {
            vec3 dir = normalize(aPos);
            float totalDent = 0.0;
            float maxRim = 0.0;
            float radialDisp = 0.0;
            vec3 normalOffset = vec3(0.0);

            for (int i = 0; i < MAX_DENTS; i++) {
                vec4 d = uDents[i];
                float depth = d.w;
                if (depth > 0.005) {
                    float rad = max(uDentRad[i], 0.06);
                    vec3 diff = dir - d.xyz;
                    float dist = length(diff);
                    if (dist < rad * 1.25) {
                        float u = dist / rad;
                        if (u < 1.0) {
                            float bowl = (1.0 - u * u);
                            bowl = bowl * bowl;
                            float carve = bowl * depth * 0.56;
                            radialDisp -= carve;
                            totalDent = max(totalDent, bowl * depth);
                            vec3 tangent = normalize(diff + vec3(0.0001));
                            normalOffset -= tangent * (u * (1.0 - u) * depth * 1.85);
                            if (u > 0.62) {
                                maxRim = max(maxRim, smoothstep(0.62, 0.92, u) * depth);
                            }
                        } else {
                            float lip = 1.0 - smoothstep(1.0, 1.25, u);
                            float ridge = lip * lip * depth * 0.055;
                            radialDisp += ridge;
                            maxRim = max(maxRim, lip * depth * 0.72);
                        }
                    }
                }
            }

            float scale = max(0.36, 1.0 + radialDisp);
            vec3 displaced = aPos * scale;
            vec4 world = uModel * vec4(displaced, 1.0);
            vWorldPos = world.xyz;
            vec3 localN = normalize(aNorm + normalOffset);
            vNormal = normalize((uModel * vec4(localN, 0.0)).xyz);
            vTex = aTex;
            vDentDepth = clamp(totalDent, 0.0, 1.0);
            vDentRim = clamp(maxRim, 0.0, 1.0);
            gl_Position = uMVP * vec4(displaced, 1.0);
        }
    """

    /**
     * Multi-channel dynamic planet shader:
     * uDamageTex:
     *   R = crater/scorch darkening
     *   G = incandescent molten lava cracks & heat glow
     *   B = creeping frost/ice freeze coverage
     *   A = liquid ocean expansion coverage
     * Plus true 3D dent darkening, glowing molten rim, and open punch-through HOLE
     * when vDentDepth exceeds the hole threshold!
     */
    const val PLANET_FRAG = """
        precision mediump float;
        uniform sampler2D uBaseTex;
        uniform sampler2D uDamageTex;
        uniform vec3 uLightDir;
        uniform vec3 uCameraPos;
        uniform vec3 uAtmoColor;
        uniform float uAtmoStrength;
        uniform float uGlobalDamage;
        uniform float uIsEmissive;
        uniform float uTime;
        uniform float uBloom;
        varying vec3 vNormal;
        varying vec3 vWorldPos;
        varying vec2 vTex;
        varying float vDentDepth;
        varying float vDentRim;

        void main() {
            // Punch an actual open hole into the planet once a dent gets deep enough!
            if (vDentDepth > 0.67) {
                discard;
            }

            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 L = normalize(uLightDir);
            if (!gl_FrontFacing) {
                N = -N;
            }

            vec4 baseSample = texture2D(uBaseTex, vTex);
            vec4 dmg = texture2D(uDamageTex, vTex);
            float scorch = dmg.r;
            float lava = dmg.g;
            float frost = dmg.b;
            float water = dmg.a;

            vec3 albedo = baseSample.rgb;

            // Flood water layer
            if (water > 0.02) {
                vec3 oceanCol = mix(vec3(0.03, 0.24, 0.58), vec3(0.09, 0.56, 0.85), 0.5 + 0.5 * sin(vTex.x * 40.0 + uTime));
                albedo = mix(albedo, oceanCol, clamp(water * 1.15, 0.0, 0.88));
            }

            // Frost / ice freeze layer
            if (frost > 0.02) {
                vec3 iceCol = vec3(0.76, 0.93, 1.0);
                albedo = mix(albedo, iceCol, clamp(frost * 1.2, 0.0, 0.92));
            }

            // Scorch / crater darkening + dent cavity darkening
            float cavity = clamp(scorch * 0.95 + vDentDepth * 1.15, 0.0, 0.96);
            albedo = mix(albedo, albedo * 0.16 + vec3(0.05, 0.03, 0.03), cavity);

            // Inner wall of a breached planet crust looks like dark glowing rock
            if (!gl_FrontFacing) {
                albedo = vec3(0.28, 0.09, 0.04);
            }

            // Lighting
            float ndl = max(dot(N, L), 0.0);
            float ao = 1.0 - clamp(vDentDepth * 0.62, 0.0, 0.62);
            float ambient = mix(0.22, 0.95, uIsEmissive);
            vec3 lit = albedo * (ambient + ndl * (1.0 - uIsEmissive * 0.72)) * ao;

            // Specular glint on oceans / ice
            vec3 H = normalize(L + V);
            float specPower = mix(22.0, 54.0, clamp(water + frost, 0.0, 1.0));
            float specMask = clamp(water * 0.9 + frost * 0.5 + max(0.0, baseSample.b - baseSample.r - 0.12) * 1.8, 0.0, 1.0);
            float spec = pow(max(dot(N, H), 0.0), specPower) * ndl * specMask * (1.0 - cavity) * (1.0 - uIsEmissive);
            lit += vec3(0.85, 0.95, 1.0) * spec * 0.6;

            // Molten glow inside deep dents and right along the breached hole lip!
            float pulse = 0.85 + 0.15 * sin(uTime * 5.0 + vTex.x * 28.0 + vTex.y * 18.0);
            float holeEdge = smoothstep(0.42, 0.67, vDentDepth);
            vec3 rimGlow = mix(vec3(1.0, 0.28, 0.04), vec3(1.0, 0.92, 0.45), holeEdge) * pulse;
            lit += rimGlow * (holeEdge * 1.85 + vDentRim * 0.35 * (0.4 + uBloom * 0.5));

            // Molten cracks from surface painting
            vec3 magmaColor = mix(vec3(1.0, 0.24, 0.04), vec3(1.0, 0.88, 0.35), clamp(lava * 1.25, 0.0, 1.0)) * pulse;
            lit += magmaColor * lava * (1.1 + uBloom * 0.45);

            // Procedural glowing core fissures as global damage rises past 0.45
            float corePattern = abs(sin(vTex.x * 38.0 + sin(vTex.y * 22.0) * 1.6) * cos(vTex.y * 29.0 + vTex.x * 9.0));
            float coreMask = smoothstep(0.16, 0.02, corePattern) * smoothstep(0.32, 0.92, uGlobalDamage);
            lit += vec3(1.0, 0.42, 0.08) * coreMask * pulse * 1.4;

            // Atmospheric Fresnel rim glow
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.8);
            lit += uAtmoColor * fresnel * uAtmoStrength * (0.55 + ndl * 0.55 + uBloom * 0.3) * (1.0 - holeEdge * 0.6);

            // Subtle emissive boost for Sun
            if (uIsEmissive > 0.5) {
                lit += vec3(1.0, 0.65, 0.16) * (0.35 + fresnel * 0.65) * pulse;
            }

            gl_FragColor = vec4(lit, 1.0);
        }
    """

    /** Glowing molten inner core revealed straight through punched-through holes. */
    const val CORE_FRAG = """
        precision mediump float;
        uniform float uTime;
        varying vec3 vNormal;
        void main() {
            vec3 n = normalize(vNormal);
            float swirl = sin(n.x * 12.0 + uTime * 2.2) * cos(n.y * 10.0 - uTime * 1.8) + sin(n.z * 14.0 + uTime * 2.6);
            float t = clamp(0.5 + 0.32 * swirl, 0.0, 1.0);
            vec3 col = mix(vec3(1.0, 0.22, 0.02), vec3(1.0, 0.92, 0.48), t);
            gl_FragColor = vec4(col, 1.0);
        }
    """

    /** Smooth continuous billboarded laser/plasma beam ribbon shader (zero choppy line flicker). */
    const val BEAM_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aTex;
        varying vec2 vTex;
        void main() {
            vTex = aTex;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val BEAM_FRAG = """
        precision mediump float;
        uniform vec3 uColor;
        uniform float uAlpha;
        uniform float uTime;
        varying vec2 vTex;
        void main() {
            // vTex.y in [-1, 1] across beam width, vTex.x in [0, 1] along beam length
            float dist = abs(vTex.y);
            float flow = 0.88 + 0.12 * sin(vTex.x * 28.0 - uTime * 26.0);
            float core = exp(-dist * dist * 22.0);
            float halo = exp(-dist * dist * 3.8) * 0.72;
            vec3 col = mix(uColor, vec3(1.0, 1.0, 1.0), core * 0.92) * flow;
            float endFade = smoothstep(0.0, 0.05, vTex.x);
            float a = clamp((core + halo) * uAlpha * endFade, 0.0, 1.0);
            gl_FragColor = vec4(col, a);
        }
    """

    const val SIMPLE_TEX_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aTex;
        varying vec2 vTex;
        void main() {
            vTex = aTex;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val CLOUD_FRAG = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform float uOpacity;
        varying vec2 vTex;
        void main() {
            vec4 c = texture2D(uTex, vTex);
            gl_FragColor = vec4(c.rgb, c.a * uOpacity);
        }
    """

    const val ATMO_VERT = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec3 aNorm;
        varying vec3 vNormal;
        varying vec3 vWorldPos;
        void main() {
            vec4 w = uModel * vec4(aPos, 1.0);
            vWorldPos = w.xyz;
            vNormal = normalize((uModel * vec4(aNorm, 0.0)).xyz);
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val ATMO_FRAG = """
        precision mediump float;
        uniform vec3 uColor;
        uniform vec3 uCameraPos;
        uniform float uStrength;
        varying vec3 vNormal;
        varying vec3 vWorldPos;
        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);
            float rim = pow(1.0 - max(dot(N, V), 0.0), 3.4);
            float alpha = clamp(rim * uStrength, 0.0, 0.85);
            gl_FragColor = vec4(uColor, alpha);
        }
    """

    const val SOLID_VERT = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec3 aNorm;
        varying vec3 vNormal;
        void main() {
            vNormal = normalize((uModel * vec4(aNorm, 0.0)).xyz);
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val SOLID_FRAG = """
        precision mediump float;
        uniform vec3 uColor;
        uniform vec3 uLightDir;
        uniform float uGlow;
        varying vec3 vNormal;
        void main() {
            float ndl = max(dot(normalize(vNormal), normalize(uLightDir)), 0.0);
            vec3 col = uColor * (0.32 + ndl * 0.78) + vec3(1.0, 0.42, 0.12) * uGlow;
            gl_FragColor = vec4(col, 1.0);
        }
    """

    const val PARTICLE_VERT = """
        uniform mat4 uMVP;
        uniform float uPointScale;
        attribute vec3 aPos;
        attribute vec4 aColor;
        attribute float aSize;
        varying vec4 vColor;
        void main() {
            vColor = aColor;
            vec4 clip = uMVP * vec4(aPos, 1.0);
            gl_Position = clip;
            gl_PointSize = clamp((aSize * uPointScale) / max(clip.w, 0.3), 1.5, 42.0);
        }
    """

    const val PARTICLE_FRAG = """
        precision mediump float;
        varying vec4 vColor;
        void main() {
            vec2 d = gl_PointCoord - vec2(0.5);
            float r = dot(d, d);
            if (r > 0.25) discard;
            float soft = smoothstep(0.25, 0.02, r);
            gl_FragColor = vec4(vColor.rgb, vColor.a * soft);
        }
    """

    const val LINE_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        void main() {
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val LINE_FRAG = """
        precision mediump float;
        uniform vec4 uColor;
        void main() {
            gl_FragColor = uColor;
        }
    """
}
