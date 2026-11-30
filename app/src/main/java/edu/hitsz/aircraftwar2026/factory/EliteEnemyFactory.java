package edu.hitsz.aircraftwar2026.factory;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.aircraft.EliteEnemy;
import edu.hitsz.aircraftwar2026.config.GameConfig;

/**
 * Factory method creator for elite enemies.
 */
public class EliteEnemyFactory extends EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        return new EliteEnemy(locationX, locationY, speedX, speedY, hp);
    }

}
