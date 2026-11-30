package edu.hitsz.aircraftwar2026.strategy;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;

import java.util.Collections;
import java.util.List;

public class MobNoShootStrategy implements ShootStrategy {

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft) {
        return Collections.emptyList();
    }

}
