package edu.hitsz.aircraftwar2026.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Switch;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.Difficulty;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "aircraftwar2026_prefs";
    private static final String KEY_MUSIC_ENABLED = "music_enabled";

    private SharedPreferences prefs;
    private Switch switchMusic;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        switchMusic = findViewById(R.id.switch_music);
        switchMusic.setChecked(prefs.getBoolean(KEY_MUSIC_ENABLED, true));
        switchMusic.setOnCheckedChangeListener((btn, checked) ->
                prefs.edit().putBoolean(KEY_MUSIC_ENABLED, checked).apply());

        findViewById(R.id.btn_easy).setOnClickListener(v -> launchGame(Difficulty.EASY));
        findViewById(R.id.btn_normal).setOnClickListener(v -> launchGame(Difficulty.NORMAL));
        findViewById(R.id.btn_hard).setOnClickListener(v -> launchGame(Difficulty.HARD));
        findViewById(R.id.btn_leaderboard).setOnClickListener(v ->
                startActivity(new Intent(this, RankActivity.class)));
    }

    private void launchGame(Difficulty difficulty) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty.getCode());
        intent.putExtra(GameActivity.EXTRA_MUSIC_ENABLED, switchMusic.isChecked());
        startActivity(intent);
    }
}
