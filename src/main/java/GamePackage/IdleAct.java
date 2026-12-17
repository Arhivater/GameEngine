package GamePackage;

import static GamePackage.GameEntity.Motion.IDLE;

final class IdleAct {
    static final int STEPS = Animation.POSES;
    static final int LENGTH = Mission.SECOND * 2;
    record Pose(int breath, int gesture, int stage) {}

    static boolean free(GameEntity e) {
        return e.location.world != null && e.mobile() && e.motion == IDLE && e.workTime == 0 &&
                (e.order == null || e.order.command() == Mission.Command.HOLD) && e.hurtUntil <= e.location.world.m.tick;
    }

    static Pose pose(GameEntity e, int tick) {
        int seed = e.id * 713 + 331;
        int breath = Math.floorMod(tick/5+seed,Animation.POSES);
        if (e.quietSince < 0 || !free(e)) return new Pose(breath, 0, 0);

        int first = Mission.SECOND * (12 + Math.floorMod(seed, 17));
        int period = Mission.SECOND * (22 + Math.floorMod(seed / 7, 17));
        int age = tick - e.quietSince - first;
        if (age < 0 || age % period >= LENGTH) return new Pose(breath, 0, 0);
        int gesture = 1 + ((seed ^ (age / period)) & 1);
        int stage = (age % period) * STEPS / (LENGTH - 1);
        return new Pose(breath, gesture, stage);
    }

    static double envelope(int stage) {
        double rise = Math.min(1, Math.min(stage, STEPS - 1 - stage) / 4.);
        return rise * rise * (3 - 2 * rise);
    }
}
