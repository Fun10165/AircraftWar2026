package edu.hitsz.aircraftwar2026.strategy;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.bullet.HeroBullet;
import edu.hitsz.aircraftwar2026.config.GameConfig;

import java.util.LinkedList;
import java.util.List;

public class HeroRingShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        List<BaseBullet> bullets = new LinkedList<>();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY();
        for (int i = 0; i < GameConfig.HERO_RING_BULLET_VECTORS.length; i++) {
            bullets.add(new HeroBullet(
                    x + GameConfig.HERO_RING_BULLET_OFFSETS[i][0],
                    y + GameConfig.HERO_RING_BULLET_OFFSETS[i][1],
                    GameConfig.HERO_RING_BULLET_VECTORS[i][0],
                    GameConfig.HERO_RING_BULLET_VECTORS[i][1],
                    GameConfig.HERO_BULLET_DAMAGE
            ));
        }
        return bullets;
    }

}
