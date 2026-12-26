package com.example.engine

object CosmicShaders {

    const val PLANET_VERT = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec3 aNorm;
        attribute vec2 aTex;
        varying vec3 vNormal;
        varying vec3 vWorldPos;
        varying vec2 vTex;
        void main() {
            vec4 world = uModel * vec4(aPos, 1.0);
            vWorldPos = world.xyz;
            vec3 nWorld = (uModel * vec4(aNorm, 0.0)).xyz;
            vNormal = normalize(nWorld);
            vTex = aTex;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    /**
     * Multi-channel dynamic planet shader:
     * uDamageTex:
     *   R = crater/scorch darkening
     *   G = incandescent molten lava cracks & heat glow
     *   B = creeping frost/ice freeze coverage
     *   A = liquid ocean expansion coverage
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

        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 L = normalize(uLightDir);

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

            // Scorch / crater darkening
            albedo = mix(albedo, albedo * 0.22 + vec3(0.06, 0.04, 0.04), clamp(scorch * 0.95, 0.0, 0.92));

            // Lighting
            float ndl = max(dot(N, L), 0.0);
            float ambient = mix(0.22, 0.95, uIsEmissive);
            vec3 lit = albedo * (ambient + ndl * (1.0 - uIsEmissive * 0.72));

            // Specular glint on oceans / ice
            vec3 H = normalize(L + V);
            float specPower = mix(22.0, 54.0, clamp(water + frost, 0.0, 1.0));
            float specMask = clamp(water * 0.9 + frost * 0.5 + max(0.0, baseSample.b - baseSample.r - 0.12) * 1.8, 0.0, 1.0);
            float spec = pow(max(dot(N, H), 0.0), specPower) * ndl * specMask * (1.0 - scorch) * (1.0 - uIsEmissive);
            lit += vec3(0.85, 0.95, 1.0) * spec * 0.6;

            // Molten cracks & global core glow during high destruction stages
            float pulse = 0.82 + 0.18 * sin(uTime * 4.5 + vTex.x * 28.0 + vTex.y * 18.0);
            vec3 magmaColor = mix(vec3(1.0, 0.24, 0.04), vec3(1.0, 0.88, 0.35), clamp(lava * 1.25, 0.0, 1.0)) * pulse;
            lit += magmaColor * lava * (1.1 + uBloom * 0.45);

            // Procedural glowing core fissures as global damage rises past 0.45
            float corePattern = abs(sin(vTex.x * 38.0 + sin(vTex.y * 22.0) * 1.6) * cos(vTex.y * 29.0 + vTex.x * 9.0));
            float coreMask = smoothstep(0.16, 0.02, corePattern) * smoothstep(0.32, 0.92, uGlobalDamage);
            lit += vec3(1.0, 0.42, 0.08) * coreMask * pulse * 1.4;

            // Atmospheric Fresnel rim glow
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.8);
            lit += uAtmoColor * fresnel * uAtmoStrength * (0.55 + ndl * 0.55 + uBloom * 0.3);

            // Subtle emissive boost for Sun
            if (uIsEmissive > 0.5) {
                lit += vec3(1.0, 0.65, 0.16) * (0.35 + fresnel * 0.65) * pulse;
            }

            gl_FragColor = vec4(lit, 1.0);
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
