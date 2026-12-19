package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.Scenario.Key.*;

final class RemainsArtTest {
    private static BufferedImage render(Mission m, GamePrototype type, int d) {
        m.cameraTurn = d;
        boolean worker = WorkerRemains.applies(type);
        var image = new BufferedImage(worker ? WorkerArt.WIDTH : 136, worker ? WorkerArt.HEIGHT : 128,
                BufferedImage.TYPE_INT_ARGB);
        var g = Art.brush(image);
        g.translate(worker ? WorkerArt.ANCHOR_X : Sprites.FOOT_X,
                worker ? WorkerArt.ANCHOR_Y : Sprites.FOOT_Y);
        g.scale(1, Game.PITCH);
        g.translate(0, -19);
        g.rotate(d * Math.PI / 8);
        g.translate(-26*60-30, -39*60-30);
        m.aftermath.draw(g, m, 0);
        g.dispose();
        return image;
    }

    private static void review(GamePrototype type) throws Exception {
        Mission m = AcceptanceTest.site();
        var e = m.add(type, 26, 39);
        m.world.survey();
        e.shownFacing = e.facing = 0;
        e.inflictDamage(9999);
        assert m.aftermath.items.size() == 1;
        int body = m.rules.get(BODY)*Mission.SECOND;
        int ttl = body + m.rules.get(BONES)*Mission.SECOND;
        int[] ages = {0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,body-1,body,ttl-1};
        int width = WorkerRemains.applies(type) ? WorkerArt.WIDTH : 136;
        int height = WorkerRemains.applies(type) ? WorkerArt.HEIGHT : 128;
        var sheet = new BufferedImage(width*ages.length,height*16,BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(sheet);
        int[][] settled = new int[16][];
        var blank = new int[width*height];
        for (int i = 0; i < ages.length; i++) {
            m.tick = ages[i];
            m.aftermath.step(m);
            Mission before = m;
            if (m.tick == 8 || m.tick == body || m.tick == ttl - 1) {
                m = MissionTest.resume(m);
            }
            for (int d = 0; d < 16; d++) {
                var image = render(m,type,d);
                assert !HumanAnimationTest.border(image) : type.id() + " edge " + d;
                var pixels = KingdomTest.pixels(image);
                assert !Arrays.equals(blank, pixels);
                if (before != m) {
                    assert Arrays.equals(pixels, KingdomTest.pixels(render(before,type,d))) : "changed on reload";
                }
                if (m.tick == 16) {
                    settled[d] = pixels;
                } else if (m.tick > 16 && (type == Trebuchet || m.tick < body)) {
                    assert Arrays.equals(settled[d], pixels) : type.id() + " drift " + d;
                }
                Art.box(g, (d+i)%2 == 0 ? 0x32424a : 0x403739, i*width,d*height,width,height);
                g.drawImage(image,i*width,d*height,null);
            }
        }
        g.dispose();
        File dir = new File("build/mobile");
        dir.mkdirs();
        ImageIO.write(sheet,"png",new File(dir,type.id()+"-FALL.png"));
        m.tick = ttl;
        m.aftermath.step(m);
        assert m.aftermath.items.isEmpty();
        assert Arrays.equals(blank, KingdomTest.pixels(render(m,type,0)));
        System.out.println(type.id() + " fall, contact, reload and removal OK");
    }

    public static void main(String[] args) throws Exception {
        for (var type : Types) {
            if (type.Alignment == Race.Human && type.ticksToMove > 0) {
                review(type);
            }
        }
    }
}
