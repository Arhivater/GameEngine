package GamePackage;

import static GamePackage.GamePrototype.Gesture.*;
import static GamePackage.GameEntity.Motion.WALK;
import static GamePackage.Landscape.TILE;

/** Draw-time gait. The support foot is fixed in world space while the body passes it. */
final class Gait {
    static final int FRAMES = Animation.WALK_SAMPLES;
    record Foot(double along, double lift, boolean planted) {}

    static boolean moving(GameEntity e) {
        return e.motion == WALK && e.duration > 0 && e.movedir >= 0;
    }

    static double progress(GameEntity e, double fraction) {
        if (!moving(e)) return 0;
        return Math.clamp((e.duration - e.cadre + fraction) / e.duration, 0, 1);
    }

    static boolean diagonal(int direction) {
        return (direction & 2) != 0;
    }

    static double distance(int direction) {
        return diagonal(direction) ? TILE * Math.sqrt(2) : TILE;
    }

    static double phase(int frame) {
        return frame / (double)FRAMES + .25;
    }

    static int frame(double progress) {
        return Math.floorMod((int)Math.round(progress * FRAMES), FRAMES);
    }

    static Foot foot(double phase, double distance, double clearance) {
        double p = phase - Math.floor(phase);
        if (p < .5) return new Foot(distance * (.25 - p), 0, true);
        double t = (p - .5) * 2;
        double swing = t * t * (3 - 2 * t);
        return new Foot(distance * (.25 + swing - p), clearance * Math.pow(Math.sin(Math.PI * t),.8), false);
    }

    record Knee(double x,double y) {}

    static Knee knee(double hx,double hy,double ankleX,double ankleY,double direction,double lift) {
        double dx=ankleX-hx,dy=ankleY-hy;
        double reach=Math.max(1,Math.hypot(dx,dy));
        double length=Math.max(12,reach*.515+.7);
        double bend=Math.min(8.5,Math.sqrt(length*length-reach*reach*.25));
        double sign=Math.clamp(direction,-1,1);
        // The knee points forward; screen Y increases towards the soles.
        return new Knee((hx+ankleX)*.5+dy/reach*bend*sign,
                (hy+ankleY)*.5-dx/reach*bend*sign-lift*.12);
    }

    static double ankleRoll(double phase) {
        double p=phase-Math.floor(phase);
        if(p<.10) return -2*(1-p/.10);
        if(p<.38) return 0;
        if(p<.50) return 4.5*(p-.38)/.12;
        return 4.5-6.5*((p-.50)*2);
    }

    static int riseDelta(GameEntity e) {
        Map map = e.location;
        if (!moving(e) || e.origin.air || map.elevation == null || !map.elevation.levelGround(e.x,e.y)) return 0;
        int fromX = e.x - Map.dx[e.movedir], fromY = e.y - Map.dy[e.movedir];
        return map.inside(fromX,fromY) ? 8 * (map.altitude[e.x][e.y] - map.altitude[fromX][fromY]) : 0;
    }

    static double clearance(GamePrototype.Gesture type, boolean loaded) {
        if (type == RIDER) return 7;
        if (loaded) return 4.5;
        if (type == TOOL || type == BOW) return 7;
        return 6;
    }
}
