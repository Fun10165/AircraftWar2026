package edu.hitsz.aircraftwar2026.factory;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.aircraft.SharpEnemy;
import edu.hitsz.aircraftwar2026.config.GameConfig;

/**
 * Factory method creator for sharp enemies.
 */
public class SharpEnemyFactory extends EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        return new SharpEnemy(locationX, locationY, speedX, speedY, hp);
    }

}
