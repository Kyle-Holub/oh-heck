package ohheck.lwjgl3;

import java.io.PrintStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;

/* Writes down every sound and piece of music the game starts, stops or turns up or down. */
final class SoundLog {

	private SoundLog() {
	}

	static Audio over(Audio silent, PrintStream log) {
		return stand(Audio.class, (audio, method, args) -> switch (method.getName()) {
		case "newSound" -> logged(Sound.class, silent.newSound(null), args[0], log);
		case "newMusic" -> logged(Music.class, silent.newMusic(null), args[0], log);
		default -> method.invoke(silent, args);
		});
	}

	private static <T> T logged(Class<T> type, T silent, Object file, PrintStream log) {
		return stand(type, (sound, method, args) -> {
			if (method.getReturnType() != boolean.class) {
				log.println("  " + file + " " + method.getName() + " " + Arrays.toString(args));
			}
			return method.invoke(silent, args);
		});
	}

	private static <T> T stand(Class<T> type, InvocationHandler handler) {
		return type.cast(Proxy.newProxyInstance(SoundLog.class.getClassLoader(), new Class<?>[] { type }, handler));
	}
}
