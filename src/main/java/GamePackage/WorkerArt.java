package GamePackage;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;

import static GamePackage.Art.*;
import static GamePackage.PixelArt.shade;
import static GamePackage.WorkerPose.*;
import static java.lang.Math.*;

/** Renders material and props on the WorkerPose rig; a camera only projects it. */
final class WorkerArt {
    enum Layer {BODY, CLOTHES, EQUIPPED, SKELETON}
    static final int WIDTH=192, HEIGHT=158, ANCHOR_X=96, ANCHOR_Y=116;
    static final int FOOT_X=ANCHOR_X, FOOT_Y=ANCHOR_Y;
    static final double WHEEL_CIRCUMFERENCE=14*PI*WORLD_PIXELS;
    static final Point PARKED_HANDLES=new Point(0,-8.4,22);
    private static final Point CART_AXLE=new Point(0,-26.4,7.55);
    private static final int INK=0x1d1924, SEAM=0x392937, WOOD=0x8c542d, WOOD_DARK=0x503427;
    private static final int HIDE=0x774632, HIDE_LIGHT=0xc18450, LINEN=0xc8ad7b, LIGHT_LINEN=0xead6a4;
    private static final int PANTS=0x555043, IRON=0x6e7c89, STEEL=0xbeccd1, BONE=0xb9a687;
    private static final double[] RING_S={-.60,.58,1,1,.59,-.60,-1,-1};
    private static final double[] RING_F={1,1,.55,-.56,-1,-1,-.57,.57};
    private record Part(double z, Runnable brush) {}
    private record Face(int color, Point[] points, Point center) {}

    private final WorkerPose p;
    private final Graphics2D g;
    private final int direction, beard, hairline, eyeColor, damage, skin, hair, cloth, clothDark, clothLight;
    private final double noseShape, chinShape, brow;
    private final boolean militia;
    private final Layer layer;
    private final double fx,fy;
    private final ArrayList<Part> parts=new ArrayList<>();

    private WorkerArt(Graphics2D g,WorkerPose p,int angle,Layer layer,TeamLivery livery,int identity,int damage,boolean militia) {
        this.g=g;
        this.p=p;
        this.layer=layer;
        int preset=Math.floorMod(identity,9360), features=preset/13;
        int tone=Math.floorMod(preset,5);
        beard=preset%13;
        hairline=features/180%4;
        noseShape=(features/5%4-1.5)*.49;
        chinShape=(features/20%3-1)*.43;
        brow=(features/60%3-1)*.27;
        eyeColor=new int[]{0x4e3431,0x537993,0x526d42,0x727d86,0x806039}[features%5];
        this.direction=Math.floorMod(angle,16);
        this.damage=Math.clamp(damage,0,3);
        this.militia=militia;
        fx=cos(direction*PI/8);
        fy=sin(direction*PI/8);
        skin=new int[]{0xc78652,0xc17e51,0xd19361,0xaf7450,0xc28962}[tone];
        hair=new int[]{0x493024,0x684329,0x393136,0x76452c,0x776a57}[tone];
        cloth=livery.paint(0x356496);
        clothDark=livery.paint(0x203650);
        clothLight=livery.paint(0x668eb7);
    }

    static BufferedImage render(WorkerPose pose,int direction,Layer layer,Prop prop,TeamLivery livery,
                                int identity,int damage,boolean militia) {
        return render(pose,direction,layer,prop,livery,identity,damage,militia,pose.phase*60,Prop.NONE,prop==Prop.CART,false);
    }

    static BufferedImage render(WorkerPose pose,int direction,Layer layer,Prop prop,TeamLivery livery,
                                int identity,int damage,boolean militia,double wheelTravel,Prop cargo,boolean cart,boolean torch) {
        var image=new BufferedImage(WIDTH,HEIGHT,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=PixelArt.pixels(image);
        g.scale(2,2);
        g.translate(ANCHOR_X,ANCHOR_Y);
        var art=new WorkerArt(g,pose,direction,layer,livery,identity,damage,militia);
        art.draw(prop,wheelTravel,cargo,cart,torch);
        g.dispose();
        return image;
    }

    static void detached(Graphics2D graphics, Prop prop,int direction,Point origin,Point axis) {
        Graphics2D g=(Graphics2D)graphics.create();
        var art=new WorkerArt(g,new WorkerPose(Action.HOLD,0,0,false),direction,Layer.EQUIPPED,TeamLivery.BLUE,0,0,false);
        if (prop==Prop.CART) {
            art.cart(origin,0,Prop.NONE);
            art.paintParts();
        }
        else if (load(prop)) art.cargo(prop,origin,axis);
        else art.tool(prop,origin,axis);
        g.dispose();
    }

    static void detachedCart(Graphics2D graphics,int direction,Point handles,double wheelTravel,Prop cargo) {
        var g=(Graphics2D)graphics.create();
        var art=new WorkerArt(g,new WorkerPose(Action.HOLD,0,0,false),direction,Layer.EQUIPPED,TeamLivery.BLUE,0,0,false);
        art.cart(handles,wheelTravel,cargo);
        art.paintParts();
        g.dispose();
    }

    static BufferedImage portrait(int identity,int damage,boolean militia,TeamLivery livery,int frame) {
        var image=new BufferedImage(160,160,BufferedImage.TYPE_INT_RGB);
        var bg=image.createGraphics();
        grad(bg,0x57392e,0x1d202a,0,0,160,160);
        oval(bg,0x46edb269,78,78,51,53);
        for(int i=0;i<8;i++) {
            double q=i*3;
            line(bg,0x21372b36,1,q,143,158,24+q);
        }
        bg.dispose();
        var g=PixelArt.pixels(image);
        g.scale(2,2);
        g.translate(77,338);
        g.scale(4.45,4.45);
        var pose=new WorkerPose(Action.IDLE,frame/16.,60,false);
        var rig=new WorkerArt(g,pose,3,Layer.CLOTHES,livery,identity,damage,militia);
        // Same head and shoulder mesh as the sprite, at portrait scale; no independent identity.
        rig.draw(Prop.NONE,0,Prop.NONE,false,false);
        g.dispose();
        return image;
    }

    private double depth(Point q) { return fy*q.forward()-fx*q.side(); }
    private double x(Point q) { return WORLD_PIXELS*(fy*q.side()+fx*q.forward()); }
    private double y(Point q) {
        return -1.24*q.up()+depth(q)*(.27+(WORLD_PIXELS*Game.PITCH-.27)*Math.clamp(1-q.up()/26.,0,1));
    }
    private double order(Point q) { return depth(q)+q.up()*.29; }
    private void part(Point q,Runnable brush) { parts.add(new Part(order(q),brush)); }
    private void ink(int color,double w,Point a,Point b) {
        line(g,color,w,x(a),y(a),x(b),y(b));
    }
    private void pad(int color,Point a,double w,double h) { oval(g,color,x(a),y(a),w,h); }
    private static Point at(Point c,Point along,Point front,Point up,double x,double y,double z) {
        return c.add(along.scale(x)).add(front.scale(y)).add(up.scale(z));
    }
    private void facet(int color,Point... q) {
        var path=new Path2D.Double();
        path.moveTo(x(q[0]),y(q[0]));
        for(int i=1;i<q.length;i++) path.lineTo(x(q[i]),y(q[i]));
        path.closePath();
        g.setColor(color(color));
        g.fill(path);
    }

    private Point[] ring(Point c,Point side,Point nose,double width,double thick) {
        Point[] r=new Point[8];
        for(int i=0;i<8;i++) r[i]=c.add(side.scale(width*RING_S[i])).add(nose.scale(thick*RING_F[i]));
        return r;
    }

    /** Draw an octagonal volume in camera order. Small parts sort against other anatomy at their midpoint. */
    private void shell(Point[] upper,Point[] lower,int material) {
        ArrayList<Face> faces=new ArrayList<>(10);
        faces.add(new Face(shade(material,21),upper,upper[0].to(upper[4],.5)));
        faces.add(new Face(shade(material,-31),lower,lower[0].to(lower[4],.5)));
        for(int i=0;i<8;i++) {
            int j=(i+1)&7;
            Point center=upper[i].to(upper[j],.5).to(lower[i].to(lower[j],.5),.5);
            int sun=(int)(RING_F[i]*9-RING_S[i]*13);
            faces.add(new Face(shade(material,sun-10+(i==0 ? 8:0)),new Point[]{upper[i],upper[j],lower[j],lower[i]},center));
        }
        faces.sort(Comparator.comparingDouble(f->order(f.center)));
        // Ink only the outside silhouette: repeated seams inside polygon cells would flatten the volume.
        Path2D outline=silhouette(upper,lower);
        var edge=(Graphics2D)g.create();
        edge.setColor(color(INK));
        edge.setStroke(new BasicStroke(1.7f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        edge.draw(outline);
        edge.dispose();
        for(Face f:faces) facet(f.color,f.points);
    }

    private record Pixel(double x,double y) {}

    private static double turn(Pixel a,Pixel b,Pixel c) {
        return (b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x);
    }

    private Path2D silhouette(Point[] upper,Point[] lower) {
        var points=new ArrayList<Pixel>(upper.length+lower.length);
        for(Point[] row:new Point[][]{upper,lower}) for(Point q:row) points.add(new Pixel(x(q),y(q)));
        points.sort(Comparator.comparingDouble(Pixel::x).thenComparingDouble(Pixel::y));
        var hull=new ArrayList<Pixel>(points.size());
        for(var point:points) {
            while(hull.size()>1 && turn(hull.get(hull.size()-2),hull.getLast(),point)<=0) hull.removeLast();
            hull.add(point);
        }
        int last=hull.size();
        for(int i=points.size()-2;i>=0;i--) {
            var point=points.get(i);
            while(hull.size()>last && turn(hull.get(hull.size()-2),hull.getLast(),point)<=0) hull.removeLast();
            hull.add(point);
        }
        var shape=new Path2D.Double();
        var first=hull.getFirst();
        shape.moveTo(first.x,first.y);
        for(int i=1;i<hull.size();i++) shape.lineTo(hull.get(i).x,hull.get(i).y);
        shape.closePath();
        return shape;
    }

    private Point[] flat(Point p,double halfW,double halfD) {
        return ring(p,ACROSS,FORWARD,halfW,halfD);
    }

    private void block(Point top,Point bottom,Point side,Point front,double w,double d,int color) {
        shell(ring(top,side,front,w,d),ring(bottom,side,front,w,d),color);
    }

    /** Limb section gets a capped outline and an asymmetrical light-facing fold. */
    private void segment(Point a,Point b,double wa,double wb,int hue,boolean fold) {
        double dx=x(b)-x(a), dy=y(b)-y(a), h=hypot(dx,dy);
        if(h<.24) {
            pad(INK,b,wb+.65,wb);
            pad(hue,b,max(.4,wb-.5),max(.4,wb-.5));
            return;
        }
        var s=(Graphics2D)g.create();
        s.translate(x(a),y(a));
        s.rotate(atan2(-dx,dy));
        poly(s,INK,-wa,0,-wa*.69,-1.6,wa*.63,-1.6,wa,0,wb,h,wb*.62,h+1.6,-wb*.65,h+1.6,-wb,h);
        poly(s,shade(hue,-24),1-wa,.14,-wa*.64,-.75,wa*.61,-.65,wa-1,.2,wb-1,h,wb*.62,h+.6,1-wb,h+.25);
        double light=dx*.62+dy>=0 ? 1:-1;
        s.scale(light,1);
        poly(s,hue,1-wa,1,wa*.35,0,wb*.37,h*.78,1-wb,h);
        line(s,shade(hue,25),1.2,1.45-wa,1.1,1.5-wb,h*.53);
        if(fold && h>4) {
            line(s,shade(hue,-24),1,-wb*.66,h*.72,wb*.50,h*.58);
            line(s,shade(hue,24),.8,-wb*.48,h*.81,-wb*.03,h*.72);
        }
        s.dispose();
    }

    private boolean bones() { return layer==Layer.SKELETON; }
    private boolean dressed() { return layer!=Layer.BODY && !bones(); }

    private void boots(Leg l) {
        Point ankle=l.ankle(),toe=l.toe();
        Point direction=toe.sub(ankle).unit();
        Point heel=ankle.sub(direction.scale(1.75));
        Point nose=ankle.to(toe,.92);
        double lift=ankle.up()-2.35;
        Point sole=new Point(heel.side(),heel.forward(),max(.05,lift));
        Point cap=new Point(nose.side(),nose.forward(),max(.50,lift+toe.up()-ankle.up()+1.3));
        if(bones()) {
            ink(INK,4.6,sole,cap);
            ink(BONE,2.4,sole,cap);
            return;
        }
        int base=dressed() ? HIDE:0x67636a;
        ink(INK,8.35,sole,cap);
        ink(shade(base,-21),6.1,sole,cap);
        ink(base,5.1,heel,ankle.to(toe,.78));
        ink(shade(base,33),1.6,ankle.to(toe,.35),nose.add(UP.scale(.25)));
        ink(INK,1.4,sole.sub(UP.scale(.33)),cap.sub(UP.scale(.43)));
        if(dressed()) {
            Point cuff=ankle.to(l.knee(),.22);
            ink(HIDE_LIGHT,1.6,cuff.add(ACROSS.scale(-1.6)),cuff.add(ACROSS.scale(1.5)));
        }
    }

    private void leg(Leg l) {
        var hip=l.hip(); var knee=l.knee(); var ankle=l.ankle();
        part(hip.to(knee,.54),()->segment(hip,knee,bones() ? 2.15:5.25,bones() ? 2.1:4.15,bones() ? BONE:PANTS,true));
        part(knee.to(ankle,.5),()->{
            segment(knee,ankle,bones() ? 2.14:4.1,bones() ? 1.68:3.1,bones() ? BONE:PANTS,true);
            if(dressed()) {
                var cuff=knee.to(ankle,.36);
                segment(cuff,ankle,4,3.3,HIDE,true);
                segment(cuff,cuff.to(ankle,.24),4.45,4.3,WOOD_DARK,false);
                var light=cuff.to(ankle,.20);
                ink(HIDE_LIGHT,1.05,light.sub(ACROSS.scale(1.3)),light.add(ACROSS.scale(1.3)));
            }
        });
        part(ankle.to(l.toe(),.44),()->boots(l));
    }

    private void fingers(Point hand) {
        pad(INK,hand,4.4,3.8);
        pad(bones() ? BONE:skin,hand,3.35,2.7);
        Point mark=hand.add(UP.scale(.8));
        pad(shade(bones() ? BONE:skin,31),mark,1.85,.85);
    }

    private void arm(Arm arm) {
        Point a=arm.shoulder(), b=arm.elbow(), c=arm.hand();
        part(a.to(b,.5),()->{
            if(bones()) {
                segment(a,b,1.85,1.57,BONE,false);
                return;
            }
            segment(a,b,4.95,3.85,dressed() ? LINEN:0x8c877f,true);
            if(dressed()) {
                if(arm==p.left) {
                    var armBand=a.to(b,.32);
                    var armEnd=a.to(b,.54);
                    segment(armBand,armEnd,4.76,4.18,cloth,false);
                    Point stitch=armBand.to(armEnd,.63);
                    ink(clothLight,1.05,stitch.sub(p.forward.scale(1.34)),stitch.add(p.forward.scale(1.34)));
                }
                var cuff=a.to(b,.81);
                segment(cuff,b,4.1,4.0,0xaa895d,false);
                ink(LIGHT_LINEN,1.42,cuff.sub(p.forward.scale(1.4)),cuff.add(p.forward.scale(1.35)));
            }
        });
        part(b.to(c,.54),()->{
            segment(b,c,bones() ? 1.65:3.66,bones() ? 1.25:2.67,bones() ? BONE:skin,true);
            if(dressed()) {
                var wrist=b.to(c,arm==p.right ? .80:.87);
                segment(wrist,c,3.05,2.9,HIDE,false);
                ink(shade(HIDE_LIGHT,-16),1.1,wrist.sub(p.forward.scale(1.04)),wrist.add(p.forward.scale(1.19)));
            }
        });
        part(c,()->fingers(c));
    }

    private void trunk() {
        Point top=p.mount(0,0,1.0), ribs=p.mount(0,0,-6.8), belt=p.mount(0,0,-13.1), hem=p.mount(0,1.0,-17.1);
        if(bones()) {
            ink(INK,5.6,p.waist,p.chest);
            ink(BONE,3.8,p.waist,p.chest);
            for (int i=0;i<5;i++) {
                Point root=p.mount(0,0,-2.5-i*1.65);
                for(int s:new int[]{-1,1}) {
                    Point a=root.add(p.across.scale(s*(5.6-i*.2))).add(p.forward.scale(1.0));
                    Point b=root.add(p.across.scale(s*(3.25-i*.18))).add(p.forward.scale(4.0)).sub(p.spine.scale(.95));
                    ink(INK,2.4,root,a);
                    ink(BONE,1.4,root,a);
                    ink(BONE,1.45,a,b);
                }
            }
            ink(BONE,4.0,p.waist.sub(p.across.scale(3.9)),p.waist.add(p.across.scale(3.9)));
            return;
        }
        int shirt=dressed() ? LINEN:0x817e76;
        shell(ring(top,p.across,p.forward,7.85,4.55),ring(ribs,p.across,p.forward,7.6,4.45),shirt);
        shell(ring(ribs,p.across,p.forward,7.55,4.45),ring(belt,p.across,p.forward,5.05,3.7),dressed() ? cloth:0x77736a);
        shell(ring(belt,p.across,p.forward,5.4,3.7),ring(hem,p.across,p.forward,6.45,3.77),dressed() ? clothDark:0x6d6960);
        if(!dressed()) return;

        // A turned cloth collar carries the owner hue at card scale too.
        if (depth(p.forward)>.04) {
            var collar=p.mount(0,4.74,.35);
            var dip=p.mount(0,4.97,-3.22);
            facet(clothDark,collar.sub(p.across.scale(3.28)),collar.add(p.across.scale(3.28)),dip);
            ink(clothLight,.86,collar.sub(p.across.scale(2.94)),dip);
        } else {
            var back=p.mount(0,-4.58,-.32);
            ink(cloth,2.38,back.sub(p.across.scale(3.68)),back.add(p.across.scale(3.68)));
        }
        if (depth(p.forward)>.04) {
            Point neck=p.mount(0,4.25,.78), edge=p.mount(0,4.79,-4.75);
            ink(0x5c4333,2.6,neck,edge);
            ink(0xe4c898,1,neck.add(p.across.scale(.70)),edge.add(p.across.scale(.60)));
            for(int i=1;i<=3;i++) pad(0x77614e,neck.to(edge,i*.24),.83,.65);
            Point a=p.mount(-5.3,4.3,-1.7), b=p.mount(3.4,5,-12.1);
            ink(INK,3.85,a,b);
            ink(HIDE,2.48,a,b);
            ink(HIDE_LIGHT,.85,a.to(b,.1),a.to(b,.35));
            Point badge=p.mount(4.2,4.72,-5.7);
            ink(clothDark,4.9,badge,badge.sub(p.spine.scale(4.3)));
            ink(cloth,3.25,badge,badge.sub(p.spine.scale(4)));
            ink(clothLight,.85,badge,badge.sub(p.spine.scale(1.3)));
            if(militia) {
                for (int i=0;i<3;i++) {
                    Point l=p.mount(-5.7,4.85,-3-i*2.7), r=p.mount(4.45,4.93,-3-i*2.7);
                    ink(0x43312b,3.15,l,r);
                    ink(0x84644a,1.8,l,r);
                    pad(0xbda381,l.to(r,.83),.63,.65);
                }
            }
        }
        if (depth(p.forward)<-.12) {
            Point a=p.mount(-5.35,-4.40,-1.8), b=p.mount(3.7,-4.46,-11.8);
            ink(SEAM,3.4,a,b);
            ink(HIDE,2.17,a,b);
            ink(HIDE_LIGHT,.82,a.to(b,.18),a.to(b,.57));
            Point seam=p.mount(3.2,-4.55,-6.45);
            ink(clothLight,1.25,seam,seam.sub(p.spine.scale(4.35)));
        }
        for (int k:new int[]{-1,1}) {
            if(depth(p.across.scale(k))>0) {
                Point p0=p.mount(k*7.28,-2.6,-7.3);
                Point p1=p.mount(k*5.45,-1.55,-12.35);
                ink(clothDark,2.1,p0,p1);
                ink(clothLight,.75,p0.to(p1,.16),p0.to(p1,.61));
            }
        }
        Point upper=p.mount(0,0,-12.1), bottom=p.mount(0,0,-14.5);
        block(upper,bottom,p.across,p.forward,5.7,3.83,WOOD_DARK);
        if(depth(p.forward)>.04) {
            Point clasp=p.mount(.35,4.06,-13.37);
            pad(INK,clasp,2.5,2);
            pad(0xc0a16c,clasp,1.75,1.45);
            pad(SEAM,clasp,.83,.73);
        }
        if (damage>0) {
            boolean front=depth(p.forward)>0;
            int sign=front ? 1:-1;
            for(int i=0;i<damage;i++) {
                Point a=p.mount(-2.2+i*2.5,4.71*sign,-6.75-i*2.05);
                Point b=a.add(p.across.scale(2.4+i*.52)).sub(p.spine.scale(1.45+i*.36));
                ink(damage==3 ? 0x7d4838:SEAM,1.05+i*.13,a,b);
                ink(0xc1aa80,.66,a.to(b,.12),a.to(b,.41));
            }
        }
    }

    private void pouch() {
        Point top=p.mount(-5.75,-.85,-13.4), bottom=p.mount(-6.48,-1.05,-18.5);
        block(top,bottom,p.across,p.forward,2.95,2.41,HIDE);
        Point point=top.sub(p.across.scale(2.51));
        if(depth(p.across)<.06) {
            ink(HIDE_LIGHT,1.05,point.sub(p.forward.scale(1.10)),point.add(p.forward.scale(1.5)));
            pad(0xc6a06c,point.sub(p.spine.scale(1.86)),.9,.85);
        }
    }

    private void face() {
        Point h=p.head;
        Point aa=new Point(cos(p.headTurn),sin(p.headTurn),0);
        Point up=p.spine, front=up.cross(aa).unit(), side=front.cross(up).unit();
        double visible=depth(front), sideView=depth(side);
        int chin=bones() ? BONE:skin;
        int mane=bones() ? 0xc3b497:hairline==3 ? shade(skin,5):hair;
        Point crown=at(h,side,front,up,hairline==1 ? -.78:hairline==2 ? .74:-.31,-.84,5.35);
        Point skull=at(h,side,front,up,0,-.37,1.60);
        Point jaw=at(h,side,front,up,0,.37,-4.68-chinShape);
        shell(ring(skull,side,front,4.17,3.83),ring(jaw,side,front,2.9+chinShape,2.75),chin);
        shell(ring(crown,side,front,3.12,2.77),ring(skull,side,front,4.22,3.88),mane);
        if (!bones()) {
            Point n=p.mount(0,.65,2.2);
            ink(shade(skin,-23),5.4,n,h.sub(up.scale(4.8)));
        }
        if (visible<-.12) {
            if(!bones() && hairline!=3) {
                Point back=at(skull,side,front,up,0,-3.82,0);
                facet(hair,back.add(side.scale(-3.45)).add(up.scale(1.8)),
                        back.add(side.scale(3.41)).add(up.scale(1.9)),
                        back.add(side.scale(3.27)).sub(up.scale(3.1)),back.sub(up.scale(4.6)),
                        back.sub(side.scale(3.32)).sub(up.scale(2.3)));
                ink(shade(hair,23),1.01,back.sub(side.scale(2.9)),back.add(side.scale(1.4)).add(up.scale(2)));
            }
            if(militia && !bones()) helmet(h,side,front,up);
            return;
        }
        int near=sideView>=0 ? 1:-1;
        if(!bones() && abs(sideView)>.27) {
            Point ear=at(h,side,front,up,near*4.12,-.14,-.94);
            pad(INK,ear,1.65,2.25);
            pad(shade(skin,-7),ear,1.08,1.56);
            pad(shade(skin,18),ear.add(up.scale(.64)),.56,.68);
        }

        Point forehead=at(h,side,front,up,-.08,3.49,2.22);
        if (!bones()) {
            Point curl=at(h,side,front,up,-1.7,3.26,3.78);
            Point crease=at(h,side,front,up,1.30,3.18,3.15);
            if(hairline!=3) ink(shade(hair,32),1.2,curl.sub(side.scale(1.11)),curl.add(side.scale(1.4)));
            if(hairline!=3) ink(hair,1.30,crease,crease.sub(up.scale(hairline==1 ? 1.65:1.04)));
            Point bridge=at(h,side,front,up,near*2.7,3.52,-.96);
            ink(shade(skin,18),.96,bridge,bridge.sub(up.scale(1.0)).sub(side.scale(near*.48)));
            Point temple=at(h,side,front,up,near*3.49,2.86,1.46);
            if(hairline!=3) ink(shade(hair,-6),1.53,temple,temple.sub(up.scale(hairline==2 ? 2.65:1.63)));
        }
        Point nose=at(h,side,front,up,0,5.07+noseShape,-.80-.39*noseShape);
        Point base=at(h,side,front,up,0,3.70,-2.05);
        facet(bones() ? 0x80715f:shade(skin,-15),forehead,nose,base,forehead.add(side.scale(near*1.12)).sub(up.scale(2.73)));
        ink(bones() ? 0xd0b997:shade(skin,35),1.03,forehead,nose);
        if(visible>-.03) {
            for(int s:new int[]{-1,1}) {
                if(visible<.58 && s!=near) continue;
                Point eye=at(h,side,front,up,s*1.95,3.63,.68);
                pad(bones() ? 0x40342e:INK,eye,bones() ? 1.65:1.04,bones() ? 1.48:.62);
                if(!bones()) {
                    ink(shade(hair,-2),.92,eye.add(up.scale(1.2+brow)).add(side.scale(s*.92)),eye.add(up.scale(1.08-brow)).sub(side.scale(s*.67)));
                    pad(eyeColor,eye.add(front.scale(.15)).add(side.scale(s*.16)),.61,.39);
                    pad(shade(skin,21),eye.sub(up.scale(1.0)),.72,.47);
                }
            }
        }
        if(visible>-.04) {
            Point mouth=at(h,side,front,up,.27,3.06,-3.29);
            if(!bones() && beard>0) facialHair(mouth,side,up,visible,near);
            ink(bones() ? 0x736453:0x5d3d30,.85,mouth.sub(side.scale(.98)),mouth.add(side.scale(.96)));
        }
        if(damage>=2 && !bones()) {
            Point scrape=at(h,side,front,up,near*2.95,3.25,-1.0);
            ink(0x92543e,.76,scrape,scrape.sub(up.scale(1.2)));
        }
        if(militia && !bones()) helmet(h,side,front,up);
    }

    private void facialHair(Point mouth,Point side,Point up,double facing,int near) {
        double width=facing<.46 ? 1.84:2.48;
        Point l=mouth.sub(side.scale(width)), r=mouth.add(side.scale(width));
        Point lm=l.add(up.scale(.58)), rm=r.add(up.scale(.55)), mid=mouth.add(up.scale(.8));
        Point jaw=mouth.sub(up.scale(1.93)), lj=l.sub(up.scale(1.15)), rj=r.sub(up.scale(1.18));
        int lit=shade(hair,21);
        switch(beard) {
            case 1 -> ink(hair,.96,lm.to(mid,.33),rm.to(mid,.31));
            case 2 -> facet(hair,l,mid,rm,r,mid.sub(up.scale(.69)),lm);
            case 3 -> {
                ink(hair,1.17,lm,rm);
                ink(lit,1.03,lm,lm.add(up.scale(.85)));
                ink(lit,1.03,rm,rm.add(up.scale(.85)));
            }
            case 4 -> facet(hair,mouth.sub(side.scale(.98)).sub(up.scale(.84)),
                    mouth.add(side.scale(1.01)).sub(up.scale(.88)),jaw.sub(up.scale(1.1)),jaw.sub(side.scale(.58)));
            case 5 -> {
                ink(hair,1.22,lm.to(mid,.22),rm.to(mid,.22));
                ink(hair,1.26,lm,lj);
                ink(hair,1.24,rm,rj);
                ink(hair,1.34,lj, jaw);
                ink(lit,1.34,jaw,rj);
            }
            case 6 -> {
                ink(hair,.97,l,lj);
                ink(hair,.97,lj,jaw);
                ink(hair,.97,jaw,rj);
                ink(hair,.97,rj,r);
            }
            case 7 -> {
                if(facing>.46 || near<0) ink(hair,1.5,lm.add(up.scale(.97)),lj);
                if(facing>.46 || near>0) ink(lit,1.5,rm.add(up.scale(.97)),rj);
            }
            case 8 -> {
                for(int i=-2;i<=2;i++) pad(shade(hair,8),mouth.add(side.scale(i*.83)).sub(up.scale(1.11+(i&1)*.56)),.47,.5);
            }
            default -> {
                double tip=beard==9 ? .65:beard==10 ? 1.25:2.36;
                var point=jaw.sub(up.scale(tip));
                facet(hair,l,mid.sub(up.scale(.66)),r,rj,point,lj);
                ink(lit,.77,lj.to(jaw,.17),point.to(lj,.40));
                if(beard==11) ink(0xc29d5b,.78,point.sub(side.scale(.84)),point.add(side.scale(.88)));
                if(beard==12) {
                    var fork=point.add(up.scale(.37));
                    ink(lit,.72,fork.sub(side.scale(.53)),lj.to(point,.36));
                    ink(INK,.66,fork.add(side.scale(.71)),rj.to(point,.55));
                }
            }
        }
    }

    private void helmet(Point h,Point side,Point front,Point up) {
        Point crown=h.add(up.scale(6.11));
        Point rim=h.add(up.scale(2.6));
        shell(ring(crown,side,front,2.93,2.85),ring(rim,side,front,4.72,4.21),IRON);
        var left=at(rim,side,front,up,-5.27,0,-.12);
        var right=at(rim,side,front,up,5.27,0,-.12);
        ink(INK,2.6,left,right);
        ink(0xa6a6a4,1.18,left.to(right,.13),right.to(left,.07));
    }

    private static boolean load(Prop a) { return a==Prop.WOOD || a==Prop.GOLD || a==Prop.CRYSTAL; }

    private void tool(Prop prop,Point hand,Point axis) {
        if(prop==Prop.NONE || prop==Prop.CART) return;
        if(load(prop)) {
            cargo(prop,hand,axis);
            return;
        }
        Point a=axis.unit(), side=a.cross(UP).unit();
        if(abs(a.dot(UP))>.93) side=ACROSS;
        if(prop==Prop.LANTERN) {
            Point bottom=hand.sub(UP.scale(3.9));
            ink(INK,2.9,hand,bottom);
            block(bottom,bottom.sub(UP.scale(5.3)),ACROSS,FORWARD,2.48,2.24,0xab682d);
            pad(0xffc973,bottom.sub(UP.scale(2.22)),1.55,2.26);
            ink(IRON,1.45,bottom.sub(ACROSS.scale(2.05)),bottom.add(ACROSS.scale(2.05)));
            return;
        }
        double tip=switch(prop) {
            case TORCH -> 10.1;
            case AXE, PICK, SHOVEL -> 16.9;
            case SPEAR -> 22.4;
            default -> 12.35;
        };
        double reach=prop==Prop.SPEAR ? -15.0:prop==Prop.HAMMER ? -4.5:-7.9;
        Point tail=hand.add(a.scale(reach)), end=hand.add(a.scale(tip));
        ink(INK,3.38,tail,end);
        ink(WOOD,2.12,tail,end);
        ink(0xbc8150,.85,hand.to(end,.28),end);
        switch (prop) {
            case HAMMER -> {
                Point l=end.sub(side.scale(3.72)), r=end.add(side.scale(3.7));
                ink(INK,5.25,l,r);
                ink(IRON,3.9,l,r);
                ink(STEEL,1.05,l.add(UP.scale(.80)),l.to(r,.57).add(UP.scale(.80)));
            }
            case PICK -> {
                Point l=end.sub(side.scale(6.6)).sub(a.scale(3.21));
                Point r=end.add(side.scale(5.85)).sub(a.scale(4.4));
                Point m=end.add(a.scale(.2));
                ink(INK,3.5,l,m);
                ink(INK,3.3,m,r);
                ink(IRON,2.3,l,m);
                ink(IRON,2.22,m,r);
                ink(STEEL,1,l.to(m,.14),m);
            }
            case AXE -> {
                Point wing=end.add(side.scale(5.34));
                Point heel=wing.sub(a.scale(5.58));
                facet(INK,end.sub(a.scale(.83)).sub(side.scale(.8)),wing.add(a.scale(1.11)),heel.sub(a.scale(.62)),
                        end.sub(a.scale(3.3)));
                facet(IRON,end,wing,heel,end.sub(a.scale(2.92)));
                ink(STEEL,1.4,wing,heel);
            }
            case SHOVEL -> {
                Point point=end.add(a.scale(5.48));
                facet(INK,end.sub(side.scale(3.2)),point.sub(side.scale(1.7)),point.add(side.scale(1.64)),end.add(side.scale(3.25)));
                facet(IRON,end.sub(side.scale(2.25)),point.sub(side.scale(.9)),point.add(side.scale(.9)),end.add(side.scale(2.18)));
                ink(STEEL,1.1,point,end);
            }
            case SPEAR -> {
                Point spear=end.add(a.scale(7.5));
                facet(INK,end.sub(side.scale(2.1)),spear,end.add(side.scale(2.1)),end.sub(a.scale(2)));
                ink(STEEL,1.8,end,spear);
            }
            case TORCH -> {
                pad(0xd26032,end,3,4.0);
                Point flame=end.add(UP.scale(3.0));
                pad(0xffba57,flame,2.47,3.72);
                pad(0xffdf8c,flame.add(UP.scale(.43)),1.01,2.1);
            }
            default -> { }
        }
    }

    private void cargo(Prop prop,Point point,Point forward) {
        if(!load(prop)) return;
        Point c=point.add(UP.scale(2.0));
        Point across=forward.cross(UP).unit();
        if(abs(across.dot(UP))>.2) across=ACROSS;
        Point march=forward.unit();
        if(abs(march.dot(UP))>.55) march=FORWARD;
        if(prop==Prop.WOOD) {
            for(int i=-1;i<=1;i++) {
                Point b=c.add(march.scale(i*2.02)).add(UP.scale(i==0 ? 1.4:0));
                Point left=b.sub(across.scale(7.15)), right=b.add(across.scale(7.25));
                ink(INK,5.4,left,right);
                ink(0x8e5531,4.14,left,right);
                ink(0xb9844b,1.13,left.add(UP.scale(.8)),right.add(UP.scale(.8)));
                Point end=depth(across)>0 ? right:left;
                pad(0x53392b,end,1.9,2.37);
                pad(0xddad71,end,1.27,1.6);
                pad(0x865635,end,.49,.66);
            }
            for(int s:new int[]{-1,1}) {
                Point band=c.add(across.scale(s*4));
                ink(0x472e26,1.45,band.sub(march.scale(3.0)),band.add(march.scale(3.35)).add(UP.scale(1.3)));
            }
        } else if(prop==Prop.GOLD) {
            Point top=c.add(UP.scale(3.55)), low=c.sub(UP.scale(3.7));
            shell(ring(top,ACROSS,FORWARD,4.71,3.99),ring(low,ACROSS,FORWARD,6.15,4.51),HIDE);
            for (int i=0;i<4;i++) pad(i==2 ? 0xffd878:0xc7953b,top.add(new Point(i*2-3,i%2,0)),1.5,1.25);
            ink(0xe6b572,1.25,top.sub(ACROSS.scale(4.2)),top.add(ACROSS.scale(4.32)));
        } else {
            Point top=c.add(UP.scale(8.7)), heel=c.sub(UP.scale(5.37));
            Point l=c.sub(ACROSS.scale(4.72)),r=c.add(ACROSS.scale(4.85));
            facet(INK,l,top,r,heel);
            facet(0x6763e4,l.to(c,.16),top.to(c,.08),r.to(c,.12),heel.to(c,.18));
            facet(0x91ceff,l.to(c,.25),top.to(c,.12),c.add(FORWARD),heel.to(c,.38));
            ink(0xe7dffc,1.16,c,top);
        }
    }

    private void wheel(Point c,double travelled) {
        double spin=travelled*(2*PI/WHEEL_CIRCUMFERENCE);
        for(int i=0;i<16;i++) {
            double a=PI*i/8,b=PI*(i+1)/8;
            Point u=c.add(new Point(0,7*cos(a),7*sin(a)));
            Point v=c.add(new Point(0,7*cos(b),7*sin(b)));
            ink(INK,3.65,u,v);
            ink(0x9b683c,2.02,u,v);
        }
        for(int i=0;i<7;i++) {
            double a=spin+2*PI*i/7;
            Point u=c.add(new Point(0,6.17*cos(a),6.17*sin(a)));
            ink(INK,2.02,c,u);
            ink(0xb98551,.91,c,u);
        }
        pad(INK,c,2.42,2.11);
        pad(IRON,c,1.14,1.25);
    }

    /** Push-cart axle and handle points are in body space. Wheel angle follows travelled metres, not rotation. */
    private void cart(Point wrists,double travelled,Prop cargo) {
        Point axle=CART_AXLE;
        Point top=axle.add(new Point(0,.5,8.0)), bottom=axle.add(new Point(0,.5,1.7));
        for(int s:new int[]{-1,1}) {
            Point hand=wrists.add(ACROSS.scale(s*5.65)), rail=top.add(ACROSS.scale(s*7.1));
            part(hand.to(rail,.52),()->{
                ink(INK,3.35,hand,rail);
                ink(WOOD,2.1,hand,rail);
            });
            Point c=axle.add(ACROSS.scale(s*9.68));
            part(c,()->wheel(c,travelled));
        }
        part(top,()->{
            shell(flat(top,8.28,7.54),flat(bottom,6.83,6.11),0x92673f);
            for(int k=-1;k<=1;k++) {
                Point a=top.add(new Point(-7.3,k*4.16,.27)), b=top.add(new Point(7.3,k*4.16,.28));
                ink(0x4c382a,1.0,a,b);
                ink(0xb18a5b,.67,a.to(b,.07),a.to(b,.89));
            }
        });
        if(load(cargo)) {
            Point freight=top.add(UP.scale(.44));
            part(freight,()->cargo(cargo,freight,FORWARD));
        }
    }

    private void draw(Prop prop,double wheelTravel,Prop load,boolean cart,boolean torch) {
        leg(p.leftLeg);
        leg(p.rightLeg);
        part(p.chest.to(p.waist,.39),this::trunk);
        arm(p.left);
        arm(p.right);
        part(p.head,this::face);
        if(dressed()) {
            part(p.mount(-6.4,-1.55,-15.3),this::pouch);
        }
        if(layer==Layer.EQUIPPED) {
            Point hands=p.right.hand().to(p.left.hand(),.5);
            if(cart || prop==Prop.CART) {
                Point handles=p.action==Action.CART ? hands:PARKED_HANDLES;
                cart(handles,wheelTravel,load);
            }
            if(load(prop) || (prop==Prop.NONE && load(load) && !cart)) {
                Prop kind=load(prop) ? prop:load;
                part(hands.add(UP.scale(1.7)),()->cargo(kind,hands.add(FORWARD.scale(1.2)),FORWARD));
            } else if(prop!=Prop.NONE && prop!=Prop.CART) {
                Point hand=p.right.hand(), axis=p.gripAxis;
                part(hand.add(axis.scale(2.7)),()->tool(prop,hand,axis));
                part(hand.add(FORWARD.scale(.23)),()->fingers(hand));
                if(!cart && load(load)) {
                    Point packet=p.mount(0,-6.8,-11.65);
                    part(packet,()->cargo(load,packet,FORWARD));
                }
            }
            if(torch && prop!=Prop.TORCH) {
                Point fixture=p.mount(4.25,-5.22,-12.3);
                part(fixture,()->tool(Prop.TORCH,fixture,new Point(.18,-.21,.95)));
            }
            if(p.action==Action.HEAL) {
                double lift=p.phase*5;
                Point effect=p.mount(4.2,4.4,-4.65).add(UP.scale(lift));
                part(effect,()->{
                    pad(0x80ffc86e,effect,1.8,1.8);
                    pad(0x96edc998,effect.add(new Point(-3.7,0,2.1)),.67,.67);
                });
            }
        }
        paintParts();
    }

    private void paintParts() {
        parts.sort(Comparator.comparingDouble(Part::z));
        for(Part part:parts) part.brush.run();
    }
}
