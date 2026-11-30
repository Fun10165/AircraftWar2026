package edu.hitsz.aircraftwar2026.factory;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.aircraft.MobEnemy;
import edu.hitsz.aircraftwar2026.config.GameConfig;

/**
 * Factory method creator for mob enemies.
 */
public class MobEnemyFactory extends EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        return new MobEnemy(locationX, locationY, speedX, speedY, hp);
    }

}
