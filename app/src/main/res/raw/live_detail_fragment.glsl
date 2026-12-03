#version 100
precision highp float;
uniform sampler2D uTexSampler;
uniform vec2 uTexelSize;
uniform float uDenoise;
uniform float uColorDenoise;
uniform float uWhites;
uniform float uBlacks;
uniform float uSharpen;
uniform float uClarity;
uniform float uTexture;
uniform float uHighlights;
uniform float uShadows;
uniform float uHdrStrength;
varying vec2 vTexSamplingCoord;

float luma(vec3 c) {
  return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

vec3 rgbToYcbcr(vec3 c) {
  float y = luma(c);
  float cb = 0.5 + (c.b - y) * 0.5389;
  float cr = 0.5 + (c.r - y) * 0.6350;
  return vec3(y, cb, cr);
}

vec3 ycbcrToRgb(vec3 c) {
  float y = c.x;
  float cb = c.y - 0.5;
  float cr = c.z - 0.5;
  return vec3(y + 1.5748 * cr, y - 0.1873 * cb - 0.4681 * cr, y + 1.8556 * cb);
}

vec3 sampleAt(vec2 uv, vec2 offset) {
  return texture2D(uTexSampler, clamp(uv + offset * uTexelSize, vec2(0.001), vec2(0.999))).rgb;
}

void main() {
  vec2 uv = vTexSamplingCoord;
  vec3 center = texture2D(uTexSampler, uv).rgb;
  vec3 centerYcc = rgbToYcbcr(center);
  float y0 = centerYcc.x;

  float denoiseAmount = clamp(uDenoise, 0.0, 1.0);
  float colorDenoiseAmount = clamp(uColorDenoise, 0.0, 1.0);
  vec3 result = center;

  // Luma and chroma noise are treated independently so Color Noise Reduction
  // does not erase fine luminance texture when Denoise is left at zero.
  if (denoiseAmount > 0.001 || colorDenoiseAmount > 0.001) {
    vec3 weightedYcc = centerYcc * 2.5;
    float weightSum = 2.5;
    for (int y = -1; y <= 1; y++) {
      for (int x = -1; x <= 1; x++) {
        if (x == 0 && y == 0) continue;
        vec2 offset = vec2(float(x), float(y));
        vec3 sampleYcc = rgbToYcbcr(sampleAt(uv, offset));
        float spatial = exp(-dot(offset, offset) * 0.42);
        float rangeWeight = 1.0 / (1.0 + pow((sampleYcc.x - y0) * 18.0, 2.0));
        float weight = spatial * rangeWeight;
        weightedYcc += sampleYcc * weight;
        weightSum += weight;
      }
    }
    vec3 averageYcc = weightedYcc / max(weightSum, 0.0001);
    vec3 filteredYcc = vec3(
      mix(centerYcc.x, averageYcc.x, denoiseAmount * 0.75),
      mix(centerYcc.y, averageYcc.y, colorDenoiseAmount * 0.88),
      mix(centerYcc.z, averageYcc.z, colorDenoiseAmount * 0.88)
    );
    result = clamp(ycbcrToRgb(filteredYcc), 0.0, 1.0);
  }

  // Each detail scale samples only when its matching control is active.
  float sharpenAmount = clamp(uSharpen, 0.0, 1.0);
  float clarityAmount = clamp(uClarity, 0.0, 1.0);
  float textureAmount = clamp(uTexture, 0.0, 1.0);

  if (sharpenAmount > 0.001) {
    vec3 nearBlur = (
      sampleAt(uv, vec2(-1.5, 0.0)) +
      sampleAt(uv, vec2( 1.5, 0.0)) +
      sampleAt(uv, vec2(0.0, -1.5)) +
      sampleAt(uv, vec2(0.0,  1.5))
    ) * 0.25;
    float fineY = luma(result - nearBlur);
    float edgeMask = smoothstep(0.008, 0.075, abs(fineY));
    result += vec3(fineY) * sharpenAmount * 3.8 * edgeMask;
  }

  if (textureAmount > 0.001) {
    vec3 midBlur = (
      sampleAt(uv, vec2(-3.5, 0.0)) +
      sampleAt(uv, vec2( 3.5, 0.0)) +
      sampleAt(uv, vec2(0.0, -3.5)) +
      sampleAt(uv, vec2(0.0,  3.5))
    ) * 0.25;
    float mediumY = luma(result - midBlur);
    float textureMask = smoothstep(0.004, 0.045, abs(mediumY));
    result += vec3(mediumY) * textureAmount * 2.8 * textureMask;
  }

  if (clarityAmount > 0.001) {
    vec3 broadBlur = (
      sampleAt(uv, vec2(-7.0, 0.0)) +
      sampleAt(uv, vec2( 7.0, 0.0)) +
      sampleAt(uv, vec2(0.0, -7.0)) +
      sampleAt(uv, vec2(0.0,  7.0))
    ) * 0.25;
    float broadY = luma(result - broadBlur);
    float clarityMask = smoothstep(0.012, 0.12, abs(broadY));
    result += vec3(broadY) * clarityAmount * 2.5 * clarityMask;
  }

  // Whites and Blacks are separate tonal controls. HDR remains a single-frame
  // local tone-map preview; it is not advertised as multi-exposure HDR capture.
  float currentY = clamp(luma(max(result, vec3(0.0))), 0.0, 1.0);
  float shadowMask = 1.0 - smoothstep(0.10, 0.72, currentY);
  float highlightMask = smoothstep(0.28, 0.92, currentY);
  float shadowStrength = clamp(uShadows, 0.0, 1.0) * 0.18 +
      max(uBlacks, 0.0) * 0.18 + clamp(uHdrStrength, 0.0, 1.0) * 0.12;
  float highlightStrength = clamp(uHighlights, 0.0, 1.0) * 0.22 +
      max(-uWhites, 0.0) * 0.18 + clamp(uHdrStrength, 0.0, 1.0) * 0.20;
  float whiteLift = max(uWhites, 0.0) * 0.14 * highlightMask;
  float blackCrush = max(-uBlacks, 0.0) * 0.14 * shadowMask;
  float mappedY = currentY + shadowMask * shadowStrength * (1.0 - currentY);
  mappedY = mappedY - highlightMask * highlightStrength * currentY;
  mappedY = mappedY + whiteLift * (1.0 - currentY) - blackCrush * currentY;
  mappedY = clamp(mappedY, 0.0, 1.0);
  float ratio = mappedY / max(currentY, 0.035);
  result *= clamp(ratio, 0.52, 1.65);

  gl_FragColor = vec4(clamp(result, 0.0, 1.0), 1.0);
}
