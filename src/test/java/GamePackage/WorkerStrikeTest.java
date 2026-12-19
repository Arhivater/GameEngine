package GamePackage;

import static GamePackage.GamePrototype.Worker;
import static GamePackage.WorkerPose.*;

final class WorkerStrikeTest {
    private static WorkerPose pose(Action action, double phase) {
        return new WorkerPose(action, phase, 0, false);
    }

    private static Point bit(WorkerPose pose, Prop prop) {
        Point axis = pose.gripAxis;
        Point tip = pose.right.hand().add(axis.scale(prop == Prop.HAMMER ? 12.35 : 16.9));
        if (prop == Prop.PICK) {
            return tip.sub(pose.workToolSide().scale(6.6)).sub(axis.scale(3.21));
        }
        if (prop == Prop.AXE) {
            return tip.add(pose.workToolSide().scale(5.34));
        }
        return tip;
    }

    private static void strikeRig() {
        for (Action action : new Action[]{Action.BUILD, Action.REPAIR, Action.RESTORE, Action.CHOP, Action.MINE, Action.DIG}) {
            Prop prop = WorkerModelTest.item(action);
            var first = pose(action, 0);
            var last = pose(action, 1);
            assert bit(first, prop).sub(bit(last, prop)).length() < 1e-8 : action;
            Point previous = bit(first, prop);
            for (int i = 0; i <= 192; i++) {
                var frame = pose(action, i / 192.);
                var weapon = bit(frame, prop);
                assert Math.abs(frame.gripAxis.dot(frame.workToolSide())) < 1e-9 : action;
                assert weapon.sub(previous).length() < 6 : "tool snapped " + action + " @" + i;
                assert frame.leftLeg.ankle().equals(first.leftLeg.ankle()) : "left foot slid " + action;
                assert frame.rightLeg.ankle().equals(first.rightLeg.ankle()) : "right foot slid " + action;
                if (prop != Prop.HAMMER) {
                    var grip = frame.left.hand().sub(frame.right.hand());
                    assert grip.sub(frame.gripAxis.scale(5.2)).length() < 1e-3 : "off-hand left tool " + action + " @" + i;
                    Point upper = frame.left.elbow().sub(frame.left.shoulder());
                    Point fore = frame.left.hand().sub(frame.left.elbow());
                    assert upper.dot(frame.forward) > .5 : "support elbow cut through ribs " + action + " @" + i;
                    assert Math.abs(upper.length()-UPPER) < 1e-8 && Math.abs(fore.length()-FORE) < 1e-8 : action;
                }
                previous = weapon;
            }
        }
        double raise = bit(pose(Action.BUILD,.31), Prop.HAMMER).up() - bit(pose(Action.BUILD,.50), Prop.HAMMER).up();
        double tap = bit(pose(Action.REPAIR,.31), Prop.HAMMER).up() - bit(pose(Action.REPAIR,.50), Prop.HAMMER).up();
        assert raise > tap + 7 : "construction and repair have the same silhouette";
        Point chop = bit(pose(Action.CHOP, .50), Prop.AXE);
        Point mine = bit(pose(Action.MINE, .50), Prop.PICK);
        Point dig = bit(pose(Action.DIG, .50), Prop.PICK);
        assert chop.up() > mine.up() + 16 : "axe stroke ended at rock height";
        assert dig.up() > 2 && dig.up() < 10 : "pick misses the digging face";
        assert mine.forward() > 12 && chop.forward() > 20 : "impact went through worker";
    }

    private static void repairContact() {
        Mission mission = new Mission();
        var actor = MissionTest.find(mission.TheHuman, Worker);
        var hall = mission.keep;
        hall.HitPoints -= 55;
        mission.select(actor);
        mission.order(hall.x, hall.y, hall);
        int hit = 0;
        for (int i = 0; i < 145 && hit < 2; i++) {
            int before = hall.HitPoints;
            mission.step();
            if (hall.HitPoints != before) {
                var frame = WorkerVisual.sample(actor, new Camera(mission), SideColors.PLAYERS);
                assert hall.HitPoints - before == Repair.AMOUNT;
                assert frame.action() == Action.REPAIR && frame.prop() == Prop.HAMMER && frame.frame() == 8 : frame;
                hit++;
            }
        }
        assert hit == 2 : "no live repair impacts";
    }

    public static void main(String[] args) {
        strikeRig();
        repairContact();
        System.out.println("OK • worker strikes: fixed feet and grip, different contact heights, live hammer impact");
    }
}
