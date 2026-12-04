package com.donationfx;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Spawns, moves and draws all the little effects. Everything is drawn with plain filled rectangles. */
final class ParticleSystem {
	private static final int MAX = 900;
	private static final int[] PALETTE = {
		0xFFFF5F5F, 0xFFFFD34D, 0xFF55FF8A, 0xFF55C8FF, 0xFFB566FF, 0xFFFF8AD8, 0xFFFFFFFF
	};
	private static final int COIN_BODY = 0xFFFFD34D;
	private static final int COIN_SHINE = 0xFFFFF3B0;

	private final List<Particle> list = new ArrayList<>();
	private final List<Particle> pending = new ArrayList<>();
	private final Random rng = new Random();

	boolean isEmpty() {
		return list.isEmpty() && pending.isEmpty();
	}

	void clear() {
		list.clear();
		pending.clear();
	}

	private float rnd(float min, float max) {
		return min + rng.nextFloat() * (max - min);
	}

	private boolean add(Particle p) {
		if (list.size() + pending.size() >= MAX) {
			return false;
		}
		pending.add(p);
		return true;
	}

	/** A fan of confetti shooting up and out from a point. */
	void confettiBurst(float cx, float cy, int count, int accent) {
		for (int i = 0; i < count; i++) {
			Particle p = new Particle(Particle.Kind.CONFETTI, cx + rnd(-50, 50), cy + rnd(-8, 8));
			float angle = (float) (-Math.PI / 2 + rnd(-1.4f, 1.4f));
			float speed = rnd(120, 400);
			p.vx = (float) Math.cos(angle) * speed;
			p.vy = (float) Math.sin(angle) * speed;
			p.gravity = 360f;
			p.drag = 1.5f;
			p.maxLife = rnd(2.2f, 3.8f);
			p.size = rnd(3f, 6.5f);
			p.rot = rnd(0f, 6.28f);
			p.vr = rnd(-9f, 9f);
			p.flutter = rnd(5f, 11f);
			p.phase = rnd(0f, 6.28f);
			p.color = rng.nextInt(3) == 0 ? accent : PALETTE[rng.nextInt(PALETTE.length)];
			if (!add(p)) {
				return;
			}
		}
	}

	/** A gold coin that falls from the top of the screen. */
	void coin(float x, float y, float fallSpeed) {
		Particle p = new Particle(Particle.Kind.COIN, x, y);
		p.vy = fallSpeed;
		p.vx = rnd(-12f, 12f);
		p.maxLife = 12f;
		p.size = rnd(5f, 8f);
		p.phase = rnd(0f, 6.28f);
		p.flutter = rnd(4f, 9f);
		add(p);
	}

	/** A firework rocket that flies up and explodes. */
	void rocket(float x, float fromY, float toY, int color, int sparks) {
		Particle p = new Particle(Particle.Kind.ROCKET, x, fromY);
		float flight = 0.55f;
		p.vy = (toY - fromY) / flight;
		p.vx = rnd(-14f, 14f);
		p.maxLife = flight;
		p.size = 2f;
		p.color = 0xFFFFF3B0;
		p.burstColor = color;
		p.burstCount = sparks;
		add(p);
	}

	/** A round firework explosion. */
	void burst(float x, float y, int color, int count) {
		for (int i = 0; i < count; i++) {
			Particle p = new Particle(Particle.Kind.SPARK, x, y);
			float angle = rnd(0f, 6.2832f);
			float speed = rnd(40f, 210f);
			p.vx = (float) Math.cos(angle) * speed;
			p.vy = (float) Math.sin(angle) * speed;
			p.gravity = 130f;
			p.drag = 1.9f;
			p.maxLife = rnd(0.8f, 1.5f);
			p.size = rnd(2f, 3.5f);
			p.color = rng.nextInt(4) == 0 ? 0xFFFFFFFF : color;
			if (!add(p)) {
				return;
			}
		}
	}

	/** A twinkling plus-shaped star. */
	void star(float x, float y, int color) {
		Particle p = new Particle(Particle.Kind.STAR, x, y);
		p.maxLife = rnd(0.5f, 0.9f);
		p.size = rnd(3f, 6f);
		p.color = color;
		add(p);
	}

	void tick(float dt, int screenW, int screenH) {
		if (!pending.isEmpty()) {
			list.addAll(pending);
			pending.clear();
		}
		Iterator<Particle> it = list.iterator();
		while (it.hasNext()) {
			Particle p = it.next();
			p.life += dt;
			boolean dead = p.life >= p.maxLife;
			if (!dead) {
				p.vy += p.gravity * dt;
				float keep = Math.max(0f, 1f - p.drag * dt);
				p.vx *= keep;
				p.vy *= keep;
				p.x += p.vx * dt;
				p.y += p.vy * dt;
				p.rot += p.vr * dt;
				p.phase += p.flutter * dt;
				if (p.kind == Particle.Kind.COIN) {
					p.x += (float) Math.sin(p.phase) * 18f * dt;
				}
				if (p.kind == Particle.Kind.ROCKET && rng.nextFloat() < 0.8f) {
					Particle trail = new Particle(Particle.Kind.SPARK, p.x, p.y);
					trail.vx = rnd(-15f, 15f);
					trail.vy = rnd(10f, 40f);
					trail.maxLife = rnd(0.2f, 0.4f);
					trail.size = 2f;
					trail.color = 0xFFFFC66B;
					add(trail);
				}
				if ((p.kind == Particle.Kind.CONFETTI || p.kind == Particle.Kind.COIN) && p.y > screenH + 20) {
					dead = true;
				}
			}
			if (dead) {
				if (p.kind == Particle.Kind.ROCKET) {
					burst(p.x, p.y, p.burstColor, p.burstCount);
				}
				it.remove();
			}
		}
	}

	void draw(GuiGraphicsExtractor g) {
		for (Particle p : list) {
			float lifeFrac = p.life / p.maxLife;
			switch (p.kind) {
				case CONFETTI -> drawConfetti(g, p, Gfx.clamp01((1f - lifeFrac) / 0.35f));
				case COIN -> drawCoin(g, p);
				case SPARK -> drawSpark(g, p, lifeFrac);
				case ROCKET -> fillCentered(g, p.x, p.y, 3, 3, p.color);
				case STAR -> drawStar(g, p, lifeFrac);
			}
		}
	}

	private static void fillCentered(GuiGraphicsExtractor g, float cx, float cy, int w, int h, int color) {
		if ((color >>> 24) == 0) {
			return;
		}
		int x1 = Math.round(cx - w / 2f);
		int y1 = Math.round(cy - h / 2f);
		g.fill(x1, y1, x1 + Math.max(1, w), y1 + Math.max(1, h), color);
	}

	private static void drawConfetti(GuiGraphicsExtractor g, Particle p, float fade) {
		if (fade <= 0.02f) {
			return;
		}
		float flutter = 0.35f + 0.65f * Math.abs((float) Math.cos(p.phase));
		int w = Math.max(1, Math.round(p.size));
		int h = Math.max(1, Math.round(p.size * 0.55f * flutter));
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(p.x, p.y);
		pose.rotate(p.rot);
		g.fill(-w / 2, -h / 2, w - w / 2, h - h / 2, Gfx.alpha(p.color, fade));
		pose.popMatrix();
	}

	private static void drawCoin(GuiGraphicsExtractor g, Particle p) {
		float spin = Math.abs((float) Math.cos(p.phase * 0.7f));
		int w = Math.max(1, Math.round(p.size * spin));
		int h = Math.max(2, Math.round(p.size));
		int x1 = Math.round(p.x - w / 2f);
		int y1 = Math.round(p.y - h / 2f);
		g.fill(x1, y1, x1 + w, y1 + h, COIN_BODY);
		if (w > 2) {
			g.fill(x1 + 1, y1 + 1, x1 + w - 1, y1 + Math.max(2, h / 2), COIN_SHINE);
		}
	}

	private void drawSpark(GuiGraphicsExtractor g, Particle p, float lifeFrac) {
		float a = Gfx.clamp01(1f - lifeFrac);
		if (a <= 0.02f) {
			return;
		}
		int s = Math.max(1, Math.round(p.size * (1f - 0.5f * lifeFrac)));
		fillCentered(g, p.x - p.vx * 0.03f, p.y - p.vy * 0.03f, Math.max(1, s - 1), Math.max(1, s - 1), Gfx.alpha(p.color, a * 0.5f));
		fillCentered(g, p.x, p.y, s, s, Gfx.alpha(p.color, a));
	}

	private void drawStar(GuiGraphicsExtractor g, Particle p, float lifeFrac) {
		float s = (float) Math.sin(Math.PI * Gfx.clamp01(lifeFrac));
		int len = Math.round(1f + p.size * s);
		int cx = Math.round(p.x);
		int cy = Math.round(p.y);
		int c = Gfx.alpha(p.color, 0.4f + 0.6f * s);
		g.fill(cx - len, cy, cx + len + 1, cy + 1, c);
		g.fill(cx, cy - len, cx + 1, cy + len + 1, c);
		g.fill(cx, cy, cx + 1, cy + 1, Gfx.alpha(0xFFFFFFFF, s));
	}
}
