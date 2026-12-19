package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

final class MobileArtTest {
    private static void review(File folder, GameEntity e, GameEntity.Motion motion) throws Exception {
        Mission m = e.location.world.m;
        var type = e.origin;
        int n = motion == WALK && !type.air ? Animation.WALK_SAMPLES : Animation.POSES;
        Sprites art = new Sprites();
        int height = type == Rider ? 128 : 108;
        var sheet = new BufferedImage(n * 136, 16 * height, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(sheet);
        int repeated = 0;
        int border = 0;
        var angles = new java.util.ArrayList<HashSet<IntBuffer>>();
        for (int i = 0; i < n; i++) {
            angles.add(new HashSet<>());
        }
        for (int d = 0; d < Animation.DIRECTIONS; d++) {
            var poses = new HashSet<IntBuffer>();
            e.shownFacing = e.facing = 0;
            e.start(motion, n);
            e.movedir = Integer.getInteger("art.move", 0);
            e.quietSince = -1;
            m.cameraTurn = d;
            for (int i = 0; i < n; i++) {
                m.tick = type.air ? 4 * Math.floorMod(i - e.id, 16)
                        : 5 * Math.floorMod(i - IdleAct.pose(e, 0).breath(), 16);
                e.cadre = n - i;
                e.walkFrame = i;
                var image = art.sprite(e, 0, new Camera(m));
                if (HumanAnimationTest.border(image)) {
                    border++;
                }
                IntBuffer pixels = IntBuffer.wrap(((java.awt.image.DataBufferInt) image.getRaster().getDataBuffer()).getData());
                if (!poses.add(pixels)) {
                    System.out.println("Repeat at " + d + " frame " + i);
                    repeated++;
                }
                angles.get(i).add(pixels);
                Art.box(g, (d + i) % 2 == 0 ? 0x32424a : 0x403739, i * 136, d * height, 136, height);
                g.drawImage(image, i * 136, d * height, null);
            }
        }
        g.dispose();
        String id = type.id() + "-" + motion;
        ImageIO.write(sheet, "png", new File(folder, id + ".png"));
        int views = angles.stream().mapToInt(HashSet::size).min().orElseThrow();
        System.out.printf("%s %d repeats %d clipped %d views %d%n", id, n, repeated, border, views);
        assert border == 0 && views == Animation.DIRECTIONS : id;
        assert repeated == 0 : id;
    }

    public static void main(String[] args) throws Exception {
        var folder = new File(System.getProperty("art.dir", "build/mobile"));
        folder.mkdirs();
        Mission m = new Mission(20, 20);
        for (var type : Types) {
            if (type.ticksToMove == 0 || args.length > 0 && !Arrays.asList(args).contains(type.id())) {
                continue;
            }
            var e = new GameEntity(type, m.GameMap, m.TheHuman, 8, 8, 0, true);
            e.id = 42;
            for (var motion : GameEntity.Motion.values()) {
                if (motion == WORK && !e.worker() || motion == ATTACK && type.damage == 0
                        || motion == HEAL && !type.canHeal() && type != Warden) {
                    continue;
                }
                review(folder, e, motion);
            }
        }
    }
}
