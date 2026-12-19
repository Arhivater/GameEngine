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

    public static void main(String[] args) {
        socketVisibility();
        facesOnMapAndInPortrait();
        System.out.println("OK • worker face: profile occlusion, 13 identities, map and portrait routes");
    }
}
