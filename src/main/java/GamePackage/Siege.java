package GamePackage;

import java.awt.Graphics2D;
import static GamePackage.Art.*;

/** The wheel axles, timber frame and sling share the same ground projection. */
final class Siege {
    private static void beam(Graphics2D g, double x, double y, double u, double v) {
        line(g, INK, 7, x, y, u, v);
        line(g, 0x965132, 4, x, y, u, v);
        line(g, 0xe9a253, 1.6, x, y-1, u, v-1);
    }

    private static void wheel(Graphics2D g, double x, double y, double fx, double fy, double rotation) {
        oval(g, INK, x, y, 3+7*Math.abs(fx), 9);
        oval(g, 0xa96036, x, y, 2+6*Math.abs(fx), 7);
        for (int i = 0; i < 6; i++) {
            double a = rotation + i*Math.PI/3;
            line(g, 0x482832, 2, x, y, x+7*fx*Math.cos(a), y+3*fy*Math.cos(a)-6*Math.sin(a));
        }
        diamond(g, GOLD, x, y, 3);
    }

    static void draw(Graphics2D g, double fx, double fy, double cycle, double release, boolean moving) {
        double far = fx >= 0 ? -1 : 1;
        double pivot = -37 + (moving ? Math.sin(cycle)*1.3 : 0);
        double angle = .31 + release*2.15 + .045*Math.sin(cycle);
        double reach = 33*Math.cos(angle), lift = 33*Math.sin(angle);
        double tipX = -reach*fx, tipY = pivot-reach*fy*.46-lift;
        for (int layer = 0; layer < 2; layer++) {
            double s = layer == 0 ? far : -far;
            double x = -s*fy*11, y = s*fx*5-11;
            beam(g, x-18*fx, y-8*fy, x+18*fx, y+8*fy);
            for (int sign : new int[]{-1,1}) {
                beam(g, x+14*fx*sign, y+6*fy*sign, x*.45, pivot);
                wheel(g, x+15*fx*sign, y+7*fy*sign+4, fx, fy, moving ? cycle : 0);
            }
            if (layer == 0) {
                for (int sign : new int[]{-1,1})
                    beam(g, x+sign*14*fx, y+sign*6*fy, -x+sign*14*fx, -22-y+sign*6*fy);
                double weightX = reach*.37*fx, weightY = pivot+(pivot-tipY)*.37;
                beam(g, tipX, tipY, weightX, weightY);
                line(g, INK, 3, weightX, weightY, weightX, weightY+9);
                oval(g, INK, weightX, weightY+10, 8, 7);
                oval(g, 0x80727a, weightX, weightY+9, 6, 5);
                line(g, GOLD, 2, weightX-5, weightY+9, weightX+5, weightY+9);
                double sling = tipX + 6*Math.sin(cycle-.8);
                line(g, PAPER, 1.7, tipX, tipY, sling, tipY+12);
                if (release < .95) oval(g, INK, sling, tipY+12, 4, 4);
            }
        }
        double x = far*fy*6;
        diamond(g, GOLD, x, pivot, 5);
        double wave = Math.sin(cycle)*4;
        poly(g, 0x244785, x-5, pivot+3, x+5, pivot+3, x+wave+6, pivot+16, x+wave, pivot+21, x+wave-5, pivot+16);
        diamond(g, GOLD, x+wave*.6, pivot+11+Math.cos(cycle)*2, 3);
    }
}
