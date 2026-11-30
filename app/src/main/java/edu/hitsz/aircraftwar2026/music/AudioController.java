package edu.hitsz.aircraftwar2026.music;

import android.content.Context;

import edu.hitsz.aircraftwar2026.application.GameAudioCallback;

/**
 * Facade bridging BaseGame audio events to MyMediaPlayer (BGM) and MySoundPool (SFX).
 */
public class AudioController implements GameAudioCallback {

    private final MyMediaPlayer mediaPlayer;
    private final MySoundPool soundPool;

    public AudioController(Context context, boolean enabled) {
        this.mediaPlayer = new MyMediaPlayer(context, enabled);
        this.soundPool = new MySoundPool(context, enabled);
    }

    public void setEnabled(boolean enabled) {
        mediaPlayer.setEnabled(enabled);
        soundPool.setEnabled(enabled);
    }

    public void pause() {
        mediaPlayer.pauseAll();
    }

    public void resume() {
        mediaPlayer.resumeIfEnabled();
    }

    public void release() {
        mediaPlayer.release();
        soundPool.release();
    }

    @Override
    public void onStartBgm() {
        mediaPlayer.startBgm();
    }

    @Override
    public void onStartBossBgm() {
        mediaPlayer.startBossBgm();
    }

    @Override
    public void onStopBossBgmAndResume() {
        mediaPlayer.stopBossBgmAndResume();
    }

    @Override
    public void onStopAllLoopMusic() {
        mediaPlayer.stopAll();
    }

    @Override
    public void onBulletHit() {
        soundPool.playBulletHit();
    }

    @Override
    public void onBombExplosion() {
        soundPool.playBombExplosion();
    }

    @Override
    public void onGetSupply() {
        soundPool.playGetSupply();
    }

    @Override
    public void onGameOver() {
        soundPool.playGameOver();
    }
}
