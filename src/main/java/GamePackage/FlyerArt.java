package GamePackage;

import java.awt.Graphics2D;
import static GamePackage.Art.*;

final class FlyerArt {
    record Point(double x, double y) {}

    private record Body(double fx, double fy, double pitch) {
        Point at(double forward, double side, double up) {
            double length = forward * Math.cos(pitch) - up * Math.sin(pitch);
            double height = up * Math.cos(pitch) + forward * Math.sin(pitch);
            return new Point(fx * length - fy * side, .54 * (fy * length + fx * side) - height);
        }
    }

    private static void wing(Graphics2D g, Body body, int side, double phase, boolean hover, boolean near) {
        double upper = .17 + (hover ? .65 : .81) * Math.sin(phase);
        double outer = -.09 + (hover ? .83 : 1.03) * Math.sin(phase - .68);
        double span = 5 + 14 * Math.cos(upper);
        double rise = 4 + 14 * Math.sin(upper);
        double reach = span + 18 * Math.cos(outer);
        double peak = rise + 18 * Math.sin(outer);
        Point base = body.at(4, side * 5, 4);
        Point wrist = body.at(9, side * span, rise);
        Point tip = body.at(hover ? -5 : -10, side * reach, peak);
        Point edge = body.at(-13, side * (span + .45 * (reach - span)), rise + .42 * (peak - rise) - 3);
        Point heel = body.at(-9, side * 6, -3);
        Point rib = body.at(-10, side * (span - 4), rise - 5);
        poly(g, INK, base.x,base.y,wrist.x,wrist.y,tip.x,tip.y,edge.x,edge.y,rib.x,rib.y,heel.x,heel.y);
        poly(g, near ? 0xb46a44 : 0x855446, base.x,base.y,wrist.x,wrist.y,rib.x,rib.y,heel.x,heel.y);
        poly(g, near ? 0x914936 : 0x673441, wrist.x,wrist.y,tip.x,tip.y,edge.x,edge.y,rib.x,rib.y);
        line(g, INK, 3, heel.x,heel.y,rib.x,rib.y);
        line(g, INK, 3, rib.x,rib.y,edge.x,edge.y);
        line(g, INK, 3, edge.x,edge.y,tip.x,tip.y);
        line(g, 0x542a2f, 2, wrist.x,wrist.y,rib.x,rib.y);
        line(g, BRASS, 1.6, wrist.x,wrist.y,edge.x,edge.y);
        line(g, INK, 5, base.x,base.y,wrist.x,wrist.y);
        line(g, INK, 4, wrist.x,wrist.y,tip.x,tip.y);
        line(g, GOLD, 2, base.x,base.y,wrist.x,wrist.y);
        line(g, near ? GOLD : BRASS, 1.8, wrist.x,wrist.y,tip.x,tip.y);
        diamond(g, PAPER, wrist.x,wrist.y,2);
    }

    static void draw(Graphics2D g, double fx, double fy, double phase, boolean hover) {
        double lift = Math.sin(phase - .85);
        g.translate(0, -31 + lift * (hover ? 3.8 : 2.2));
        Body body = new Body(fx, fy, (hover ? .44 : -.09) + .11 * Math.cos(phase));
        int far = fx >= 0 ? -1 : 1;
        Point tail = body.at(-16, 0, -4 + 2 * Math.cos(phase - .7));
        Point neck = body.at(7, 0, 3);
        Point beak = body.at(15, 0, 2);
        wing(g, body, far, phase, hover, false);
        if (Math.abs(fx) < .1) {
            wing(g, body, -far, phase, hover, false);
        }
        line(g, INK, 11, 0,0,tail.x,tail.y);
        line(g, 0x75383b, 6, 0,0,tail.x,tail.y);
        diamond(g, BRASS, tail.x,tail.y,3);
        if (fy < 0) {
            diamond(g, GOLD, beak.x,beak.y,4);
        }
        line(g, INK, 19, -4*fx,-2*fy,neck.x,neck.y);
        line(g, 0x873c31, 14, -4*fx,-2*fy,neck.x,neck.y);
        oval(g, 0xd66a35, neck.x,neck.y,7,7);
        line(g, BRASS, 2, -6*fx,-3*fy-3,neck.x,neck.y-3);
        if (fy >= 0) {
            diamond(g, GOLD, beak.x,beak.y,4);
        }
        if (fy > -.5) {
            for (int sign : new int[]{-1, 1}) {
                if (fx * sign > -.45) {
                    Point eye = body.at(10, sign * 4, 5);
                    oval(g, INK, eye.x,eye.y,2.4,2.2);
                    diamond(g, PAPER, eye.x,eye.y,1.3);
                }
            }
        }
        if (Math.abs(fx) >= .1) {
            wing(g, body, -far, phase, hover, true);
        }
    }
}
