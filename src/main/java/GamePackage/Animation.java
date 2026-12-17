package GamePackage;

/** The shared sprite contract: sixteen poses per heading, with extra walk samples for ground contact. */
final class Animation {
    static final int DIRECTIONS = 16;
    static final int POSES = 16;
    static final int WALK_SAMPLES = POSES * 3;

    static int actionPose(GameEntity e, double tickFraction) {
        if(e.duration <= 0) return 0;
        double progress = (e.duration-e.cadre+tickFraction)/e.duration;
        return Math.clamp((int)(progress*POSES),0,POSES-1);
    }

    static double actionPhase(int pose) {
        return pose/(double)POSES;
    }
}
