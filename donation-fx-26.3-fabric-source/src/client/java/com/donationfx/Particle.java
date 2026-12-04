package com.donationfx;

/** One moving speck on the screen (confetti, coin, spark, rocket or star). */
final class Particle {
	enum Kind {
		CONFETTI, COIN, SPARK, ROCKET, STAR
	}

	final Kind kind;
	float x;
	float y;
	float vx;
	float vy;
	float gravity;
	float drag;
	float life;
	float maxLife = 1f;
	float size = 3f;
	float rot;
	float vr;
	float phase;
	float flutter;
	int color = 0xFFFFFFFF;
	/** Rockets only: what to explode into. */
	int burstColor = 0xFFFFFFFF;
	int burstCount;

	Particle(Kind kind, float x, float y) {
		this.kind = kind;
		this.x = x;
		this.y = y;
	}
}
