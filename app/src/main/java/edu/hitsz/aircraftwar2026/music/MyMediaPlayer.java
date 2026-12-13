package edu.hitsz.aircraftwar2026.music;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;

import edu.hitsz.aircraftwar2026.R;

/**
 * Manages looping BGM (normal background music and Boss BGM) using Android MediaPlayer.
 */
public class MyMediaPlayer {

    private static final String TAG = "MyMediaPlayer";
    private final Context appContext;
    private volatile boolean enabled;
    private MediaPlayer bgmPlayer;
    private MediaPlayer bossPlayer;
    private boolean bossActive = false;

    public MyMediaPlayer(Context context, boolean enabled) {
        this.appContext = context.getApplicationContext();
        this.enabled = enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            pauseAll();
        }
    }

    public synchronized void startBgm() {
        if (!enabled) {
            return;
        }
        try {
            if (bgmPlayer == null) {
                bgmPlayer = MediaPlayer.create(appContext, R.raw.bgm);
                if (bgmPlayer != null) {
                    bgmPlayer.setLooping(true);
                    bgmPlayer.setVolume(0.85f, 0.85f);
                }
            }
            if (bgmPlayer != null && !bgmPlayer.isPlaying() && !bossActive) {
                bgmPlayer.start();
            }
        } catch (Exception e) {
            Log.w(TAG, "startBgm failed", e);
        }
    }

    public synchronized void startBossBgm() {
        bossActive = true;
        if (!enabled) {
            return;
        }
        try {
            if (bgmPlayer != null && bgmPlayer.isPlaying()) {
                bgmPlayer.pause();
            }
            if (bossPlayer == null) {
                bossPlayer = MediaPlayer.create(appContext, R.raw.bgm_boss);
                if (bossPlayer != null) {
                    bossPlayer.setLooping(true);
                    bossPlayer.setVolume(0.9f, 0.9f);
                }
            }
            if (bossPlayer != null && !bossPlayer.isPlaying()) {
                bossPlayer.start();
            }
        } catch (Exception e) {
            Log.w(TAG, "startBossBgm failed", e);
        }
    }

    public synchronized void stopBossBgmAndResume() {
        bossActive = false;
        try {
            if (bossPlayer != null && bossPlayer.isPlaying()) {
                bossPlayer.pause();
                bossPlayer.seekTo(0);
            }
            if (enabled && bgmPlayer != null && !bgmPlayer.isPlaying()) {
                bgmPlayer.start();
            }
        } catch (Exception e) {
            Log.w(TAG, "stopBossBgmAndResume failed", e);
        }
    }

    public synchronized void pauseAll() {
        try {
            if (bgmPlayer != null && bgmPlayer.isPlaying()) {
                bgmPlayer.pause();
            }
            if (bossPlayer != null && bossPlayer.isPlaying()) {
                bossPlayer.pause();
            }
        } catch (Exception ignored) {
        }
    }

    public synchronized void resumeIfEnabled() {
        if (!enabled) {
            return;
        }
        try {
            if (bossActive && bossPlayer != null && !bossPlayer.isPlaying()) {
                bossPlayer.start();
            } else if (!bossActive && bgmPlayer != null && !bgmPlayer.isPlaying()) {
                bgmPlayer.start();
            }
        } catch (Exception ignored) {
        }
    }

    public synchronized void stopAll() {
        bossActive = false;
        pauseAll();
        try {
            if (bgmPlayer != null) {
                bgmPlayer.seekTo(0);
            }
            if (bossPlayer != null) {
                bossPlayer.seekTo(0);
            }
        } catch (Exception ignored) {
        }
    }

    public synchronized void release() {
        bossActive = false;
        if (bgmPlayer != null) {
            try {
                bgmPlayer.stop();
            } catch (Exception ignored) {
            }
            bgmPlayer.release();
            bgmPlayer = null;
        }
        if (bossPlayer != null) {
            try {
                bossPlayer.stop();
            } catch (Exception ignored) {
            }
            bossPlayer.release();
            bossPlayer = null;
        }
    }
}
