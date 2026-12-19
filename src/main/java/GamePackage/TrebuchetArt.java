package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import static GamePackage.Art.*;

final class TrebuchetArt {
    private final double fx, fy;
    private final Graphics2D g;
    private record Point(double x, double y) {}

    private TrebuchetArt(Graphics2D g, double fx, double fy) {
        this.g = g;
        this.fx = fx;
        this.fy = fy;
    }

    private Point at(double forward, double side, double height) {
        return new Point(fx*forward - fy*side, (fy*forward + fx*side)*.55 - height);
    }

    private void beam(Point a, Point b) {
        line(g, INK, 7, a.x,a.y,b.x,b.y);
        line(g, 0x965132, 4, a.x,a.y,b.x,b.y);
        line(g, 0xe9a253, 1.6, a.x,a.y-1,b.x,b.y-1);
    }

    private void wheel(double end, double side, double roll) {
        Point hub = at(end, side, 9);
        oval(g, INK, hub.x,hub.y,3+6*Math.abs(fx),9);
        oval(g, 0xa96036, hub.x,hub.y,2+5*Math.abs(fx),7);
        for (int i = 0; i < 6; i++) {
            double a = roll + i*Math.PI/3;
            Point rim = at(end + 6*Math.sin(a), side, 9 + 6*Math.cos(a));
            line(g, i % 3 == 0 ? GOLD : 0x482832, 2, hub.x,hub.y,rim.x,rim.y);
        }
        // The iron bands are visible even when the axle points across the screen.
        for (int i = 0; i < 4; i++) {
            double a = roll + i * Math.PI / 2;
            if (fy * Math.sin(a) >= -.15) {
                Point band = at(end + 8*Math.sin(a), side, 9 + 8*Math.cos(a));
                line(g, i % 2 == 0 ? GOLD : 0x9ca5b0, 2, band.x-1.6*fy,band.y+.8*fx,band.x+1.6*fy,band.y-.8*fx);
            }
        }
        diamond(g, GOLD, hub.x,hub.y,3);
    }

    private void frame(double phase, double release, double roll, double collapse, boolean loaded) {
        double far = fx >= 0 ? -1 : 1;
        double rear = fy >= 0 ? -15 : 15;
        // Both timber trestles hinge outwards about their own side rails.
        double fall = collapse * (Math.PI/2 + 2*Math.atan2(5, 26));
        double pinHeight = 11 + 26*Math.cos(fall) + 5*Math.sin(fall);
        double span = 11 + 26*Math.sin(fall) - 5*Math.cos(fall);
        double pivot = 37 - 31*collapse;
        double angle = (.31 + release*2.15 + .045*Math.sin(phase))*(1-collapse);
        double reach = 33*Math.cos(angle);
        double lift = 33*Math.sin(angle);
        double wave = Math.sin(phase-.45)*5*(1-collapse);
        for (int layer = 0; layer < 2; layer++) {
            double side = layer == 0 ? far : -far;
            double offset = side*span;
            Point pin = at(0, offset, pinHeight);
            beam(at(-18,side*11,11), at(18,side*11,11));
            for (double end : new double[]{rear, -rear}) {
                beam(at(end,side*11,11), pin);
            }
            for (double end : new double[]{rear, -rear}) {
                wheel(end, side*13, roll);
            }
            if (layer == 0) {
                for (double end : new double[]{rear, -rear}) {
                    beam(at(end,-11,9), at(end,11,9));
                }
                beam(at(0,-6,pivot), at(0,6,pivot));
                Point tip = at(-reach, 0, pivot+lift);
                Point weight = at(reach*.37, 0, pivot-lift*.37);
                beam(tip, weight);
                double drop = Math.min(10, Math.max(0, pivot-lift*.37-6));
                line(g, INK, 3, weight.x,weight.y,weight.x,weight.y+drop);
                oval(g, INK, weight.x,weight.y+drop,8,7);
                oval(g, 0x80727a, weight.x,weight.y+drop,6,5);
                line(g, GOLD, 2, weight.x-5,weight.y+drop,weight.x+5,weight.y+drop);
                double rope = .5*Math.sin(phase-.8)*(1-collapse);
                Point sling = at(-reach + 12*Math.sin(rope), 0, Math.max(4,pivot+lift-12*Math.cos(rope)));
                line(g, PAPER, 1.8, tip.x,tip.y,sling.x,sling.y);
                if (loaded) {
                    oval(g, INK, sling.x,sling.y,4,4);
                    oval(g, 0x8c797a, sling.x-1,sling.y-1,2.4,2.4);
                }
            } else {
                double x = pin.x;
                double length = Math.min(pinHeight - 1, 21);
                double y = pin.y;
                poly(g, 0x244785, x-5,y,x+5,y,x+wave+6,y+length*.8,x+wave,y+length,x+wave-5,y+length*.8);
                diamond(g, GOLD, x+wave*.6,y+length*(.55+.12*Math.cos(phase)),3);
                double cord = 4*Math.sin(phase*2-.5)*(1-collapse);
                line(g, BRASS, 1.7, x,y,x+cord,y+length*.43);
                diamond(g, PAPER, x+cord,y+length*.43,2.1);
                diamond(g, GOLD, x,y,4);
            }
        }
    }

    static void draw(Graphics2D g, double fx, double fy, double cycle, double swing,
                     double roll, boolean loaded) {
        new TrebuchetArt(g, fx, fy).frame(cycle, swing, roll, 0, loaded);
    }

    static void wreck(Graphics2D g, int direction, int age, int pose) {
        double turn = direction * Math.PI / 8;
        var image = new BufferedImage(Sprites.FOOT_X, 54, BufferedImage.TYPE_INT_ARGB);
        var brush = PixelArt.pixels(image);
        brush.translate(Sprites.FOOT_X, Sprites.FOOT_Y);
        var frame = new TrebuchetArt(brush, Math.cos(turn), Math.sin(turn));
        double t = Math.clamp(age / 16., 0, 1);
        frame.frame(pose * Math.PI / 8, 0, 0, t*t, true);
        brush.dispose();
        g.drawImage(Sprites.outline(image), -Sprites.FOOT_X, -Sprites.FOOT_Y, null);
    }
}
