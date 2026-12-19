package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;

import GamePackage.FootmanPose.Point;
import static GamePackage.Art.*;
import static GamePackage.GameEntity.Motion.*;

/** Iva's own articulated model. Camera is applied after computing the pose. */
final class IvaRig {
    private static final int SHADE=0x173737, MOSS=0x305b50, LEAF=0x648850;
    private static final int PALE=0x9db56e, HIDE=0x845d43, HIDE_DARK=0x4e3730;
    private static final int SKIN=0xdb9d65, SKIN_SHADOW=0x945640, GOLDWOOD=0xc99354;

    record Limb(Point root, Point joint, Point end) {}
    record Pose(Point pelvis, Point chest, Point neck, Point head, Limb[] legs,
                Limb left, Limb right, Point bow, Point nock, Point quiver,
                Point arrow, Point tip) {}
    record Screen(double x, double y) {}
    private record Layer(double depth, Runnable paint) {}

    private record View(double cos, double sin) {
        View(int heading) {
            this(Math.cos(heading*Math.PI/8),Math.sin(heading*Math.PI/8));
        }

        Screen at(Point p) {
            return new Screen(cos*p.y()-1.13*sin*p.x(), Game.PITCH*depth(p)-p.z());
        }

        double depth(Point p) {
            return sin*p.y()+cos*p.x();
        }
    }

    private IvaRig() {}

    private static Point at(double side, double forward, double height) {
        return new Point(side,forward,height);
    }

    private static Point at(BowArt.Point p) {
        return p == null ? null : at(p.side(),p.forward(),p.up());
    }

    private static Point midpoint(Point a, Point b) {
        return a.add(b).scale(.5);
    }

    private static Limb limb(Point root,Point end,Point pole,double length) {
        var reach=root.to(end);
        double d=reach.length();
        var axis=reach.unit();
        if (d>=2*length) {
            // Only hands may reach the edge of their envelope; preserve bone lengths.
            d=2*length-.05;
            end=root.add(axis.scale(d));
        }
        var normal=pole.add(axis.scale(-axis.dot(pole))).unit();
        var joint=root.add(axis.scale(d/2)).add(normal.scale(Math.sqrt(length*length-d*d/4)));
        return new Limb(root,joint,end);
    }

    static Pose pose(GameEntity.Motion motion,int frame,boolean diagonal,int grade,int shot) {
        boolean walking=motion==WALK;
        boolean shooting=motion==ATTACK;
        double phase=walking ? Gait.phase(frame):frame/16.;
        double cycle=phase*Math.PI*2;
        double sway=walking ? .64*Math.sin(cycle):1.04*Math.sin(cycle);
        double lift=walking ? .6*Math.cos(2*cycle):.78*Math.sin(cycle+.55);
        var pelvis=at(sway,0,(walking ? 20.5 : shooting ? 23.8 : 25.3)+lift);
        var chest=at(sway*.72,walking ? 1.8:0,(walking ? 31.7 : 34.0)+lift);
        var neck=chest.move(0,.35,5.6);
        var head=neck.move(!walking && !shooting ? 1.26*Math.cos(cycle-.35):0,.85,6.1+(!walking && !shooting?.64*Math.cos(cycle+.25):0));
        var legs=new Limb[2];
        var arms=new Limb[2];
        var bow=new BowArt(1,0,Math.clamp(shot,0,47),false,0);
        var grip=shooting ? at(bow.grip) : chest.move(-9.8,3.8,walking ? -16+1.5*Math.cos(cycle):-17.8);
        var fingers=shooting ? at(bow.fingers) : chest.move(8.7,2.2+(walking ? -3.2*Math.cos(cycle):0),-18.2);
        for (int i=0;i<2;i++) {
            int side=2*i-1;
            var foot=walking ? Gait.foot(phase+i*.5,Gait.distance(diagonal?2:0),6) : new Gait.Foot(0,0,true);
            double rise=walking ? -grade*foot.along()/Gait.distance(diagonal?2:0):0;
            var hip=pelvis.move(side*3.4,0,0);
            var ankle=at(side*4.5,foot.along()+side*.5,2.3+foot.lift()+rise);
            legs[i]=limb(hip,ankle,at(side*.20,1,-.12),13.3);
            var shoulder=chest.move(side*7.4,0,0);
            arms[i]=limb(shoulder,i==0?grip:fingers,(shooting ? at(side*.62,-.13,-1) : at(side*.30,-.85,-.35)),11);
        }
        var actualGrip=arms[0].end;
        var string=shooting && bow.loaded ? arms[1].end : actualGrip.move(0,-5,0);
        return new Pose(pelvis,chest,neck,head,legs,arms[0],arms[1],actualGrip,string,
                chest.move(6.7,-5.7,8.5),shooting?at(bow.arrow):null,shooting?at(bow.tip):null);
    }

    // Shared with the projectile renderer: the first flight frame uses the
    // exact same projected shaft endpoints as the last frame on the string.
    static Screen projectileStart(int facing,BowArt.Point source) {
        return new View(facing).at(at(source));
    }

    static BufferedImage draw(GameEntity.Motion motion,int frame,boolean diagonal,int grade,int shot,int facing) {
        return render(pose(motion,frame,diagonal,grade,shot),facing,true);
    }

    static BufferedImage render(Pose p,int facing,boolean gear) {
        var image=new BufferedImage(136,108,BufferedImage.TYPE_INT_ARGB);
        var g=Art.brush(image);
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,java.awt.RenderingHints.VALUE_ANTIALIAS_OFF);
        g.translate(Sprites.FOOT_X,Sprites.FOOT_Y);
        var view=new View(facing);
        var layers=new ArrayList<Layer>();
        for (var leg:p.legs) {
            segment(layers,g,view,leg.root,leg.joint,7,HIDE_DARK,0x765844);
            segment(layers,g,view,leg.joint,leg.end,6,HIDE,0xa47a56);
            var toe=leg.end.move(0,4.2,-1);
            segment(layers,g,view,leg.end.move(0,-2,-1),toe,5,0x3c3932,0x757150);
        }
        layers.add(new Layer(view.depth(p.chest),()->torso(g,view,p)));
        var back=p.chest.move(0,-3.3,1);
        if (gear) layers.add(new Layer(view.depth(back),()->mantle(g,view,back,p.pelvis)));
        for (var arm:new Limb[]{p.left,p.right}) {
            segment(layers,g,view,arm.root,arm.joint,7,MOSS,LEAF);
            segment(layers,g,view,arm.joint,arm.end,5,HIDE_DARK,0x9c7450);
            layers.add(new Layer(view.depth(arm.end)+.03,()->dot(g,view,arm.end,3.1,SKIN)));
        }
        layers.add(new Layer(view.depth(p.head),()->head(g,view,p.head,p.neck)));
        if (gear) {
            layers.add(new Layer(view.depth(p.quiver),()->quiver(g,view,p.quiver)));
            layers.add(new Layer(view.depth(p.bow)-.03,()->bow(g,view,p.bow,p.nock)));
            if (p.arrow!=null) {
                layers.add(new Layer(view.depth(midpoint(p.arrow,p.tip)),()->{
                    var tail=view.at(p.arrow);
                    var tip=view.at(p.tip);
                    ArrowArt.shaft(g,tail.x,tail.y,tip.x,tip.y,false);
                }));
            }
        }
        layers.sort(Comparator.comparingDouble(Layer::depth));
        for (var layer:layers) layer.paint.run();
        g.dispose();
        return image;
    }

    private static void segment(ArrayList<Layer> layers,Graphics2D g,View v,Point a,Point b,double width,int color,int lit) {
        layers.add(new Layer(v.depth(midpoint(a,b)),()->{
            stroke(g,v,INK,width,a,b);
            stroke(g,v,color,width-2,a,b);
            stroke(g,v,lit,1.35,a.move(-.6,.2,.3),b.move(-.6,.2,.3));
        }));
    }

    private static void stroke(Graphics2D g,View v,int color,double width,Point a,Point b) {
        var x=v.at(a);
        var y=v.at(b);
        line(g,color,width,x.x,x.y,y.x,y.y);
    }

    private static void dot(Graphics2D g,View v,Point at,double size,int color) {
        var a=v.at(at);
        oval(g,INK,a.x,a.y,size+1,size+1);
        oval(g,color,a.x,a.y,size,size);
    }

    private static void polygon(Graphics2D g,View v,int color,Point... corners) {
        var xy=new double[2*corners.length];
        for (int i=0;i<corners.length;i++) {
            var a=v.at(corners[i]);
            xy[2*i]=a.x;
            xy[2*i+1]=a.y;
        }
        poly(g,color,xy);
    }

    private static void torso(Graphics2D g,View v,Pose p) {
        var c=p.chest;
        var h=p.pelvis;
        stroke(g,v,INK,14,c,h);
        stroke(g,v,SHADE,11,c,h);
        if (Math.abs(v.cos)>.1) {
            double side=v.cos>0?1:-1;
            polygon(g,v,INK,c.move(side*6,-3.3,1.3),c.move(side*7,3.8,1),
                    h.move(side*4.4,3.9,-1.7),h.move(side*5,-3,-1.3));
            polygon(g,v,MOSS,c.move(side*5.7,-2.5,.4),c.move(side*6.3,2.8,.4),
                    h.move(side*4,2.8,-.4),h.move(side*4.6,-2.2,-.4));
        }
        if (Math.abs(v.sin)>.1) {
            double front=v.sin>0?1:-1;
            polygon(g,v,INK,c.move(-7,front*4,1),c.move(7,front*4,1),
                    h.move(5,front*3.4,-1.5),h.move(-5,front*3.4,-1.5));
            polygon(g,v,MOSS,c.move(-6,front*4,.2),c.move(6,front*4,.2),
                    h.move(4,front*3.4,-.2),h.move(-4,front*3.4,-.2));
            polygon(g,v,LEAF,c.move(-6,front*4,.2),c.move(1,front*4,.1),
                    c.move(-2,front*4,-3.5),c.move(-6,front*4,-3));
        }
        if (v.sin>.12) {
            stroke(g,v,HIDE_DARK,2.8,c.move(5,2.8,2),h.move(-3,2.7,-.5));
            dot(g,v,c.move(2,3,0),1.3,PALE);
        }
        stroke(g,v,INK,4,h.move(-5,0,1.6),h.move(5,0,1.6));
        stroke(g,v,HIDE,2,h.move(-5,0,1.6),h.move(5,0,1.6));
    }

    private static void mantle(Graphics2D g,View v,Point c,Point h) {
        if (v.sin>.46) return;
        polygon(g,v,INK,c.move(-7,-.3,1),c.move(7,0,1),h.move(7,-3,-5),
                h.move(1,-5,-9),h.move(-7,-3,-5));
        polygon(g,v,SHADE,c.move(-6,-.3,0),c.move(6,0,0),h.move(6,-3,-4),
                h.move(1,-5,-7),h.move(-6,-3,-4));
        stroke(g,v,LEAF,1.3,c.move(-3,0,0),h.move(1,-4,-5));
    }

    private static void head(Graphics2D g,View v,Point center,Point neck) {
        stroke(g,v,HIDE_DARK,5,neck,center);
        dot(g,v,center.move(0,-.8,1.5),7.4,SHADE);
        polygon(g,v,INK,center.move(-5,-1,6),center.move(-2,-2,10),
                center.move(3,-2,7),center.move(6,-1,2),center.move(4,-2,-5),center.move(-5,-2,-4));
        polygon(g,v,LEAF,center.move(-4,-.7,5.9),center.move(-2,-1.7,8.5),
                center.move(2,-1.6,6),center.move(4,-1,2),center.move(-4,0,2.5));
        if (v.sin<-.28) return;
        double side=Math.abs(v.cos)>.72 ? (v.cos>0?1:-1)*1.6:0;
        var jaw=center.move(side,3.2,-2.5);
        var brow=center.move(side,3.4,1.8);
        stroke(g,v,SKIN_SHADOW,8,brow,jaw);
        stroke(g,v,SKIN,5.6,brow.move(-.5,.4,0),jaw.move(-.5,.4,.3));
        for (int i:new int[]{-1,1}) {
            if (i*v.cos<-.73) continue;
            var eye=center.move(side+i*1.7,4.9,.7);
            stroke(g,v,INK,1.6,eye.move(-.7,0,0),eye.move(.7,0,.2));
        }
        var nose=center.move(side,5.8,-.25);
        stroke(g,v,0xe9b77c,1.2,nose,nose.move(.3,.4,-1.85));
        stroke(g,v,PALE,1.5,brow.move(-3,.5,2.8),brow.move(3,.5,2.3));
    }

    private static void quiver(Graphics2D g,View v,Point mouth) {
        var base=mouth.move(-7,-1,-18);
        stroke(g,v,INK,8,mouth,base);
        stroke(g,v,HIDE_DARK,6,mouth,base);
        stroke(g,v,HIDE,2.4,mouth.move(-1,-.2,0),base.move(-1,-.2,0));
        for (int i=-1;i<=1;i++) {
            var tip=mouth.move(i*2.1,0,4.5+Math.abs(i)*1.4);
            stroke(g,v,GOLDWOOD,1.2,tip,mouth.move(i*1.4,0,-1));
            stroke(g,v,PALE,2,tip,tip.move(-.3,0,-1.3));
        }
    }

    private static void bow(Graphics2D g,View v,Point hand,Point nock) {
        var bottom=hand.move(.4,-3.4,-12);
        var lower=hand.move(0,1.4,-6.5);
        var upper=hand.move(0,1.5,6.5);
        var top=hand.move(-.4,-4.1,13);
        stroke(g,v,0xdfd7ac,1.45,bottom,nock);
        stroke(g,v,0xdfd7ac,1.45,nock,top);
        Point[] curve={bottom,lower,hand,upper,top};
        for (int j=1;j<curve.length;j++) {
            stroke(g,v,INK,4,curve[j-1],curve[j]);
            stroke(g,v,GOLDWOOD,2.15,curve[j-1],curve[j]);
        }
    }
}
