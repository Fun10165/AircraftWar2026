package edu.hitsz.aircraftwar2026.strategy;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;

import java.util.List;

public interface ShootStrategy {

    List<BaseBullet> shoot(AbstractAircraft aircraft);

}
