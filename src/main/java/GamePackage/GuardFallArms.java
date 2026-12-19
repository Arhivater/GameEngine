package GamePackage;

import GamePackage.FootmanPose.Arm;
import GamePackage.FootmanPose.Point;

/** After release, draw the same two rigid arm segments through fall and remains. */
final class GuardFallArms {
    private static final int RELEASE_FRAME = (int) GuardAftermath.CONTACT_FRAME;
    private static final Arm[][] FRAMES = new Arm[16][2];

    static Arm at(FootmanPose pose, int frame, boolean left) {
        if (frame <= RELEASE_FRAME) return left ? pose.left : pose.right;
        int index = left ? 0 : 1;
        var cached = FRAMES[frame][index];
        if (cached != null) return cached;
        var startPose = GuardAftermath.deathPose(RELEASE_FRAME);
        var start = left ? startPose.left : startPose.right;
        var shoulder = (left ? pose.left : pose.right).shoulder();
        var reach = start.shoulder().to(start.hand());
        double side = left ? 1 : -1;
        double t = (frame-RELEASE_FRAME)/7.0;
        double relax = t*t*(3-2*t);
        double targetZ = Math.max(1.8-shoulder.z(), reach.z()*(1-relax)+(1.8-shoulder.z())*relax);
        var target = new Point(reach.x()*(1-relax)+side*(left?5.4:5.8)*relax,
                reach.y()*(1-relax)-(left?16.5:15.7)*relax-3.8*Math.pow(Math.sin(Math.PI*relax),2), targetZ);
        double upper = start.shoulder().to(start.elbow()).length();
        double lower = start.elbow().to(start.hand()).length();
        double distance = Math.min(target.length(),upper+lower-.15);
        var axis = target.unit();
        var wrist = shoulder.add(axis.scale(distance));
        double along = (distance*distance+upper*upper-lower*lower)/(2*distance);
        double bend = Math.sqrt(Math.max(0,upper*upper-along*along));
        var base = shoulder.add(axis.scale(along));
        var startDirection = reach.unit();
        var originalPole = start.shoulder().to(start.elbow());
        originalPole = originalPole.add(startDirection.scale(-originalPole.dot(startDirection))).unit();
        var guide = originalPole.scale(1-relax).add(new Point(side*.93,-.20,-.16).scale(relax));
        var pole = guide.add(axis.scale(-guide.dot(axis))).unit();
        var elbow = base.add(pole.scale(bend));
        var result = new Arm(shoulder, elbow, wrist);
        FRAMES[frame][index] = result;
        return result;
    }
}
