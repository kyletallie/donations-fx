package com.donationfx;

/** Tiny colour + animation-curve helpers. Colours are ARGB ints (0xAARRGGBB). */
final class Gfx {
	private Gfx() {
	}

	static float clamp01(float v) {
		return v < 0f ? 0f : Math.min(v, 1f);
	}

	static int clamp255(int v) {
		return v < 0 ? 0 : Math.min(v, 255);
	}

	static int argb(int a, int r, int g, int b) {
		return (clamp255(a) << 24) | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
	}

	/** Multiplies the alpha of a colour by mul (0..1). */
	static int alpha(int color, float mul) {
		int a = Math.round(((color >>> 24) & 0xFF) * clamp01(mul));
		return (a << 24) | (color & 0x00FFFFFF);
	}

	/** Linear blend between two colours. t=0 gives a, t=1 gives b. */
	static int mix(int a, int b, float t) {
		t = clamp01(t);
		int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = (a >>> 24) & 0xFF;
		int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = (b >>> 24) & 0xFF;
		return argb(
			Math.round(aa + (ba - aa) * t),
			Math.round(ar + (br - ar) * t),
			Math.round(ag + (bg - ag) * t),
			Math.round(ab + (bb - ab) * t));
	}

	/** Hue 0..1, saturation 0..1, value 0..1 -> opaque ARGB colour. */
	static int hsv(float h, float s, float v) {
		h = h - (float) Math.floor(h);
		float c = v * s;
		float x = c * (1f - Math.abs((h * 6f) % 2f - 1f));
		float m = v - c;
		float r;
		float g;
		float b;
		int sector = (int) (h * 6f);
		switch (sector) {
			case 0 -> { r = c; g = x; b = 0; }
			case 1 -> { r = x; g = c; b = 0; }
			case 2 -> { r = 0; g = c; b = x; }
			case 3 -> { r = 0; g = x; b = c; }
			case 4 -> { r = x; g = 0; b = c; }
			default -> { r = c; g = 0; b = x; }
		}
		return argb(255, Math.round((r + m) * 255f), Math.round((g + m) * 255f), Math.round((b + m) * 255f));
	}

	static float easeOutCubic(float t) {
		float u = 1f - clamp01(t);
		return 1f - u * u * u;
	}

	static float easeInCubic(float t) {
		t = clamp01(t);
		return t * t * t;
	}

	/** Overshoots past 1 and settles back: gives the "bouncy slide-in". */
	static float easeOutBack(float t) {
		t = clamp01(t);
		float c1 = 1.70158f;
		float c3 = c1 + 1f;
		float u = t - 1f;
		return 1f + c3 * u * u * u + c1 * u * u;
	}
}
