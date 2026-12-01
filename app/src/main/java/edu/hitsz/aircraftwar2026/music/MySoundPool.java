package edu.hitsz.aircraftwar2026.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

import edu.hitsz.aircraftwar2026.R;

/**
 * Manages short low-latency sound effects using Android SoundPool.
 */
public class MySoundPool {

    private static final String TAG = "MySoundPool";
    private SoundPool soundPool;
    private volatile boolean enabled;

    private int bulletHitId = 0;
    private int bombExplosionId = 0;
    private int getSupplyId = 0;
    private int gameOverId = 0;

    public MySoundPool(Context context, boolean enabled) {
        this.enabled = enabled;
        Context appContext = context.getApplicationContext();
        try {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build();

            bulletHitId = soundPool.load(appContext, R.raw.bullet_hit, 1);
            bombExplosionId = soundPool.load(appContext, R.raw.bomb_explosion, 1);
            getSupplyId = soundPool.load(appContext, R.raw.get_supply, 1);
            gameOverId = soundPool.load(appContext, R.raw.game_over, 1);
        } catch (Exception e) {
            Log.w(TAG, "SoundPool init failed", e);
        }
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void playBulletHit() {
        play(bulletHitId, 0.85f);
    }

    public void playBombExplosion() {
        play(bombExplosionId, 1.0f);
    }

    public void playGetSupply() {
        play(getSupplyId, 1.0f);
    }

    public void playGameOver() {
        play(gameOverId, 1.0f);
    }

    private void play(int soundId, float volume) {
        if (!enabled || soundPool == null || soundId == 0) {
            return;
        }
        try {
            soundPool.play(soundId, volume, volume, 1, 0, 1.0f);
        } catch (Exception ignored) {
        }
    }

    public void release() {
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }
}
