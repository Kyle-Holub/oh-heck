package ohheck.fx;

/*
 * How the tavern's corridor is lit: each lantern's light falls on every point of it, fading with distance, with a little
 * shine off polished wood and metal and a dark haze down its length, then evened out as film would, so flames glow without
 * washing everything out. The last light is the champion's, from his door.
 */
final class PassageShader {

	static final int LIGHTS = PassageMesh.LANTERNS.length + 1;

	static final String VERTEX = "attribute vec3 a_position;\nattribute vec3 a_normal;\nattribute vec2 a_texCoord0;\nattribute vec4 a_extra;\n"
			+ "uniform mat4 u_view;\nuniform mat4 u_place;\nuniform float u_time;\nuniform float u_flames[" + LIGHTS + "];\n"
			+ "varying vec3 v_at;\nvarying vec3 v_normal;\nvarying vec2 v_uv;\nvarying vec3 v_extra;\n"
			+ "void main() {\n"
			+ "  vec4 at = u_place * vec4(a_position, 1.0);\n"
			+ "  at.z += a_extra.w * 0.5 * sin(u_time * 1.6 + a_position.x * 2.3 + a_position.z);\n"
			+ "  v_at = at.xyz;\n"
			+ "  v_normal = (u_place * vec4(a_normal, 0.0)).xyz;\n"
			+ "  v_uv = a_texCoord0;\n"
			+ "  float flame = 0.0;\n"
			+ "  if (a_extra.z >= 0.0) { flame = u_flames[int(a_extra.z + 0.5)]; }\n"
			+ "  v_extra = vec3(a_extra.xy, flame);\n"
			+ "  gl_Position = u_view * at;\n"
			+ "}\n";

	static final String FRAGMENT = "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\n"
			+ "uniform sampler2D u_texture;\nuniform vec3 u_eye;\nuniform vec4 u_lights[" + LIGHTS + "];\nuniform vec3 u_colours[" + LIGHTS + "];\n"
			+ "varying vec3 v_at;\nvarying vec3 v_normal;\nvarying vec2 v_uv;\nvarying vec3 v_extra;\n"
			+ "vec3 film(vec3 x) {\n"
			+ "  return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);\n"
			+ "}\n"
			+ "void main() {\n"
			+ "  vec4 paint = texture2D(u_texture, v_uv);\n"
			+ "  if (paint.a < 0.02) discard;\n"
			+ "  vec3 colour = paint.rgb * paint.rgb;\n"
			+ "  vec3 n = normalize(v_normal);\n"
			+ "  vec3 toEye = u_eye - v_at;\n"
			+ "  float far = length(toEye);\n"
			+ "  toEye /= far;\n"
			+ "  vec3 lit = vec3(0.075, 0.032, 0.012) * colour;\n"
			+ "  for (int i = 0; i < " + LIGHTS + "; i++) {\n"
			+ "    vec3 way = u_lights[i].xyz - v_at;\n"
			+ "    float d = length(way);\n"
			+ "    float reach = max(0.0, 1.0 - d / u_lights[i].w);\n"
			+ "    if (reach > 0.0) {\n"
			+ "      way /= d;\n"
			+ "      float facing = max(0.0, dot(n, way));\n"
			+ "      float gleam = pow(max(0.0, dot(n, normalize(way + toEye))), 24.0) * v_extra.y;\n"
			+ "      lit += u_colours[i] * reach * reach * (facing * colour + gleam * facing * (0.12 + colour));\n"
			+ "    }\n"
			+ "  }\n"
			+ "  lit *= v_extra.x;\n"
			+ "  lit += vec3(1.3, 0.58, 0.14) * v_extra.z;\n"
			+ "  float haze = exp(-far * far * 0.0018);\n"
			+ "  lit = mix(vec3(0.0024, 0.0012, 0.0008), lit, haze);\n"
			+ "  gl_FragColor = vec4(sqrt(film(lit * 1.5)), paint.a);\n"
			+ "}\n";

	private PassageShader() {
	}
}
