package edu.hitsz.aircraftwar2026.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.application.Difficulty;

public class MainActivity extends AppCompatActivity {

    private Switch switchMusic;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        switchMusic = findViewById(R.id.switch_music);

        findViewById(R.id.btn_easy).setOnClickListener(v -> launchGame(Difficulty.EASY));
        findViewById(R.id.btn_normal).setOnClickListener(v -> launchGame(Difficulty.NORMAL));
        findViewById(R.id.btn_hard).setOnClickListener(v -> launchGame(Difficulty.HARD));
    }

    private void launchGame(Difficulty difficulty) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty.getCode());
        intent.putExtra(GameActivity.EXTRA_MUSIC_ENABLED, switchMusic.isChecked());
        startActivity(intent);
    }
}
