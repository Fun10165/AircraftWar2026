package edu.hitsz.aircraftwar2026;

import org.junit.Before;
import org.junit.Test;

import edu.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import edu.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import edu.hitsz.aircraftwar2026.bullet.BaseBullet;
import edu.hitsz.aircraftwar2026.config.GameConfig;
import edu.hitsz.aircraftwar2026.dao.ScoreRecord;
import edu.hitsz.aircraftwar2026.factory.AceEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.BossEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.EliteEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.MobEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.SharpEnemyFactory;
import edu.hitsz.aircraftwar2026.factory.SupplyFactory;
import edu.hitsz.aircraftwar2026.supply.AbstractSupply;
import edu.hitsz.aircraftwar2026.supply.BombSupply;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class DomainLogicTest {

    @Before
    public void setUp() {
        HeroAircraft.getInstance().reset();
    }

    /**
     * 防住单例与弹道策略退化：任何时刻只有一个 HeroAircraft，reset 后回到满血，
     * 直射、散射、环形三种策略分别产生 1、3、8 发子弹。
     */
    @Test
    public void heroSingletonAndShootStrategiesWork() {
        HeroAircraft h1 = HeroAircraft.getInstance();
        HeroAircraft h2 = HeroAircraft.getInstance();
        assertSame(h1, h2);
        assertEquals(GameConfig.HERO_HP, h1.getHp());

        // Straight shot = 1 bullet
        List<BaseBullet> straight = h1.shoot();
        assertEquals(1, straight.size());

        // Spread shot = 3 bullets
        h1.switchToSpreadShoot();
        List<BaseBullet> spread = h1.shoot();
        assertEquals(3, spread.size());

        // Ring shot = 8 bullets
        h1.switchToRingShoot();
        List<BaseBullet> ring = h1.shoot();
        assertEquals(8, ring.size());
    }

    /**
     * 防住五类敌机工厂与炸弹观察者机制回归：机型弹幕数固定为 0/1/2/3 与 Boss 环弹，
     * 炸弹使普通与精英失效，并对王牌扣 20 点血，Boss 免疫炸弹。
     */
    @Test
    public void fiveEnemyFactoriesAndBombObserverWork() {
        AbstractAircraft mob = new MobEnemyFactory().createEnemy(100, 100, 0, 10, 30);
        AbstractAircraft elite = new EliteEnemyFactory().createEnemy(150, 100, 0, 5, 60);
        AbstractAircraft sharp = new SharpEnemyFactory().createEnemy(200, 100, 3, 7, 80);
        AbstractAircraft ace = new AceEnemyFactory().createEnemy(250, 100, 4, 15, 40);
        AbstractAircraft boss = new BossEnemyFactory().createEnemy(256, 120, 4, 0, 200);

        assertEquals(0, mob.shoot().size());
        assertEquals(1, elite.shoot().size());
        assertEquals(2, sharp.shoot().size());
        assertEquals(3, ace.shoot().size());
        assertEquals(GameConfig.BOSS_RING_BULLET_COUNT, boss.shoot().size());

        AbstractSupply bombRaw = SupplyFactory.createSupply(SupplyFactory.SupplyType.BOMB, 200, 200, 0, 5);
        BombSupply bomb = (BombSupply) bombRaw;
        bomb.addObserver(mob);
        bomb.addObserver(elite);
        bomb.addObserver(ace);
        bomb.addObserver(boss);
        bomb.activate();

        assertTrue(mob.notValid());
        assertTrue(elite.notValid());
        assertFalse(boss.notValid());
        assertEquals(20, ace.getHp());
    }

    /**
     * 防住成绩记录清洗逻辑回归：空白姓名替换为默认玩家名，分数原样保留，
     * 时间按 yyyy-MM-dd HH:mm:ss 固定格式输出。
     */
    @Test
    public void scoreRecordSanitizesInput() {
        ScoreRecord rec = new ScoreRecord("  \t\n ", 500, LocalDateTime.of(2026, 11, 30, 19, 0, 0));
        assertEquals(GameConfig.DEFAULT_PLAYER_NAME, rec.getPlayerName());
        assertEquals(500, rec.getScore());
        assertEquals("2026-11-30 19:00:00", rec.getFormattedRecordTime());
    }
}
