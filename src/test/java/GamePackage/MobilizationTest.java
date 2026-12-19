package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;

class MobilizationTest {
    private static GameEntity unit(Mission m, int id) {
        return m.TheHuman.PlayerEntity.stream().filter(e -> e.id == id).findFirst().orElseThrow();
    }

    private static void waitFor(Mission m, GameEntity e, GamePrototype type) {
        for (int i = 0; i < 145 && e.origin != type; i++) m.step();
        assert e.origin == type : e.x + "," + e.y + " " + m.hint;
    }

    private static void scenario(Mission m) throws Exception {
        GameEntity worker = m.TheHuman.PlayerEntity.stream().filter(GameEntity::worker).findFirst().orElseThrow();
        int workerId = worker.id;
        GameEntity second = m.TheHuman.PlayerEntity.stream().filter(e -> e.origin == Worker && e.id != workerId)
                .findFirst().orElseThrow();
        ((Picker)second.getAbility("GoldPicker")).amount = 13;
        int n = m.workers(), used = m.sites.used(), gold = m.TheHuman.Gold;
        int id = worker.id, secondId = second.id;
        worker.HitPoints = 40;
        m.select(worker);
        assert m.mobilization.call(m.keep);
        assert worker.order.command() == MUSTER && worker.origin == Worker && second.order == null;
        assert !m.mobilization.call(m.keep);
        m = SaveGame.decode(SaveGame.encode(m));
        worker = unit(m, id);
        assert worker.order.command() == MUSTER;
        waitFor(m, worker, Militia);
        assert m.workers() == n && m.sites.used() == used;
        assert m.TheHuman.Gold == gold && unit(m, secondId).cargo().amount == 13;
        assert worker.id == id && worker.HitPoints == 40 && worker.cargo() == null && !worker.worker();
        assert m.battle.armor(worker) >= 1 && worker.origin.canHit(Guard) && !worker.origin.canHit(Flyer);
        assert !m.hire(Worker);
        m = SaveGame.decode(SaveGame.encode(m));
        worker = unit(m, id);
        assert worker.origin == Militia && worker.militiaUntil > m.tick && m.keep.musterReady > m.tick;
        assert m.mobilization.recall(m.keep);
        assert worker.order.command() == BACK_TO_WORK;
        waitFor(m, worker, Worker);
        assert worker.worker() && worker.HitPoints == 40 && worker.getAbility("GoldPicker") != null;
        assert !m.mobilization.call(m.keep);
    }

    private static void duration() {
        Mission m = Trials.start(0, 2);
        GameEntity w = m.TheHuman.PlayerEntity.stream().filter(e -> e.origin == Worker).findFirst().orElseThrow();
        assert m.mobilization.call(m.keep);
        waitFor(m, w, Militia);
        int deadline = w.militiaUntil;
        GameEntity target = m.spawn(Grunt, m.GameMap, m.enemy, w.x-1, w.y, 0);
        int hp = target.HitPoints;
        m.select(w);
        m.world.survey();
        m.issue(ATTACK, target.x, target.y, target, false);
        for (int i = 0; i < 75 && target.HitPoints == hp; i++) m.step();
        assert target.HitPoints < hp;
        target.inflictDamage(target.HitPoints);
        assert w.alive();
        while (m.tick < deadline) m.step();
        assert w.origin == Worker && w.militiaUntil == 0;
    }

    private static BufferedImage head(GamePrototype type, int dir, int look, int face) {
        BufferedImage result = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.translate(32, 32);
        double angle = dir * Math.PI / 8;
        Sprites.head(g, type, Math.cos(angle), Math.sin(angle), 0, look, face);
        g.dispose();
        return result;
    }

    private static void appearance() throws Exception {
        for (int dir = 0; dir < 16; dir++) {
            for (int look = 100; look < 105; look++) {
                for (int face : new int[]{0, 5, 1941, 4793, 7020, 7032}) {
                    BufferedImage worker = head(Worker, dir, look, face);
                    BufferedImage militia = head(Militia, dir, look, face);
                    assert worker.getRGB(32, 21) != militia.getRGB(32, 21) : "same headgear";
                    // A bald worker has an uncovered scalp; compare the features below the helmet rim.
                    for (int y = 31; y < 64; y++)
                        for (int x = 0; x < 64; x++)
                            assert worker.getRGB(x, y) == militia.getRGB(x, y) : "different features: " + dir + "/" + look + "/" + face;
                }
            }
        }

        Mission m = Trials.start(0, 2);
        GameEntity w = m.TheHuman.PlayerEntity.stream().filter(GameEntity::worker).findFirst().orElseThrow();
        Sprites sprites = new Sprites();
        w.HitPoints = 38;
        BufferedImage portrait = sprites.portrait(w, 60);
        assert m.mobilization.call(m.keep);
        waitFor(m, w, Militia);
        BufferedImage armed = sprites.portrait(w, 60);
        // A projected helmet can end before any individual sample pixel.
        int helmetPixels = 0;
        for (int y = 16; y < 62; y++)
            for (int x = 48; x < 114; x++)
                if (portrait.getRGB(x,y)!=armed.getRGB(x,y)) helmetPixels++;
        assert helmetPixels>120 : "helmet not shown";
        for (int y = 78; y < 93; y++)
            for (int x = 70; x < 98; x++)
                assert portrait.getRGB(x, y) == armed.getRGB(x, y) : "portrait features changed";
        m = SaveGame.decode(SaveGame.encode(m));
        w = unit(m, w.id);
        BufferedImage loaded = sprites.portrait(w, 60);
        assert java.util.Arrays.equals(armed.getRGB(0, 0, 160, 160, null, 0, 160),
                loaded.getRGB(0, 0, 160, 160, null, 0, 160));
        assert m.mobilization.recall(m.keep);
        waitFor(m, w, Worker);
        BufferedImage restored = sprites.portrait(w, 60);
        assert java.util.Arrays.equals(portrait.getRGB(0, 0, 160, 160, null, 0, 160),
                restored.getRGB(0, 0, 160, 160, null, 0, 160));

        BufferedImage preview = new BufferedImage(480, 160, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = preview.createGraphics();
        g.drawImage(portrait, 0, 0, null);
        g.drawImage(armed, 160, 0, null);
        g.drawImage(restored, 320, 0, null);
        g.dispose();
        ImageIO.write(preview, "png", new File("build/mobilization-portraits.png"));
    }

    private static BufferedImage portraitHead(int face) {
        BufferedImage result = new BufferedImage(120, 80, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.translate(60, 43);
        g.scale(3.0, 3.0);
        Sprites.head(g, Worker, .16, .95, 0, 101, face);
        g.dispose();
        return result;
    }

    private static void faceVariety() throws Exception {
        var unique = new java.util.HashSet<Integer>();
        BufferedImage sheet = new BufferedImage(600, 240, BufferedImage.TYPE_INT_RGB);
        Graphics2D preview = sheet.createGraphics();
        preview.setColor(new java.awt.Color(0x282337));
        preview.fillRect(0, 0, 600, 240);
        for (int i = 0; i < 15; i++) {
            int face = i<13 ? i:i==13 ? 7020:7032;
            BufferedImage head = portraitHead(face);
            int hash = java.util.Arrays.hashCode(head.getRGB(0, 0, 120, 80, null, 0, 120));
            assert unique.add(hash) : "repeated look: " + face;
            Graphics2D g = (Graphics2D)preview.create();
            g.translate(i%5*120+60, i/5*80+43);
            g.scale(3.0, 3.0);
            Sprites.head(g, Worker, .16, .95, 0, 101, face);
            g.dispose();
        }
        preview.dispose();
        ImageIO.write(sheet, "png", new File("build/human-faces.png"));
        unique.clear();
        for (int eye = 0; eye < 5; eye++) {
            BufferedImage head = portraitHead(13*eye);
            assert unique.add(java.util.Arrays.hashCode(head.getRGB(0, 0, 120, 80, null, 0, 120)));
        }
    }

    public static void main(String[] args) throws Exception {
        scenario(Trials.start(0, 2));
        scenario(Skirmish.start(128, 1627, 0, 2));
        duration();
        appearance();
        faceVariety();
        Mission elves = Trials.start(1, 2);
        Mission orcs = Trials.start(2, 1);
        assert !elves.mobilization.call(elves.keep) && !orcs.mobilization.call(orcs.keep);
        System.out.println("OK • hall muster, same identity/HP/cap, safe cargo, combat, recall, expiry, cooldown, save/load, all 16 directions, portrait identity, 12 facial-hair styles, bald and shaved variants");
    }
}
