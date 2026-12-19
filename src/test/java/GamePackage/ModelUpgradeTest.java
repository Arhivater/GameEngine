package GamePackage;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import javax.imageio.ImageIO;

final class ModelUpgradeTest {
    private static BufferedImage hall(Mission mission, double heading, int phase) {
        var image = new BufferedImage(410, 360, BufferedImage.TYPE_INT_ARGB);
        var graphics = Art.brush(image);
        graphics.translate(205, 260);
        TownHall.draw(graphics, mission.keep, heading, phase, 0);
        graphics.dispose();
        return image;
    }

    private static int pixelHash(BufferedImage image) {
        return Arrays.hashCode(image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth()));
    }

    public static void main(String[] args) throws Exception {
        Mission mission = new Mission();
        var guard = mission.TheHuman.PlayerEntity.stream().filter(e -> e.origin == GamePrototype.Guard).findFirst().orElseThrow();
        var iva = mission.TheHuman.PlayerEntity.stream().filter(e -> e.origin == GamePrototype.Scout).findFirst().orElseThrow();
        assert ApprovedGuard.applies(guard);
        assert !ApprovedGuard.applies(iva);
        var approved = new ApprovedGuard();
        var sprites = new Sprites();
        var guardAngles = new HashSet<Integer>();
        var ivaAngles = new HashSet<Integer>();
        var view = new BufferedImage(1040,940,BufferedImage.TYPE_INT_RGB);
        var g = Art.brush(view);
        g.setColor(new Color(0x26323b));
        g.fillRect(0,0,view.getWidth(),view.getHeight());
        for (int angle=0;angle<16;angle++) {
            mission.cameraTurn = angle;
            var camera = new Camera(mission);
            var gold = approved.sprite(guard,camera);
            var scout = sprites.sprite(iva,0,camera);
            assert !HumanAnimationTest.border(gold) && !HumanAnimationTest.border(scout);
            guardAngles.add(pixelHash(gold));
            ivaAngles.add(pixelHash(scout));
            if (angle % 4 == 0) {
                int x = 130+(angle/4)*260;
                drawUnit(g,gold,x,250,ApprovedGuard.ANCHOR_X,ApprovedGuard.ANCHOR_Y);
                drawUnit(g,scout,x,490,Sprites.FOOT_X,Sprites.FOOT_Y);
                g.drawImage(hall(mission,angle+1,-1),x-122,660,x+122,925,60,78,350,346,null);
            }
        }
        assert guardAngles.size()==16 && ivaAngles.size()==16;
        int front = pixelHash(hall(mission,4,-1));
        assert front != pixelHash(hall(mission,4,1)) : "Front doorway does not open";
        for (int angle = 33; angle < 64; angle++) {
            double heading = angle / 4.0;
            assert pixelHash(hall(mission,heading,-1)) == pixelHash(hall(mission,heading,1))
                    : "Duplicate rear door at " + heading;
        }
        g.setColor(Color.WHITE);
        g.setFont(new java.awt.Font("SansSerif",java.awt.Font.BOLD,24));
        g.drawString("Страж Т1",35,42);
        g.drawString("Ива",35,322);
        g.drawString("Застава Т1 · объёмный вход",35,614);
        g.dispose();
        Path out = Path.of("build","model-upgrade.png");
        Files.createDirectories(out.getParent());
        ImageIO.write(view,"png",out.toFile());
        System.out.println("Crossing Guard and Iva: 16 unique live angles. T1: front doorway opens; rear unaffected.");
    }

    private static void drawUnit(Graphics2D g, BufferedImage image, int x, int y, int ax, int ay) {
        var part = (Graphics2D)g.create();
        part.translate(x,y);
        part.scale(2,2/Game.PITCH);
        part.drawImage(image,-ax,-ay,null);
        part.dispose();
    }
}
