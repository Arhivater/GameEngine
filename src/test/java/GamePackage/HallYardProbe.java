package GamePackage;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Repeatable orbit of the same hall, with or without the preview flag. */
class HallYardProbe {
    private static BufferedImage render(Mission m, double heading, int clock, boolean caption, boolean gameScale) {
        var image = new BufferedImage(960, 640, BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(image);
        Art.grad(g, 0x243039, 0x192129, 0, 0, 960, 640);
        double scale = gameScale ? .60 : .75;
        var scene = (Graphics2D)g.create();
        scene.translate(480, gameScale ? 430 : 472);
        scene.scale(scale, scale);
        var shadow = (Graphics2D)scene.create();
        Art.oval(shadow, 0x3c14151b, 6, 32, 192, 90);
        shadow.dispose();
        int half = new Camera(m).width(m.keep) / 2;
        TownHall.courtyard(scene, half, heading, clock, Regalia.health(m.keep), m.keep);
        TownHall.placeOnCourtyard(scene, half);
        TownHall.draw(scene, m.keep, heading, -1, clock, SideColors.PLAYERS);
        scene.dispose();
        if (caption) {
            g.setColor(new Color(0x2b353d));
            g.fillRoundRect(27, 24, 242, 98, 12, 12);
            Art.title(g, "Застава Т1", 148, 57, 25, Art.PAPER);
            Art.text(g, HallYard.ENABLED ? "Вариант 2 · шестигранник" : "Действующая модель",
                    148, 83, 15, Art.MUTE, true, false);
            Art.text(g, gameScale ? "Уменьшенный вид" : "Оборот в рендерере игры",
                    148, 105, 13, Art.MUTE, true, false);
        }
        g.dispose();
        return image;
    }

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        int count = Integer.parseInt(args[1]);
        boolean caption = Arrays.asList(args).contains("caption");
        boolean gameScale = Arrays.asList(args).contains("small");
        Mission m = Trials.start(0, 2);
        if (Arrays.asList(args).contains("red")) m.playerLivery = TeamLivery.RED;
        if (Arrays.asList(args).contains("damage")) m.keep.inflictDamage(m.keep.maxHealth() * 3 / 4);
        int x = m.keep.exitX(), y = m.keep.exitY();
        assert m.keep.width() == 6 && m.keep.height() == 6 && m.GameMap.free(x, y);
        if (HallYard.ENABLED && !Boolean.getBoolean("tesil.experimentalHallSteps")) {
            int occupied=0;
            for (int u=-118;u<118;u++) for (int v=-118;v<118;v++)
                if (HexHall.occupies(u+.5,v+.5)) occupied++;
            double share=occupied/(236.*236);
            assert share>.94 : "Too much idle platform: "+share;
            System.out.printf("Hex shell, structural terraces and approach: %.1f%% of the platform plan%n",share*100);
        }
        byte[] before = SaveGame.encode(m);
        Files.createDirectories(out);
        for (int i = 0; i < count; i++) {
            double heading = 2.5 + 16 * i / (double)count;
            int clock = i * 4 / 5;
            ImageIO.write(render(m, heading, clock, caption, gameScale), "png", out.resolve("%03d.png".formatted(i)).toFile());
        }
        assert m.keep.exitX() == x && m.keep.exitY() == y && m.GameMap.free(x, y);
        assert Arrays.equals(before, SaveGame.encode(m)) : "Preview mutated the match";
        System.out.println("OK — " + count + " actual projected frames, 6×6 and exit unchanged, drawing preserved the save bytes");
    }
}
