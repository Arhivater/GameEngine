package GamePackage;

import java.awt.Graphics2D;
import static GamePackage.Art.*;

// Coordinates relative to the chest. The grips and the nock are shared by both layers.
final class BowArt {
    record Point(double forward, double side, double up) {
        double distance(Point b) {
            return Math.hypot(Math.hypot(forward - b.forward, side - b.side), up - b.up);
        }
    }

    private final double fx, fy;
    private final boolean stock;
    private final int coat;
    private final double draw;
    final Point grip, nock, fingers;
    final boolean loaded;

    BowArt(double fx, double fy, int frame, boolean stock, int coat) {
        this.fx = fx;
        this.fy = fy;
        this.stock = stock;
        this.coat = coat;
        loaded = frame < Animation.POSES / 2;
        double raise = Math.sin(Math.PI * frame / Animation.POSES);
        double tension = Math.min(1, frame / 7.);
        draw = loaded ? tension : 0;
        double aim = 21 + 9 * raise;
        double reach = 10 + (stock ? 4 : 7) * raise;
        grip = new Point(reach, -5, aim);
        double pull = stock ? 10 : 5 + 9 * tension;
        nock = new Point(reach - (loaded ? pull : stock ? -4 : 5), -5, aim);
        double recoil = loaded ? 0 : Math.sin((frame - 7) * Math.PI / 9);
        fingers = stock ? new Point(reach - 10, -5, aim - 2)
                : loaded ? nock : new Point(3 - 4*recoil, -5 + 12*recoil, aim - 3*recoil);
    }

    private double x(Point p) {
        return fx*p.forward - fy*p.side;
    }

    private double y(Point p) {
        return .52*depth(p) - p.up;
    }

    private double depth(Point p) {
        return fy*p.forward + fx*p.side;
    }

    private void stroke(Graphics2D g, int color, double width, Point a, Point b) {
        line(g, color, width, x(a),y(a),x(b),y(b));
    }

    // Bend two equal segments down and out in the plane normal to shoulder–hand.
    static Point elbow(Point shoulder, Point hand, int sign) {
        double length = shoulder.distance(hand);
        double f = (hand.forward - shoulder.forward) / length;
        double s = (hand.side - shoulder.side) / length;
        double u = (hand.up - shoulder.up) / length;
        double dot = .65*sign*s - u;
        double k = Math.sqrt((11*11 - length*length/4) / (1 + .65*.65 - dot*dot));
        return new Point((shoulder.forward + hand.forward)/2 - k*dot*f,
                (shoulder.side + hand.side)/2 + k*(.65*sign - dot*s),
                (shoulder.up + hand.up)/2 - k*(1 + dot*u));
    }

    private void arm(Graphics2D g, int sign, boolean front) {
        Point shoulder = new Point(0, sign*9, 30);
        Point hand = sign < 0 ? grip : fingers;
        Point joint = elbow(shoulder, hand, sign);
        if ((depth(shoulder) + depth(joint) >= 0) == front) {
            stroke(g, INK, 8, shoulder,joint);
            stroke(g, coat, 5, shoulder,joint);
            oval(g, INK, x(shoulder),y(shoulder),5,5);
            oval(g, 0x91aab3, x(shoulder),y(shoulder)-1,4,3);
        }
        if ((depth(joint) + depth(hand) >= 0) == front) {
            stroke(g, INK, 6, joint,hand);
            stroke(g, BRASS, 3.5, joint,hand);
        }
    }

    private void bow(Graphics2D g) {
        double span = 17 - 2*draw;
        for (int sign : new int[]{-1,1}) {
            Point mid = new Point(grip.forward-1, grip.side + sign*2, grip.up + sign*span*.58);
            Point tip = new Point(grip.forward-5-2*draw, grip.side + sign*4, grip.up + sign*span);
            stroke(g, PAPER, 1.5, tip,nock);
            stroke(g, INK, 4, grip,mid);
            stroke(g, INK, 4, mid,tip);
            stroke(g, GOLD, 2, grip,mid);
            stroke(g, GOLD, 2, mid,tip);
        }
    }

    private void crossbow(Graphics2D g) {
        Point butt = new Point(grip.forward-15, grip.side, grip.up);
        Point nose = new Point(grip.forward+9, grip.side, grip.up);
        stroke(g, INK, 6, butt,nose);
        stroke(g, 0xb46436, 3, butt,nose);
        for (int sign : new int[]{-1,1}) {
            Point tip = new Point(grip.forward+4, grip.side + sign*14, grip.up);
            stroke(g, INK, 5, nose,tip);
            stroke(g, 0xbbc5d6, 2, nose,tip);
            stroke(g, PAPER, 1.6, tip,nock);
        }
    }

    void layer(Graphics2D g, boolean front) {
        int far = fx >= 0 ? -1 : 1;
        arm(g, far, front);
        arm(g, -far, front);
        if ((depth(grip) >= 0) == front) {
            if (stock) {
                crossbow(g);
            } else {
                bow(g);
            }
            if (loaded) {
                Point point = new Point(nock.forward+23, nock.side, nock.up);
                stroke(g, INK, 3, nock,point);
                stroke(g, PAPER, 1.6, nock,point);
                diamond(g, GOLD, x(point),y(point),2.6);
            }
        }
        for (Point hand : new Point[]{grip, fingers}) {
            if ((depth(hand) >= 0) == front) {
                oval(g, INK, x(hand),y(hand),3.7,3.7);
                oval(g, 0xeaac72, x(hand),y(hand),2.7,2.7);
            }
        }
    }
}
