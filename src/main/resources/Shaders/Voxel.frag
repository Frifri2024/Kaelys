#import "Common/ShaderLib/GLSLCompat.glsllib"

uniform vec4 m_FogColor;
uniform float m_FogStart;
uniform float m_FogEnd;

varying vec4 couleur;
varying float eloignement;

void main() {
    // 0 = près (couleur normale), 1 = loin (couleur du brouillard)
    float brume = clamp((eloignement - m_FogStart) / (m_FogEnd - m_FogStart), 0.0, 1.0);
    brume = brume * brume * (3.0 - 2.0 * brume); // transition douce
    gl_FragColor = vec4(mix(couleur.rgb, m_FogColor.rgb, brume), couleur.a * (1.0 - brume));
}