package GamePackage;

import static java.lang.Math.*;

// In the archer's frame: left, forward and up. Only projection depends on the camera.
final class ArcherPose {
    record Point(double side, double forward, double up) {
        Point add(Point p) {
            return new Point(side + p.side, forward + p.forward, up + p.up);
        }

        Point sub(Point p) {
            return new Point(side - p.side, forward - p.forward, up - p.up);
        }

        Point scale(double k) {
            return new Point(side*k, forward*k, up*k);
        }

        Point to(Point p, double t) {
            return add(p.sub(this).scale(t));
        }

        double dot(Point p) {
            return side*p.side + forward*p.forward + up*p.up;
        }

        double length() {
            return sqrt(dot(this));
        }

        Point unit() {
            return scale(1/length());
        }
    }

    record Leg(Point hip, Point knee, Point ankle, Point toe) {}
    record Arm(Point shoulder, Point elbow, Point hand) {}
    static final Point UP = new Point(0,0,1);
    static final double LEG = 13.25, ARM = 10.15;
    final Point waist, chest, head, across, forward, spine;
    final Leg leftLeg, rightLeg;
    final Arm left, right;
    final Point quiver, quiverBase, bowAxis, bowFront;
    final double headTurn;

    // Bend in the plane of the limb and its pole, keeping both segments rigid.
    private static Point joint(Point start, Point end, Point pole, double radius) {
        Point span = end.sub(start);
        Point axis = span.unit();
        Point normal = pole.sub(axis.scale(axis.dot(pole))).unit();
        return start.to(end,.5).add(normal.scale(sqrt(radius*radius - span.dot(span)*.25)));
    }

    private Leg leg(int side) {
        Point hip = waist.add(new Point(side*3.25,side*.95,0));
        Point ankle = new Point(side*4.6,side*3.4,2.4);
        Point knee = joint(hip,ankle,new Point(side*.24,1,.1),LEG);
        Point toe = ankle.add(new Point(side*.24,1,0).unit().scale(5.65));
        return new Leg(hip,knee,ankle,toe);
    }

    Point mount(double x, double y, double z) {
        return chest.add(across.scale(x)).add(forward.scale(y)).add(spine.scale(z));
    }

    ArcherPose() {
        waist = new Point(0,0,28.5);
        leftLeg = leg(1);
        rightLeg = leg(-1);

        // The left shoulder leads. The head looks downrange, independent of the chest.
        double twist = .31, bend = .064;
        spine = new Point(0,sin(bend),cos(bend));
        Point front = new Point(0,cos(bend),-sin(bend));
        across = new Point(cos(twist),0,0).add(front.scale(sin(twist)));
        forward = front.scale(cos(twist)).add(new Point(-sin(twist),0,0));
        chest = waist.add(spine.scale(14.35));
        head = chest.add(spine.scale(8.9)).add(front.scale(1.35));
        headTurn = .045;

        Point shoulder = mount(7.25,0,0);
        Point grip = shoulder.add(new Point(5.1,8.5,-16.35));
        left = new Arm(shoulder,joint(shoulder,grip,new Point(.72,-1,-.28),ARM),grip);
        Point other = mount(-7.25,0,0);
        Point fingers = other.add(new Point(-.3,5.4,-17.3));
        right = new Arm(other,joint(other,fingers,new Point(-.75,-1,-.42),ARM),fingers);

        quiverBase = mount(3,-7,-15);
        quiver = mount(-9.1,-6,3.4);
        double slope = .51, bank = .52;
        bowAxis = new Point(0,sin(slope),cos(slope));
        bowFront = new Point(sin(bank),cos(bank)*cos(slope),-cos(bank)*sin(slope));
    }
}
