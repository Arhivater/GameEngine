package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import static GamePackage.ArcherPose.*;
import static GamePackage.Art.*;
import static java.lang.Math.*;

// One screen pixel per ink pixel, including the face and the tips of the bow.
final class ArcherArt {
    private static final int EDGE = 0x190f20, DARK = 0x261b2b, SEAM = 0x392333;
    private final int navy, blue, sky, light;
    private static final int HIDE = 0x603837, TAN = 0x955335, HONEY = 0xd58b4b;
    enum Stage { BODY, CLOTHES, EQUIPPED, QUIVER, SKELETON }

    static final int REMAINS_WIDTH=204, REMAINS_HEIGHT=154, REMAINS_X=102, REMAINS_Y=108;
    private final ArcherPose p;
    private final double fx, fy;
    private final int damage;
    private Stage stage;
    private Graphics2D g;
    private record Layer(double depth, Runnable paint) {}
    private final ArrayList<Layer> layers = new ArrayList<>();

    ArcherArt(int direction, ArcherPose pose, TeamLivery fabric) {
        this(direction,pose,fabric,0);
    }

    ArcherArt(int direction, ArcherPose pose, TeamLivery fabric, int damage) {
        this.damage=damage;
        navy = fabric.paint(0x122347);
        blue = fabric.paint(0x214788);
        sky = fabric.paint(0x3877c0);
        light = fabric.paint(0x83b4ec);
        fx = cos(direction*PI/8);
        fy = sin(direction*PI/8);
        p = pose;
    }

    private double depth(Point a) {
        return a.forward()*fy - a.side()*fx;
    }

    private double x(Point a) {
        return 1.5*(a.side()*fy + a.forward()*fx);
    }

    private double y(Point a) {
        return -1.25*a.up() + depth(a)*(.30 + (1.5*Game.PITCH-.30)*clamp(1-a.up()/25,0,1));
    }

    Point2D project(Point a) {
        return new Point2D.Double(x(a),y(a));
    }

    boolean behind(Point a) {
        Point trunk=p.chest.to(p.waist,.37);
        return depth(a)+.32*a.up()<depth(trunk)+.32*trunk.up();
    }

    private void layer(Point a, Runnable paint) {
        layers.add(new Layer(depth(a) + a.up()*.32,paint));
    }

    private void stroke(int c, double width, Point a, Point b) {
        line(g,c,width,x(a),y(a),x(b),y(b));
    }

    private void patch(int color, Point... corners) {
        double[] xy = new double[corners.length*2];
        for (int i = 0; i < corners.length; i++) {
            xy[2*i] = x(corners[i]);
            xy[2*i+1] = y(corners[i]);
        }
        poly(g,color,xy);
    }

    // A tapered panel with a clipped end cap, shadow plane and a narrow lit edge.
    private void panel(Point a, Point b, double top, double end, int dark, int mid, int light) {
        double dx = x(b)-x(a), dy = y(b)-y(a);
        double h = hypot(dx,dy);
        double u = top*.5, v = end*.5;
        var brush = (Graphics2D) g.create();
        brush.translate(x(a),y(a));
        brush.rotate(atan2(-dx,dy));
        poly(brush,EDGE,-u,-1,-u*.55,-u*.7,u*.55,-u*.7,u,-1,v,h,v*.6,h+v*.74,-v*.6,h+v*.74,-v,h);
        poly(brush,dark,1-u,0,1-u*.55,1-u*.7,u*.55,1-u*.7,u-1,0,v-1,h,v*.55,h+v*.74-1,1-v,h);
        double s = dy+.5*dx >= 0 ? 1 : -1;
        brush.scale(s,1);
        poly(brush,mid,1-u,0,-u*.44,1-u*.7,u*.44,0,v*.36,h*.67,-v*.48,h-.4,1-v,h);
        poly(brush,light,1-u,0,2-u,-.5,2.4-v,h*.55,1-v,h*.7);
        brush.dispose();
    }

    private void boot(Leg leg) {
        Point ankle = leg.ankle(), toe = leg.toe();
        Point heel = ankle.to(toe,-.43);
        Point sole = UP.scale(-1.35);
        stroke(EDGE,6.6,heel.add(sole),toe.add(sole));
        stroke(EDGE,8,heel,ankle.to(toe,.65));
        stroke(0x482832,5.5,heel,ankle.to(toe,.87));
        stroke(0x7d4637,3.8,ankle.to(toe,.3),toe);
        stroke(0xb87548,1.3,ankle.to(toe,.53).add(UP),toe.add(UP));
        stroke(0x392335,1.4,heel.add(sole),toe.add(sole));
        double u = x(ankle), v = y(ankle);
        box(g,EDGE,u-4,v-3,8,3);
        box(g,0x855039,u-3,v-2,6,1);
        box(g,HONEY,u-2,v-2,2,1);
    }

    private void leg(Leg leg) {
        Point hip = leg.hip(), knee = leg.knee(), ankle = leg.ankle();
        Point cuff = knee.to(ankle,.31);
        layer(hip.to(knee,.55), () -> {
            panel(hip,knee,12,9.5,0x262039,0x433d56,0x706781);
            if (stage != Stage.BODY) {
                panel(hip,hip.to(knee,.21),12,11,navy,blue,sky);
            }
            Point crease = hip.to(knee,.71);
            line(g,0x30293e,1.6,x(crease)-3,y(crease)+1,x(crease)+2,y(crease)-1);
            line(g,0x716981,1,x(crease)-2,y(crease)-1,x(crease),y(crease)-2);
        });
        layer(knee.to(ankle,.48), () -> {
            panel(knee,ankle,9,7,DARK,0x433d56,0x706781);
            if (stage == Stage.BODY) {
                return;
            }
            panel(cuff,ankle,10,7,SEAM,0x623936,0x925439);
            panel(cuff,cuff.to(ankle,.23),10.5,10,SEAM,HIDE,0xad6e44);
            double u = x(cuff), v = y(cuff);
            line(g,0xb5774a,1,u-3,v,u+1,v+1);
            line(g,SEAM,1,u-3,v+5,u+2,v+3);
        });
        layer(ankle.to(leg.toe(),.61), () -> boot(leg));
    }

    private void hand(Arm arm) {
        Point c = arm.hand();
        int u = (int)round(x(c)), v = (int)round(y(c));
        poly(g,EDGE,u-4,v-2,u-2,v-4,u+3,v-4,u+5,v,u+3,v+4,u-2,v+4,u-4,v+2);
        poly(g,0x643532,u-3,v-2,u+2,v-3,u+4,v,u+2,v+3,u-2,v+3,u-3,v);
        box(g,TAN,u-2,v-2,4,2);
        box(g,HONEY,u-1,v-2,2,1);
        box(g,0xae6b43,u-2,v,1,2);
        box(g,SEAM,u+1,v,2,1);
        if (stage == Stage.EQUIPPED && arm == p.left) {
            int side = depth(p.bowFront) > 0 ? -1 : 1;
            box(g,TAN,u-2,v,4,1);
            box(g,0xaa643c,u-1,v+2,3,1);
            box(g,0xd18a52,u+side*2,v-1,1,3);
        }
    }

    private void arm(Arm arm) {
        Point a = arm.shoulder(), b = arm.elbow(), c = arm.hand();
        layer(a.to(b,.56), () -> {
            if (stage == Stage.BODY) {
                panel(a,b,11,8.5,0x40344a,0x85788a,0xbcafab);
                return;
            }
            panel(a,b,11,8.5,navy,blue,sky);
            panel(a,a.to(b,.45),13,11.5,navy,blue,sky);
            Point seam = a.to(b,.28);
            line(g,sky,1.5,x(seam)-3,y(seam),x(seam)+1,y(seam)-1);
            line(g,navy,1,x(seam)-3,y(seam)+2,x(seam)+2,y(seam)+1);
            Point cuff = a.to(b,.74);
            line(g,navy,1,x(cuff)-3,y(cuff),x(cuff)+2,y(cuff)+1);
        });
        layer(b.to(c,.54), () -> {
            if (stage == Stage.BODY) {
                panel(b,c,9.5,7,0x40344a,0x85788a,0xbcafab);
                return;
            }
            panel(b,c,9.5,7,navy,blue,sky);
            Point top = b.to(c,.12);
            panel(top,c.to(b,.1),10,7.5,SEAM,0x6a3730,0x9f5838);
            Point stud = b.to(c,.32);
            line(g,DARK,2,x(stud)-3,y(stud)+1,x(stud)+3,y(stud)-1);
            box(g,HONEY,x(stud)-2,y(stud),2,1);
            panel(b.to(c,.7),b.to(c,.8),8,7.5,DARK,0x8c4e31,HONEY);
        });
        layer(c, () -> hand(arm));
    }

    private void trunk() {
        Point a = p.chest, b = p.waist;
        double front = depth(p.forward);
        double chest = 16 + 6*abs(front);
        if (stage == Stage.BODY) {
            panel(a,b.to(a,-.2),chest,15,0x40344a,0x85788a,0xbcafab);
            return;
        }
        panel(a,b.to(a,-.2),chest,15,navy,blue,sky);
        panel(a.to(b,.15),b,chest-1,15,0x412734,0x744132,0xac6840);
        for (int i = 0; i < 3; i++) {
            Point mid = a.to(b,.44+.15*i);
            double w = (5-i*.36)*front;
            line(g,0x372033,1,x(mid)-w,y(mid),x(mid)+w,y(mid)+1);
        }
        Point start = p.mount(-5,3.8,0), end = p.mount(5.5,3.5,-13);
        if (front > -.05) {
            stroke(EDGE,5,start,end);
            stroke(0x9b5938,3,start,end);
            stroke(0xd38c56,1,start,end);
            Point clasp = start.to(end,.55);
            diamond(g,EDGE,x(clasp),y(clasp),3.7);
            diamond(g,0xd8af70,x(clasp),y(clasp),2.6);
            diamond(g,HIDE,x(clasp),y(clasp),1.2);
        }
        double u = x(b), v = y(b);
        box(g,EDGE,u-8,v-3,16,5);
        box(g,HIDE,u-7,v-2,14,3);
        box(g,TAN,u-7,v-2,12,1);
        if (front > 0) {
            Point buckle = p.mount(0,4.4,-13);
            box(g,EDGE,x(buckle)-3,y(buckle)-2,6,5);
            box(g,HONEY,x(buckle)-2,y(buckle)-1,4,3);
            box(g,HIDE,x(buckle)-1,y(buckle),2,1);
        }
        Point neck = p.mount(0,0,2.8);
        poly(g,EDGE,x(neck)-chest*.57,y(neck),x(neck)+chest*.57,y(neck),x(a)+chest*.42,y(a)+4,
                x(a),y(a)+6,x(a)-chest*.42,y(a)+4);
        poly(g,blue,x(neck)-chest*.52,y(neck),x(neck)+chest*.52,y(neck),x(a)+chest*.42,y(a)+2,
                x(a),y(a)+5,x(a)-chest*.42,y(a)+2);
        line(g,navy,2,x(neck)-7,y(neck),x(neck)+7,y(neck));
        if (front > 0) {
            Point pin = p.mount(0,5,-2.5);
            for (int i : new int[]{-1,1}) {
                Point shoulder = p.mount(6.5*i,2,1.3);
                stroke(navy,5,shoulder,pin);
                stroke(sky,2.5,shoulder,pin);
                stroke(light,1,shoulder.to(pin,.35),shoulder.to(pin,.69));
            }
            diamond(g,EDGE,x(pin),y(pin),3.3);
            diamond(g,GOLD,x(pin),y(pin),2.3);
            box(g,PAPER,x(pin)-1,y(pin)-1,1,1);
        }
    }

    // Small hand-drawn planes under the hood. One eye disappears at the cheek,
    // before the nose passes behind the outline of the hood.
    private static final String[][] FACE = {
        { "....####....",
          "..##ssss##..",
          ".#sbbbbbbm#.",
          ".#dddmmddd#.",
          ".#sedbtdes#.",
          ".#mfmbtfms#.",
          ".#smtbsmms#.",
          "..sbdddbbs..",
          "..#smtmss#..",
          "...#bssb#...",
          "....####...." },
        { "...#####....",
          "..#ssssm##..",
          ".#sbbbbbmm#.",
          ".#sdddbtdd#.",
          ".#sbedmtde#.",
          ".#bmftmttm#.",
          ".#bmmbtbsb#.",
          "..#sbmddds#.",
          "...#sbmtms#.",
          "....#sbss#..",
          ".....####..." },
        { "....####...",
          "..##sssm##.",
          ".#sbbbbbmm#",
          ".#ssdddftd#",
          ".#smbedmtb#",
          ".#bbmftmwt#",
          "..#bmmmbtb#",
          "...#sbmdd#.",
          "....#sbmt#.",
          ".....#sss#.",
          "......###.." },
        { "...####...",
          ".##sssm##.",
          "#ssbbbbb#.",
          "#ssbdddft#",
          "#smbmedmt#",
          "#sbbmftmwt",
          ".#sbmmbtb#",
          "..#sbmdd#.",
          "...#sbmt#.",
          "....#sss#.",
          ".....###.." },
        { "..#####..",
          ".#sssb##.",
          "#ssbbbm#.",
          "#ssbddd#.",
          "#sbbmedt#",
          "#sbmmfmt#",
          ".#sbmmst#",
          "..#sbmd#.",
          "...#smf#.",
          "....#ss#.",
          ".....##.." }
    };

    private void features(Graphics2D h, int view) {
        String[] face = FACE[view];
        int start = -6 + 2*view;
        for (int j = 0; j < face.length; j++) {
            for (int i = 0; i < face[j].length(); i++) {
                int c = switch (face[j].charAt(i)) {
                    case '#' -> EDGE;
                    case 'd' -> 0x321727;
                    case 's' -> 0x582936;
                    case 'b' -> 0x944439;
                    case 'm' -> 0xcb7149;
                    case 'f' -> 0xeb9259;
                    case 't' -> 0xffb873;
                    case 'w' -> 0xffd68d;
                    case 'e' -> 0xf3d7ab;
                    default -> -1;
                };
                if (c >= 0) {
                    box(h,c,start+i,j-3,1,1);
                }
            }
        }
        if (stage != Stage.BODY) {
            line(h,sky,1,start-1,2,start+1,-2);
            line(h,light,1,start+1,-2,start+4,-4);
            line(h,sky,1,start+4,-4,view == 4 ? 8 : start+8,-3);
        }
    }

    private void face() {
        double angle = atan2(fy,fx) + p.headTurn;
        double towards = sin(angle), profile = cos(angle);
        int view = (int)round(acos(towards)*8/PI);
        var h = (Graphics2D) g.create();
        h.translate(round(x(p.head)),round(y(p.head)));
        if (profile < 0) {
            h.scale(-1,1);
        }
        if (stage == Stage.BODY) {
            poly(h,EDGE,-7,4,-7,-4,-4,-8,3,-8,8,-4,7,5,3,7,-4,7);
            poly(h,SEAM,-6,3,-6,-4,-3,-7,3,-7,7,-3,6,3,2,6,-5,5);
            poly(h,HIDE,-5,0,-5,-4,-1,-7,5,-5,7,-3,1,-1,-1,-3,-3,3);
            line(h,TAN,1,-3,-4,1,-6);
        } else {
            poly(h,EDGE,-10,6,-9,-3,-5,-8,1,-10,6,-8,10,-1,8,2,8,5,4,9,-4,8,-10,8);
            poly(h,navy,-9,6,-8,-3,-4,-7,1,-9,6,-6,9,-1,6,4,4,8,-3,7,-9,7);
            poly(h,blue,-8,4,-7,-3,-3,-7,2,-8,6,-5,7,-2,2,1,-1,6,-5,6,-4,2);
            poly(h,sky,-7,1,-6,-4,0,-8,4,-6,6,-3,2,-5,-3,-4,-5,1);
            box(h,light,0,-7,3,1);
            line(h,navy,1,-7,3,-5,0);
            line(h,blue,1,-8,6,-6,4);
            if (view > 4) {
                poly(h,navy,-6,2,-1,5,5,0,4,4,-1,7,-6,5);
                line(h,sky,1,-6,0,-2,3);
                line(h,blue,1,2,-6,5,-2);
                line(h,sky,1,-1,4,3,1);
            }
        }
        if (view <= 4) {
            features(h,view);
        }
        h.dispose();
    }

    private void mantle() {
        Point collar = p.mount(0,-3,2);
        Point fold = p.mount(0,-9,-20);
        layer(p.mount(0,-4,-7), () -> {
            for (int sign : new int[]{-1,1}) {
                Point shoulder = p.mount(sign*7,-2,0);
                Point edge = p.mount(sign*9,-9,-15);
                Point hem = p.mount(sign*5,-9,-18);
                patch(EDGE,collar,shoulder,edge,hem,fold);
                patch(navy,collar,shoulder.to(collar,.1),edge.to(collar,.08),hem.to(collar,.07),fold.to(collar,.07));
                patch(blue,collar,shoulder.to(collar,.14),edge.to(collar,.18),hem.to(collar,.08));
                patch(sky,shoulder.to(collar,.22),shoulder.to(collar,.5),hem.to(collar,.3));
                stroke(HONEY,1,edge.to(collar,.14),hem.to(collar,.12));
                stroke(HONEY,1,hem.to(collar,.12),fold.to(collar,.12));
            }
        });
    }

    private void quiver() {
        Point base = p.quiverBase, mouth = p.quiver;
        Point axis = mouth.sub(base).unit();
        layer(base.to(mouth,.63), () -> {
            for (int i = -1; i <= 1; i++) {
                Point root = mouth.add(p.across.scale(i*1.3));
                Point tail = root.add(axis.scale(11-i*i*1.8)).add(p.across.scale(i*2.92));
                stroke(EDGE,3,root,tail);
                stroke(HONEY,1,root,tail);
                Point vane = root.to(tail,.55);
                stroke(EDGE,4,vane,tail);
                stroke(0x9ca6c8,2.2,vane,tail);
                stroke(PAPER,1,root.to(tail,.74),tail);
            }
            panel(base,mouth,8.5,11,SEAM,HIDE,TAN);
            panel(base,base.to(mouth,.13),10,10,DARK,TAN,HONEY);
            panel(base.to(mouth,.76),mouth,11,11,SEAM,TAN,HONEY);
            panel(base.to(mouth,.93),mouth,12,12,DARK,HONEY,GOLD);
            panel(base.to(mouth,.19),base.to(mouth,.23),10,10,DARK,HONEY,GOLD);
            stroke(HONEY,1,base.to(mouth,.3),base.to(mouth,.63));
            Point badge = base.to(mouth,.54);
            diamond(g,DARK,x(badge),y(badge),3.7);
            diamond(g,BRASS,x(badge),y(badge),2.5);
            diamond(g,SEAM,x(badge),y(badge),1.2);
        });
    }

    private static Point limb(Point grip, Point axis, Point front, double along, double back) {
        return grip.add(axis.scale(along)).sub(front.scale(back));
    }

    private void bow(Point grip, Point axis, Point front, Point nock, double tension) {
        double arc=6.7+1.75*tension, half=24-.9*tension;
        Point top=limb(grip,axis,front,half,arc), bottom=limb(grip,axis,front,-half,arc);
        Point string=nock==null ? top.to(bottom,.5):nock;
        for (int sign : new int[]{-1,1}) {
            Point tip=sign>0 ? top:bottom;
            layer(string.to(tip,.5),()->{
                double u=nock==null ? (x(top)+x(bottom))*.5:x(nock);
                double v=nock==null ? (y(top)+y(bottom))*.5:y(nock);
                line(g,DARK,2,u,v,x(tip),y(tip));
                line(g,0xe4dabb,1,u,v,x(tip),y(tip));
            });
            Point[] curve={
                limb(grip,axis,front,sign*2.7,0),limb(grip,axis,front,sign*5,0),
                limb(grip,axis,front,sign*11,.85),limb(grip,axis,front,sign*16,3+.45*tension),
                limb(grip,axis,front,sign*20.8,arc-.66),limb(grip,axis,front,sign*(half-.8),arc+.43),tip
            };
            layer(grip.to(tip,.47),()->{
                for (int i=1;i<curve.length;i++) stroke(EDGE,i<4 ? 5:4,curve[i-1],curve[i]);
                for (int i=1;i<curve.length;i++) {
                    Point a=curve[i-1],b=curve[i];
                    stroke(i==1 ? HIDE:TAN,i<4 ? 3:2,a,b);
                    stroke(i==1 ? TAN:0xf3b665,1,a,b);
                }
                stroke(EDGE,5.2,limb(grip,axis,front,sign*3.6,0),limb(grip,axis,front,sign*5.2,0));
                stroke(0xcc8041,3.2,limb(grip,axis,front,sign*3.6,0),limb(grip,axis,front,sign*5.2,0));
                stroke(GOLD,1.4,limb(grip,axis,front,sign*4.4,0),limb(grip,axis,front,sign*5.2,0));
                stroke(GOLD,1.8,curve[5],tip);
            });
        }
    }

    static void detachedBow(Graphics2D g, int dir, Point grip, Point axis, Point front) {
        var art=new ArcherArt(dir,new ArcherPose(),TeamLivery.BLUE);
        art.g=(Graphics2D)g.create();
        art.bow(grip,axis,front,null,0);
        art.paintLayers();
        art.g.dispose();
    }

    private void skeleton() {
        for (var leg:new Leg[]{p.leftLeg,p.rightLeg}) {
            bone(leg.hip(),leg.knee(),4.3);
            bone(leg.knee(),leg.ankle(),3.5);
            bone(leg.ankle(),leg.toe(),2.3);
        }
        for (var arm:new Arm[]{p.left,p.right}) {
            bone(arm.shoulder(),arm.elbow(),3.7);
            bone(arm.elbow(),arm.hand(),3.1);
        }
        bone(p.waist,p.chest,4.0);
        bone(p.leftLeg.hip(),p.rightLeg.hip(),4.7);
        for (int i=0;i<5;i++) {
            Point rib=p.mount(0,0,-2.3-i*1.73);
            for (int side : new int[]{-1,1}) {
                Point curve=rib.add(p.across.scale(side*(5.2-i*.23))).add(p.forward.scale(1.45));
                bone(rib,curve,2.1);
                bone(curve,rib.add(p.forward.scale(4.1)).sub(p.spine.scale(.78)),1.9);
            }
        }
        var skull=p.head;
        layer(skull,()->{
            double a=x(skull),b=y(skull);
            oval(g,EDGE,a,b,13.4,12.0);
            oval(g,0xbda886,a,b,10.5,9.3);
            oval(g,0xe6d7ae,a-1.6,b-2.45,7.7,5.4);
            double forwardView=fy*cos(p.headTurn)+fx*sin(p.headTurn);
            int side=fx>=0 ? 1:-1;
            if(forwardView>.5) {
                box(g,DARK,a-3.5,b-.1,2.4,2.05);
                box(g,DARK,a+1.5,b-.1,2.4,2.05);
                box(g,0x775d46,a-1.4,b+2.35,2.5,1.1);
            } else if(forwardView>=0) {
                box(g,DARK,a+side*2.1,b-.1,2.5,2.05);
            }
            if(forwardView>=0) line(g,0x8e7257,1,a-2.4,b+3.8,a+2.2,b+3.8);
        });
    }

    private void bone(Point a, Point b, double width) {
        layer(a.to(b,.5),()->{
            stroke(EDGE,width+1.9,a,b);
            stroke(0xc5af88,width,a,b);
            stroke(0xebe0c3,1.05,a.to(b,.15),a.to(b,.77));
        });
    }

    private void wear() {
        if(damage==0) return;
        int view=depth(p.forward)>0 ? 1:-1;
        Point start=p.mount(3.9,view*4.90,-5.7);
        layer(start,()->{
            for(int i=0;i<damage;i++) {
                Point a=start.sub(p.spine.scale(i*2.3)).sub(p.across.scale(i*1.92));
                Point b=a.add(p.across.scale(2.4+i*.35)).sub(p.spine.scale(1.25));
                stroke(0x592c31,1.6,a,b);
                stroke(0xa06652,.8,a.to(b,.37),b);
            }
        });
    }

    private void live(Stage stage) {
        leg(p.leftLeg);
        leg(p.rightLeg);
        layer(p.chest.to(p.waist,.37),this::trunk);
        arm(p.left);
        arm(p.right);
        layer(p.head,this::face);
        if(stage!=Stage.BODY) {
            mantle();
            wear();
        }
        if(stage==Stage.EQUIPPED || stage==Stage.QUIVER) quiver();
        if(stage==Stage.EQUIPPED) {
            bow(p.left.hand(),p.bowAxis,p.bowFront,p.stringNock,p.tension);
            if(p.arrow!=null) {
                Point tail=p.arrow, tip=p.tip;
                layer(tail.to(tip,.35),()->ArrowArt.shaft(g,x(tail),y(tail),x(tip),y(tip),false));
            }
        }
    }

    private void paintLayers() {
        layers.sort(Comparator.comparingDouble(Layer::depth));
        for(Layer part:layers) part.paint.run();
    }

    static BufferedImage portrait(ArcherPose pose, TeamLivery fabric, int damage) {
        var image=new BufferedImage(160,160,BufferedImage.TYPE_INT_RGB);
        var bg=image.createGraphics();
        grad(bg,0x56372c,0x172239,0,0,160,160);
        oval(bg,0x61d79756,81,75,54,49);
        bg.dispose();
        var art=new ArcherArt(3,pose,fabric,damage);
        art.g=PixelArt.pixels(image);
        art.g.scale(2,2);
        art.g.translate(80,326);
        art.g.scale(4.46,4.46);
        art.stage=Stage.CLOTHES;
        art.live(Stage.CLOTHES);
        art.paintLayers();
        art.g.dispose();
        return image;
    }

    BufferedImage render(Stage stage) {
        return render(stage,136,108,Sprites.FOOT_X,Sprites.FOOT_Y,false);
    }

    BufferedImage renderRemains(Stage stage) {
        return render(stage,REMAINS_WIDTH,REMAINS_HEIGHT,REMAINS_X,REMAINS_Y,true);
    }

    private BufferedImage render(Stage stage, int width, int height, int anchorX, int anchorY, boolean remains) {
        this.stage=stage;
        layers.clear();
        var image=new BufferedImage(width,height,BufferedImage.TYPE_INT_ARGB);
        g=PixelArt.pixels(image);
        g.scale(2,2);
        g.translate(anchorX,anchorY);
        if(stage==Stage.SKELETON) {
            skeleton();
            if(remains) quiver();
        } else live(stage);
        paintLayers();
        g.dispose();
        return image;
    }
}
