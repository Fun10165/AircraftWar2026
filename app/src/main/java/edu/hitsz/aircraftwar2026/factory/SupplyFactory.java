package edu.hitsz.aircraftwar2026.factory;

import edu.hitsz.aircraftwar2026.supply.*;

/**
 * Simple factory for creating supply objects.
 * Supports all five supply types for Lab1-Lab3 gameplay.
 */
public class SupplyFactory {

    /**
     * Supply type enumeration for factory creation.
     */
    public enum SupplyType {
        BLOOD,
        FIRE,
        FIRE_PLUS,
        BOMB,
        FREEZE
    }

    /**
     * Creates a supply object of the specified type.
     *
     * @param type the supply type to create
     * @param locationX horizontal position
     * @param locationY vertical position
     * @param speedX horizontal speed
     * @param speedY vertical speed
     * @return the created supply object
     */
    public static AbstractSupply createSupply(SupplyType type, int locationX, int locationY, int speedX, int speedY) {
        switch (type) {
            case BLOOD:
                return new BloodSupply(locationX, locationY, speedX, speedY);
            case FIRE:
                return new FireSupply(locationX, locationY, speedX, speedY);
            case FIRE_PLUS:
                return new FirePlusSupply(locationX, locationY, speedX, speedY);
            case BOMB:
                return new BombSupply(locationX, locationY, speedX, speedY);
            case FREEZE:
                return new FreezeSupply(locationX, locationY, speedX, speedY);
            default:
                throw new IllegalArgumentException("Unknown supply type: " + type);
        }
    }

}