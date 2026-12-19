package GamePackage;

import java.util.HashSet;

import static GamePackage.WorkerArt.Layer.EQUIPPED;
import static GamePackage.WorkerArt.Layer.SKELETON;
import static GamePackage.WorkerPose.Action.IDLE;
import static GamePackage.WorkerPose.Prop.NONE;

final class WorkerFaceTest {
    private static void socketVisibility() {
        for (int angle = 0; angle < 16; angle++) {
            double yaw = (angle - 4) * Math.PI / 8;
            double front = Math.cos(yaw);
            double side = Math.sin(yaw);
            int eyes = (WorkerArt.eyeVisible(front, side) ? 1 : 0)
                    + (WorkerArt.eyeVisible(front, -side) ? 1 : 0);
            int obliqueness = Math.abs(angle - 4);
            int expected = obliqueness <= 1 ? 2 : obliqueness <= 4 ? 1 : 0;
            assert eyes == expected : "Angle " + (angle + 1) + ": " + eyes + " expected " + expected;
        }
    }

    private static int pupils(java.awt.image.BufferedImage image) {
        int count = 0;
        int color = 0xff000000 | WorkerArt.MAP_FOREMAN_PUPIL;
        for (int y=0;y<image.getHeight();y++) {
            for (int x=0;x<image.getWidth();x++) {
                if (image.getRGB(x,y) == color) count++;
            }
        }
        return count;
    }

    private static int pupilRows(java.awt.image.BufferedImage image) {
        int rows = 0;
        int color = 0xff000000 | WorkerArt.MAP_FOREMAN_PUPIL;
        for (int y=0;y<image.getHeight();y++) {
            for (int x=0;x<image.getWidth();x++) {
                if (image.getRGB(x,y) == color) {
                    rows++;
                    break;
                }
            }
        }
        return rows;
    }

    private static void foremanAtGameScale() {
        var mission = new Mission();
        var actor = MissionTest.find(mission.TheHuman, GamePrototype.Worker);
        int identity = WorkerVisual.identity(actor.id);
        int[] visible = {1,1,1,2,2,2,1,1,1,0,0,0,0,0,0,0};
        var idle = new WorkerPose(IDLE, .14, 60, false);
        for (int angle=0;angle<16;angle++) {
            var capped = WorkerArt.render(idle, angle, EQUIPPED, NONE, TeamLivery.BLUE, identity, 0, false);
            var bare = WorkerArt.render(idle, angle, WorkerArt.Layer.BODY, NONE, TeamLivery.BLUE, identity, 0, false);
            assert pupils(capped) == visible[angle] : "native eyes " + angle;
            assert pupils(capped) == pupils(bare) : "cap covers an eye: " + angle;
            assert pupilRows(capped) <= 1 : "misaligned eyes in pose " + angle;
            for (var action : new WorkerPose.Action[]{IDLE, WorkerPose.Action.BUILD, WorkerPose.Action.MINE, WorkerPose.Action.CHOP, WorkerPose.Action.DIG}) {
                for (int p=0;p<16;p++) {
                    var pose = new WorkerPose(action, p/16., 0, false);
                    var frame = WorkerArt.render(pose, angle, EQUIPPED, NONE, TeamLivery.BLUE, identity, 0, false);
                    assert pupils(frame) <= 2 : "extra pupil " + action + " " + angle + "/" + p;
                    assert pupilRows(frame) <= 1 : "misaligned eyes " + action + " " + angle + "/" + p;
                }
            }
        }
    }

    private static void profileContinuityAndNeck() {
        var mission = new Mission();
        int id = WorkerVisual.identity(MissionTest.find(mission.TheHuman, GamePrototype.Worker).id);
        for (int angle : new int[]{0,8}) {
            for (int phase=0;phase<16;phase++) {
                var pose = new WorkerPose(IDLE, phase/16., 0, false);
                var frame = WorkerArt.render(pose, angle, EQUIPPED, NONE, TeamLivery.BLUE, id, 0, false);
                // Nose, cheek and lower jaw are a single contiguous head profile.
                for (int y=52;y<=58;y++) {
                    int left=111, right=83;
                    for (int x=83;x<111;x++) {
                        if (frame.getRGB(x,y) >>> 24 != 0) {
                            left=Math.min(left,x);
                            right=Math.max(right,x);
                        }
                    }
                    assert right-left >= 7;
                    for (int x=left;x<=right;x++) {
                        assert frame.getRGB(x,y) >>> 24 != 0 : "profile gap " + angle + "/" + phase + " at " + x + "," + y;
                    }
                }
            }
        }
        // The small sprite must show neck skin across the former dark jaw seam,
        // from the reported rear-quarter view, its mate and the opposite angle.
        var idle = new WorkerPose(IDLE, 5/16., 0, false);
        for (int angle : new int[]{9,15,1}) {
            var frame = WorkerArt.render(idle, angle, EQUIPPED, NONE, TeamLivery.BLUE, id, 0, false);
            int visible = 0;
            for (int x=94;x<=102;x++) {
                int rgb=frame.getRGB(x,58);
                if (rgb == 0xffad6c38 || rgb == 0xffbb7a46) visible++;
            }
            assert visible > 0 : "black jaw seam cut neck " + (angle+1);
        }
        var card = WorkerArt.portrait(id, 0, false, TeamLivery.BLUE, 0);
        // Lit throat and shaded side must both read above the collar.
        assert card.getRGB(82,98) != card.getRGB(91,101) : "flat portrait neck";
        assert card.getRGB(88,101) != card.getRGB(88,113) : "no break between skin and collar";
        // The middle of the approved face must meet warm neck pixels, not a cut-out border.
        for (int x=82;x<=94;x++) {
            for (int y=90;y<=91;y++) {
                assert ((card.getRGB(x,y) >>> 16) & 255) > 105 : "portrait head floats above neck";
            }
        }
    }

    private static void facesOnMapAndInPortrait() {
        var mission = new Mission();
        var actor = MissionTest.find(mission.TheHuman, GamePrototype.Worker);
        var sprites = new Sprites();
        var pose = new WorkerPose(IDLE, 0, 60, false);
        var portraits = new HashSet<Integer>();
        var previews = new HashSet<Integer>();
        var directions = new HashSet<Integer>();
        for (int i = 0; i < 13; i++) {
            int id = 13 * 47 + i;
            portraits.add(ContactSheet.hash(WorkerArt.portrait(id, 0, false, TeamLivery.BLUE, 0)));
            previews.add(ContactSheet.hash(WorkerArt.render(pose, 4, EQUIPPED, NONE, TeamLivery.BLUE, id, 0, false)));
        }
        assert portraits.size() == 13 && previews.size() == 13 : "Lost an identity variant";
        for (int i = 0; i < 16; i++) {
            mission.cameraTurn = i;
            var camera = new Camera(mission);
            var frame = WorkerVisual.sample(actor, camera, SideColors.PLAYERS);
            directions.add(frame.facing());
            assert ContactSheet.hash(sprites.sprite(actor, 0, camera, SideColors.PLAYERS))
                    == ContactSheet.hash(frame.render()) : "Map uses a different worker render";
            var a = WorkerArt.render(pose, i, SKELETON, NONE, TeamLivery.BLUE, 13 * 47, 0, false);
            var b = WorkerArt.render(pose, i, SKELETON, NONE, TeamLivery.BLUE, 13 * 47 + 12, 0, false);
            assert ContactSheet.hash(a) == ContactSheet.hash(b) : "Live facial hair on skull";
        }
        assert directions.size() == 16;
        int identity = WorkerVisual.identity(actor.id);
        int wounds = WorkerVisual.damage(actor);
        assert ContactSheet.hash(sprites.portrait(actor, 0, SideColors.PLAYERS))
                == ContactSheet.hash(WorkerArt.portrait(identity, wounds, false, TeamLivery.BLUE, 0));
    }

    private static void portraitPupilsStayInEyes() {
        var mission = new Mission();
        int id = WorkerVisual.identity(MissionTest.find(mission.TheHuman, GamePrototype.Worker).id);
        int white = 0xff000000 | WorkerArt.PORTRAIT_FOREMAN_SCLERA;
        int pupil = 0xff000000 | WorkerArt.PORTRAIT_FOREMAN_PUPIL;
        for (int phase=0;phase<16;phase++) {
            var card = WorkerArt.portrait(id,0, false, TeamLivery.BLUE,phase);
            int dots = 0;
            for (int y=50;y<71;y++) {
                for (int x=61;x<119;x++) {
                    if (card.getRGB(x,y) != pupil) continue;
                    dots++;
                    boolean hasWhite = false;
                    for (int dy=-4;dy<=4;dy++) {
                        for (int dx=-5;dx<=5;dx++) {
                            hasWhite |= card.getRGB(x+dx,y+dy) == white;
                        }
                    }
                    assert hasWhite : "pupil outside the eye: " + phase + " at " + x + "," + y;
                }
            }
            assert dots >= 8 : "the lids swallowed the pupils: " + phase;
        }
    }

    public static void main(String[] args) {
        socketVisibility();
        foremanAtGameScale();
        profileContinuityAndNeck();
        facesOnMapAndInPortrait();
        portraitPupilsStayInEyes();
        System.out.println("OK • worker face: profile occlusion, 13 identities, map and portrait routes");
    }
}
