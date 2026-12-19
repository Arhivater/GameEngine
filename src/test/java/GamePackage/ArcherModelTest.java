package GamePackage;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.HashSet;
import javax.imageio.ImageIO;
import static GamePackage.ArcherArt.Stage.*;
import static GamePackage.ArcherPose.*;

// Standalone base pose. Never replace a live unit for just one state.
final class ArcherModelTest {
    private static void length(Point a, Point b, double expected) {
        assert Math.abs(a.sub(b).length()-expected) < 1e-8;
    }

    private static void anatomy(ArcherPose pose) {
        length(pose.waist,pose.chest,14.35);
        for (Leg leg : new Leg[]{pose.leftLeg,pose.rightLeg}) {
            length(leg.hip(),leg.knee(),LEG);
            length(leg.knee(),leg.ankle(),LEG);
            assert leg.toe().up() == leg.ankle().up();
        }
        for (Arm arm : new Arm[]{pose.left,pose.right}) {
            length(arm.shoulder(),arm.elbow(),ARM);
            length(arm.elbow(),arm.hand(),ARM);
        }
        assert pose.left.hand().side() > 0 && pose.right.hand().side() < 0;
        assert pose.quiver.side() < 0 && pose.quiver.up() > pose.right.shoulder().up();
        assert Math.abs(pose.bowAxis.dot(pose.bowFront)) < 1e-8;
        assert pose.left.hand().sub(pose.bowAxis.scale(24)).sub(pose.bowFront.scale(6.7)).up() > 0;
    }

    private static void fabric(BufferedImage blue, BufferedImage other) {
        int changes = 0;
        for (int y = 0; y < blue.getHeight(); y++) {
            for (int x = 0; x < blue.getWidth(); x++) {
                int a = blue.getRGB(x,y);
                int b = other.getRGB(x,y);
                if (a != b) {
                    assert (a >>> 24) == 255 && (b >>> 24) == 255;
                    assert (a & 255) > (a >> 16 & 255);
                    changes++;
                }
            }
        }
        assert changes > 50;
    }

    public static void main(String[] args) throws Exception {
        var dir = new File("build/archer-model");
        dir.mkdirs();
        var mission = AcceptanceTest.site();
        var actor = mission.add(GamePrototype.Archer,22,39);
        var pose = new ArcherPose();
        anatomy(pose);
        for (var stage : ArcherArt.Stage.values()) {
            var views = new HashSet<IntBuffer>();
            var sheet = new BufferedImage(136,108*Animation.DIRECTIONS,BufferedImage.TYPE_INT_ARGB);
            var g = sheet.createGraphics();
            actor.shownFacing = 0;
            for (int d = 0; d < Animation.DIRECTIONS; d++) {
                mission.cameraTurn = d;
                int angle = new Camera(mission).unitFacing(actor);
                var art = new ArcherArt(angle,pose,SideColors.PLAYERS.inWorld(mission,actor.owner));
                var sprite = art.render(stage);
                assert !HumanAnimationTest.border(sprite);
                assert views.add(IntBuffer.wrap(KingdomTest.pixels(sprite))) : stage + " " + d;
                g.drawImage(sprite,0,108*d,null);
                if (stage == EQUIPPED) {
                    for (var color : TeamLivery.values()) {
                        if (color != TeamLivery.BLUE) {
                            fabric(sprite,new ArcherArt(angle,pose,color).render(stage));
                        }
                    }
                    assert !Arrays.equals(KingdomTest.pixels(sprite),KingdomTest.pixels(art.render(CLOTHES)));
                }
            }
            g.dispose();
            mission.cameraTurn = 0;
            for (int d = 0; d < Animation.DIRECTIONS; d++) {
                actor.shownFacing = d;
                var sprite = new ArcherArt(new Camera(mission).unitFacing(actor),pose,TeamLivery.BLUE).render(stage);
                int[] byCamera = sheet.getRGB(0,d*108,136,108,null,0,136);
                assert Arrays.equals(byCamera,KingdomTest.pixels(sprite));
            }
            ImageIO.write(sheet,"png",new File(dir,stage+".png"));
            System.out.println("Archer " + stage + " verified in " + views.size() + " views");
        }
    }
}
