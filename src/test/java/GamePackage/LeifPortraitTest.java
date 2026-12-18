package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.Priest;

class LeifPortraitTest {
    private static void pixelGrid(BufferedImage image, int size) {
        assert image.getWidth() == size && image.getHeight() == size;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                assert image.getRGB(x, y) == image.getRGB(x & ~1, y & ~1) : "Portrait grid mismatch";
            }
        }
    }

    public static void main(String[] args) throws Exception {
        var art = new Sprites();
        var m = new Mission(20, 20);
        var e = m.add(Priest, 10, 10);
        var sheet = new BufferedImage(960, 800, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(sheet);
        int[] times = {0, 12, 21, 42, 63, 66};
        for (int i = 0; i < times.length; i++) {
            var icon = art.portrait(Priest, times[i]);
            pixelGrid(icon, 144);
            g.drawImage(icon, 160*i, 0, 160, 160, null);
        }
        assert ContactSheet.hash(art.portrait(Priest, 84)) == ContactSheet.hash(art.portrait(Priest, 0));
        var stages = new HashSet<Integer>();
        for (int stage = 0; stage < 4; stage++) {
            e.HitPoints = Priest.HitPointsMax * (4-stage) / 4;
            int normal = ContactSheet.hash(art.portrait(e, 0));
            stages.add(normal);
            for (int i = 0; i < times.length; i++) {
                var image = art.portrait(e, times[i]);
                pixelGrid(image, 160);
                g.drawImage(image, 160*i, 160*(stage+1), null);
            }
            e.poisonUntil = 8;
            int poison = ContactSheet.hash(art.portrait(e, 0));
            assert poison != normal;
            e.rootUntil = 8;
            assert ContactSheet.hash(art.portrait(e, 0)) != poison;
            e.poisonUntil = e.rootUntil = 0;
            e.protectedUntil = 8;
            assert ContactSheet.hash(art.portrait(e, 0)) != normal;
            e.protectedUntil = 0;
            e.hurtUntil = 8;
            assert ContactSheet.hash(art.portrait(e, 0)) != normal;
            e.hurtUntil = 0;
            assert ContactSheet.hash(art.portrait(e, 0)) == normal;
        }
        assert stages.size() == 4;
        e.HitPoints = Priest.HitPointsMax;
        int idle = ContactSheet.hash(art.portrait(e, 0));
        e.start(GameEntity.Motion.HEAL, 20);
        e.cadre = 10;
        assert ContactSheet.hash(art.portrait(e, 0)) != idle;
        g.dispose();
        ImageIO.write(sheet, "png", new File("build/leif-portrait.png"));
        System.out.println("OK • Leif portrait, four health stages, healing, damage and status overlays");
    }
}
