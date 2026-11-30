package edu.hitsz.aircraftwar2026.factory;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.aircraft.AceEnemy;
import edu.hitsz.aircraftwar2026.config.GameConfig;

/**
 * Factory method creator for ace enemies.
 */
public class AceEnemyFactory extends EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        return new AceEnemy(locationX, locationY, speedX, speedY, hp);
    }

}
