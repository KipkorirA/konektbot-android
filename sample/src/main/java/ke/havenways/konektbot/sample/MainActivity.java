package ke.havenways.konektbot.sample;

import android.app.Activity;
import android.os.Bundle;

import ke.havenways.konektbot.Konektbot;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Konektbot.init(this, BuildConfig.KONEKTBOT_KEY);
        setContentView(R.layout.activity_main);
    }
}
