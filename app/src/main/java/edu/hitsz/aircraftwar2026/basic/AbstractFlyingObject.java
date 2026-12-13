package edu.hitsz.aircraftwar2026.basic;

import android.graphics.Bitmap;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.application.ImageManager;
import edu.hitsz.aircraftwar2026.config.GameConfig;

/**
 * Base class for all flying objects, migrated from AWT BufferedImage to Android Bitmap.
 */
public abstract class AbstractFlyingObject {

    protected int locationX;
    protected int locationY;

    public int getLocationX() {
        return locationX;
    }

    public int getLocationY() {
        return locationY;
    }

    public void setLocation(double locationX, double locationY) {
        this.locationX = (int) locationX;
        this.locationY = (int) locationY;
    }

    protected Bitmap image = null;

    public Bitmap getImage() {
        if (image == null) {
            image = ImageManager.get(this);
        }
        return image;
    }

    protected int width = -1;
    protected int height = -1;

    public int getWidth() {
        if (width == -1) {
            Bitmap bmp = ImageManager.get(this);
            width = bmp != null ? bmp.getWidth() : 48;
        }
        return width;
    }

    public int getHeight() {
        if (height == -1) {
            Bitmap bmp = ImageManager.get(this);
            height = bmp != null ? bmp.getHeight() : 48;
        }
        return height;
    }

    protected int speedX;
    protected int speedY;
    private int motionEffectVersion = 0;
    private boolean motionEffectActive = false;
    private int motionEffectOriginalSpeedX;
    private int motionEffectOriginalSpeedY;

    public int getSpeedX() {
        return speedX;
    }

    public int getSpeedY() {
        return speedY;
    }

    public synchronized void setSpeed(int speedX, int speedY) {
        this.speedX = speedX;
        this.speedY = speedY;
    }

    public synchronized int freezeMotion() {
        rememberOriginalMotionIfNeeded();
        speedX = 0;
        speedY = 0;
        motionEffectVersion++;
        motionEffectActive = true;
        return motionEffectVersion;
    }

    public synchronized void freezeMotionPermanently() {
        speedX = 0;
        speedY = 0;
        motionEffectVersion++;
        motionEffectActive = false;
    }

    public synchronized int slowMotion(double factor) {
        rememberOriginalMotionIfNeeded();
        speedX = scaleSpeed(motionEffectOriginalSpeedX, factor);
        speedY = scaleSpeed(motionEffectOriginalSpeedY, factor);
        motionEffectVersion++;
        motionEffectActive = true;
        return motionEffectVersion;
    }

    public synchronized void restoreMotionIfCurrent(int effectVersion) {
        if (motionEffectActive && effectVersion == motionEffectVersion) {
            speedX = motionEffectOriginalSpeedX;
            speedY = motionEffectOriginalSpeedY;
            motionEffectActive = false;
        }
    }

    private void rememberOriginalMotionIfNeeded() {
        if (!motionEffectActive) {
            motionEffectOriginalSpeedX = speedX;
            motionEffectOriginalSpeedY = speedY;
        }
    }

    private int scaleSpeed(int speed, double factor) {
        if (speed == 0) {
            return 0;
        }
        int scaled = (int) Math.round(speed * factor);
        if (scaled == 0) {
            return speed > 0 ? 1 : -1;
        }
        return scaled;
    }

    protected boolean valid = true;

    public enum BoundMode {
        NONE,
        BOTTOM_ONLY,
        ALL
    }

    protected BoundMode boundMode = BoundMode.NONE;

    public BoundMode getBoundMode() {
        return boundMode;
    }

    public void vanish() {
        valid = false;
    }

    public void vanishIfBottomExceed() {
        if (locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        }
    }

    public void vanishIfOutOfBounds() {
        if (locationX <= 0 || locationX >= GameConfig.WINDOW_WIDTH) {
            vanish();
        }
        if (locationY <= 0 || locationY >= GameConfig.WINDOW_HEIGHT) {
            vanish();
        }
    }

    public boolean notValid() {
        return !this.valid;
    }

    public AbstractFlyingObject() {
    }

    public AbstractFlyingObject(int locationX, int locationY, int speedX, int speedY) {
        this.locationX = locationX;
        this.locationY = locationY;
        this.speedX = speedX;
        this.speedY = speedY;
    }

    public void forward() {
        locationX += speedX;
        locationY += speedY;
        if (locationX <= 0 || locationX >= GameConfig.WINDOW_WIDTH) {
            speedX = -speedX;
        }
    }

    public boolean crash(AbstractFlyingObject flyingObject) {
        double selfScale = this instanceof AbstractAircraft ? GameConfig.AIRCRAFT_HITBOX_SCALE : 1.0;
        double otherScale = flyingObject instanceof AbstractAircraft ? GameConfig.AIRCRAFT_HITBOX_SCALE : 1.0;
        int factor = this instanceof AbstractAircraft ? 2 : 1;
        int fFactor = flyingObject instanceof AbstractAircraft ? 2 : 1;

        int x = flyingObject.getLocationX();
        int y = flyingObject.getLocationY();
        double halfW = (flyingObject.getWidth() * otherScale + this.getWidth() * selfScale) / 2.0;
        double halfH = ((flyingObject.getHeight() * otherScale) / fFactor + (this.getHeight() * selfScale) / factor) / 2.0;

        return Math.abs(x - locationX) < halfW && Math.abs(y - locationY) < halfH;
    }
}
