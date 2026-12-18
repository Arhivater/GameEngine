package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.Technology.Tech.*;

class HumanTierTest {
    static void research(Mission m, GameEntity at, Technology.Tech tech) {
        int gold = m.TheHuman.Gold, wood = m.TheHuman.Wood;
        int x = at.x, y = at.y, angle = at.rotation;
        assert m.technology.start(m.TheHuman, at, tech) : m.hint;
        assert m.TheHuman.Gold == gold - tech.gold && m.TheHuman.Wood == wood - tech.wood;
        for (int i = 0; i < tech.duration; i++) m.technology.step();
        assert m.technology.has(m.TheHuman, tech);
        if (at.origin == Keep) {
            assert m.keep == at && at.x == x && at.y == y && at.rotation == angle;
            assert m.TheHuman.PlayerEntity.stream().filter(e -> e.origin == Keep).count() == 1;
        }
    }

    private static void show(Mission m, BufferedImage sheet) {
        int tier = m.technology.tier(m.TheHuman);
        var poses = new java.util.HashSet<Integer>();
        for (int angle = 0; angle < 4; angle++) {
            var image = new BufferedImage(300, 380, BufferedImage.TYPE_INT_RGB);
            var g = Art.brush(image);
            Art.grad(g, 0x273446, 0x504434, 0, 0, 300, 380);
            m.cameraTurn = angle * Camera.QUARTER;
            g.translate(150-m.keep.centerX()*30, 265-m.keep.centerY()*30);
            Kingdom.house(g, m.keep, 31, new Camera(m));
            g.dispose();
            poses.add(ContactSheet.hash(image));
            var screen = sheet.createGraphics();
            screen.drawImage(image, 300*angle, 380*(tier-1), null);
            screen.dispose();
        }
        assert poses.size() == 4;
    }

    static GameEntity place(Mission m, GamePrototype type) {
        for (int y = 1; y < 25; y++) {
            search: for (int x = 1; x < 30; x++) {
                for (int i = x; i < x + type.width; i++) {
                    for (int j = y; j < y + type.height + 2; j++) {
                        if (!m.GameMap.free(i, j)) continue search;
                    }
                }
                return m.add(type, x, y);
            }
        }
        throw new AssertionError(type.name);
    }

    static Mission start(int size) {
        Mission m = size == 80 ? Trials.start(0, 2) : Skirmish.start(size, 1627, 0, 2);
        m.TheHuman.Gold = m.TheHuman.Wood = 4000;
        place(m, Field);
        place(m, Barracks);
        return m;
    }

    private static void recruits() throws Exception {
        Mission m = start(80);
        place(m, Field);
        var barracks = MissionTest.find(m.TheHuman, Barracks);
        m.select(barracks);
        assert !m.hire(Crossbow) && !m.hire(Shield);
        research(m, m.keep, VOIVODESHIP);
        research(m, barracks, DRILL);
        m.select(m.keep);
        assert !m.hire(Crossbow);
        m.select(barracks);
        assert m.hire(Crossbow) && m.hire(Shield) : m.hint;
        assert m.training == 17 * Mission.SECOND && m.sites.reserved() == 4;
        m = SaveGame.decode(SaveGame.encode(m));
        m.sites.cancel(0);
        assert m.training == 20 * Mission.SECOND;
        var shop = place(m, Shop);
        research(m, shop, ENGINEERING);
        assert !m.technology.buildingLock(m.TheHuman, Yard).isEmpty();
        research(m, m.keep, FORTRESS);
        assert m.technology.buildingLock(m.TheHuman, Yard).isEmpty();
        var yard = place(m, Yard);
        m.select(yard);
        assert m.hire(Trebuchet) : m.hint;
        m.sites.cancel(0);
        m = SaveGame.decode(SaveGame.encode(m));
        assert m.training == 36 * Mission.SECOND && m.sites.reserved() == 4;
        assert m.producers.peek().origin == Yard;
        for (int i = 0; i < 36 * Mission.SECOND; i++) m.step();
        assert m.queue.isEmpty() && MissionTest.find(m.TheHuman, Trebuchet).alive();
    }

    private static void combat() {
        Mission m = new Mission(20, 20);
        var gun = m.add(Trebuchet, 2, 4);
        var ally = m.add(Crossbow, 5, 5);
        var shield = m.add(Shield, 5, 6);
        assert m.battle.armor(ally) == 3 && m.battle.armor(shield) == 4;
        assert Crossbow.canHit(Flyer) && !Trebuchet.canHit(Flyer) && !Shield.canHit(Flyer);
        var wall = m.spawn(Barracks, m.GameMap, m.enemy, 8, 4, 0);
        gun.start(GameEntity.Motion.ATTACK, Trebuchet.interval());
        gun.opponent = wall;
        gun.aimX = 7;
        gun.aimY = 4;
        m.impact(gun);
        assert m.battle.rolls == 0;
        gun.aimX = 8;
        for (int i = 0; i < 8 && wall.HitPoints == wall.maxHealth(); i++) m.impact(gun);
        int hit = wall.maxHealth() - wall.HitPoints;
        assert hit >= 70 && hit <= 105 : hit;
        var near = m.spawn(Grunt, m.GameMap, m.enemy, 3, 4, 0);
        gun.opponent = near;
        gun.aimX = near.x;
        int rolls = m.battle.rolls;
        m.impact(gun);
        assert m.battle.rolls == rolls;
    }

    public static void main(String[] args) throws Exception {
        recruits();
        combat();
        var sheet = new BufferedImage(1200, 1140, BufferedImage.TYPE_INT_RGB);
        for (int size : new int[]{80, 128}) {
            Mission m = start(size);
            show(m, sheet);
            var t = m.technology;
            var barracks = MissionTest.find(m.TheHuman, Barracks);
            barracks.building = 1;
            assert !t.start(m.TheHuman, m.keep, VOIVODESHIP);
            barracks.building = 0;
            assert !t.buildingLock(m.TheHuman, Shop).isEmpty();
            m.keep.HitPoints -= 20;
            research(m, m.keep, VOIVODESHIP);
            assert m.keep.HitPoints == 640 && m.battle.armor(m.keep) == 4;
            assert t.buildingLock(m.TheHuman, Shop).isEmpty();
            show(m, sheet);
            var shop = place(m, Shop);
            assert !t.start(m.TheHuman, m.keep, FORTRESS);
            research(m, shop, size == 80 ? SURVEYING : ENGINEERING);
            assert t.start(m.TheHuman, m.keep, FORTRESS);
            t.step();
            m = SaveGame.decode(SaveGame.encode(m));
            assert m.technology.remaining(m.TheHuman, FORTRESS) == FORTRESS.duration-1;
            for (int i = 1; i < FORTRESS.duration; i++) m.technology.step();
            m = SaveGame.decode(SaveGame.encode(m));
            assert m.keep.HitPoints == 900 && m.keep.maxHealth() == 920 && m.battle.armor(m.keep) == 5;
            assert !m.technology.start(m.TheHuman, m.keep, FORTRESS);
            show(m, sheet);
        }
        ImageIO.write(sheet, "png", new File("build/human-tiers.png"));
        System.out.println("OK • T1 to T3, both branches, cost, damage, reload, four facades");
    }
}
