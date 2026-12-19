package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;

/** The accepted T1 Guard, rendered in the normal scene at the normal world anchor. */
final class ApprovedGuard {
    static final int ANCHOR_X = 102;
    static final int ANCHOR_Y = 105;
    private static final int CACHE_LIMIT = 512;
    private static final double PITCH = Game.PITCH * 162.0 / 135.0;

    private record Pose(int facing, FootmanPose.Clip clip, int frame, int wounds, boolean diagonal) {}

    private final LinkedHashMap<Pose, BufferedImage> cache = new LinkedHashMap<>(128, 0.75f, true);

    static boolean applies(GameEntity entity) {
        return entity.origin == GamePrototype.Guard && entity.location.world != null
                && entity.owner == entity.location.world.m.TheHuman && Kingdom.human(entity);
    }

    BufferedImage sprite(GameEntity entity, Camera camera) {
        int now = entity.location.world.m.tick;
        double fraction = camera.tickFraction();
        FootmanPose.Clip clip;
        int frame;
        if (Gait.moving(entity)) {
            clip = FootmanPose.Clip.RUN;
            frame = Gait.frame(Gait.progress(entity, fraction));
        } else if (entity.motion == GameEntity.Motion.ATTACK) {
            clip = FootmanPose.Clip.ATTACK;
            frame = Animation.actionPose(entity, fraction);
        } else if (entity.hurtUntil > now) {
            clip = FootmanPose.Clip.HURT;
            frame = Math.clamp((int) (2 * (8 - entity.hurtUntil + now + fraction)), 0, 15);
        } else {
            clip = FootmanPose.Clip.IDLE;
            frame = IdleAct.pose(entity, now).breath();
        }
        boolean diagonal = clip == FootmanPose.Clip.RUN && Gait.diagonal(entity.movedir * 2);
        var key = new Pose(camera.unitFacing(entity), clip, frame, Regalia.health(entity), diagonal);
        var sprite = cache.get(key);
        if (sprite != null) {
            return sprite;
        }
        var pose = new FootmanPose(clip, frame, key.wounds(), Gait.distance(diagonal ? 2 : 0) / 1.5);
        var raw = new FootmanPrototype(pose, key.facing(), PITCH).draw(FootmanPrototype.Kit.FULL);
        sprite = new BufferedImage(raw.getWidth(), 135, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = Art.brush(sprite);
        g.drawImage(raw, 0, 0, sprite.getWidth(), sprite.getHeight(), null);
        g.dispose();
        if (cache.size() >= CACHE_LIMIT) {
            cache.pollFirstEntry();
        }
        cache.put(key, sprite);
        return sprite;
    }
}
