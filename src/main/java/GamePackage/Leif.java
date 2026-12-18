package GamePackage;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import static GamePackage.Art.*;

final class Leif {
    // The staff and the open palm lead at different times. Both return to rest
    // over the last half of the spell, without reversing the wind-up.
    record Pose(double gripX, double gripY, double tipX, double tipY, double palmX, double palmY,
                double lean, double lift, double charge) {}

    static Pose pose(int frame, double fx, double fy, boolean self) {
        double t = Animation.actionPhase(frame);
        double pulse = Math.sin(Math.PI * t);
        double sweep = Math.sin(2 * Math.PI * t) * pulse;
        double reach = pulse * pulse;
        if (self) {
            // Keep the staff upright and bring the free hand back to the sternum.
            double gx = fx * (3 + 3 * sweep) - fy * (12 + 3 * reach);
            double gy = -21 + fy * 1.5 + fx * 5 - 10 * pulse - 4 * sweep;
            double tilt = 2 - 6 * sweep;
            return new Pose(gx, gy, gx + fx * tilt, gy - Math.sqrt(580 - tilt * tilt) + fy * tilt * .52,
                    fx * (3 + 4 * reach) + fy * (12 - 11 * reach),
                    -21 + fy * 1.5 - fx * 5 * (1 - reach) - 6 * pulse - 3 * sweep,
                    -fx * 1.5 * reach, 2 * sweep - 2 * reach, pulse);
        }
        double grip = 3 + 7 * reach - 5 * sweep;
        double palm = 3 + 13 * reach + 4 * sweep;
        double gx = fx * grip - fy * (12 + 5 * sweep);
        double gy = -21 + fy * grip * .52 + fx * 5 - 9 * pulse - 5 * sweep;
        double tilt = 2 + 10 * reach - 8 * sweep;
        double tx = gx + fx * tilt - fy * 3 * pulse;
        double ty = gy - Math.sqrt(580 - tilt * tilt) + fy * tilt * .52;
        return new Pose(gx, gy, tx, ty, fx * palm + fy * (12 + 8 * reach),
                -21 + fy * palm * .52 - fx * 5 - 14 * pulse + 4 * sweep,
                fx * (3 * reach - 3 * sweep), 2 * sweep - 1.5 * reach, pulse);
    }

    static void draw(Graphics2D map, Mission m, Camera camera, GameEntity caster) {
        GameEntity target = caster.patient;
        if (target == null || !target.alive() || target.location != caster.location
                || caster.cadre > caster.duration / 2 || !m.world.visible(caster) || !m.world.visible(target)) {
            return;
        }
        double elapsed = 2 * Animation.actionPhase(camera.actionPose(caster)) - 1;
        int x = camera.unitX(target), y = camera.unitY(target);
        Graphics2D g = camera.upright(map, x, y);
        g.translate(x, y + 19 - camera.unitRise(target) - (target.origin.air ? 54 : 0));
        g.scale(1, 1 / Game.PITCH);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setComposite(AlphaComposite.SrcOver.derive((float)(1 - elapsed)));
        light(g, 0x645bebb0, 0, -27, 19);
        double height = -30 - 12 * elapsed;
        line(g, 0xe7acf9bf, 2.4, -4, height, 4, height);
        line(g, 0xe7acf9bf, 2.4, 0, height - 4, 0, height + 4);
        g.dispose();
    }
}
