package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

class HumanAnimationTest {
    private static boolean border(BufferedImage image) {
        int w = image.getWidth(), h = image.getHeight();
        for (int x = 0; x < w; x++) {
            if ((image.getRGB(x, 0) | image.getRGB(x, h-1)) != 0) return true;
        }
        for (int y = 0; y < h; y++) {
            if ((image.getRGB(0, y) | image.getRGB(w-1, y)) != 0) return true;
        }
        return false;
    }

    private static int check(GameEntity e, GameEntity.Motion motion, File output) throws Exception {
        var art = new Sprites();
        var sheet = new BufferedImage(16 * 136, 16 * 108, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(sheet);
        int repeated = 0, clipped = 0;
        var angles = new java.util.ArrayList<HashSet<Integer>>();
        for (int f = 0; f < Animation.POSES; f++) angles.add(new HashSet<>());
        for (int d = 0; d < Animation.DIRECTIONS; d++) {
            var poses = new HashSet<Integer>();
            e.shownFacing = e.facing = d;
            e.start(motion, Animation.POSES);
            e.movedir = d / 2;
            e.quietSince = -1;
            for (int f = 0; f < Animation.POSES; f++) {
                e.cadre = Animation.POSES - f;
                e.location.world.m.tick = f * 5;
                var image = art.sprite(e, 0, null);
                if (border(image)) clipped++;
                if (!poses.add(ContactSheet.hash(image))) repeated++;
                angles.get(f).add(ContactSheet.hash(image));
                Art.box(g, (d+f)%2 == 0 ? 0x29343b : 0x403739, f*136, d*108, 136, 108);
                g.drawImage(image, f*136, d*108, null);
            }
        }
        g.dispose();
        String id = e.origin.id() + "-" + motion;
        ImageIO.write(sheet, "png", new File(output, id + ".png"));
        int distinct = angles.stream().mapToInt(HashSet::size).min().orElseThrow();
        if (repeated + clipped > 0 || distinct != Animation.DIRECTIONS) {
            System.out.printf("%s repeats %d, clipped %d, angles %d%n", id, repeated, clipped, distinct);
            return 1;
        }
        return 0;
    }

    public static void main(String[] args) throws Exception {
        Mission m = new Mission(20, 20);
        File output = new File("build/human-motion");
        output.mkdirs();
        int failures = 0, count = 0;
        for (var type : Types) {
            if (type.Alignment != Race.Human || type.ticksToMove == 0) continue;
            var e = new GameEntity(type, m.GameMap, m.TheHuman, 8, 8, 0, true);
            e.id = 42;
            for (var motion : GameEntity.Motion.values()) {
                if (motion == WORK && !e.worker() || motion == ATTACK && type.damage == 0
                        || motion == HEAL && !type.canHeal() && type != Warden) continue;
                failures += check(e, motion, output);
                count++;
            }
        }
        assert failures == 0 : failures + " clips failed";
        System.out.println("OK • " + count + " human clips × 16 angles × 16 poses");
    }
}
