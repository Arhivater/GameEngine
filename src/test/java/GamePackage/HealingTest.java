package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;

class HealingTest {
    static void advance(Mission m, GameEntity caster, int ticks) {
        for (int i = 0; i < ticks; i++) {
            m.tick++;
            caster.action(m);
        }
    }

    private static void targets() {
        var pulse = new BufferedImage(500, 500, BufferedImage.TYPE_INT_ARGB);
        int count = 0;
        for (GamePrototype type : Types) {
            if (type.ticksToMove <= 0) {
                continue;
            }
            count++;
            for (int d = 0; d < Animation.DIRECTIONS; d++) {
                double angle = d * Math.PI / 8;
                int x = 10 + (int)Math.round(3 * Math.cos(angle));
                int y = 10 + (int)Math.round(3 * Math.sin(angle));
                Mission m = new Mission(23, 21);
                GameEntity priest = m.add(Priest, 10, 10);
                GameEntity unit = m.spawn(type, m.GameMap, m.TheHuman, x, y, 0);
                unit.HitPoints -= 30;
                priest.shownFacing = (d + 8) % 16;
                priest.auto = false;
                m.select(priest);
                m.issue(Mission.Command.HEAL, x, y, unit, false);
                advance(m, priest, 10);
                assert priest.patient == unit && priest.facing == d;
                assert unit.HitPoints == type.HitPointsMax - 30 && priest.mana == 35;
                advance(m, priest, 1);
                assert priest.shownFacing == d && unit.HitPoints == type.HitPointsMax - 5;
                assert priest.mana == 30;
                for (int turn : new int[]{0,1,4,7,8,12}) {
                    m.cameraTurn = turn;
                    Camera camera = new Camera(m);
                    assert camera.unitFacing(priest) == (d + turn) % 16;
                    var g = Art.brush(pulse);
                    g.setComposite(java.awt.AlphaComposite.Clear);
                    g.fillRect(0, 0, 500, 500);
                    g.setComposite(java.awt.AlphaComposite.SrcOver);
                    g.translate(250, 250);
                    g.scale(1, Game.PITCH);
                    g.rotate(turn * Math.PI / 8);
                    g.translate(-camera.unitX(priest), -camera.unitY(priest));
                    Leif.draw(g, m, camera, priest);
                    g.dispose();
                    int px = 250 + Camera.dx(turn, (x - 10) * 60, (y - 10) * 60);
                    int py = 220 + (int)Math.round(Game.PITCH * (19 - (type.air ? 54 : 0)
                            + Camera.dy(turn, (x - 10) * 60, (y - 10) * 60)));
                    assert pulse.getRGB(px, py) >>> 24 > 200 : type.name + " " + d + "/" + turn;
                    int[] pixels = ((java.awt.image.DataBufferInt)pulse.getRaster().getDataBuffer()).getData();
                    for (int i = 0; i < pixels.length; i++) {
                        if (pixels[i] != 0) {
                            assert Math.abs(i % 500 - px) <= 20 && Math.abs(i / 500 - py) <= 23 : "Stray healing effect";
                        }
                    }
                }
            }
        }
        System.out.println("OK • single-target healing for " + count + " mobile types × 16 directions, six representative camera angles");
    }

    private static void automatic() {
        Mission m = new Mission(24, 21);
        GameEntity priest = m.add(Priest, 10, 10);
        GameEntity guard = m.add(Guard, 9, 10);
        GameEntity flyer = m.spawn(Flyer, m.GameMap, m.TheHuman, 12, 10, 0);
        GameEntity other = m.spawn(Worker, m.world.cave, m.TheHuman, 10, 10, 0);
        GameEntity enemy = m.spawn(Guard, m.GameMap, m.enemy, 10, 12, 0);
        GameEntity tower = m.add(Tower, 8, 8);
        tower.HitPoints = other.HitPoints = enemy.HitPoints = 1;
        guard.HitPoints -= 10;
        flyer.HitPoints -= 30;
        m.GameMap.floor[11][10] = Map.BEDROCK;
        advance(m, priest, 11);
        assert guard.HitPoints == Guard.HitPointsMax && priest.mana == 30;
        assert tower.HitPoints == 1 && other.HitPoints == 1 && enemy.HitPoints == 1;
        m.GameMap.floor[11][10] = Map.FLOOR;
        advance(m, priest, 10);
        assert priest.patient == flyer && priest.mana == 31;
        flyer.HitPoints = Flyer.HitPointsMax;
        advance(m, priest, 10);
        assert priest.mana == 31 && priest.patient == null;
        priest.stop();
        priest.mana = 0;
        guard.HitPoints -= 10;
        advance(m, priest, 1);
        assert priest.patient == null;
        priest.mana = 35;
        priest.cooldown = 0;
        priest.stop();
        advance(m, priest, 1);
        assert priest.patient == guard;
        priest.stop();
        assert priest.patient == null && priest.mana == 35;
        m.faction = 1;
        assert Healing.ability(m, priest) == null;
    }

    private static void approach() {
        Mission m = new Mission(32, 24);
        var priest = m.add(Priest, 10, 10);
        var builder = m.add(Worker, 10, 11);
        var guard = m.add(Guard, 12, 10);
        var scout = m.add(Archer, 16, 10);
        var distant = m.add(Guard, 19, 10);
        builder.HitPoints = distant.HitPoints = 1;
        guard.HitPoints = 70;
        scout.HitPoints = 30;
        m.world.survey();
        assert m.GameMap.visible(0, 19, 10);
        assert !m.world.observes(priest, m.world.sightRadius(priest), 19, 10);
        m.select(priest);
        m.issue(Mission.Command.HOLD, 10, 10, null, false);
        advance(m, priest, 4);
        assert priest.patient == null && priest.x == 10;
        priest.stop();
        advance(m, priest, 1);
        assert priest.motion == GameEntity.Motion.WALK;
        distant.HitPoints = Guard.HitPointsMax;
        for (int i = 0; i < 50 && priest.patient == null; i++) {
            advance(m, priest, 1);
        }
        assert priest.patient == scout && priest.distanceTo(scout) == Priest.healing.range();
        assert builder.HitPoints == 1 && guard.HitPoints == 70;
        advance(m, priest, 10);
        assert scout.HitPoints == 55;
        m.issue(Mission.Command.HEAL, builder.x, builder.y, builder, false);
        for (int i = 0; i < 40 && priest.patient == null; i++) {
            advance(m, priest, 1);
        }
        assert priest.patient == builder;
        advance(m, priest, 10);
        assert builder.HitPoints == 26;
        m.issue(Mission.Command.MOVE, 20, 10, null, false);
        advance(m, priest, 14);
        assert priest.motion == GameEntity.Motion.WALK && priest.patient == null;
        Mission cave = new Mission(20, 20);
        var healer = cave.spawn(Priest, cave.world.cave, cave.TheHuman, 5, 5, 0);
        var hurt = cave.spawn(Guard, cave.world.cave, cave.TheHuman, 7, 5, 0);
        hurt.HitPoints = 1;
        cave.world.cave.floor[6][5] = Map.BEDROCK;
        cave.world.survey();
        assert cave.world.cave.visible(0, 7, 5);
        advance(cave, healer, 1);
        assert healer.patient == null;
    }

    private static void resume() throws Exception {
        Mission m = new Mission(false);
        m.keep = m.add(Keep, 20, 20);
        m.camp = m.add(Camp, 60, 60);
        var priest = m.add(Priest, 10, 10);
        var guard = m.add(Guard, 11, 10);
        guard.HitPoints -= 31;
        advance(m, priest, 6);
        priest.auto = false;
        Mission copy = SaveGame.decode(SaveGame.encode(m));
        var loaded = MissionTest.find(copy.TheHuman, Priest);
        assert loaded.patient == MissionTest.find(copy.TheHuman, Guard) && !loaded.auto;
        advance(copy, loaded, 5);
        assert loaded.patient.HitPoints == Guard.HitPointsMax - 6 && loaded.mana == 30;
        Mission again = SaveGame.decode(SaveGame.encode(copy));
        advance(again, MissionTest.find(again.TheHuman, Priest), 8);
        assert MissionTest.find(again.TheHuman, Guard).HitPoints == Guard.HitPointsMax - 6;
    }

    private static void selfHealing() throws Exception {
        Mission m = new Mission(false);
        m.keep = m.add(Keep, 20, 20);
        m.camp = m.add(Camp, 60, 60);
        var priest = m.add(Priest, 10, 10);
        var guard = m.add(Guard, 11, 10);
        guard.HitPoints -= 5;
        priest.HitPoints -= 18;
        priest.facing = priest.shownFacing = 7;
        advance(m, priest, 6);
        assert priest.patient == priest && priest.facing == 7;
        Mission copy = SaveGame.decode(SaveGame.encode(m));
        var loaded = MissionTest.find(copy.TheHuman, Priest);
        assert loaded.patient == loaded;
        advance(copy, loaded, 5);
        assert loaded.HitPoints == Priest.HitPointsMax && loaded.mana == 30;
        assert loaded.x == 10 && loaded.y == 10 && loaded.facing == 7;
        advance(copy, loaded, 8);
        assert loaded.mana == 30;
        advance(copy, loaded, 3);
        assert loaded.patient == MissionTest.find(copy.TheHuman, Guard);
    }

    private static void poses(boolean self) throws Exception {
        var sprites = new Sprites();
        var sheet = new BufferedImage(16 * 88, 16 * 92, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(sheet);
        Mission m = new Mission(20, 20);
        GameEntity priest = m.add(Priest, 10, 10);
        priest.start(GameEntity.Motion.HEAL, 16);
        priest.patient = self ? priest : m.add(Guard, 11, 10);
        for (int d = 0; d < 16; d++) {
            priest.shownFacing = d;
            var poses = new HashSet<Integer>();
            for (int f = 0; f < 16; f++) {
                priest.cadre = 16 - f;
                var image = sprites.sprite(priest);
                poses.add(ContactSheet.hash(image));
                for (int x = 0; x < image.getWidth(); x++) {
                    assert image.getRGB(x, 0) == 0 : "clipped " + d + "/" + f;
                }
                Art.box(g, (d + f) % 2 == 0 ? 0x2c3542 : 0x222c36, f * 88, d * 92, 88, 92);
                g.drawImage(image, f * 88 + 44 - Sprites.FOOT_X, d * 92, null);
            }
            assert poses.size() == 16 : "poses " + d + " / " + poses.size();
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(self ? "build/leif-self.png" : "build/leif-heal.png"));
    }

    public static void main(String[] args) throws Exception {
        targets();
        automatic();
        approach();
        resume();
        selfHealing();
        poses(false);
        poses(true);
        System.out.println("OK • autocast, mana, interruption, save/load, 256 healing and 256 self-healing poses");
    }
}
