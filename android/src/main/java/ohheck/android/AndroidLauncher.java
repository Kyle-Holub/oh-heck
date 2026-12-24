package ohheck.android;

import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

import ohheck.OhHeckGame;
import ohheck.platform.GameOptions;

/*
 * Starts the game on Android. The game moves in steps of 1/60 s, so a faster display would only draw the same pictures
 * again; it is asked to run at 60 Hz. Nothing drawn needs a depth buffer.
 */
public class AndroidLauncher extends AndroidApplication {
	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
		config.useImmersiveMode = true;
		config.useWakelock = true;
		config.useAccelerometer = false;
		config.useCompass = false;
		config.depth = 0;
		GameOptions options = new GameOptions();
		options.device = Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE;
		initialize(new OhHeckGame(options), config);
		WindowManager.LayoutParams window = getWindow().getAttributes();
		window.preferredRefreshRate = 60;
		getWindow().setAttributes(window);
	}
}
