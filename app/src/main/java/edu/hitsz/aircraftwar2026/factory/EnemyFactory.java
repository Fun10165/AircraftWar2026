package edu.hitsz.aircraftwar2026.factory;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;

/**
 * Factory method base class for enemy creation.
 */
public abstract class EnemyFactory {

    public abstract AbstractAircraft createEnemy(int locationX, int locationY, int speedX, int speedY, int hp);

}
