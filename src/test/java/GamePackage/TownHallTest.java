package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.Technology.Tech.*;
import static GamePackage.HumanTierTest.*;

class TownHallTest {
    private static BufferedImage render(Mission m, int angle) {
        m.cameraTurn = angle;
        var image = new BufferedImage(280, 380, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(image);
        Art.grad(g, 0x263346, 0x504434, 0, 0, 280, 380);
        g.translate(140-m.keep.centerX()*30, 265-m.keep.centerY()*30);
        Kingdom.house(g, m.keep, 31, new Camera(m));
        g.dispose();
        return image;
    }

    private static void bell(Mission m, BufferedImage sheet) throws Exception {
        m = SaveGame.decode(SaveGame.encode(m));
        assert TownHall.ringing(m.keep) == -1;
        assert m.mobilization.call(m.keep);
        int start = m.tick;
        var g = sheet.createGraphics();
        for (int a = 0; a < 4; a++) {
            var poses = new HashSet<Integer>();
            for (int index = 0; index < Animation.POSES; index++) {
                int f = Math.ceilDiv(index*Mission.SECOND, Animation.POSES);
                assert TownHall.bellFrame(f) == index;
                m.tick = start+f;
                assert TownHall.ringing(m.keep) == f;
                var frame = render(m,a);
                poses.add(ContactSheet.hash(frame));
                if (a == 1)
                    g.drawImage(frame, index*280, (m.technology.tier(m.TheHuman)-1)*380, null);
            }
            assert poses.size() == Animation.POSES : poses.size();
        }
        g.dispose();
        m = SaveGame.decode(SaveGame.encode(m));
        assert TownHall.ringing(m.keep) == 19;
        assert !m.mobilization.call(m.keep);
        assert TownHall.ringing(m.keep) == 19;
        m.tick = start+4*Mission.SECOND;
        assert TownHall.ringing(m.keep) == -1;
    }

    private static void transition(Mission m, Technology.Tech tech, BufferedImage sheet) throws Exception {
        int row = m.technology.tier(m.TheHuman)-1;
        int original = ContactSheet.hash(render(m, 1));
        assert m.technology.start(m.TheHuman, m.keep, tech);
        var g = sheet.createGraphics();
        var phases = new HashSet<Integer>();
        for (int i = 0; i < tech.duration; i++) {
            if (i% (tech.duration/16) == 0) phases.add(ContactSheet.hash(render(m, 1)));
            if (i%(tech.duration/5) == 0) g.drawImage(render(m,1), i/(tech.duration/5)*280, row*380, null);
            if (i == tech.duration/2) {
                var copy = SaveGame.decode(SaveGame.encode(m));
                for (int a = 0; a < 4; a++)
                    assert ContactSheet.hash(render(copy,a)) == ContactSheet.hash(render(m,a));
                assert copy.technology.cancelUpgrade(copy.keep);
                assert ContactSheet.hash(render(copy,1)) == original;
            }
            m.technology.step();
        }
        assert phases.size() >= 16 : phases.size();
        assert !m.technology.upgrading(m.keep) && !m.technology.cancelUpgrade(m.keep);
        assert m.mobilization.count(m.keep,false)>0;
        g.drawImage(render(m,1), 5*280, row*380, null);
        g.dispose();
    }

    private static void lock() throws Exception {
        var m = start(80);
        m.select(m.keep);
        assert m.hire(Guard);
        m.step();
        int left = m.training, gold = m.TheHuman.Gold, wood = m.TheHuman.Wood;
        assert m.technology.start(m.TheHuman, m.keep, VOIVODESHIP);
        for (int i = 0; i < 10; i++) m.step();
        m = SaveGame.decode(SaveGame.encode(m));
        m.select(m.keep);
        assert m.training == left && !m.hire(Archer);
        assert !m.mobilization.call(m.keep) && !m.mobilization.recall(m.keep);
        assert TownHall.ringing(m.keep) == -1;
        assert !m.technology.start(m.TheHuman, m.keep, PROSPECTING);
        int x = m.rallyX, y = m.rallyY;
        m.issue(Mission.Command.RALLY,m.keep.x+3,m.keep.y+1,null,false);
        assert x == m.rallyX && y == m.rallyY;
        assert m.technology.cancelUpgrade(m.keep) && !m.technology.cancelUpgrade(m.keep);
        assert m.TheHuman.Gold == gold && m.TheHuman.Wood == wood;
        m.step();
        assert m.training == left-1 && m.hire(Archer);
        assert m.mobilization.call(m.keep);
    }

    public static void main(String[] args) throws Exception {
        lock();
        var stages = new BufferedImage(1680,760,BufferedImage.TYPE_INT_RGB);
        var bells = new BufferedImage(4480,1140,BufferedImage.TYPE_INT_RGB);
        var m = start(80);
        bell(m,bells);
        transition(m,VOIVODESHIP,stages);
        bell(m,bells);
        research(m,place(m,Shop),ENGINEERING);
        transition(m,FORTRESS,stages);
        bell(m,bells);
        ImageIO.write(stages,"png",new File("build/hall-upgrade.png"));
        ImageIO.write(bells,"png",new File("build/hall-bells.png"));
        System.out.println("OK • hall lock, refund, resume, construction, bell on T1–T3, four angles and reload");
    }
}
