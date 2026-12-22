package ohheck.anim;

/* A value that glides, along its Tween, from wherever it is to where it is sent. */
public final class Glide {

	private final Tween tween;
	private float from, to, since;

	public Glide(Tween tween, float at) {
		this.tween = tween;
		snapTo(at);
	}

	public void snapTo(float at) {
		from = at;
		to = at;
		since = tween.end();
	}

	public void send(float target) {
		from = value();
		to = target;
		since = 0;
	}

	public void update(float dt) {
		since += dt;
	}

	public float value() {
		return tween.value(since, from, to);
	}

	public float target() {
		return to;
	}

	public boolean done() {
		return tween.done(since);
	}
}
