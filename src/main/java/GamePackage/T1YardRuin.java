package GamePackage;

import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.function.DoubleUnaryOperator;

import static GamePackage.Art.*;
import static GamePackage.PixelArt.shade;

/** The experimental outpost's own architectural wreck, in its existing courtyard coordinates. */
final class T1YardRuin {
    private static final double GROUND = 40;
    private static final int STONE = 0x74675b, MORTAR = 0x4a403a, SOOT = 0x3e302b;
    private static final int SPLIT = 0xba8856, TIMBER = 0x784c35;
    private static final int[][] PLAN = {
            {HallRooms.HALL.minU(),HallRooms.HALL.minV()}, {HallRooms.COUNCIL.minU(),HallRooms.HALL.minV()},
            {HallRooms.COUNCIL.minU(),HallRooms.COUNCIL.minV()}, {HallRooms.COUNCIL.maxU(),HallRooms.COUNCIL.minV()},
            {HallRooms.COUNCIL.maxU(),HallRooms.COUNCIL.maxV()}, {HallRooms.HALL.maxU(),HallRooms.COUNCIL.maxV()},
            {HallRooms.HALL.maxU(),HallRooms.HALL.maxV()}, {HallRooms.HALL.minU(),HallRooms.HALL.maxV()}
    };

    private record Point(double u, double v, double height) {}
    private record Part(double depth, Runnable paint) {}

    private T1YardRuin() {}

    private static double x(TownHall.Projection p, Point a) {
        return p.exactX(a.u,a.v);
    }

    private static double y(TownHall.Projection p, Point a) {
        return GROUND + p.exactDepth(a.u,a.v)*TownHall.HALL_PITCH-a.height;
    }

    private static void paint(Graphics2D g,TownHall.Projection p,int color,Point... corners) {
        double[] xy = new double[corners.length*2];
        for (int i=0;i<corners.length;i++) {
            xy[2*i] = x(p,corners[i]);
            xy[2*i+1] = y(p,corners[i]);
        }
        poly(g,color,xy);
    }

    private static Point at(double u,double v,double h) {
        return new Point(u,v,h);
    }

    private static Point raised(Point a,double h) {
        return at(a.u,a.v,h);
    }

    private static void stroke(Graphics2D g,TownHall.Projection p,int shade,double width,Point a,Point b) {
        line(g,shade,width,x(p,a),y(p,a),x(p,b),y(p,b));
    }

    private static double smooth(double t) {
        double n=Math.clamp(t,0,1);
        return n*n*(3-2*n);
    }

    private static void box3(Graphics2D g,TownHall.Projection p,double u,double v,double w,double l,double h,int color) {
        var a=at(u-w,v-l,0);
        var b=at(u+w,v-l,0);
        var c=at(u+w,v+l,0);
        var d=at(u-w,v+l,0);
        if (p.cos()>0) paint(g,p,shade(color,-19),d,c,raised(c,h),raised(d,h));
        else paint(g,p,shade(color,-17),a,b,raised(b,h),raised(a,h));
        if (p.sin()>0) paint(g,p,shade(color,-30),a,d,raised(d,h),raised(a,h));
        else paint(g,p,shade(color,-27),b,c,raised(c,h),raised(b,h));
        paint(g,p,color,raised(a,h),raised(b,h),raised(c,h),raised(d,h));
        stroke(g,p,shade(color,21),.9,raised(d,h),raised(c,h));
    }

    private static void tiles(Graphics2D g,TownHall.Projection p,Point c,double angle,double w,double l,int tile) {
        double cos=Math.cos(angle), sin=Math.sin(angle);
        Point a=tilePoint(c,cos,sin,-w,-l,3), b=tilePoint(c,cos,sin,w-3,-l,2);
        Point d=tilePoint(c,cos,sin,-w+1,l-2,.4), e=tilePoint(c,cos,sin,w,l,0);
        paint(g,p,0x672b241f,raised(a,.1),raised(b,.1),raised(e,.1),raised(d,.1));
        paint(g,p,SOOT,a,b,e,d);
        paint(g,p,tile,tilePoint(c,cos,sin,-w+1,-l+1,3.15),tilePoint(c,cos,sin,w-4,-l+1,2.1),
                tilePoint(c,cos,sin,w-1,l-.8,.25),tilePoint(c,cos,sin,-w+2,l-2.8,.65));
        for (int j=1;j<=4;j++) {
            double v=-l+.38*l*j;
            double height=3.0*(1-(v+l)/(2*l));
            Point left=tilePoint(c,cos,sin,-w+2,v,height);
            Point right=tilePoint(c,cos,sin,w-3,v+.2,height);
            stroke(g,p,shade(tile,-22),1.15,left,right);
            stroke(g,p,shade(tile,23),.85,tilePoint(c,cos,sin,-w+2,v+.74,height),right);
            for (int i=-1;i<2;i++) {
                double offset=4*i+(j%2==0 ? .8:-.8);
                stroke(g,p,shade(tile,-24),.75,tilePoint(c,cos,sin,offset,v,height),
                        tilePoint(c,cos,sin,offset,v-2.8,height+.29));
            }
        }
        stroke(g,p,SPLIT,1.8,a,d);
    }

    private static Point tilePoint(Point center,double cos,double sin,double u,double v,double rise) {
        return at(center.u+cos*u-sin*v,center.v+sin*u+cos*v,center.height+rise);
    }

    private static void sill(Graphics2D g,TownHall.Projection p,Point a,Point b,int seed,ArrayList<Part> parts) {
        double distance=Math.hypot(a.u-b.u,a.v-b.v);
        int chunks=Math.max(2,(int)Math.ceil(distance/8.5));
        for (int i=0;i<chunks;i++) {
            double t=(i+.5)/chunks;
            var middle=at(a.u+(b.u-a.u)*t,a.v+(b.v-a.v)*t,0);
            int k=seed*13+i*19;
            double width=a.u==b.u ? 2.45 : distance/chunks*.48;
            double length=a.u==b.u ? distance/chunks*.48 : 2.45;
            double height=2.2+Math.floorMod(k,7)*.47;
            parts.add(new Part(p.exactDepth(middle.u,middle.v),() ->
                    box3(g,p,middle.u,middle.v,width,length,height,shade(STONE,Math.floorMod(k,30)-13))));
        }
    }

    private static void roomSill(Graphics2D g,TownHall.Projection p,HallRooms.Room r,int seed,ArrayList<Part> parts) {
        var a=at(r.minU(),r.minV(),0);
        var b=at(r.maxU(),r.minV(),0);
        var c=at(r.maxU(),r.maxV(),0);
        var d=at(r.minU(),r.maxV(),0);
        sill(g,p,a,b,seed,parts);
        sill(g,p,b,c,seed+1,parts);
        sill(g,p,c,d,seed+2,parts);
        sill(g,p,d,a,seed+3,parts);
    }

    private static void pier(Graphics2D g,TownHall.Projection p,HallRooms.Room r) {
        box3(g,p,r.u(),r.v(),r.halfU()+1,r.halfV()+1,9,0x827464);
        box3(g,p,r.u(),r.v(),r.halfU()-3,r.halfV()-3,11,0x58463a);
        for (int u : new int[]{r.minU()+2,r.maxU()-2}) {
            for (int v : new int[]{r.minV()+2,r.maxV()-2}) {
                int h=18+Math.floorMod(u*3+v,13);
                box3(g,p,u,v,3,3,h,TIMBER);
                stroke(g,p,SPLIT,1.8,at(u-2,v,h),at(u+2,v,h-3));
            }
        }
        stroke(g,p,0x30292b,3.8,at(r.minU()+7,r.v()-8,12),at(r.u()+4,r.maxV()-5,12));
        stroke(g,p,0x9c6c47,2,at(r.minU()+7,r.v()-8,12),at(r.u()+4,r.maxV()-5,12));
    }

    private static void beam(Graphics2D g,TownHall.Projection p,Point a,Point b,int seed) {
        stroke(g,p,SOOT,6+seed%3,a,b);
        stroke(g,p,shade(TIMBER,seed%24-10),4+seed%3,a,b);
        stroke(g,p,SPLIT,1.1,raised(a,a.height+1.6),raised(b,b.height+1.6));
    }

    private static void bell(Graphics2D g,TownHall.Projection p,int u,int v) {
        // A broken axle leaves the bronze casting on its side beside its own pier.
        var mouth=at(u,v+8,4);
        var crown=at(u+2,v-5,6);
        stroke(g,p,SOOT,12,mouth,crown);
        stroke(g,p,0xa36b24,9,mouth,crown);
        stroke(g,p,0xe3aa49,3,raised(mouth,7),raised(crown,9));
        oval(g,0x563b24,x(p,mouth),y(p,mouth),5.4,4.1);
        oval(g,0xf2bc55,x(p,mouth),y(p,mouth)-1,4.7,3.5);
        oval(g,0x241d21,x(p,mouth),y(p,mouth),3.7,2.4);
        stroke(g,p,0xe3aa49,1.3,at(u-7,v-4,2),at(u+7,v-4,2));
    }

    static void foundation(Graphics2D g,TownHall.Projection p) {
        var points = new Point[PLAN.length];
        for (int i=0;i<points.length;i++) {
            points[i]=at(PLAN[i][0],PLAN[i][1],.22);
        }
        paint(g,p,0xb4564940,points);
        var h=HallRooms.HALL;
        for (int u=h.minU()+5;u<h.maxU()-3;u+=6) {
            double start=h.minV()+3+Math.floorMod(u,8);
            stroke(g,p,0x87736555,1.1,at(u,start,.36),at(u,h.maxV()-3,.36));
        }
    }

    static void settled(Graphics2D g,TownHall.Projection p,int frame,TeamLivery owner) {
        var parts = new ArrayList<Part>();
        // Fixed outlines and rubble are keyed to the original L plan, never the camera.
        if (frame>=7) {
            add(parts,p,HallRooms.STAIRS.u(),HallRooms.STAIRS.v(),() -> pier(g,p,HallRooms.STAIRS));
            add(parts,p,-61,-20,() -> bell(g,p,-61,-20));
            add(parts,p,59,-2,() -> {
                box3(g,p,59,-2,7,5,11,0x8c7160);
                box3(g,p,61,-4,4,3,16,0x78584a);
                box3(g,p,53,3,3,2,4,0xa6866d);
            });
        }
        if (frame>=9) {
            for (int i=0;i<PLAN.length;i++) {
                int j=(i+1)%PLAN.length;
                sill(g,p,at(PLAN[i][0],PLAN[i][1],0),at(PLAN[j][0],PLAN[j][1],0),i,parts);
            }
            roomSill(g,p,HallRooms.VESTIBULE,11,parts);
            roomSill(g,p,HallRooms.PANTRY,16,parts);
        }
        if (frame>=10) {
            int tile=owner.paint(0x3e608b);
            add(parts,p,-43,-56,() -> tiles(g,p,at(-43,-56,.3),-.35,15,12,shade(tile,-10)));
            add(parts,p,4,-21,() -> tiles(g,p,at(4,-21,.3),.28,24,17,tile));
            add(parts,p,61,-46,() -> tiles(g,p,at(61,-46,.3),-.37,13,9,shade(tile,7)));
            add(parts,p,44,21,() -> tiles(g,p,at(44,21,.3),.42,16,8,shade(tile,-12)));
            for (int i=0;i<8;i++) {
                int n=i, u=-52+i*12, v=(i%2==0 ? -47:16)+Math.floorMod(i*11,16);
                add(parts,p,u,v,() -> beam(g,p,at(u-9,v-8,3),at(u+11,v+6,1),n));
                int crockU=u+6, crockV=v-9;
                add(parts,p,crockU,crockV,() -> box3(g,p,crockU,crockV,2,2,1.5+(n%4),0x726257));
            }
        }
        if (frame>=12) {
            for (int u : new int[]{-87,-48,42,87}) {
                int v=HallRooms.PALISADE;
                add(parts,p,u,v,() -> {
                    box3(g,p,u,v,2.8,3.1,7,TIMBER);
                    beam(g,p,at(u,v,6),at(u+7,v-17,1),u);
                });
            }
            int[] sideValues={-HallRooms.PALISADE,HallRooms.PALISADE};
            for (int side : sideValues) {
                for (int v : new int[]{-85,-31,39,85}) {
                    add(parts,p,side,v,() -> box3(g,p,side,v,2.6,2.9,8+Math.floorMod(v,5),TIMBER));
                }
            }
        }
        parts.sort(Comparator.comparingDouble(Part::depth));
        for (Part part : parts) {
            part.paint.run();
        }
    }

    private static void add(ArrayList<Part> parts,TownHall.Projection p,double u,double v,Runnable paint) {
        parts.add(new Part(p.exactDepth(u,v),paint));
    }

    static int delay(TownHall.Projection p,int x,double depth) {
        double u=p.cos()*x-p.sin()*depth, v=p.sin()*x+p.cos()*depth;
        if (Math.abs(u)>99 || Math.abs(v)>99) return 7;
        if (u<-36 && u>-66 && v<-25 && v>-58) return 0; // Tower shafts go first.
        if (u>44 && v>-25 && v<35) return 1; // Brick flue and pantry.
        if (u>37 && v<-29) return 3; // Council gable.
        if (Math.abs(u)<34 && v<25) return 4; // Long hall.
        return 5; // Porch and yard wings.
    }

    static void fallingPiece(Graphics2D g, TownHall.Projection p,int x,double depth, int frame,
                             DoubleUnaryOperator edge,java.util.function.Consumer<Graphics2D> draw) {
        int delay=delay(p,x,depth);
        if (frame<=delay) {
            draw.accept(g);
            return;
        }
        double t=(frame-delay)/7.;
        if (t>=1) return;
        double shift=smooth(t);
        var section=(Graphics2D)g.create();
        // Clip each fragment to the front of its original world-space footing,
        // not to one horizontal screen line through neighboring structures.
        var gate=new Path2D.Double();
        gate.moveTo(-235,-310);
        gate.lineTo(235,-310);
        for (int at=235;at>=-235;at-=4) {
            double row=edge==null ? depth : edge.applyAsDouble(at);
            gate.lineTo(at,GROUND+row*TownHall.HALL_PITCH+2);
        }
        gate.closePath();
        section.clip(gate);
        double moveU=13*shift, moveV=5*shift;
        section.translate(p.exactX(moveU,moveV),p.exactDepth(moveU,moveV)*TownHall.HALL_PITCH+208*t*t);
        draw.accept(section);
        section.dispose();
    }

    static void dust(Graphics2D g,TownHall.Projection p,int frame,int band) {
        int[][] nuclei = {
                {HallRooms.STAIRS.u(),HallRooms.STAIRS.v(),2},
                {HallRooms.PANTRY.u(),HallRooms.PANTRY.v(),4},
                {HallRooms.HALL.u(),HallRooms.HALL.v(),6}
        };
        for (int piece=0;piece<nuclei.length;piece++) {
            var n=nuclei[piece];
            double t=(frame-n[2])/7.0;
            if (t<=0 || t>=1) continue;
            for (int i=0;i<7;i++) {
                double a=(i*2.39+piece)*Math.PI;
                double spread=8+t*(10+2*i);
                var center=at(n[0]+Math.cos(a)*spread,n[1]+Math.sin(a)*spread,3+t*(8+i%3*4));
                int fade=(int)(72*Math.sin(Math.PI*t));
                oval(g,fade<<24 | (band>=3 ? 0xb69b77:0xaa9279),
                        x(p,center),y(p,center),4+i%4+t*8,2.4+i%4+t*5);
            }
        }
    }

    static void impact(Graphics2D g,TownHall.Projection p,int damage,int frame,TeamLivery owner) {
        var hall=HallRooms.HALL;
        var pantry=HallRooms.PANTRY;
        var stairs=HallRooms.STAIRS;
        var cover=YardDepth.union(YardDepth.house(p,hall,false,hall.halfU()+4,hall.halfV()+6,-34,34),
                YardDepth.house(p,pantry,true,pantry.halfV()+2,pantry.halfU()+2,-12,26),
                YardDepth.box(p,stairs.u(),stairs.v(),stairs.halfU(),stairs.halfV(),-84,41));
        double t=(frame+.5)/Animation.POSES;
        int tile=owner.paint(0x3e608b);
        for(int side:new int[]{-1,1}) {
            int u0=hall.u()+side*23;
            int v0=hall.v()+side*20;
            for(int i=0;i<4+2*damage;i++) {
                double local=Math.clamp((t-(i%3)*.035)*1.25,0,1);
                int color=i%3==0?tile:i%3==1?TIMBER:STONE;
                double u=u0+side*(4+(9+i%4*3)*local), v=v0+(i%5-2)*(1+4*local);
                double height=(82-i%4*5)*(1-local*local)+29*local*(1-local);
                double x=p.exactX(u,v),depth=p.exactDepth(u,v),y=GROUND+depth*TownHall.HALL_PITCH-height;
                if(depth+.8<cover.front(x,y) || local>=1) continue;
                var chip=(Graphics2D)g.create();
                chip.translate(x,y);
                chip.rotate(i+local*4);
                double w=i%3==0?2.8:1.55;
                poly(chip,color,-w,-1,w,-.7,w+.8,.6,-w+.25,2);
                line(chip,shade(color,35),.67,-w,-1,w,-.72);
                chip.dispose();
            }
            if(t>.42) for(int i=0;i<4;i++) {
                double age=(t-.42)/.58;
                double u=u0+side*(25+i*2+age*7),v=v0+i*4-7;
                double x=p.exactX(u,v),depth=p.exactDepth(u,v);
                double y=GROUND+depth*TownHall.HALL_PITCH-age*(5+i*2);
                if(depth+.8<cover.front(x,y)) continue;
                int color=((int)(62*Math.sin(Math.PI*age))<<24)|0xa89176;
                oval(g,color,x,y,3.8+age*8,2.1+age*4.5);
            }
        }
    }

    static void tornBoards(Graphics2D g,int half,int top,int damage,boolean plaster) {
        if (damage<1) return;
        double u=half*.48;
        double v=top+(31-top)*.69;
        line(g,0x55362e,1.35,u-7,v-2,u-3,v+1);
        line(g,0x55362e,1.35,u-3,v+1,u-4,v+5);
        line(g,0xcb965e,.9,u-5,v-1,u-2,v+2);
        if (damage>=2) {
            poly(g,0x9f351f1b,u-12,v-3,u-3,v-8,u+1,v-4,u+8,v-1,u+4,v+4,u-1,v+2,u-8,v+8);
            line(g,plaster ? 0xe9b585 : SPLIT,1.55,u-12,v-3,u-3,v-8);
            line(g,SPLIT,1.1,u+8,v-1,u+4,v+4);
        }
        if (damage>=3) {
            poly(g,0x33262b,u-13,v-2,u-6,v-13,u-1,v-11,u+2,v-5,u+9,v-6,u+6,v+9,u-2,v+13,u-9,v+7);
            line(g,0xe2a467,1.75,u-13,v-2,u-6,v-13);
            line(g,0x9e6740,2.2,u-9,v+6,u-2,v+13);
            line(g,SPLIT,1.3,u-12,v+1,u-5,v-2);
            line(g,SPLIT,1.3,u+1,v+5,u+7,v+1);
        }
    }
}
