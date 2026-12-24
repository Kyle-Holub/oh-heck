package ohheck.ui;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

/* Slow work, like decoding a picture, begun on a thread of its own so no frame waits for it. Asking for it early waits. */
final class Prepared<T> {

	private final FutureTask<T> work;

	Prepared(Callable<T> work) {
		this.work = new FutureTask<T>(work);
		Thread t = new Thread(this.work, "pictures");
		t.setDaemon(true);
		t.start();
	}

	boolean done() {
		return work.isDone();
	}

	T get() {
		try {
			return work.get();
		} catch (InterruptedException | ExecutionException e) {
			throw new IllegalStateException("Couldn't prepare a picture", e);
		}
	}
}
