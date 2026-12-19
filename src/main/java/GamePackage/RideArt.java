package GamePackage;

import java.awt.Graphics2D;
import java.util.Arrays;
import java.util.Comparator;
import static GamePackage.Art.*;

final class RideArt {
    private record Leg(int end, int side, Gait.Foot foot, double depth) {}
    private record Point(double x, double y) {}

    private final double fx, fy, height, pitch;

    RideArt(double fx, double fy, double bounce, double pitch) {
        this.fx = fx;
        this.fy = fy;
        this.height = 23 + bounce;
        this.pitch = pitch;
    }

    private Point at(double along, double side, double up) {
        return new Point(fx * along - fy * side, pitch * (fy * along + fx * side) - up);
    }

    private void leg(Graphics2D g, Leg leg, double slope) {
        double lead = leg.end * 14;
        double side = leg.side * 6;
        double travel = leg.foot.along();
        double hoof = 2 + leg.foot.lift() + slope * travel;
        // Shoulder and haunch slide under the trunk while the hoof bears weight.
        double shift = travel * .35;
        double stride = travel - shift;
        double maxDrop = Math.sqrt(28.8 * 28.8 - stride * stride);
        double joint = Math.min(height + 6, hoof + maxDrop);
        double drop = joint - hoof;
        double length = Math.hypot(stride, drop);
        double bend = leg.end * Math.sqrt(14.5 * 14.5 - length * length / 4);
        Point hip = at(lead + shift, side, joint);
        Point knee = at(lead + shift + stride * .5 + drop * bend / length, side,
                joint - drop * .5 + stride * bend / length);
        Point ankle = at(lead + travel, side, hoof);
        boolean near = leg.side * fx > 0;
        line(g, INK, 7, hip.x,hip.y,knee.x,knee.y);
        line(g, near ? 0xb16b43 : 0x77402d, 4, hip.x,hip.y,knee.x,knee.y);
        line(g, INK, 5, knee.x,knee.y,ankle.x,ankle.y);
        line(g, near ? 0xc98a56 : 0x855140, 2.5, knee.x,knee.y,ankle.x,ankle.y);
        oval(g, INK, ankle.x,ankle.y,3.8,2.4);
        line(g, BRASS, 1.5, ankle.x-2,ankle.y-2,ankle.x+2,ankle.y-2);
    }

    private void head(Graphics2D g, double nod) {
        Point neck = at(11, 0, height);
        Point poll = at(24, 0, height + 12 + nod);
        Point nose = at(33, 0, height + 3 + nod);
        line(g, INK, 16, neck.x,neck.y,poll.x,poll.y);
        line(g, 0x86422e, 12, neck.x,neck.y,poll.x,poll.y);
        line(g, INK, 14, poll.x,poll.y,nose.x,nose.y);
        line(g, 0xaf633d, 10, poll.x,poll.y,nose.x,nose.y);
        oval(g, 0x492631, nose.x,nose.y,5,4);
        for (int s : new int[]{-1, 1}) {
            Point ear = at(21, 4*s, height+21+nod);
            Point eye = at(26, 4*s, height+12+nod);
            line(g, INK, 4, poll.x,poll.y,ear.x,ear.y);
            line(g, BRASS, 2, poll.x,poll.y,ear.x,ear.y);
            if (fx*s > -.2 && fy > -.7) {
                line(g, GOLD, 2, eye.x,eye.y+2,nose.x,nose.y-2);
                oval(g, INK, eye.x,eye.y,2,2);
            }
        }
    }

    void draw(Graphics2D g, double gait, double cycle, double distance, int grade, boolean walking) {
        Leg[] legs = new Leg[4];
        int i = 0;
        for (int side : new int[]{-1,1}) {
            for (int end : new int[]{-1,1}) {
                Gait.Foot foot = walking ? Gait.foot(gait + (side == end ? 0 : .5), distance, 6)
                        : new Gait.Foot(0, 0, true);
                legs[i++] = new Leg(end, side, foot, fx * side * 6 + fy * (end * 12 + foot.along() / 2));
            }
        }
        Arrays.sort(legs, Comparator.comparingDouble(Leg::depth));
        for (Leg leg : legs) {
            leg(g, leg, pitch * grade / distance);
        }
        double nod = Math.sin(cycle - .7) * 2;
        if (fy < 0) {
            head(g, nod);
        }
        Point rear = at(-12, 0, height);
        Point front = at(12, 0, height);
        Point tail = at(-23, 4 * Math.cos(cycle + .35), height - 8 + nod);
        line(g, INK, 8, rear.x,rear.y,tail.x,tail.y);
        line(g, 0x603329, 4, rear.x,rear.y,tail.x,tail.y);
        line(g, INK, 23, rear.x,rear.y,front.x,front.y);
        line(g, 0x85452b, 19, rear.x,rear.y,front.x,front.y);
        line(g, 0xb56438, 7, rear.x,rear.y-4,front.x,front.y-4);
    }

    void foreground(Graphics2D g, double cycle) {
        if (fy >= 0) {
            head(g, Math.sin(cycle - .7) * 2);
        }
    }
}
