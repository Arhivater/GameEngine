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

    static final double ARROW_LENGTH = 24;
    static final double BOLT_LENGTH = 18;
    static final int RELEASE = 16;
    static final int IMPACT = 24;
    static final int SAMPLES = 48;
    private static final Point QUIVER = new Point(-8, 7, 42);
    private final double fx, fy;
    private final boolean stock;
    private final int coat, frame;
    private final double draw;
    final Point grip, nock, fingers, arrow, tip;
    final boolean loaded;

    // GameEntity.action calls impact after decrementing cadre to duration / 2.
    static double time(GameEntity shooter, double fraction) {
        if (shooter.duration <= 0) {
            return 0;
        }
        int impact = shooter.duration - shooter.duration / 2;
        double age = shooter.duration - shooter.cadre + fraction;
        double launch = shooter.origin == GamePrototype.Crossbow && impact > 5 ? impact - 5 : impact * 2. / 3;
        if (age < launch) {
            return RELEASE * age / launch;
        }
        if (age <= impact) {
            return RELEASE + (IMPACT - RELEASE) * (age - launch) / (impact - launch);
        }
        return IMPACT + (SAMPLES - IMPACT) * (age - impact) / Math.max(1, shooter.duration - impact);
    }

    static void aim(java.awt.geom.AffineTransform g, double fx, double fy, int frame) {
        double lean = Math.sin(Math.PI * frame / SAMPLES);
        g.translate(2*fx*lean, -1.5*lean);
        g.rotate(.06*fy*lean, 0,-18);
    }

    private static Point mix(Point a, Point b, double t) {
        double u = t*t*(3-2*t);
        return new Point(a.forward + (b.forward-a.forward)*u, a.side + (b.side-a.side)*u,
                a.up + (b.up-a.up)*u);
    }

    BowArt(double fx, double fy, int frame, boolean stock, int coat) {
        this.fx = fx;
        this.fy = fy;
        this.stock = stock;
        this.coat = coat;
        this.frame = frame;
        int seat = stock ? 11 : 10;
        int take = stock ? 7 : 3;
        loaded = frame >= seat && frame < RELEASE;
        double raise = frame <= RELEASE ? Math.sin(frame*Math.PI/(2*RELEASE))
                : Math.cos((frame-RELEASE)*Math.PI/(2*(SAMPLES-RELEASE)));
        draw = loaded ? Math.min(1, (frame-10)/5.) : 0;
        if (stock && frame < RELEASE) {
            raise = Math.clamp((frame-11)/4., 0, 1);
        }
        double aim = 21 + 9 * raise;
        double reach = stock ? 8 + 6*raise : 10 + 7*raise;
        if (stock && frame >= RELEASE && frame < 22) {
            reach -= 2.8 * Math.sin((frame-RELEASE)*Math.PI/6);
        }
        grip = new Point(reach, -5, aim);
        double wind = frame < RELEASE ? Math.min(1,frame/5.) : 0;
        double pull = stock ? -4 + 12*wind : 5 + 9*draw;
        nock = new Point(reach - pull, -5, aim + (stock ? 2 : 0));
        Point rest = new Point(4,10,21);
        Point raised = new Point(-4, 10, 49);
        if (stock) {
            if (frame <= 5) {
                fingers = nock;
            } else if (frame < take) {
                fingers = mix(nock, QUIVER, (frame-5)/2.);
            } else if (frame < 9) {
                fingers = mix(QUIVER, raised, (frame-take)/2.);
            } else if (frame <= seat) {
                fingers = mix(raised, nock, (frame-9)/2.);
            } else {
                Point trigger = new Point(reach - 8, -5, aim-2);
                fingers = frame <= 39 ? trigger : mix(trigger, nock, (frame-39)/8.);
            }
        } else if (frame < 3) {
            fingers = mix(rest, QUIVER, frame/3.);
        } else if (frame < 6) {
            fingers = mix(QUIVER, raised, (frame-3)/3.);
        } else if (frame < 10) {
            fingers = mix(raised, nock, (frame-6)/4.);
        } else if (loaded) {
            fingers = nock;
        } else if (frame < 23) {
            fingers = mix(new Point(3,-5,30), new Point(-2,10,31), (frame-RELEASE)/7.);
        } else {
            fingers = mix(new Point(-2,10,31), rest, (frame-23)/25.);
        }
        arrow = loaded ? nock : frame >= take && frame < seat ? fingers : null;
        if (arrow != null) {
            double angle = Math.clamp((seat-frame)/(stock ? 3. : 5.),0,1)*Math.PI/2;
            double length = stock ? BOLT_LENGTH : ARROW_LENGTH;
            tip = new Point(arrow.forward + length*Math.cos(angle), arrow.side, arrow.up - length*Math.sin(angle));
        } else {
            tip = null;
        }
    }

    double x(Point p) {
        return fx*p.forward - fy*p.side;
    }

    double y(Point p) {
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
        Point nose = new Point(grip.forward+8, grip.side, grip.up);
        stroke(g, INK, 6, butt,nose);
        stroke(g, 0xb46436, 3, butt,nose);
        for (int sign : new int[]{-1,1}) {
            Point tip = new Point(grip.forward+4, grip.side + sign*14, grip.up);
            stroke(g, INK, 5, nose,tip);
            stroke(g, 0xbbc5d6, 2, nose,tip);
            stroke(g, PAPER, 1.6, tip,nock);
        }
    }

    void quiver(Graphics2D g, boolean front) {
        if ((depth(QUIVER) >= 0) == front) {
            for (int i = 0; i < (frame < (stock ? 7 : 3) ? 3 : 2); i++) {
                Point feather = new Point(-8, 7 + (i-2)*3, 42 + (i-2)*1.5);
                stroke(g, GOLD, 2, new Point(-8,5,32),feather);
                diamond(g, PAPER, x(feather),y(feather),2);
            }
            stroke(g, INK, 9, new Point(-8,1,20),new Point(-8,5,35));
            stroke(g, 0x865434, 6, new Point(-8,1,20),new Point(-8,5,35));
        }
    }

    boolean shaftBehind() {
        return depth(arrow) + depth(tip) < 0;
    }

    void layer(Graphics2D g, boolean front) {
        quiver(g, front);
        int far = fx >= 0 ? -1 : 1;
        arm(g, far, front);
        arm(g, -far, front);
        if ((depth(grip) >= 0) == front) {
            if (stock) {
                crossbow(g);
            } else {
                bow(g);
            }
        }
        if (arrow != null && shaftBehind() != front) {
            ArrowArt.shaft(g, x(arrow),y(arrow),x(tip),y(tip),stock);
        }
        for (Point hand : new Point[]{grip, fingers}) {
            if ((depth(hand) >= 0) == front) {
                oval(g, INK, x(hand),y(hand),3.7,3.7);
                oval(g, 0xeaac72, x(hand),y(hand),2.7,2.7);
            }
        }
    }
}
