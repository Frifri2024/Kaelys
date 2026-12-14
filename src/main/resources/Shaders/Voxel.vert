#import "Common/ShaderLib/GLSLCompat.glsllib"

uniform mat4 g_WorldViewProjectionMatrix;
uniform mat4 g_WorldViewMatrix;

attribute vec3 inPosition;
attribute vec4 inColor;

varying vec4 couleur;
varying float eloignement; // distance entre la caméra et ce point

void main() {
    couleur = inColor;
    eloignement = length((g_WorldViewMatrix * vec4(inPosition, 1.0)).xyz);
    gl_Position = g_WorldViewProjectionMatrix * vec4(inPosition, 1.0);
}