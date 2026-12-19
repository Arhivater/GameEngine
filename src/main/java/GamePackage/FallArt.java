package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;

// Only the existing human body and bones stages use this pose.
final class FallArt {
    private record Point(double x, double y) {}
    private final GamePrototype type;
    private final double fx, fy, tilt, sin, cos, knee, hip, height, ankle;
    private final int coat;
    private final Graphics2D g;
    private final boolean bones;

    private FallArt(Graphics2D g, GamePrototype type, int direction, double progress, boolean bones) {
        this.g = g;
        this.type = type;
        this.bones = bones;
        coat = type == Priest ? Sprites.cloth(type) : 0x285eaa;
        fx = Math.cos(direction * Math.PI / 8);
        fy = Math.sin(direction * Math.PI / 8);
        tilt = progress * progress * (3 - 2*progress);
        sin = Math.sin(tilt * Math.PI / 2);
        cos = Math.cos(tilt * Math.PI / 2);
        // Knees buckle before the shoulders land. Each leg has two rigid links.
        knee = Math.sin(tilt * Math.PI) * .63;
        double slide = Math.max(0, (tilt - .32) / .68);
        ankle = 20 * slide * slide * (3 - 2*slide);
        hip = ankle - 10*Math.sin(tilt*Math.PI/2 + knee) - 10*Math.sin(tilt*Math.PI/2 - knee);
        height = 4 + 10*Math.cos(tilt*Math.PI/2 + knee) + 10*Math.cos(tilt*Math.PI/2 - knee);
    }

    private Point at(double forward, double side, double up) {
        return new Point(fx*forward - fy*side, (fy*forward + fx*side)*.56 - up);
    }

    private Point torso(double along, double side, double front) {
        return at(hip - along*sin + front*cos, side, height + along*cos + front*sin);
    }

    private void stroke(Point a, Point b, int c, double w) {
        line(g, c,w,a.x,a.y,b.x,b.y);
    }

    private void limb(Point a, Point b, int c, double w) {
        stroke(a,b,INK,bones ? 5 : w+3);
        stroke(a,b,bones ? 0xb9ac91 : c,bones ? 2.8 : w);
    }

    private void leg(int side) {
        Point pelvis = at(hip, side*5, height);
        Point joint = at(ankle - 10*Math.sin(tilt*Math.PI/2 - knee), side*5, 4 + 10*Math.cos(tilt*Math.PI/2 - knee));
        Point foot = at(ankle, side*5, 4);
        Point toe = at(ankle + 5*cos, side*5, 4 + 5*sin);
        limb(foot,toe,0x56372e,4);
        limb(joint,foot,0x876654,4);
        limb(pelvis,joint,0x524458,6);
    }

    private void torso() {
        Point chest = torso(11,0,0);
        Point belt = torso(0,0,0);
        if (bones) {
            limb(belt,chest,0,0);
            for (int i = 4; i <= 12; i += 3) {
                stroke(torso(i,-5,1),torso(i,5,1),0xd3c2a2,2);
            }
        } else {
            limb(belt,chest,coat,16);
            stroke(torso(0,-8,3),torso(0,8,3),0x553435,4);
            stroke(torso(0,-3,4),torso(0,3,4),BRASS,2);
            if (type == Captain || type == Guard || type == Shield || type == Militia) {
                stroke(torso(5,0,4),torso(11,0,4),0x9caab5,11);
                Point pin = torso(8,0,6);
                diamond(g, GOLD,pin.x,pin.y,2);
            }
        }
        Point skull = torso(21,0,1);
        limb(chest,skull,coat,7);
        if (bones) {
            oval(g,INK,skull.x,skull.y,8,7);
            oval(g,0xd3c2a2,skull.x,skull.y,6,6);
            if (fy > -.5) {
                for (int s : new int[]{-1,1}) {
                    if (s*fx < .85) {
                        oval(g,INK,skull.x+2*fx+2.6*s,skull.y-1,1.8,1.9);
                    }
                }
            }
        } else {
            var head = (Graphics2D) g.create();
            head.translate(skull.x, skull.y);
            head.rotate(-fx*tilt*1.35);
            Sprites.head(head,type,fx,fy,1,100);
            head.dispose();
        }
    }

    private void equipment(int side, Point hand) {
        if (side < 0 && (type == Guard || type == Captain || type == Shield)) {
            var plate = (Graphics2D) g.create();
            plate.translate(hand.x,hand.y);
            plate.rotate(-fx*tilt*1.4);
            plate.scale(1,1-.34*tilt);
            Sprites.shield(plate,0,0,0,0,fx*cos,fy*cos + sin,0,type == Shield);
            plate.dispose();
            return;
        }
        if (type.bow()) {
            if (side > 0) {
                return;
            }
            Point top = torso(17,side*16,0);
            Point bottom = torso(-13,side*16,0);
            if (type == Crossbow) {
                stroke(torso(-10,side*16,3),torso(15,side*16,3),0x974427,5);
                top = torso(6,side*26,1);
                bottom = torso(6,side*6,1);
            }
            stroke(top,bottom,PAPER,1.5);
            stroke(top,hand,BRASS,3);
            stroke(bottom,hand,BRASS,3);
            return;
        }
        if (side < 0 && type != Warden) {
            return;
        }
        boolean staff = type == Priest || side < 0;
        boolean pick = type == Worker || type == Sapper;
        Point tip = torso(21,side*20,3);
        stroke(hand,tip,INK,5);
        stroke(hand,tip,staff || pick ? BRASS : 0xc3d3de,2.7);
        if (staff) {
            diamond(g,GOLD,tip.x,tip.y,5);
            diamond(g,type == Priest ? PAPER : 0x769fff,tip.x,tip.y,3);
        } else if (pick) {
            stroke(torso(20,side*13,3),torso(22,side*27,3),0xaebbc8,type == Sapper ? 6 : 3);
        } else {
            stroke(torso(6,side*12,3),torso(6,side*21,3),GOLD,2.5);
        }
    }

    private void arm(int side) {
        Point shoulder = torso(11,side*8,0);
        Point elbow = torso(3,side*12,0);
        Point hand = torso(1,side*16,3);
        limb(shoulder,elbow,coat,5);
        limb(elbow,hand,0x92603e,4);
        equipment(side, hand);
        oval(g,bones ? 0xd3c2a2 : 0xefae77,hand.x,hand.y,2.5,2.5);
    }

    private void pose() {
        int far = fx >= 0 ? -1 : 1;
        leg(far);
        leg(-far);
        arm(far);
        torso();
        arm(-far);
    }

    static BufferedImage render(GamePrototype type, int direction, double progress, boolean bones) {
        var image = new BufferedImage(Sprites.FOOT_X,62,BufferedImage.TYPE_INT_ARGB);
        var g = PixelArt.pixels(image);
        g.translate(Sprites.FOOT_X, Sprites.FOOT_Y);
        new FallArt(g,type,direction,progress,bones).pose();
        g.dispose();
        return Sprites.outline(image);
    }
}
