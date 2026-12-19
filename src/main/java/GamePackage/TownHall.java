package GamePackage;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import static GamePackage.Art.*;
import static GamePackage.Kingdom.*;
import static GamePackage.PixelArt.*;

/** The bell hangs on the same corner of the longhouse at every fortification level. */
final class TownHall {
    private static final int TILE_BLUE = 0x305488, COTTAGE_TILE = 0x3e608b, PLASTER = 0xdfae77;
    // Leave room for the visible diagonal faces before the 1.48× map scale.
    static final int ART_HALF_WIDTH = 186;

    static int focus(GameEntity e) {
        return (int)Math.round((e.width() == GamePrototype.Keep.width ? 125 : 98)/Game.PITCH);
    }

    private static final double COURTYARD_MODEL_SCALE=1.48;
    private static final int GROUND_Y=40;
    private static final int PALISADE_GATE_V=71, STONE_GATE_ORIGIN_V=73, STONE_GATE_FRONT=12;
    private static final int KEEP_GATE_V=71;

    static int courtyardHeadroom() {
        return (int)Math.ceil((300+GROUND_Y)*COURTYARD_MODEL_SCALE*Game.PITCH/HALL_PITCH)+30;
    }

    static void placeOnCourtyard(Graphics2D g, int half) {
        if (half<=90) {
            g.translate(0,half*Game.PITCH-86);
            return;
        }
        // Upright cladding and the foundation share one projected ground plane.
        double yScale=COURTYARD_MODEL_SCALE*Game.PITCH/HALL_PITCH;
        g.translate(0,-GROUND_Y*yScale);
        g.scale(COURTYARD_MODEL_SCALE,yScale);
    }

    private record Gateway(int v, int width) {}

    private static Gateway gateway(int level) {
        return switch (level) {
            case 1 -> new Gateway(PALISADE_GATE_V,27);
            case 2 -> new Gateway(STONE_GATE_ORIGIN_V+STONE_GATE_FRONT,21);
            default -> new Gateway(KEEP_GATE_V,25);
        };
    }

    static void courtyard(Graphics2D g, int half, double heading, int tick, int damage, GameEntity e) {
        tick = idleFrame(tick)*3;
        boolean roomLayout=yard(e);
        var gate=roomLayout ? new Gateway(HallRooms.PALISADE,HallRooms.GATE_HALF)
                : gateway(hallLevel(e.hallTier(),upgradeProgress(e)));
        var p=Projection.at(heading);
        double angle = Math.atan2(-p.sin,p.cos);
        double cos = p.cos, sin = -p.sin;
        boolean plinth=e.plinth;
        int edge = half-5;
        int rise = plinth ? 18:9;
        // Top and visible plinth faces share the exact same four plan vertices.
        int[] u={-edge,edge,edge,-edge}, v={-edge,-edge,edge,edge};
        double[] pxs=new double[4], pys=new double[4];
        for (int i=0;i<4;i++) {
            pxs[i]=cos*u[i]-sin*v[i];
            pys[i]=(sin*u[i]+cos*v[i])*Game.PITCH;
        }
        for (int i=0;i<4;i++) {
            int next=(i+1)&3;
            if (pxs[next]>=pxs[i]) continue; // outward normal faces the viewer on this edge
            int stone=shade(0x736158, i%2==0 ? 8:-12);
            poly(g,stone,pxs[i],pys[i],pxs[next],pys[next],pxs[next],pys[next]+rise,pxs[i],pys[i]+rise);
            for (int j=1;j<12;j++) {
                double k=j/12.;
                double px=pxs[i]+k*(pxs[next]-pxs[i]), py=pys[i]+k*(pys[next]-pys[i]);
                line(g,shade(stone,-28),1,px,py+1,px,py+rise);
            }
            line(g,shade(stone,-28),1.5,pxs[i],pys[i]+rise,pxs[next],pys[next]+rise);
        }
        var ground = (Graphics2D)g.create();
        ground.scale(1,Game.PITCH);
        ground.rotate(angle);
        box(ground,0x645950,-edge,-edge,2*edge,2*edge);
        blocks(ground,-edge+2,-edge+2,2*edge-4,2*edge-4,19,0x776659);
        if (roomLayout) HallYard.paving(ground, COURTYARD_MODEL_SCALE, edge, damage);
        int walkHalf=(int)Math.round(gate.width*COURTYARD_MODEL_SCALE);
        int start=(int)Math.floor(gate.v*COURTYARD_MODEL_SCALE)-3;
        // A continuous stone approach leads from the same world anchor as the door.
        box(ground,0x524840,-walkHalf-2,start,2*walkHalf+4,edge-start+1);
        blocks(ground,-walkHalf,start,2*walkHalf,edge-start,10,0x9a8b7b);
        for (int side=0; side<4; side++) {
            for (int x=-150; x<=150; x+=20) {
                if (side == 0 && Math.abs(x)<walkHalf+12) continue;
                box(ground,0x4c3940,x-9,edge-12,19,10);
                box(ground,0xc79966,x-9,edge-12,18,3);
            }
            ground.rotate(Math.PI/2);
        }
        ground.dispose();
        courtyardStairs(g,p,edge,walkHalf,rise,plinth ? 3:2);
        if (roomLayout) return; // House lanterns only on the experimental plan; no corner fixtures.
        for (int s : new int[]{-1,1}) {
            for (int t : new int[]{-1,1}) {
                int x=(int)Math.round((s*cos-t*sin)*(edge-17));
                int y=(int)Math.round((s*sin+t*cos)*(edge-17)*Game.PITCH);
                oval(g,0x6815101a,x+4,y,20,7);
                blocks(g,x-11,y-22,22,22,8,0x9d8166);
                box(g,INK,x-14,y-26,28,6);
                box(g,BRASS,x-13,y-25,26,2);
                if (damage<3) torch(g,x,y-24,tick,1);
            }
        }
    }

    private static double groundX(Projection p, double u, double v) {
        return p.cos*u+p.sin*v;
    }

    private static double groundY(Projection p, double u, double v, double z) {
        return (p.cos*v-p.sin*u)*Game.PITCH+z;
    }

    private static void courtyardStairs(Graphics2D g, Projection p, int edge, int width, int drop, int count) {
        for (int i=0; i<count; i++) {
            int v0=edge+i*7, v1=v0+7;
            double top=i*drop/(double)count, next=(i+1)*drop/(double)count;
            double lx0=groundX(p,-width,v0), rx0=groundX(p,width,v0);
            double lx1=groundX(p,-width,v1), rx1=groundX(p,width,v1);
            double ly0=groundY(p,-width,v0,top), ry0=groundY(p,width,v0,top);
            double ly1=groundY(p,-width,v1,top), ry1=groundY(p,width,v1,top);
            poly(g,0xa99a87,lx0,ly0,rx0,ry0,rx1,ry1,lx1,ly1);
            if (p.cos>0) {
                poly(g,0x736158,lx1,ly1,rx1,ry1,rx1,ry1+next-top,lx1,ly1+next-top);
                line(g,0xc7b8a0,1.3,lx1,ly1,rx1,ry1);
            }
            if (p.sin>0) poly(g,0x776659,lx0,ly0,lx1,ly1,lx1,ly1+drop-top,lx0,ly0+drop-top);
            if (p.sin<0) poly(g,0x776659,rx0,ry0,rx1,ry1,rx1,ry1+drop-top,rx0,ry0+drop-top);
            for (int u=-width+12; u<width-3; u+=12) {
                line(g,0x847465,1,groundX(p,u,v0),groundY(p,u,v0,top),
                        groundX(p,u,v1),groundY(p,u,v1,top));
            }
        }
    }

    static int ringing(GameEntity hall) {
        if (!hall.alive() || hall.musterReady == 0) return -1;
        int age = hall.location.world.m.tick - (hall.musterReady - Mobilization.COOLDOWN);
        return age >= 0 && age < 4*Mission.SECOND ? age : -1;
    }

    static int bellFrame(int age) {
        return age < 0 ? -1 : (age % Mission.SECOND)*Animation.POSES/Mission.SECOND;
    }

    // The axle runs along local v. Revolve the brass profile around the
    // tilted axis, then project each ring through the same view as its tower.
    private record BellPoint(double x, double y, double depth) {}
    private record Facet(double depth, int color, double[] vertices) {}

    private static BellPoint point(Projection p, double tilt, double u, double v, double down) {
        double x = u*Math.cos(tilt)-down*Math.sin(tilt);
        double h = u*Math.sin(tilt)+down*Math.cos(tilt);
        double depth = p.cos*v-p.sin*x;
        return new BellPoint(p.cos*x+p.sin*v,h+HALL_PITCH*depth,depth-HALL_PITCH*h);
    }

    private static void tongue(Graphics2D g, BellPoint tip) {
        line(g,INK,4,0,1,tip.x,tip.y);
        line(g,BRASS,1.5,0,1,tip.x,tip.y);
        oval(g,INK,tip.x,tip.y,4,4);
        oval(g,0xffcb64,tip.x,tip.y,2.7,2.7);
    }

    private static void casting(Graphics2D g, Projection p, double tilt, double clapper) {
        casting(g,p,tilt,clapper,false);
    }

    private static void casting(Graphics2D g, Projection p, double tilt, double clapper, boolean yardBell) {
        int sides = 16;
        int[] heights = {1,4,6,14,18,20};
        int[] radii = {3,6,6,8,12,12};
        int[] colors = {0xd8872b,0xffcc53,0xb96c20,0xd3872c,0xffcc63};
        var facets = new java.util.ArrayList<Facet>(sides*5);
        var ring = new BellPoint[sides];
        for (int level=0; level<heights.length; level++) {
            var next = new BellPoint[sides];
            for (int i=0; i<sides; i++) {
                double a = i*2*Math.PI/sides;
                next[i] = point(p,tilt,radii[level]*Math.cos(a),radii[level]*Math.sin(a),heights[level]);
            }
            if (level>0) {
                for (int i=0; i<sides; i++) {
                    int j = (i+1)%sides;
                    var a = ring[i];
                    var b = ring[j];
                    var c = next[j];
                    var d = next[i];
                    double angle = (i+.5)*2*Math.PI/sides;
                    double diffuse = .78*Math.sin(angle)-.55*Math.cos(angle+tilt);
                    int tint = shade(colors[level-1],(int)(52*diffuse)+(i==5 ? 43 : 0));
                    facets.add(new Facet((a.depth+b.depth+c.depth+d.depth)*.25,tint,
                            new double[]{a.x,a.y,b.x,b.y,c.x,c.y,d.x,d.y}));
                }
            }
            ring = next;
        }
        var tip = point(p,clapper,0,0,yardBell ? YardBell.CLAPPER_LENGTH:25);
        tongue(g,tip);
        facets.sort(java.util.Comparator.comparingDouble(Facet::depth));
        for (var face : facets) poly(g,face.color,face.vertices);
        var rim = point(p,tilt,0,0,20);
        if (rim.depth>0) {
            double[] mouth = new double[sides*2];
            for (int i=0; i<sides; i++) {
                mouth[i*2] = .84*ring[i].x+.16*rim.x;
                mouth[i*2+1] = .84*ring[i].y+.16*rim.y;
            }
            poly(g,0x522728,mouth);
            if (yardBell) {
                // Trace the same hinged pin through the mouth; its silhouette
                // stays behind the bronze casting wherever the rim hides it.
                var opening=new java.awt.geom.Path2D.Double();
                opening.moveTo(mouth[0],mouth[1]);
                for(int i=2;i<mouth.length;i+=2) opening.lineTo(mouth[i],mouth[i+1]);
                opening.closePath();
                var inside=(Graphics2D)g.create();
                inside.clip(opening);
                tongue(inside,tip);
                inside.dispose();
                var exit=point(p,clapper,0,0,20/Math.cos(clapper-tilt));
                line(g,INK,2.1,exit.x,exit.y,tip.x,tip.y);
                oval(g,0x603524,tip.x,tip.y,3,3);
                oval(g,0xf5b955,tip.x-.35,tip.y-.4,2,2);
            } else {
                line(g,INK,3,rim.x,rim.y,tip.x,tip.y);
                oval(g,GOLD,tip.x,tip.y,3,3);
            }
        }
    }

    private static void bell(Graphics2D g, Projection p, int bearing, double y, int age) {
        var bell = (Graphics2D)g.create();
        bell.translate(0,y);
        int frame = bellFrame(age);
        double a = frame*2*Math.PI/Animation.POSES;
        double decay = age<0 ? 0 : Math.min(1,(4*Mission.SECOND-age)/(double)Mission.SECOND);
        var left = point(p,0,0,-bearing,0);
        var right = point(p,0,0,bearing,0);
        line(bell,INK,6,left.x,left.y,right.x,right.y);
        line(bell,EDGE,3,left.x,left.y,right.x,right.y);
        casting(bell,p,.66*Math.sin(a)*decay,.72*Math.sin(a-.69)*decay);
        bell.dispose();
        if (age < Mission.SECOND/4 || age >= 4*Mission.SECOND-Mission.SECOND/4) return;
        int t = Math.floorMod(frame-Animation.POSES/4,Animation.POSES/2);
        double r = 18+3*t;
        int c = ((211-25*t)<<24)|0xffde80;
        for (int side : new int[]{-1,1}) {
            double u = side*r*p.cos;
            double v = -side*r*p.sin*HALL_PITCH;
            double length = Math.hypot(u,v);
            double dx = u/length, dy = v/length;
            double at = dx*r, height = y+14+dy*r*.72;
            var arc = new java.awt.geom.QuadCurve2D.Double(at-6*dx-10*dy,height-6*dy+10*dx,
                    at+3*dx,height+3*dy,at-6*dx+10*dy,height-6*dy-10*dx);
            g.setColor(color(c));
            g.setStroke(new BasicStroke(2,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.draw(arc);
        }
    }

    private static void mobilizingYardBell(Graphics2D g,Projection p,int bearing,double y,int age) {
        var pose=YardBell.at(age);
        var part=(Graphics2D)g.create();
        part.translate(0,y);
        var a=point(p,0,0,-bearing,0);
        var b=point(p,0,0,bearing,0);
        line(part,INK,6,a.x,a.y,b.x,b.y);
        line(part,EDGE,3,a.x,a.y,b.x,b.y);
        // Pivot collars remain fixed, independent of the two oscillating bodies.
        line(part,0x84623e,5,0,-2,0,3);
        oval(part,BRASS,0,0,2.2,2.2);
        casting(part,p,pose.swing(),pose.tongue(),true);
        if(pose.strike()>.04) {
            var hit=point(p,pose.swing(),12*pose.side(),0,19);
            // The cue represents sound, not material attached to the bell.
            // Start beyond the projected posts so even an edge-on view reads.
            double rail=bearing*(Math.abs(p.cos)+Math.abs(p.sin));
            double centerY=17+(hit.y-17)*.28;
            for(int side:new int[]{-1,1}) for(int i=0;i<2;i++) {
                double radius=Math.max(24,rail+5)+pose.spread()*10+8*i;
                double x=side*radius+hit.x*.14;
                double height=8+2.6*i+2.4*pose.spread();
                var arc=new java.awt.geom.QuadCurve2D.Double(x,centerY-height,
                        x+side*(10+i*2),centerY,x,centerY+height);
                double strength=pose.strike()*(i==0?1:.84);
                part.setStroke(new BasicStroke(i==0?4.7f:4.15f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                part.setColor(color(((int)(222*strength)<<24)|0x231720));
                part.draw(arc);
                part.setStroke(new BasicStroke(i==0?2.45f:2.05f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                part.setColor(color(((int)(249*strength)<<24)|(i==0?0xffdc76:0xffbc53)));
                part.draw(arc);
            }
        }
        part.dispose();
    }

    private static void brokenRoof(Graphics2D g, int x, int y) {
        box(g,INK,x-28,y,56,10);
        box(g,BEAM,x-26,y+1,52,6);
        box(g,EDGE,x-26,y+1,52,2);
        for (int s : new int[]{-1,1}) {
            int tip = y-(s<0 ? 17 : 9);
            line(g,INK,8,x+22*s,y,x+13*s,tip);
            line(g,0x965132,5,x+22*s,y,x+13*s,tip);
            line(g,0xe2af69,3,x+13*s,tip,x+10*s,tip-3);
            box(g,BRASS,x+21*s-1,y+3,3,3);
        }
        line(g,INK,4,x,y+6,x,y+12);
    }

    private static final int ANNEX_EXTERIOR_FACE=1; // +u, away from the courtyard.

    // A tower face has a world index, not a screen-facing decoration slot.
    private static void towerWalls(Graphics2D g, Projection p, int top, int base, int half,
                                   int stone, int tick, int damage, boolean crest, boolean exteriorBanner) {
        for (int face=0; face<4; face++, p=p.next()) {
            if (p.cos < .001) continue;
            var f=p.face(g,half);
            blocks(f,-half,top,half*2,base-top,11,shade(stone,face%2==0 ? 6:-15));
            int slots=face==0 || face==2 ? 3:2;
            for (int i=0; i<slots; i++) {
                int x=(2*i+1-slots)*(half-6)/slots;
                boolean aboveAisle=crest && face%2==1;
                int y=top+(aboveAisle ? 5:17+face%2*4);
                int windowHeight=aboveAisle ? 18:24;
                box(f,INK,x-4,y,8,windowHeight);
                if (damage<2 || i>0) box(f,GOLD,x-2,y+4,4,windowHeight-7);
                else poly(f,0x9eb7bc,x-3,y+3,x+3,y+3,x-2,y+10);
            }
            if (face==0 && crest) {
                int y=Math.min(base-25,-76);
                diamond(f,INK,0,y,21);
                diamond(f,GOLD,0,y,18);
                diamond(f,0x9a352d,0,y,14);
                diamond(f,PAPER,0,y,7);
            }
            if (exteriorBanner && face==ANNEX_EXTERIOR_FACE)
                banner(f,0,top+38,50,tick);
            if (face==1) BuildingDamage.hearth(f,0,base-37,idleFrame(tick)+11,damage,.72);
            f.dispose();
        }
    }

    private record RoofFace(Projection side, int index) {}

    private static void towerRoof(Graphics2D g, Projection p, int half, double y, int rise, int color, boolean trim) {
        var sides=new java.util.ArrayList<RoofFace>(4);
        for (int i=0; i<4; i++, p=p.next()) {
            if (p.cos*rise+half*.46>0) sides.add(new RoofFace(p,i));
        }
        sides.sort(java.util.Comparator.comparingDouble(side -> side.side.cos));
        var shell=new java.awt.geom.Area();
        for (var face:sides) shell.add(new java.awt.geom.Area(roofFacet(face.side,half,y,rise)));
        g.setColor(color(shade(color,-22)));
        g.fill(shell);
        for (var face:sides) {
            var side=face.side;
            double x0=side.exactX(-half,half), x1=side.exactX(half,half);
            double y0=y+side.exactDepth(-half,half)*HALL_PITCH, y1=y+side.exactDepth(half,half)*HALL_PITCH;
            double peak=y-rise;
            int shade=shade(color,(int)(25*side.cos)+face.index%2*9);
            Graphics2D layer=(Graphics2D)g.create();
            var facet=roofFacet(side,half,y,rise);
            layer.clip(facet);
            layer.setColor(color(shade));
            layer.fill(facet);
            for (int i=1; i<=rise/6; i++) {
                double k=Math.min(1,i*6.0/rise);
                double l=peak+(y0-peak)*k, r=peak+(y1-peak)*k;
                line(layer,shade(shade,-36),1.2,x0*k,l,x1*k,r);
                for (int j=1; j<=3; j++) {
                    double u=(j+(i%2)*.25)/4.5;
                    double inner=Math.max(0,k-4.0/rise);
                    line(layer,shade(shade,22),1,x0*k*(1-u)+x1*k*u,l*(1-u)+r*u,
                            (x0*(1-u)+x1*u)*inner,peak+(y0*(1-u)+y1*u-peak)*inner);
                }
            }
            layer.dispose();
            line(g,trim ? GOLD:BRASS,1.5,x0,y0,x1,y1);
            if (side.cos>0) roofEdge(g,x0,y0,x1,y1,4,0x684a39);
            if (trim) {
                line(g,shade(color,29),1.25,0,peak,x0,y0);
                if (face.index==0) diamond(g,GOLD,(x0+x1)*.34,peak+((y0+y1)/2-peak)*.68,5);
            }
        }
    }

    private static java.awt.geom.Path2D roofFacet(Projection side, int half, double y, int rise) {
        var path=new java.awt.geom.Path2D.Double();
        path.moveTo(0,y-rise);
        path.lineTo(side.exactX(-half,half),y+side.exactDepth(-half,half)*HALL_PITCH);
        path.lineTo(side.exactX(half,half),y+side.exactDepth(half,half)*HALL_PITCH);
        path.closePath();
        return path;
    }

    private static void roofDamage(Graphics2D g, Projection p, double y, int half) {
        for (int i=0; i<4; i++, p=p.next()) {
            if (p.cos < .001) continue;
            var f=p.face(g,half);
            line(f,BEAM,6,-half,y,-half/2,y-13);
            line(f,EDGE,3,-half,y,-half/2,y-14);
            line(f,BEAM,6,half,y,half/2,y-9);
            f.dispose();
        }
    }

    private static void bellDeck(Graphics2D g, Projection p, int half, double y, boolean cottage) {
        int edge=half+2;
        // The T1 ridge reaches within five units of its deck. Its fascia
        // fits into that clearance instead of drawing a stroke into the tiles.
        int thickness=cottage ? 4:7;
        // The bottom of each upright meets this one physical deck.
        var side=p;
        for (int i=0; i<4; i++,side=side.next()) {
            if (side.cos<.001) continue;
            var fascia=side.face(g,edge);
            if (cottage) fascia.clip(new java.awt.geom.Rectangle2D.Double(-edge,y,2*edge,thickness));
            box(fascia,BEAM,-edge,y,2*edge,thickness);
            line(fascia,0x96673f,2,-edge,y+2,edge,y+2);
            if (cottage) {
                // Inset the full dark border on the visible fascia, rather
                // than thinning it or letting a stroked edge spill below it.
                box(fascia,INK,-edge,y,2*edge,1);
                box(fascia,INK,-edge,y+2.2,2*edge,1.8);
                box(fascia,INK,-edge,y,1.5,thickness);
                box(fascia,INK,edge-1.5,y,1.5,thickness);
            } else line(fascia,INK,1.5,-edge,y+thickness,edge,y+thickness);
            fascia.dispose();
        }
        var deck=(Graphics2D)g.create();
        deck.translate(0,y);
        deck.transform(new java.awt.geom.AffineTransform(p.cos,-.46*p.sin,p.sin,.46*p.cos,0,0));
        box(deck,BEAM,-edge,-edge,2*edge,2*edge);
        for (int v=-edge+1; v<edge-1; v+=6) {
            int row=Math.min(5,edge-v-1);
            box(deck,shade(0x986a43,Math.floorMod(v*7,19)-9),-edge+1,v,2*edge-2,row);
            line(deck,0xb88451,1,-edge+2,v+1,edge-2,v+1);
        }
        int u=-half+4, v=2;
        box(deck,INK,u-1,v-1,18,17);
        if (cottage) {
            // An open access hatch above a timber stairwell through the sloping roof.
            box(deck,0x291e18,u+1,v+1,14,13);
            line(deck,0xdbad73,1.8,u+2,v+2,u+13,v+2);
            line(deck,0x9d6943,2,u+3,v+6,u+12,v+6);
            line(deck,0x725031,1.5,u+4,v+10,u+11,v+10);
        } else {
            box(deck,0xb5804c,u,v,16,15);
            box(deck,0x9c6a3d,u+2,v+2,12,11);
            line(deck,0xd3a577,1.3,u+1,v+1,u+14,v+1);
            for (int hinge:new int[]{u+3,u+10}) box(deck,0x6a5842,hinge,v-1,3,5);
            box(deck,0x493122,u+6,v+11,5,2);
        }
        deck.dispose();
    }

    private record Post(int x, int depth) {}
    private record BellFramePart(double depth, Runnable paint) {}
    private static final int BELL_LIFT=36;

    private static void bellFrame(Graphics2D g, Projection p, int half, double y, int age, boolean cottage) {
        bellFrame(g,p,half,y,age,cottage,false);
    }

    private static void bellFrame(Graphics2D g, Projection p, int half, double y, int age,
                                  boolean cottage,boolean yardBell) {
        bellDeck(g,p,half,y,cottage);
        final var view=p;
        var frame=new java.util.ArrayList<BellFramePart>(7);
        // Two real bearing beams span the full width between the timber posts.
        // The axle terminates in their sockets and stays fixed while the bell swings.
        for (int v:new int[]{-half,half}) {
            var a=point(view,0,-half,v,0);
            var b=point(view,0,half,v,0);
            var center=point(view,0,0,v,0);
            frame.add(new BellFramePart(center.depth,() -> {
                double axle=y-BELL_LIFT;
                line(g,INK,7,a.x,axle+a.y,b.x,axle+b.y);
                line(g,0x985e38,4,a.x,axle+a.y,b.x,axle+b.y);
                line(g,EDGE,1,a.x,axle+a.y-1,b.x,axle+b.y-1);
                oval(g,INK,center.x,axle+center.y,5.1,5.1);
                oval(g,BRASS,center.x,axle+center.y,2.1,2.1);
            }));
        }
        frame.add(new BellFramePart(0,() -> {
            if(yardBell) mobilizingYardBell(g,view,half,y-BELL_LIFT,age);
            else bell(g,view,half,y-BELL_LIFT,age);
        }));
        for (int u:new int[]{-half,half}) for (int v:new int[]{-half,half}) {
            var post=point(view,0,u,v,0);
            frame.add(new BellFramePart(post.depth,() -> {
                var upright=(Graphics2D)g.create();
                if (cottage) upright.clip(new java.awt.geom.Rectangle2D.Double(
                        post.x-5,y-46+post.y,10,49));
                line(upright,INK,8,post.x,y-41+post.y,post.x,y+3+post.y);
                line(upright,post.depth<0 ? BEAM:EDGE,4,post.x,y-41+post.y,post.x,y+2+post.y);
                upright.dispose();
            }));
        }
        frame.sort(java.util.Comparator.comparingDouble(BellFramePart::depth));
        for (var part:frame) part.paint.run();
        for (int i=0; i<4; i++,p=p.next()) {
            if (p.cos < .001) continue;
            var f=p.face(g,half);
            line(f,INK,6,-half,y-39,half,y-39);
            line(f,BRASS,3,-half,y-39,half,y-39);
            f.dispose();
        }
    }

    private static final int BELFRY_U=-70, BELFRY_V=-67;
    private static final int BELFRY_DECK=-111;
    static final double HALL_PITCH=.46;

    private static void belfry(Graphics2D g, Projection p, int age, int tick, int level, int damage) {
        var tower=(Graphics2D)g.create();
        // One rigid position for the footing, shaft, deck, roof and mast.
        // Using a second pitch (.24) above the footing made the shaft stretch during an orbit.
        tower.translate(p.cos*BELFRY_U+p.sin*BELFRY_V,
                (p.cos*BELFRY_V-p.sin*BELFRY_U)*HALL_PITCH);
        int y=BELFRY_DECK;
        towerWalls(tower,p,y,GROUND_Y,21,0xad9985,tick,damage,false,false);
        bellFrame(tower,p,21,y,age,false);
        if (damage==3) roofDamage(tower,p,y-42,30);
        else {
            towerRoof(tower,p,30,y-42,47,level==1 ? 0x844734:0x284675,level==3);
            line(tower,GOLD,3,0,y-87,0,y-112);
            pennant(tower,p.next().next(),0,y-111,tick,TeamLivery.BLUE);
            diamond(tower,0xffda73,0,y-116,5);
        }
        tower.dispose();
    }

    private static void gable(Graphics2D g, int x, int y, int half) {
        // Fill the complete structural triangle; the smaller decorated frame
        // is not the load-bearing end wall or the roof's inner boundary.
        poly(g,0x684732,x-half,y,x,y-64,x+half,y);
        poly(g,INK,x-53,y+7,x,y-64,x+53,y+7);
        poly(g,PLASTER,x-42,y,x,y-54,x+42,y);
        for (int s : new int[]{-1,1}) {
            line(g,BEAM,7,x,y-55,x+48*s,y+6);
            line(g,0xffc15c,3,x,y-62,x+50*s,y+3);
            line(g,BEAM,5,x+s*20,y-25,x+s*20,y);
        }
        line(g,BEAM,7,x-43,y,x+43,y);
        oval(g,INK,x,y-21,18,18);
        oval(g,0xffaa34,x,y-21,14,14);
        for (int i=0; i<8; i++) {
            double a = Math.PI*i/4;
            line(g,BEAM,2,x,y-21,x+14*Math.cos(a),y-21+14*Math.sin(a));
        }
        diamond(g,PAPER,x,y-21,6);
        light(g,0x97ffb546,x,y-21,30);
        diamond(g,GOLD,x,y-64,5);
    }

    private static void entrance(Graphics2D g, int x, int y, int open, int tick) {
        blocks(g,x-31,y-60,62,59,12,0x94684f);
        oval(g,INK,x,y-32,20,23);
        box(g,INK,x-20,y-33,40,34);
        for (int s : new int[]{-1,1}) {
            for (int j=open; j<20; j+=5) box(g,shade(0x773f31,j),x+s*j-2,y-38,4,38);
            for (int j=0; j<2; j++) box(g,BRASS,x+(s<0 ? -20:open),y-11-j*20,20-open,3);
            torch(g,x+s*28,y-8,tick,.8);
        }
        roof(g,x,y-55,78,32,TILE_BLUE);
        poly(g,INK,x-15,y-68,x+15,y-68,x+12,y-45,x,y-37,x-12,y-45);
        poly(g,AZURE,x-12,y-65,x+12,y-65,x+9,y-47,x,y-41,x-9,y-47);
        diamond(g,GOLD,x,y-55,8);
        diamond(g,PAPER,x,y-55,4);
        box(g,0x806758,x-21,y-1,42,2);
    }

    static int idleFrame(int tick) {
        return Math.floorMod(tick/3, Animation.POSES);
    }

    private static double wind(int tick) {
        return 2*Math.PI*idleFrame(tick)/Animation.POSES;
    }

    private static void pennant(Graphics2D g, Projection p, double x, double y, int tick, TeamLivery livery) {
        double t=wind(tick);
        for (int i=0; i<34; i++) {
            double fold=t-i*.26;
            int v=(int)Math.round(Math.sin(fold)*i*.25);
            double u=x+p.exactX(i,v);
            double top=y+p.exactDepth(i,v)*HALL_PITCH+Math.sin(fold)*2.5;
            int notch=Math.max(0,i-26);
            int color=shade(livery.paint(AZURE),(int)(32*Math.cos(fold)));
            line(g,color,1.5,u,top,u,top+10-notch);
            line(g,color,1.5,u,top+10+notch,u,top+20);
            line(g,livery.paint(0x689ccd),1,u,top,u,top+1);
        }
        if (livery==TeamLivery.NEUTRAL) return;
        int u=12,v=(int)Math.round(Math.sin(t-u*.26)*u*.25);
        double at=x+p.exactX(u,v);
        double h=y+p.exactDepth(u,v)*HALL_PITCH+11+Math.sin(t-u*.26)*2.5;
        poly(g,GOLD,x+p.exactX(u-5,v),h,at,h-5,x+p.exactX(u+5,v),h,at,h+5);
    }

    private static void banner(Graphics2D g, int x, int y, int length, int tick) {
        double wave = Math.sin(wind(tick)+x)*2.5;
        line(g,GOLD,3,x-12,y,x+12,y);
        poly(g,INK,x-11,y+2,x+11,y+2,x+9+wave,y+length-6,x+wave,y+length,x-10+wave,y+length-6);
        poly(g,0x18477f,x-9,y+2,x+9,y+2,x+7+wave,y+length-8,x+wave,y+length-3,x-8+wave,y+length-8);
        line(g,0x5b94c4,2,x-6,y+4,x-5+wave,y+length-10);
        diamond(g,GOLD,x,y+14,6);
        line(g,GOLD,2,x,y+10,x+wave*.6,y+length-11);
    }

    private static void gallery(Graphics2D g, Projection p, int tick, double built, boolean fortress, int damage) {
        var wing=(Graphics2D)g.create();
        int eave=fortress ? -123:-102;
        int roofRise=fortress ? 48:32;
        int height=(int)((70-eave+roofRise+30)*built);
        wing.clipRect(-55,70-height,110,height+22);
        // Keep the upper story and cornice on the same plan as the roof eaves.
        towerWalls(wing,p,eave+3,70,ANNEX_HALF,0xac9881,tick,damage,false,true);
        var side=p;
        for (int i=0; i<4; i++,side=side.next()) {
            if (side.cos<.001) continue;
            int rim=ANNEX_HALF+1;
            var cornice=side.face(wing,rim);
            blocks(cornice,-rim,eave-2,2*rim,10,8,0x92745f);
            cornice.dispose();
        }
        if (damage==3) roofDamage(wing,p,eave,ANNEX_ROOF_HALF);
        else {
            towerRoof(wing,p,ANNEX_ROOF_HALF,eave,roofRise,TILE_BLUE,fortress);
            if (fortress) diamond(wing,GOLD,0,eave-roofRise-4,6);
        }
        wing.dispose();
    }

    private static void gatehouse(Graphics2D g, int x, int y, int open, int tick, double built) {
        var gate = (Graphics2D)g.create();
        gate.clipRect(x-57,y-(int)(130*built),114,140);
        blocks(gate,x-40,y-74,80,74,13,0xb6a28e);
        oval(gate,INK,x,y-34,26,30);
        box(gate,INK,x-26,y-34,52,36);
        for (int i=-4; i<=4; i++) {
            int u = x+i*5;
            int top = y-52+Math.abs(i)*3;
            box(gate,0x884331,u-2,top,4,y-top);
            line(gate,0x44343b,3,u,top,u,top+31-open*2);
            diamond(gate,BRASS,u,top+31-open*2,3);
        }
        for (int s : new int[]{-1,1}) {
            int u = x+34*s;
            blocks(gate,u-10,y-78,20,78,11,0x9b8982);
            roof(gate,u,y-79,29,25,TILE_BLUE);
            diamond(gate,GOLD,u,y-108,4);
            torch(gate,u,y-13,tick,.88);
        }
        box(gate,0x39263a,x-26,y-87,52,15);
        for (int i=-2; i<=2; i++) blocks(gate,x+i*10-4,y-92,8,18,8,0xc3ad94);
        diamond(gate,INK,x,y-74,16);
        diamond(gate,GOLD,x,y-74,13);
        diamond(gate,0x903329,x,y-74,9);
        diamond(gate,PAPER,x,y-74,4);
        gate.dispose();
    }

    private static void bastion(Graphics2D g, Projection p, int x, int foot, int tick, double built) {
        var tower = (Graphics2D)g.create();
        int high = foot-137;
        tower.clipRect(x-39, foot-(int)(built*178),78,185);
        oval(tower,INK,x,foot,34,11);
        for (int i=0; i<12; i++) {
            int v = foot-i*11;
            oval(tower,INK,x,v,32,10);
            oval(tower,0xc0ad95,x,v-2,31,9);
            box(tower,0xc0ad95,x-31,v-12,62,12);
            for (int j=-30; j<31; j++) {
                int depth = (int)(8*Math.sqrt(1-j*j/961.));
                int tone = j < -24 ? -21 : j < -8 ? 24 : j < 6 ? 0 : j < 21 ? -39 : -76;
                box(tower,shade(0xc5b39a,tone),x+j,v+depth-10,1,10);
            }
        }
        // Slits and merlons are attached to the circular wall at real bearings.
        for (int i=0; i<6; i++) {
            double a=2*Math.PI*i/6;
            int u=(int)Math.round(30*Math.sin(a)), w=(int)Math.round(30*Math.cos(a));
            int d=p.depth(u,w);
            if (d<3) continue;
            int px=x+p.x(u,w), v=high+18+(int)(d*.37);
            int width=Math.max(2,d/4);
            box(tower,INK,px-width/2,v,width,24);
            box(tower,GOLD,px-Math.max(1,width/4),v+3,Math.max(1,width/2),19);
        }
        oval(tower,INK,x,high+3,38,13);
        oval(tower,0xeac88d,x,high,37,12);
        oval(tower,0x523946,x,high-3,32,10);
        var stones=new java.util.ArrayList<Post>();
        for (int i=0; i<10; i++) {
            double a=2*Math.PI*i/10;
            int u=(int)Math.round(32*Math.sin(a)), w=(int)Math.round(32*Math.cos(a));
            stones.add(new Post(p.x(u,w),p.depth(u,w)));
        }
        stones.sort(java.util.Comparator.comparingInt(Post::depth));
        for (var stone:stones) {
            int v=high-11+(int)(stone.depth*.37);
            blocks(tower,x+stone.x-5,v,10,14,9,stone.depth<0 ? 0xb19d83:0xd1bb9c);
            box(tower,GOLD,x+stone.x-5,v,10,2);
        }
        if (p.cos>.001) {
            var anchored=(Graphics2D)tower.create();
            anchored.translate(x,0);
            var f=p.face(anchored,31);
            int y=high+47;
            int drift=(int)(3*Math.sin(wind(tick)));
            poly(f,GOLD,-13,y,13,y,13+drift,y+49,drift,y+62,-13+drift,y+49);
            poly(f,0x8c2635,-11,y,11,y,11+drift,y+47,drift,y+57,-11+drift,y+47);
            line(f,0xde6040,3,-8,y+3,-8+drift,y+44);
            diamond(f,GOLD,0,y+21,8);
            diamond(f,PAPER,0,y+21,4);
            line(f,GOLD,2,0,y+28,drift,y+47);
            f.dispose();
            anchored.dispose();
        }
        tower.dispose();
    }

    // Local u runs across the front, v points out through the main gate.
    record Projection(double cos, double sin) {
        static Projection at(double heading) {
            double a = Math.PI/2 - (heading % Animation.DIRECTIONS)*2*Math.PI/Animation.DIRECTIONS;
            return new Projection(Math.cos(a), Math.sin(a));
        }

        double exactX(double u, double v) { return cos*u + sin*v; }
        double exactDepth(double u, double v) { return cos*v - sin*u; }

        int x(int u, int v) { return (int)Math.round(exactX(u,v)); }
        int depth(int u, int v) { return (int)Math.round(exactDepth(u,v)); }

        Projection next() {
            return new Projection(-sin, cos);
        }

        Graphics2D face(Graphics2D g, double distance) {
            var f = (Graphics2D)g.create();
            f.translate(distance*sin, distance*cos*.46);
            f.transform(new java.awt.geom.AffineTransform(cos, -.46*sin, 0, 1, 0, 0));
            return f;
        }
    }

    private static void foundation(Graphics2D g, Projection p, boolean plinth) {
        int lift = plinth ? 23 : 10;
        oval(g,0x85121120,9,47,114,48);
        var floor = (Graphics2D)g.create();
        floor.translate(0,39);
        floor.transform(new java.awt.geom.AffineTransform(p.cos,-.46*p.sin,p.sin,.46*p.cos,0,0));
        blocks(floor,-87,-87,174,174,13,0x76625a);
        floor.dispose();
        for (int i=0; i<4; i++, p=p.next()) {
            if (p.cos < .001) continue;
            var edge = p.face(g,87);
            blocks(edge,-87,38,174,lift,9,0x756052);
            edge.dispose();
        }
    }

    private static java.awt.geom.AffineTransform roofProjection(Projection side, int span, int top, int height) {
        double drop=height+span*side.cos*HALL_PITCH;
        return new java.awt.geom.AffineTransform(side.cos,-side.sin*HALL_PITCH,
                side.sin*span/height,drop/height,0,top-height);
    }

    private static void roofSlope(Graphics2D g, Projection side, int span, int length, int top, int height,
                                  int color, int gableOverhang) {
        // Cull the tiles, not the solid roof edge. Near edge-on the old
        // flattened fascia collapsed together with the tile projection.
        boolean topVisible=side.cos*height+span*HALL_PITCH>0;
        var projection=roofProjection(side,span,top,height);
        if (topVisible) {
            var roof=(Graphics2D)g.create();
            roof.transform(projection);
            roof.clipRect(-length-1,0,2*length+2,height);
            box(roof,shade(color,-22),-length-1,0,2*length+2,height);
            for (int y=0; y<height; y+=7) {
                int row = Math.min(7,height-y);
                int c = shade(color,(int)(side.sin*19)-y%4*3);
                box(roof,c,-length,y,2*length,row);
                for (int x=-length+3+y%9; x<length-2; x+=12)
                    box(roof,shade(c,-29),x,y,2,row);
                line(roof,shade(c,32),1.5,-length,y,length,y);
            }
            roof.dispose();
        }
        // Fascias descend vertically in world space. Cover open end grain at
        // the front or rear gable, even if the corresponding tile slope is edge-on.
        for (int sign : new int[]{-1,1}) {
            if (sign*side.sin>=-.0001) continue;
            var ridge=projection.transform(new java.awt.geom.Point2D.Double(sign*length,0),null);
            var eave=projection.transform(new java.awt.geom.Point2D.Double(sign*length,height),null);
            if (!topVisible && gableOverhang>0) {
                double inner=sign*(length-gableOverhang);
                var innerRidge=projection.transform(new java.awt.geom.Point2D.Double(inner,0),null);
                var innerEave=projection.transform(new java.awt.geom.Point2D.Double(inner,height),null);
                // The rake board closes against the gable through a solid timber soffit.
                poly(g,0x624434,ridge.getX(),ridge.getY()+3,eave.getX(),eave.getY()+3,
                        innerEave.getX(),innerEave.getY()+3,innerRidge.getX(),innerRidge.getY()+3);
            }
            roofEdge(g,ridge.getX(),ridge.getY(),eave.getX(),eave.getY(),4,0x56382c);
        }
        if (side.cos>0) {
            var left=projection.transform(new java.awt.geom.Point2D.Double(-length,height),null);
            var right=projection.transform(new java.awt.geom.Point2D.Double(length,height),null);
            roofEdge(g,left.getX(),left.getY(),right.getX(),right.getY(),4,0x684a39);
        }
    }

    private static void roofEdge(Graphics2D g, double x0, double y0, double x1, double y1, int thick, int board) {
        poly(g,board,x0,y0,x1,y1,x1,y1+thick,x0,y0+thick);
        line(g,BRASS,1.3,x0,y0+.3,x1,y1+.3);
    }

    private static void gabledRoof(Graphics2D g, Projection p, int span, int length, int eave, int pitch, int tile, int gableOverhang) {
        var right=p.next();
        var left=right.next().next();
        // Both pitches share a single ridge. The forward face always paints last.
        var far=right.cos<left.cos ? right:left;
        var near=far==right ? left:right;
        roofSlope(g,far,span,length,eave,pitch,tile,gableOverhang);
        roofSlope(g,near,span,length,eave,pitch,tile,gableOverhang);
        double x=p.sin*length, depth=p.cos*length*HALL_PITCH;
        line(g,BRASS,2,-x,eave-pitch-depth,x,eave-pitch+depth);
    }

    private record BannerMount(int wall,int rod,int top,int drop,int notch,double emblemHeight,double billow) {}
    private static final BannerMount COTTAGE_BANNER=new BannerMount(46,54,-37,39,9,1,1);
    // A compact heraldic hanging under the rear gable, not over the window.
    private static final BannerMount YARD_BANNER=new BannerMount(46,48,-53,15,4,1.7,.34);
    private record ClothPoint(double x,double y,double depth) {}
    private record ClothPleat(java.awt.geom.Path2D shape,double depth,int color) {}

    private static ClothPoint rearCloth(Projection rear,double u,double t,double wind,BannerMount mount) {
        double wave=Math.sin(wind+t*2.8);
        double h=mount.top+t*(mount.drop-mount.notch*Math.abs(u)/11);
        double v=mount.rod+1.5*Math.cos((u+1)*.52)*(1-.32*t)*mount.billow
                +2.6*Math.sin(Math.PI*t)*mount.billow+t*(1.9+1.7*wave)*mount.billow;
        double drift=t*t*1.35*Math.sin(wind+t);
        double depth=rear.exactDepth(u+drift,v);
        return new ClothPoint(rear.exactX(u+drift,v),h+depth*HALL_PITCH,depth);
    }

    private static ClothPoint hangerPoint(Projection rear,double u,double v,double h) {
        var depth=rear.exactDepth(u,v);
        return new ClothPoint(rear.exactX(u,v),h+depth*HALL_PITCH,depth);
    }

    private static void clothEmblem(Graphics2D g,Projection p,double w,double h,int color,double phase,BannerMount mount) {
        h*=mount.emblemHeight;
        var a=rearCloth(p,-w,.44,phase,mount);
        var b=rearCloth(p,0,.44-h,phase,mount);
        var c=rearCloth(p,w,.44,phase,mount);
        var d=rearCloth(p,0,.44+h,phase,mount);
        poly(g,color,a.x,a.y,b.x,b.y,c.x,c.y,d.x,d.y);
    }

    private static void cottageBannerBrackets(Graphics2D g,Projection rear) {
        bannerBrackets(g,rear,COTTAGE_BANNER);
    }

    private static void bannerBrackets(Graphics2D g,Projection rear,BannerMount mount) {
        // The roots sit under the gable overhang. Rendering the struts
        // before the roof prevents the hidden part from bleeding over tiles.
        for (int u:new int[]{-9,9}) {
            var a=hangerPoint(rear,u,mount.wall,mount.top+4);
            var b=hangerPoint(rear,u,mount.rod,mount.top-2);
            var peg=hangerPoint(rear,u,mount.wall,mount.top-2);
            line(g,INK,3,a.x,a.y,b.x,b.y);
            line(g,0x98633e,2,peg.x,peg.y,b.x,b.y);
            line(g,0xcb9961,.8,a.x,a.y,b.x,b.y);
        }
    }

    private static void cottageBannerCloth(Graphics2D g,Projection rear,int tick,TeamLivery livery) {
        bannerCloth(g,rear,tick,livery,COTTAGE_BANNER);
    }

    private static void bannerCloth(Graphics2D g,Projection rear,int tick,TeamLivery livery,BannerMount mount) {
        // The rod and cloth hang beyond the overhang and keep their own depth.
        var a=hangerPoint(rear,-14,mount.rod,mount.top-2);
        var b=hangerPoint(rear,14,mount.rod,mount.top-2);
        line(g,INK,4.4,a.x,a.y,b.x,b.y);
        line(g,0x96623e,3,a.x,a.y,b.x,b.y);
        line(g,BRASS,1.3,a.x,a.y-.7,b.x,b.y-.7);
        oval(g,BRASS,a.x,a.y,1.45,1.45);
        oval(g,BRASS,b.x,b.y,1.45,1.45);

        double phase=wind(tick);
        var shell=new java.awt.geom.Area();
        var pleats=new java.util.ArrayList<ClothPleat>();
        final int strips=16, rows=6;
        for (int i=0;i<strips;i++) {
            double left=-11+22.*i/strips, right=-11+22.*(i+1)/strips;
            var outline=new java.awt.geom.Path2D.Double();
            var start=rearCloth(rear,left,0,phase,mount);
            outline.moveTo(start.x,start.y);
            for (int j=0;j<=rows;j++) {
                var pt=rearCloth(rear,right,j/(double)rows,phase,mount);
                outline.lineTo(pt.x,pt.y);
            }
            for (int j=rows;j>0;j--) {
                var pt=rearCloth(rear,left,j/(double)rows,phase,mount);
                outline.lineTo(pt.x,pt.y);
            }
            outline.closePath();
            var middle=rearCloth(rear,(left+right)*.5,.5,phase,mount);
            int tint=(int)(18*Math.sin((left+right)*.26)*Math.cos(phase*.4+.25));
            if (rear.cos<0) tint-=13;
            pleats.add(new ClothPleat(outline,middle.depth,shade(livery.paint(0x28528c),tint)));
            shell.add(new java.awt.geom.Area(outline));
        }
        pleats.sort(java.util.Comparator.comparingDouble(ClothPleat::depth));
        g.setColor(color(livery.paint(0x233d61)));
        g.fill(shell);
        for (var pleat:pleats) {
            g.setColor(color(pleat.color));
            g.fill(pleat.shape);
        }
        var stitching=(Graphics2D)g.create();
        stitching.clip(shell);
        if (livery!=TeamLivery.NEUTRAL && Math.abs(rear.cos)>.23) {
            clothEmblem(stitching,rear,6,.16,livery.paint(0x243b59),phase,mount);
            clothEmblem(stitching,rear,4.6,.12,GOLD,phase,mount);
            clothEmblem(stitching,rear,2.1,.059,0xffdda1,phase,mount);
        }
        for (int u:new int[]{-10,10}) for (int j=0;j<rows;j++) {
            var q=rearCloth(rear,u,j/(double)rows,phase,mount);
            var r=rearCloth(rear,u,(j+1.)/rows,phase,mount);
            line(stitching,livery.paint(0x8994a1),.7,q.x,q.y,r.x,r.y);
        }
        for (int i=0;i<strips;i++) {
            var q=rearCloth(rear,-11+22.*i/strips,.94,phase,mount);
            var r=rearCloth(rear,-11+22.*(i+1)/strips,.94,phase,mount);
            line(stitching,0xa58962,1.1,q.x,q.y,r.x,r.y);
        }
        stitching.dispose();
        // Keep the five fabric tabs attached to the rod as the lower hem moves.
        for (int u:new int[]{-9,-4,0,4,9}) {
            var q=hangerPoint(rear,u,mount.rod,mount.top-2);
            var r=rearCloth(rear,u,.075,phase,mount);
            line(g,livery.paint(0x1e3657),2.3,q.x,q.y,r.x,r.y);
            line(g,livery.paint(0x6c829e),.75,q.x,q.y,r.x,r.y);
        }
    }

    private static void cottageShutter(Graphics2D g, int hinge, int y, int side, int width, boolean narrow, TeamLivery livery) {
        var leaf=(Graphics2D)g.create();
        leaf.translate(hinge,y);
        leaf.scale(side,1);
        // Faded blue plank wood, with a bevel, iron strap hinges and
        // a small carved lozenge echoing the hall's gable ornament.
        poly(leaf,0x262525,0,-.8,width-1,-.8,width,1,width,21,width-1,22.5,0,22.5);
        poly(leaf,livery.paint(0x3f6474),.65,0,width-1,0,width-.65,1.8,width-.65,20.8,width-1,21.6,.65,21.6);
        line(leaf,livery.paint(0x739290),.55,width-1.08,2,width-1.08,20.5);
        if (!narrow) line(leaf,livery.paint(0x2d4d59),.65,width*.47,1.2,width*.47,21);
        for (int band:new int[]{4,17}) {
            box(leaf,0x26282a,-1,band-1,width-1,1.65);
            box(leaf,0x9b947e,width-2,band-.5,.75,.75);
        }
        double center=width*.54;
        poly(leaf,livery.paint(0x233d48),center,7.6,width-.9,10.8,center,14.2,1.2,10.8);
        poly(leaf,0xceb17e,center,8.9,width-1.65,10.8,center,12.9,1.9,10.8);
        leaf.dispose();
    }

    static void cottageWindows(Graphics2D g, int face, int half, int top, int tick, int damage, TeamLivery livery) {
        // Leave the central entrance and its overhang clear on the front.
        // On the side walls the corner posts, not the roof edge, bound the bays.
        int[] centers=switch (face) {
            case 0 -> new int[]{-38,38};
            case 2 -> new int[]{-23,23};
            default -> new int[]{-25,0,25};
        };
        int surround=face==0 ? 8:10, pane=face==0 ? 4:6;
        int y=top+13;
        for (int i=0;i<centers.length;i++) {
            int x=centers[i];
            var inset=(Graphics2D)g.create();
            inset.clipRect(-half+7,top,2*half-14,41-top);
            inset.clipRect(x-surround,y-2,2*surround,29);
            box(inset,0x44332f,x-surround,y-2,2*surround,28);
            box(inset,INK,x-pane-2,y,2*pane+4,24);
            if (damage>i) {
                poly(inset,0x7796a2,x-pane,y+3,x+pane,y+3,x+pane-1,y+7,x,y+5,x-pane+1,y+10);
                poly(inset,0xffc674,x-pane,y+20,x-pane,y+14,x-1,y+19,x+1,y+17,x+pane,y+20);
            } else {
                box(inset,0xffb748,x-pane,y+3,2*pane,17);
                box(inset,0xffdb82,x-pane,y+3,2*pane,5);
                light(inset,0x51ffad36,x,y+13,surround-1+(int)Math.round(Math.sin(wind(tick)+i)));
                line(inset,BEAM,2,x,y,x,y+21);
                line(inset,BEAM,2,x-pane,y+10,x+pane,y+10);
            }
            box(inset,EDGE,x-surround,y+23,2*surround,2.5);
            inset.dispose();
            var fittings=(Graphics2D)g.create();
            int reach=face==0 ? 10:12;
            fittings.clipRect(-half+7,top,2*half-14,41-top);
            fittings.clipRect(x-reach,y-2,2*reach,27);
            int hinge=pane+(face==0 ? 2:1);
            for (int side:new int[]{-1,1})
                cottageShutter(fittings,x+side*hinge,y,side,reach-hinge,face==0,livery);
            fittings.dispose();
            if (i==1) BuildingDamage.hearth(g,x,y+19,idleFrame(tick)+face*3,damage,.66);
        }
    }

    private static void wall(Graphics2D g, int face, int half, int top, int level, int tick, int damage, int phase, TeamLivery livery) {
        int base = 41;
        boolean timber = level == 1;
        if (timber) {
            box(g,BEAM,-half,top,2*half,base-top);
            for (int y=top; y<base-4; y+=7)
                box(g,shade(0xb86737,y%19),-half,y,2*half,5);
        } else {
            blocks(g,-half,top,half*2,base-top,12,level == 3 ? 0xb5a290:0x967965);
            if (level == 2) box(g,PLASTER,-half,top,2*half,53);
        }
        for (int s : new int[]{-1,1}) {
            int u = (half-3)*s;
            line(g,BEAM,7,u,top,u,base);
            line(g,EDGE,2,u-2,top,u-2,base);
        }
        box(g,0x61201626,-half,top,2*half,8);
        for (int u=-half+8; u<half-6; u+=14) {
            box(g,BEAM,u,top,5,6);
            box(g,BRASS,u,top,5,2);
        }
        if (timber) cottageWindows(g,face,half,top,tick,damage,livery);
        int windows = timber ? 0 : face == 0 ? 2 : face == 2 ? 3 : 4;
        for (int i=0; i<windows; i++) {
            int x = (2*i+1-windows)*(face == 0 ? 35 : 13);
            int y = top+13;
            box(g,0x75221924,x-10,y-2,21,30);
            box(g,INK,x-8,y,16,24);
            if (damage > i) {
                poly(g,0x7796a2,x-6,y+3,x+6,y+3,x+5,y+7,x+2,y+5,x-3,y+11,x-4,y+6);
                poly(g,0xffc674,x-6,y+20,x-6,y+14,x-2,y+19,x+1,y+17,x+5,y+20);
                line(g,BEAM,2,x+6,y+10,x+3,y+12);
            } else {
                box(g,0xffb748,x-6,y+3,12,17);
                box(g,0xffdb82,x-6,y+3,12,5);
                light(g,0x51ffad36,x,y+13,13+(int)Math.round(Math.sin(wind(tick)+i)));
                line(g,BEAM,2,x,y,x,y+21);
                line(g,BEAM,2,x-7,y+10,x+7,y+10);
            }
            box(g,EDGE,x-10,y+23,20,3);
            if (i == 1) BuildingDamage.hearth(g,x,y+19,idleFrame(tick)+face*3,damage,.66);
            if (level == 2 && face%2 == 1) {
                int sill=base-27;
                line(g,BEAM,5,x-12,y+27,x-12,sill);
                line(g,BEAM,4,x-12,y+28,x+12,sill);
                line(g,BEAM,3,x-12,sill,x+12,sill);
            }
        }
        if (face%2 == 0) {
            if (face == 0 && !timber) gable(g,0,top,half);
            else {
                int peak = top-(timber ? 44 : 64);
                poly(g,BEAM,-half,top,0,peak,half,top);
                poly(g,timber ? 0xaf5b32 : PLASTER,-half+8,top,0,peak+8,half-8,top);
                for (int s : new int[]{-1,1})
                    line(g,EDGE,3,0,peak,half*s,top);
                line(g,BEAM,5,0,peak,0,top);
                if (face == 0 && livery!=TeamLivery.NEUTRAL) {
                    diamond(g,INK,0,top-16,13);
                    diamond(g,BRASS,0,top-16,10);
                    diamond(g,livery.paint(AZURE),0,top-16,7);
                    diamond(g,PAPER,0,top-16,3);
                }
                if (face==2 && !timber) banner(g,0,top-19,45,tick);
                if (face==2 && timber) {
                    var shade=(Graphics2D)g.create();
                    shade.clipRect(-12,top-20,25,48);
                    poly(shade,0x53221a28,-8,top-15,12,top-14,13,top+19,3,top+27,-8,top+21);
                    shade.dispose();
                }
            }
        }
    }

    private static void hall(Graphics2D g, Projection p, int level, int tick, int damage, int phase, TeamLivery livery) {
        int width = level == 1 ? 55 : T2_HALL_HALF;
        int length = level == 1 ? 46 : 57;
        int top = level == 1 ? -24 : -75;
        int pitch = level == 1 ? 44 : 64;
        var rear=p.next().next();
        if (level==1 && rear.cos<0) {
            cottageBannerBrackets(g,rear);
            cottageBannerCloth(g,rear,tick,livery);
        }
        for (int face=0; face<4; face++, p=p.next()) {
            if (p.cos < .001) continue;
            var f = p.face(g,face%2 == 0 ? length : width);
            wall(f,face,face%2 == 0 ? width : length,top,level,tick,damage,phase,livery);
            f.dispose();
        }
        if (level==1 && rear.cos>=0) cottageBannerBrackets(g,rear);
        int color = level == 1 ? livery.paint(COTTAGE_TILE) : TILE_BLUE;
        // The stone hall's gable and roof share the exact same pitch.
        if (level==2) gabledRoof(g,p,width,length+3,top,pitch,color,3);
        else gabledRoof(g,p,width+5,length+5,top,pitch,color,5);
        if (level==1 && rear.cos>=0) cottageBannerCloth(g,rear,tick,livery);
    }

    // Compact hall, proud gabled entry and a transverse lower chamber share one footprint.
    private static final int REBUILT_HALF=HallRooms.HALL.halfU(), REBUILT_CENTER=HallRooms.HALL.v(),
            REBUILT_LENGTH=HallRooms.HALL.halfV()+6;
    private static final int REBUILT_EAVE=-34, REBUILT_PITCH=34, REBUILT_SPAN=45;

    private static Graphics2D hallPart(Graphics2D g, Projection p, int u, int v) {
        var part = (Graphics2D)g.create();
        part.translate(p.exactX(u, v), p.exactDepth(u, v)*HALL_PITCH);
        return part;
    }

    private static void steppedWall(Graphics2D g, int half, int top, int[] lights, int damage,
                                    boolean plaster, TeamLivery owner) {
        box(g, 0x5d4338, -half, top, half*2, 41-top);
        box(g, plaster ? 0xb78356 : 0x9d542c, -half+1, top+2, half*2-2, 31-top);
        if (!plaster) {
            for (int y=top+7; y<30; y+=7) {
                box(g, shade(0xb87542, y%17), -half+1, y+1, 2*half-2, 4);
                line(g, 0x794c37, .9, -half+2, y, half-2, y);
            }
        }
        blocks(g, -half, 32, 2*half, 9, 6, 0x8a7563);
        box(g, 0x53392f, -half, 29, half*2, 4);
        line(g, 0xc8925c, 1, -half+1, 30, half-1, 30);
        for (int sign : new int[]{-1,1}) {
            int x = sign*(half-3);
            box(g, 0x603e30, x-2.5, top, 5, 33-top);
            line(g, 0xa47449, .85, x-1, top+1, x-1, 30);
        }
        int y=top+11;
        for (int i=0; i<lights.length; i++) {
            int x=lights[i];
            box(g, 0x3c2c2d, x-6, y, 12, 19);
            if (damage > i) poly(g, 0x74939a, x-4,y+2,x+4,y+5,x-3,y+13,x+3,y+15,x-4,y+17);
            else {
                box(g, 0xffc478, x-4.5, y+2, 9, 14);
                box(g, 0xf2a257, x-4.5, y+11, 9, 5);
                line(g, 0x604234, 1.15, x, y+1, x, y+17);
                line(g, 0x604234, 1.15, x-4, y+8, x+4, y+8);
            }
            cottageShutter(g, x-6, y, -1, 4, true, owner);
            cottageShutter(g, x+6, y, 1, 4, true, owner);
            line(g, 0xc29161, 2.3, x-8, y+20, x+8, y+20);
        }
        T1YardRuin.tornBoards(g,half,top,damage,plaster);
    }

    private static void steppedGable(Graphics2D g, int half, int top, int pitch, TeamLivery owner,
                                     boolean crest) {
        poly(g, 0x62402e, -half,top,0,top-pitch,half,top);
        poly(g, 0xb67948, -half+5,top-1,0,top-pitch+5,half-5,top-1);
        for (int x=-half+9; x<half-5; x+=6) {
            int peak=top-pitch+pitch*Math.abs(x)/half;
            line(g, 0x98603d, .7, x, peak+5, x, top-1);
        }
        line(g, 0x764d35, 3.2, 0, top-pitch+2, 0, top+1);
        for (int side : new int[]{-1,1}) {
            line(g, 0xbf9058, 1.4, 0, top-pitch+3, side*(half-3), top-1);
        }
        if (crest) {
            int y=top-pitch/2+1;
            diamond(g,INK,0,y,8);
            diamond(g,BRASS,0,y,6);
            diamond(g,owner.paint(AZURE),0,y,4.5);
            diamond(g,PAPER,0,y,1.9);
        }
    }

    private static void steppedCore(Graphics2D g, Projection p, int tick, int damage, TeamLivery owner) {
        var room=HallRooms.HALL;
        var body=hallPart(g,p,room.u(),room.v());
        var side=p;
        for (int i=0; i<4; i++, side=side.next()) {
            if (side.cos<=.001) continue;
            boolean end=i%2==0;
            int width=end ? REBUILT_HALF : room.halfV();
            var wall=side.face(body,end ? room.halfV() : REBUILT_HALF);
            var face=HallRooms.Facade.at(i);
            if (face==HallRooms.Facade.EAST) {
                // On EAST, face x runs toward decreasing world v. The back
                // of this wall is the shared opening into the council alcove.
                wall.clipRect(-width-1,-100,room.v()-HallRooms.COUNCIL.maxV()+width+1,146);
            }
            steppedWall(wall,width,REBUILT_EAVE,HallRooms.windows(room,face),damage,false,owner);
            if (damage>=3 && !end) yardBrokenSide(wall,width,i==1?10:-12);
            if (end) steppedGable(wall,width,REBUILT_EAVE,REBUILT_PITCH,owner,false);
            wall.dispose();
        }
        yardCoreRoof(body,p,damage,owner.paint(COTTAGE_TILE),tick);
        body.dispose();
    }

    private static void yardBrokenSide(Graphics2D g,int half,int x) {
        // A deep, irregular opening between upright supports. Retain the
        // lower stone course, with exposed studs in front of the dark interior.
        poly(g,0x44332e,x-16,-11,x-10,-24,x+4,-23,x+7,-13,x+16,-11,
                x+13,5,x+7,17,x+5,28,x-11,28,x-15,15);
        poly(g,0x252127,x-13,-8,x-9,-20,x+3,-19,x+6,-10,x+12,-8,
                x+9,8,x+4,18,x+2,26,x-9,26,x-11,14);
        line(g,0x855937,3.8,x-8,27,x-4,-20);
        line(g,0x9c6a43,2.4,x-8,26,x+7,4);
        line(g,0xc38953,1.3,x-16,-11,x-10,-24);
        line(g,0xae754c,1.6,x+13,5,x+7,17);
    }

    private static java.awt.geom.Path2D.Double roofCut(double... points) {
        var cut=new java.awt.geom.Path2D.Double();
        cut.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2) cut.lineTo(points[i],points[i+1]);
        cut.closePath();
        return cut;
    }

    private static void yardCoreRoof(Graphics2D g,Projection p,int damage,int tile,int tick) {
        int span=REBUILT_HALF+4;
        if(damage==0) {
            gabledRoof(g,p,span,REBUILT_LENGTH,REBUILT_EAVE,REBUILT_PITCH,tile,5);
            return;
        }
        var east=p.next();
        var west=east.next().next();
        // Sort the two physical slopes so holes and flames on the back do
        // not show in front of intact rows on the near side.
        var far=east.cos<west.cos?east:west;
        var near=far==east?west:east;
        for(var slope:new Projection[]{far,near}) {
            int x=slope==east?18:-18;
            var projection=roofProjection(slope,span,REBUILT_EAVE,REBUILT_PITCH);
            var opening=damage>=3
                    ? roofCut(x-18,9,x-10,6,x+9,6,x+12,10,x+18,11,x+16,27,x+9,32,x-12,31,x-17,25)
                    : roofCut(x-10,13,x-4,9,x+5,10,x+11,15,x+8,26,x-6,26,x-10,21);
            // At the last quarter a second cut runs all the way through
            // the eave. The open silhouette replaces part of the old roof.
            int bite=slope==east?-18:18;
            var notch=damage>=3
                    ? roofCut(bite-14,35,bite-9,26,bite-4,28,bite,21,bite+7,24,bite+15,28,
                            bite+16,46,bite-15,46)
                    : roofCut(bite-8,37,bite-6,32,bite-2,30,bite+4,32,bite+8,35,bite+9,45,bite-8,45);
            var roof=(Graphics2D)g.create();
            if(damage>=2) {
                var clip=new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(-145,-180,290,245));
                clip.subtract(new java.awt.geom.Area(projection.createTransformedShape(notch)));
                roof.clip(clip);
            }
            roofSlope(roof,slope,span,REBUILT_LENGTH,REBUILT_EAVE,REBUILT_PITCH,tile,5);
            roof.dispose();
            boolean top=slope.cos*REBUILT_PITCH+span*HALL_PITCH>0;
            if(top) {
                var mark=(Graphics2D)g.create();
                mark.transform(projection);
                mark.clipRect(-REBUILT_LENGTH,2,2*REBUILT_LENGTH,REBUILT_PITCH-2);
                if(damage==1) {
                    for(int n:new int[]{-12,0,10}) {
                        poly(mark,shade(tile,-39),x+n-6,14,x+n-2,11,x+n+6,13,x+n+5,19,
                                x+n-4,20,x+n-6,17);
                        line(mark,0x9c7854,1.4,x+n-4,18,x+n+4,19);
                    }
                } else {
                    mark.setColor(color(0x2a2326));
                    mark.fill(opening);
                    var under=(Graphics2D)mark.create();
                    under.clip(opening);
                    // Recessed snapped rafters, with their tips inside the gap.
                    for(int n:new int[]{-9,1,11}) {
                        line(under,0x4e3a32,3.6,x+n,6,x+n+2,20);
                        line(under,0xad7b50,1.25,x+n,7,x+n+2,18);
                        if(n!=1) line(under,0x7d5539,2.45,x+n+2,25,x+n+4,30);
                    }
                    under.dispose();
                    mark.setColor(color(0x92704e));
                    mark.setStroke(new BasicStroke(1.05f));
                    mark.draw(opening);
                    if(damage>=3) {
                        line(mark,0xcd9361,1.9,bite-9,26,bite-4,28);
                        line(mark,0xa3744c,1.65,bite,21,bite+7,24);
                    }
                }
                mark.dispose();
            }
            if(damage>=2 && (top || slope==near)) {
                var origin=projection.transform(new java.awt.geom.Point2D.Double(x,21),null);
                // Standard building hearth, only ignited in the last HP quarter.
                BuildingDamage.hearth(g,(int)Math.round(origin.getX()),(int)Math.round(origin.getY()),
                        tick/3+(slope==east?1:7),damage,damage>=3?.78:.47);
            }
        }
        double x=p.sin*REBUILT_LENGTH, depth=p.cos*REBUILT_LENGTH*HALL_PITCH;
        line(g,BRASS,2,-x,REBUILT_EAVE-REBUILT_PITCH-depth,x,REBUILT_EAVE-REBUILT_PITCH+depth);
    }

    private static void damagedYardSmoke(Graphics2D g,Projection p,int clock) {
        var room=HallRooms.HALL;
        var cover=YardDepth.house(p,room,false,REBUILT_HALF+4,REBUILT_LENGTH,REBUILT_EAVE,REBUILT_PITCH);
        // Both vents start in the holes visible in the model's own pitched roof.
        for(int side:new int[]{-1,1}) {
            double u=room.u()+side*21,v=room.v()-20;
            for(int i=6;i>=0;i--) {
                double t=Math.floorMod(clock+i*9+side*7,63)/63.;
                double drift=Math.sin(t*5+side*.8)*(2+t*7);
                double uu=u+drift+side*9*t*t, vv=v-9*t;
                double z=REBUILT_EAVE-REBUILT_PITCH+19-58*t;
                double x=p.exactX(uu,vv),depth=p.exactDepth(uu,vv),y=depth*HALL_PITCH+z;
                if(depth+2<cover.front(x,y)) continue;
                int alpha=(int)(125*Math.sin(Math.PI*t)*(.95-.38*t));
                if (alpha<=2) continue;
                double width=3+t*(7+i%3),height=3+t*6;
                oval(g,alpha<<24 | 0x74746e,x,y,width,height);
                oval(g,(alpha/2)<<24 | 0xa39a89,x-1.6,y-1.6,width*.83,height*.7);
            }
        }
    }

    private static void yardBanner(Graphics2D g,Projection p,int tick,TeamLivery owner) {
        var rear=p.next().next();
        // Keep the flag on its own plane behind the rear wall, not in the roof layer.
        if (rear.cos<=.001) return;
        var banner=hallPart(g,p,HallRooms.HALL.u(),HallRooms.HALL.minV()+YARD_BANNER.wall);
        bannerBrackets(banner,rear,YARD_BANNER);
        bannerCloth(banner,rear,tick,owner,YARD_BANNER);
        banner.dispose();
    }

    // Test the actual projected fabric envelope (all strips) against the
    // window together with shutters and sill, including wind and oblique views.
    static boolean yardBannerClear(double heading,int tick) {
        var rear=Projection.at(heading).next().next();
        if (rear.cos<=.001) return true;
        var mount=YARD_BANNER;
        double phase=wind(tick);
        var fabric=new java.awt.geom.Path2D.Double();
        for (int i=0;i<=16;i++) {
            var pt=rearCloth(rear,-11+22.*i/16,0,phase,mount);
            if(i==0) fabric.moveTo(pt.x,pt.y); else fabric.lineTo(pt.x,pt.y);
        }
        for (int i=1;i<=6;i++) {
            var pt=rearCloth(rear,11,i/6.,phase,mount);
            fabric.lineTo(pt.x,pt.y);
        }
        for (int i=15;i>=0;i--) {
            var pt=rearCloth(rear,-11+22.*i/16,1,phase,mount);
            fabric.lineTo(pt.x,pt.y);
        }
        for (int i=5;i>0;i--) {
            var pt=rearCloth(rear,-11,i/6.,phase,mount);
            fabric.lineTo(pt.x,pt.y);
        }
        fabric.closePath();
        var area=new java.awt.geom.Area(fabric);
        for(int center:HallRooms.windows(HallRooms.HALL,HallRooms.Facade.REAR)) {
            var window=new java.awt.geom.Path2D.Double();
            var a=hangerPoint(rear,center-10.5,mount.wall,REBUILT_EAVE+10);
            var b=hangerPoint(rear,center+10.5,mount.wall,REBUILT_EAVE+10);
            window.moveTo(a.x,a.y);window.lineTo(b.x,b.y);
            window.lineTo(b.x,b.y+24);window.lineTo(a.x,a.y+24);window.closePath();
            var overlap=new java.awt.geom.Area(window);
            overlap.intersect(area);
            if(!overlap.isEmpty()) return false;
        }
        return true;
    }

    private static void councilBay(Graphics2D g, Projection p, int damage, TeamLivery owner) {
        var room=HallRooms.COUNCIL;
        var body=hallPart(g,p,room.u(),room.v());
        var orient=p.next();
        var side=orient;
        int eave=-21, pitch=19;
        for (int i=0;i<4;i++,side=side.next()) {
            if (side.cos<=.001) continue;
            boolean end=i%2==0;
            int width=end ? room.halfV():room.halfU();
            var materials=side.face(body,end ? room.halfU():room.halfV());
            var face=HallRooms.Facade.at(i+1);
            if (face==HallRooms.Facade.WEST) {
                // Only the section north of the main hall is an exterior wall.
                materials.clipRect(-width,-100,HallRooms.HALL.minV()-room.minV(),146);
            }
            steppedWall(materials,width,eave,HallRooms.windows(room,face),damage,true,owner);
            if (end) steppedGable(materials,width,eave,pitch,owner,face==HallRooms.Facade.EAST);
            materials.dispose();
        }
        gabledRoof(body,orient,room.halfV()+3,room.halfU()+3,eave,pitch,
                owner.paint(shade(COTTAGE_TILE,8)),3);
        body.dispose();
    }

    private static void rearGrainStore(Graphics2D g, Projection p, int damage, TeamLivery owner) {
        var room=HallRooms.GRAIN;
        var body=hallPart(g,p,room.u(),room.v());
        var orient=p.next();
        var side=orient;
        for (int i=0;i<4;i++,side=side.next()) {
            if (side.cos<=.001) continue;
            boolean end=i%2==0;
            int half=end ? room.halfV():room.halfU();
            var wall=side.face(body,end ? room.halfU():room.halfV());
            steppedWall(wall,half,6,new int[0],damage,false,owner);
            if (end) steppedGable(wall,half,6,18,owner,false);
            if (HallRooms.Facade.at(i+1)==HallRooms.Facade.EAST)
                grainDoubleDoor(wall,damage);
            wall.dispose();
        }
        gabledRoof(body,orient,room.halfV()+3,room.halfU()+2,6,18,owner.paint(0x395778),2);
        body.dispose();
    }

    private static void grainDoubleDoor(Graphics2D g,int damage) {
        int sill=HallRooms.GRAIN_SILL;
        // Lintel and jambs carry the opening. The darker center is the
        // meeting edge of two independent hinged leaves, not a diagonal decal.
        box(g,0x593e30,-15,8,30,sill-6);
        box(g,0xa37a52,-14,9,28,2);
        box(g,0x302722,-12,12,24,sill-11);
        box(g,0xa08a70,-13,sill,26,2);
        if(damage>=3) return;
        for(int sign:new int[]{-1,1}) {
            double left=sign<0?-11.6:.8;
            box(g,sign<0?0x997149:0x906441,left,13,10.8,sill-13);
            for(double x=left+2.7;x<left+10;x+=2.7)
                line(g,0x634737,.8,x,13,x,sill);
            for(int y:new int[]{16,29}) {
                double outer=sign*11.3,inner=sign*6;
                line(g,0x423e40,2,outer,y,inner,y);
                line(g,0x8c8580,.75,outer,y-.6,inner,y-.6);
                box(g,0x353034,Math.min(outer,outer-.9),y-1.6,1.8,3.2);
            }
            box(g,0x4c3b38,sign*2.35-.8,22,1.6,3);
            box(g,0xc0a276,sign*2.35-.55,22,1.1,1.2);
        }
        box(g,0x56494a,-1.7,23.2,3.4,1.4);
    }

    private static void steppedEntry(Graphics2D g, Projection p, int damage, TeamLivery owner) {
        // Only the center comes forward. The side walls end at v=28; the threshold stays at v=47.
        var room=HallRooms.VESTIBULE;
        var body=hallPart(g,p,room.u(),room.v());
        var side=p;
        for (int i=0; i<4; i++, side=side.next()) {
            if (i==2 || side.cos<=.001) continue;
            int half=i==0 ? 23 : 9;
            var wall=side.face(body,i==0 ? 9 : 23);
            steppedWall(wall,half,-23,new int[0],damage,false,owner);
            if (i==0) {
                steppedGable(wall,half,-23,34,owner,true);
                // The raised entry has its own bearing timber, not a graphic pasted over the porch.
                box(wall,0x69412d,-21,-7,42,4);
                line(wall,0xc69057,1,-20,-7,20,-7);
                for (int sign : new int[]{-1,1}) {
                    line(wall,0x68412e,3.8,sign*20,-4,sign*11,8);
                    line(wall,0xaf7448,.8,sign*20,-5,sign*11,7);
                }
            }
            wall.dispose();
        }
        gabledRoof(body,p,25,11,-23,34,owner.paint(shade(COTTAGE_TILE,13)),2);
        body.dispose();
    }

    private static final int TOOL_EAVE=-13, TOOL_PITCH=18;

    static double toolRoofHeight(double u) {
        var r=HallRooms.TOOL_BAY;
        double over=r.halfU()+2;
        return TOOL_EAVE-TOOL_PITCH*(u-r.u()+over)/(2*over);
    }

    private static void toolRoof(Graphics2D g,Projection p,TeamLivery owner) {
        var r=HallRooms.TOOL_BAY;
        var ridge=hallPart(g,p,r.maxU()+2,r.v());
        roofSlope(ridge,p.next().next().next(),2*r.halfU()+4,r.halfV()+2,
                TOOL_EAVE,TOOL_PITCH,owner.paint(shade(COTTAGE_TILE,-7)),2);
        // Flat flashing rises up against the vestibule instead of leaving
        // an opening at the high edge. It is carried on the actual roof.
        var seam=p.next();
        var flashing=seam.face(ridge,0);
        if (seam.cos>0) line(flashing,0x646371,2.1,-r.halfV(),TOOL_EAVE-TOOL_PITCH,
                r.halfV(),TOOL_EAVE-TOOL_PITCH);
        flashing.dispose();
        ridge.dispose();
    }

    private static void toolBay(Graphics2D g,Projection p,int damage,TeamLivery owner) {
        var r=HallRooms.TOOL_BAY;
        var body=hallPart(g,p,r.u(),r.v());
        var side=p;
        for(int i=0;i<4;i++,side=side.next()) {
            if(side.cos<=.001) continue;
            var facade=HallRooms.Facade.at(i);
            boolean end=i%2==0;
            int half=end?r.halfU():r.halfV();
            var wall=side.face(body,end?r.halfV():r.halfU());
            double left=toolRoofHeight(end ? r.u()+facade.dv*(-half):r.u()+facade.du*r.halfU());
            double right=toolRoofHeight(end ? r.u()+facade.dv*half:r.u()+facade.du*r.halfU());
            var outline=new java.awt.geom.Path2D.Double();
            outline.moveTo(-half,41);outline.lineTo(-half,left);
            outline.lineTo(half,right);outline.lineTo(half,41);outline.closePath();
            wall.clip(outline);
            // Narrow vertical siding, its own stone footing and full-height door.
            box(wall,0x7d573c,-half,-33,2*half,74);
            for (int u=-half+2;u<half;u+=4) {
                box(wall,shade(0x9a6b45,Math.floorMod(u,5)*2),u,-33,3,65);
                line(wall,0x644631,.7,u,-33,u,32);
            }
            blocks(wall,-half,32,2*half,9,6,0x847361);
            box(wall,0x61422f,-half,27,2*half,5);
            for(int x:new int[]{-half+1,half-4}) {
                box(wall,0x553b2d,x,-33,3,65);
                line(wall,0xb08457,.9,x+1,-33,x+1,31);
            }
            if(facade==HallRooms.Facade.FRONT) {
                int sill=HallRooms.TOOL_THRESHOLD;
                box(wall,0x392c27,-10,-4,20,sill+5);
                box(wall,0x2d2524,-8,-2,16,sill+2);
                if(damage<3) {
                    for(int u=-7;u<8;u+=3) box(wall,shade(0x8c6140,u),u,0,2.7,sill-1);
                    line(wall,0x513b2c,2,-7,26,7,2);
                    line(wall,0xa27b51,.85,-7,25,7,1);
                    for(int z:new int[]{5,23}) box(wall,0x56515a,-8,z,4,1.8);
                    box(wall,BRASS,5,15,2,2);
                }
            }
            wall.dispose();
        }
        body.dispose();
    }

    private static void pantryLantern(Graphics2D g, int x, int y, int tick) {
        light(g,0x55ffb352,x,y,12+(int)Math.round(Math.sin(wind(tick))));
        line(g,0x553b31,1.8,x,y-9,x,y-5);
        box(g,INK,x-2.8,y-5.3,5.6,8.5);
        box(g,0xffc478,x-1.6,y-3.8,3.2,5.7);
        line(g,0x784c35,.7,x,y-4,x,y+2);
        line(g,BRASS,1.1,x-3.2,y+3,x+3.2,y+3);
    }

    private static final int PANTRY_EAVE=-12, PANTRY_PITCH=26;

    private static void transverseChamber(Graphics2D g, Projection p, int tick, int damage, TeamLivery owner) {
        var room=HallRooms.PANTRY;
        var body=hallPart(g,p,room.u(),room.v());
        // The ridge turns across the main hall: the store room has its own pitch.
        var orient=p.next();
        var side=orient;
        int eave=PANTRY_EAVE, pitch=PANTRY_PITCH, span=room.halfV()+2;
        for (int i=0; i<4; i++, side=side.next()) {
            var face=HallRooms.Facade.at(i+1);
            if (face==HallRooms.Facade.WEST || side.cos<=.001) continue;
            boolean end=face==HallRooms.Facade.EAST, serviceDoor=face==HallRooms.Facade.FRONT;
            int half=end ? room.halfV():room.halfU();
            var wall=side.face(body,end ? room.halfU():room.halfV());
            steppedWall(wall,half,eave,HallRooms.windows(room,face),damage,true,owner);
            if (end) steppedGable(wall,half,eave,pitch,owner,false);
            if (serviceDoor && damage>=2) {
                // A section beside the door gives way, but the entry frame
                // and stone step remain readable until the final collapse.
                int w=damage==3?15:10;
                int y=damage==3?-8:1;
                poly(wall,0x56352c,-15-w*.55,y+4,-13,y,-7,y+6,-10,y+16,
                        -15,y+24,-15-w*.55,y+20);
                poly(wall,0x302427,-15-w*.45,y+7,-13,y+3,-9,y+8,-12,y+16,
                        -15,y+21,-15-w*.45,y+16);
                line(wall,0xb47f53,1.8,-15-w*.55,y+4,-13,y);
                if(damage==3) line(wall,0x845d43,2.4,-20,y+19,-14,y+3);
            }
            if (serviceDoor) {
                box(wall,0x322622,-8.5,9,17,28);
                for (int u=-7;u<7;u+=3) box(wall,shade(0x92613c,u),u,11,2.5,24);
                line(wall,0x5c4232,2,-6,16,6,16);
                line(wall,0x5c4232,2,-6,30,6,30);
                diamond(wall,BRASS,4,25,1.6);
                if (damage<3) pantryLantern(wall,10,6,tick);
            }
            wall.dispose();
        }
        gabledRoof(body,orient,span,room.halfU()+2,eave,pitch,
                owner.paint(shade(COTTAGE_TILE,-9)),2);
        body.dispose();
        pantryFlash(g,p,damage,owner);
    }

    private static final int FLUE_U=HallRooms.PANTRY.u()+1, FLUE_V=HallRooms.PANTRY.v()-6;
    private static final int FLUE_HALF_U=6, FLUE_HALF_V=5;
    private static final int FLUE_CAP=(int)pantryRoofHeight(FLUE_V)-46;
    private static final int FLUE_BASE=(int)Math.ceil(pantryRoofHeight(FLUE_V-FLUE_HALF_V));

    private static double pantryRoofHeight(double v) {
        var room=HallRooms.PANTRY;
        return PANTRY_EAVE-PANTRY_PITCH+PANTRY_PITCH*Math.abs(v-room.v())/(room.halfV()+2.);
    }

    private static void pantryFlash(Graphics2D g,Projection p,int damage,TeamLivery owner) {
        if(damage>=3) return;
        var flash=hallPart(g,p,FLUE_U,FLUE_V);
        // Just the narrow metal lip on the roof plane. It stays downhill
        // of the ridge instead of crossing it as a dark outlined rectangle.
        double u=FLUE_HALF_U+.8,v=FLUE_HALF_V+.7;
        double low=pantryRoofHeight(FLUE_V-v)-.12, high=pantryRoofHeight(FLUE_V+v)-.12;
        poly(flash,owner.paint(0x49627c),
                p.exactX(-u,-v),p.exactDepth(-u,-v)*HALL_PITCH+low,
                p.exactX(u,-v),p.exactDepth(u,-v)*HALL_PITCH+low,
                p.exactX(u,v),p.exactDepth(u,v)*HALL_PITCH+high,
                p.exactX(-u,v),p.exactDepth(-u,v)*HALL_PITCH+high);
        flash.dispose();
    }

    private static void pantryStack(Graphics2D g,Projection p,int tick) {
        var flue=hallPart(g,p,FLUE_U,FLUE_V);
        var facing=p;
        for(int i=0;i<4;i++,facing=facing.next()) {
            if(facing.cos<.001) continue;
            boolean across=i%2==0;
            int width=across?FLUE_HALF_U:FLUE_HALF_V;
            int offset=across?FLUE_HALF_V:FLUE_HALF_U;
            var wall=facing.face(flue,offset);
            // Cut the brick end on the same roof plane as the tile courses.
            // Front/rear have a level foot; on the long sides it follows the pitch.
            var facade=HallRooms.Facade.at(i);
            double leftV=FLUE_V+facade.dv*offset+facade.du*width;
            double rightV=FLUE_V+facade.dv*offset-facade.du*width;
            var joint=new java.awt.geom.Path2D.Double();
            joint.moveTo(-width,FLUE_CAP);
            joint.lineTo(width,FLUE_CAP);
            joint.lineTo(width,pantryRoofHeight(rightV)+.20);
            joint.lineTo(-width,pantryRoofHeight(leftV)+.20);
            joint.closePath();
            wall.clip(joint);
            blocks(wall,-width,FLUE_CAP,2*width,FLUE_BASE-FLUE_CAP+1,7,
                    shade(0x895b48,across?4:-14));
            wall.dispose();
        }
        cottageFlueHead(flue,p,FLUE_CAP,tick);
        flue.dispose();
    }

    private static void pantrySmoke(Graphics2D g,Projection p,int tick) {
        var flue=hallPart(g,p,FLUE_U,FLUE_V);
        int cap=FLUE_CAP;
        for (int i=0;i<4;i++) {
            double k=Math.floorMod(idleFrame(tick)+i*4,Animation.POSES)/(double)Animation.POSES;
            double radius=1.5+7*k;
            oval(flue,((int)(76-63*k)<<24)|0xd7bd9e,k*k*20,cap-8-44*k,radius,radius*.9);
        }
        flue.dispose();
    }

    private static void towerTimber(Graphics2D g,BellPoint a,BellPoint b,double width) {
        line(g,0x382a26,width+1.6,a.x,a.y,b.x,b.y);
        line(g,0x93633f,width,a.x,a.y,b.x,b.y);
        line(g,0xcb9962,1.05,a.x,a.y-1,b.x,b.y-1);
    }

    private static void yardBrokenBelfryRoof(Graphics2D g,Projection p,int eave,TeamLivery owner) {
        double seat=eave+2; // The real top of the four uprights in bellFrame.
        var leftBack=point(p,0,-17,-17,seat);
        var rightBack=point(p,0,17,-17,seat);
        var leftFront=point(p,0,-17,17,seat);
        var rightFront=point(p,0,17,17,seat);
        for (var edge:new BellPoint[][]{{leftBack,rightBack},{leftBack,leftFront},
                {rightBack,rightFront},{leftFront,rightFront}})
            towerTimber(g,edge[0],edge[1],3.2);
        // Keep only rafters that are still bolted to a corner or the tie beam.
        var highBack=point(p,0,0,-17,eave-16);
        towerTimber(g,leftBack,highBack,3.8);
        towerTimber(g,rightBack,highBack,3.8);
        var brokenFront=point(p,0,9,17,eave-6);
        towerTimber(g,rightFront,brokenFront,3.4);
        line(g,0xd3a676,1.8,brokenFront.x,brokenFront.y,brokenFront.x+1.2,brokenFront.y-2.1);
        // One remnant of blue roofing is nailed directly to the surviving
        // right eave. Its jagged high edge is not a floating fragment.
        int tile=owner.paint(shade(COTTAGE_TILE,-20));
        var last=point(p,0,17,9,seat);
        var d=point(p,0,8,7,eave-7);
        var e=point(p,0,6,-5,eave-9);
        var f=point(p,0,3,-11,eave-13);
        poly(g,tile,rightBack.x,rightBack.y,last.x,last.y,d.x,d.y,e.x,e.y,f.x,f.y,highBack.x,highBack.y);
        for (int u:new int[]{11,6}) {
            var a=point(p,0,u,-17,eave-(17-u)*.88);
            var b=point(p,0,u,u>6?8:-5,eave-(17-u)*.88);
            line(g,shade(tile,26),1.25,a.x,a.y,b.x,b.y);
        }
        towerTimber(g,rightBack,last,2.1);
        line(g,0xa78156,1.4,d.x,d.y,e.x,e.y);
        line(g,0xb98d5d,1.05,e.x,e.y,f.x,f.y);
    }

    private static void groundedBellStair(Graphics2D g, Projection p, int age, int tick,
                                         int damage, TeamLivery owner) {
        var room=HallRooms.STAIRS;
        var tower=hallPart(g,p,room.u(),room.v());
        int deck=-83;
        solidBox(tower,p,room.halfU()+1,room.halfV()+1,22,41,0x847564);
        var side=p;
        for (int face=0;face<4;face++,side=side.next()) {
            if (side.cos<=.001) continue;
            // Keep the entire upper shaft enclosed on all four sides. The hall
            // hides the shared lower wall rather than deleting the face.
            int half=face%2==0 ? room.halfU():room.halfV();
            var boards=side.face(tower,face%2==0 ? room.halfV():room.halfU());
            box(boards,0x77583e,-half,deck,2*half,22-deck);
            for (int x=-half+1;x<half;x+=5) {
                line(boards,0xa17a50,1.1,x,deck,x,22);
            }
            for (int z : new int[]{-80,-50,-18,18}) {
                box(boards,0x4f3930,-half,z,2*half,5);
                line(boards,0xba8a57,1.1,-half,z,half,z);
            }
            for (int sign : new int[]{-1,1}) {
                box(boards,0x573d30,sign*(half-2)-2,deck,4,22-deck);
                line(boards,0xb88955,1.15,sign*(half-2)-1,deck,sign*(half-2)-1,22);
            }
            for (int z : new int[]{-49,-15}) {
                line(boards,0x5e4433,4,-half+2,z+32,half-2,z+4);
                line(boards,0xa4774b,1,-half+2,z+31,half-2,z+3);
            }
            box(boards,0x4a362c,-3,-70,6,12);
            if (damage<3) box(boards,0xaf8055,-1.7,-68,3.4,8);
            // The low slit would open straight onto the hall or the lean-to.
            var facade=HallRooms.Facade.at(face);
            if (facade==HallRooms.Facade.WEST || facade==HallRooms.Facade.REAR) {
                box(boards,0x4a362c,-3,-40,6,12);
                if (damage<3) box(boards,0xc99458,-1.7,-38,3.4,8);
            }
            boards.dispose();
        }
        bellFrame(tower,p,17,deck-4,age,true,true);
        if (damage==3) yardBrokenBelfryRoof(tower,p,deck-47,owner);
        else {
            towerRoof(tower,p,24,deck-47,24,owner.paint(COTTAGE_TILE),false);
            cottageEaveOutline(tower,p,24,deck-47);
            line(tower,BEAM,2.4,0,deck-71,0,deck-107);
            pennant(tower,p.next().next(),0,deck-109,tick,owner);
        }
        tower.dispose();
    }

    private static void workshopRoot(Graphics2D g, Projection p, int damage, TeamLivery owner) {
        var room=HallRooms.WORK;
        var body=hallPart(g,p,-45,room.v());
        var orient=p.next().next().next();
        var front=orient.face(body,9);
        if (orient.cos>0) steppedWall(front,room.halfV(),-28,new int[0],damage,false,owner);
        front.dispose();
        for (int sign : new int[]{-1,1}) {
            var side=sign>0 ? p : p.next().next();
            if (side.cos<=0) continue;
            var wall=side.face(body,room.halfV());
            steppedWall(wall,9,-28,new int[0],damage,false,owner);
            wall.dispose();
        }
        body.dispose();

    }

    private static void yardCanopy(Graphics2D g,Projection p,TeamLivery owner,int damage) {
        var room=HallRooms.WORK;
        // The front bays lose their roof first; keep the last attached
        // courses over the rear workbench instead of shrinking the artwork.
        int lost=damage==3?8:damage==2?4:0;
        var roof=hallPart(g,p,HallYard.ROOF_INNER,room.v()-lost);
        roofSlope(roof,p.next().next().next(),HallYard.ROOF_INNER-room.minU(),room.halfV()-lost,-10,29,
                owner.paint(shade(COTTAGE_TILE,damage>=2?-8:0)),1);
        roof.dispose();
    }

    // T1's door sits inside an actual timber recess. Every member uses the
    // hall's local u/v axes, including the step and the two roof slopes.
    private static void tierOneEntrance(Graphics2D g, Projection p, int phase, int tick, int damage, TeamLivery livery) {
        // The door leaves are on the front plane; the canopy, jambs and step
        // are solid parts of the building and must survive the side-on view.
        if (p.cos > .001) {
            var back = p.face(g, 47);
            box(back, 0x251d20, -17, 12, 34, 30);
            box(back, 0x17151c, -15, 14, 30, 26);
            back.dispose();
            double opening = phase < 0 ? .045 : phase == 1 || phase == 2 ? 1.02 : .43;
            for (int hinge : p.sin>=0 ? new int[]{1,-1} : new int[]{-1,1}) {
                t1DoorLeaf(g,p,hinge,opening);
            }
        }
        var step = (Graphics2D)g.create();
        step.translate(p.exactX(0,62), p.exactDepth(0,62)*HALL_PITCH);
        solidBox(step,p,21,5,39,43,0x897566);
        var upper = (Graphics2D)g.create();
        upper.translate(p.exactX(0,56), p.exactDepth(0,56)*HALL_PITCH);
        solidBox(upper,p,19,4,36,41,0xa48b70);
        upper.dispose();
        step.dispose();
        for (int side : p.sin>=0 ? new int[]{1,-1} : new int[]{-1,1}) {
            int u=side*18;
            var jamb = (Graphics2D)g.create();
            jamb.translate(p.exactX(u,54), p.exactDepth(u,54)*HALL_PITCH);
            solidBox(jamb,p,4,8,10,39,0x926244);
            jamb.dispose();
            if (p.cos>0) {
                var torchFace=p.face(g,62);
                torchFace.setComposite(java.awt.AlphaComposite.SrcOver.derive((float)Math.min(1,p.cos*8)));
                torch(torchFace,u+side*4,30,tick,.66);
                torchFace.dispose();
            }
        }
        var porch = (Graphics2D)g.create();
        porch.translate(p.exactX(0,55), p.exactDepth(0,55)*HALL_PITCH);
        solidBox(porch,p,23,8,7,12,0x72452c);
        if (damage<3) gabledRoof(porch,p,24,9,7,13,livery.paint(TILE_BLUE),3);
        porch.dispose();
        if (p.cos > .001) {
            var trim = p.face(g,64);
            diamond(trim,0x39263a,0,3,7);
            diamond(trim,BRASS,0,3,4);
            trim.dispose();
        }
    }

    private static void t1DoorLeaf(Graphics2D g, Projection p, int hinge, double opening) {
        double u=hinge*15, v=48;
        double du=-hinge*14.75*Math.cos(opening), dv=14.75*Math.sin(opening);
        double x0=groundX(p,u,v), x1=groundX(p,u+du,v+dv);
        double y0=(p.cos*v-p.sin*u)*HALL_PITCH, y1=(p.cos*(v+dv)-p.sin*(u+du))*HALL_PITCH;
        poly(g,0x251920,x0,y0+12,x1,y1+12,x1,y1+38,x0,y0+38);
        poly(g,0x8d5739,mix(x0,x1,.07),mix(y0,y1,.07)+13,mix(x0,x1,.93),mix(y0,y1,.93)+13,
                mix(x0,x1,.93),mix(y0,y1,.93)+36,mix(x0,x1,.07),mix(y0,y1,.07)+36);
        for (int slat=1;slat<4;slat++) {
            double t=slat/4.;
            line(g,0x58372c,1.4,mix(x0,x1,t),mix(y0,y1,t)+13,mix(x0,x1,t),mix(y0,y1,t)+36);
        }
        for (int band : new int[]{19,31}) {
            line(g,0x4c3b3a,2.2,x0,y0+band,x1,y1+band);
            line(g,0xaa8764,.8,x0,y0+band-.65,x1,y1+band-.65);
        }
        diamond(g,BRASS,mix(x0,x1,.82),mix(y0,y1,.82)+26,1.8);
    }

    private static int breach(int face) {
        return face == 0 ? 46 : face == 1 ? 18 : -18;
    }

    private static int doorOpening(int phase) {
        return phase<0 ? 1:phase==1 || phase==2 ? 13:6;
    }

    private static void fenceSection(Graphics2D g, Projection p, int face, int damage, boolean workshop) {
        // The two adjacent runs finish at the boundary of one shared corner
        // post. Subdivide each intact run over its full length, not an
        // asymmetric integer loop that stops short of the far corner.
        int gap=breach(face), radius=damage>=2 ? 16:0;
        if (face==0) {
            fenceRun(g,p,-67,-30);
            if (radius==0) fenceRun(g,p,30,67);
            else {
                fenceRun(g,p,30,Math.max(30,gap-radius));
                fenceRun(g,p,gap+radius,67);
            }
            for (int u:new int[]{-30,30}) {
                double x=p.exactX(u,PALISADE_GATE_V);
                double y=p.exactDepth(u,PALISADE_GATE_V)*HALL_PITCH;
                line(g,INK,9,x,y+17,x,y+44);
                line(g,EDGE,5,x,y+17,x,y+42);
                diamond(g,BRASS,x,y+16,3);
            }
        } else if (workshop && face == 3) {
            // On this side the hall's solid work bay closes the palisade.
            fenceRun(g, p, -67, -19);
            fenceRun(g, p, 17, 67);
        } else if (radius==0) fenceRun(g,p,-67,67);
        else {
            fenceRun(g,p,-67,gap-radius);
            fenceRun(g,p,gap+radius,67);
        }
    }

    private static void fenceRun(Graphics2D g, Projection p, int a, int b) {
        fenceRun(g,p,a,b,PALISADE_GATE_V);
    }

    private static void fenceRun(Graphics2D g, Projection p, int a, int b, int edge) {
        if (b<=a) return;
        // A continuous foundation of timber behind the boards also fills
        // fractional coverage between neighboring anti-aliased faces.
        for (int sideSign:new int[]{-1,1}) {
            Projection side=sideSign>0 ? p:p.next().next();
            if (side.cos<=0) continue;
            var back=side.face(g,sideSign*edge+3);
            int rail=edge==HallRooms.PALISADE ? 29:23;
            box(back,0x75402d,sideSign>0 ? a:-b,rail,b-a,43-rail);
            back.dispose();
        }
        int count=(int)Math.ceil((b-a)/9.);
        double width=(b-a)/(double)count;
        for (int n=0;n<count;n++) {
            int index=p.sin<=0 ? n:count-1-n;
            fencePicket(g,p,a+(index+.5)*width,edge,width/2,4,edge==HallRooms.PALISADE ? 23:17);
        }
    }

    private static void expandedFence(Graphics2D g, Projection p, int face, int damage) {
        int edge=HallRooms.PALISADE, half=HallRooms.GATE_HALF;
        if (face==0) {
            fenceRun(g,p,-edge+4,-half,edge);
            fenceRun(g,p,half,edge-4,edge);
            for (int u:new int[]{-half,half}) fencePicket(g,p,u,edge,4,4,12);
        } else if (damage<2) fenceRun(g,p,-edge+4,edge-4,edge);
        else {
            int hole=breach(face);
            fenceRun(g,p,-edge+4,hole-10,edge);
            fenceRun(g,p,hole+10,edge-4,edge);
        }
    }

    private static void fencePicket(Graphics2D g, Projection p, double u, double v,
                                    double halfU, double halfV, int tip) {
        var local=(Graphics2D)g.create();
        local.translate(p.exactX(u,v),p.exactDepth(u,v)*HALL_PITCH);
        Projection side=p;
        for (int i=0;i<4;i++,side=side.next()) {
            if (side.cos<=0) continue;
            double width=i%2==0 ? halfU:halfV, distance=i%2==0 ? halfV:halfU;
            var face=side.face(local,distance);
            int shoulder=tip>17 ? tip+5:23;
            poly(face,i%2==0 ? 0x9d5736:0x75402d,
                    -width,43,-width,shoulder,0,tip,width,shoulder,width,43);
            line(face,0xbd8457,.9,-width+1,shoulder+1,-width+1,41);
            face.dispose();
        }
        local.dispose();
    }

    private static void wallPrism(Graphics2D g, Projection p, int a, int b, int v,
                                  int thickness, int top, int base, int material) {
        if (b-a<2 || base<=top) return;
        var block=(Graphics2D)g.create();
        int center=(a+b)/2;
        block.translate(p.x(center,v),p.depth(center,v)*.46);
        solidBox(block,p,(b-a+1)/2,thickness,top,base,material);
        block.dispose();
    }

    private static void wallRun(Graphics2D g, Projection p, int left, int right, int gap, int gapRadius,
                                int thickness, int top, int bottom, int material) {
        if (gapRadius==0) wallPrism(g,p,left,right,68,thickness,top,bottom,material);
        else {
            wallPrism(g,p,left,Math.min(right,gap-gapRadius),68,thickness,top,bottom,material);
            wallPrism(g,p,Math.max(left,gap+gapRadius),right,68,thickness,top,bottom,material);
        }
    }

    private static final int ANNEX_U=94, ANNEX_V=-40, ANNEX_HALF=21;
    private static final int ANNEX_ROOF_HALF=25;
    private static final int T2_HALL_HALF=61;

    static boolean annexClearOfHallRoof() {
        int westEave=ANNEX_U-ANNEX_ROOF_HALF;
        int widestHallRoof=Math.max(T2_HALL_HALF,AISLE_OUTER+1);
        // The entire shaft must also sit inside the paving.
        return westEave-widestHallRoof>=4 && ANNEX_U+ANNEX_HALF<118;
    }

    static boolean t2AnnexJoint(int face, int start, int end) {
        // On the east boundary, the wall's local u points opposite the hall's v.
        return face==1 && start< -ANNEX_V+ANNEX_HALF && end> -ANNEX_V-ANNEX_HALF;
    }

    private static void stoneBoundary(Graphics2D g, Projection p, int face, int level,
                                      double built, double fort, int damage) {
        // End both runs inside the stone shaft rather than drawing a second
        // narrow corner pier through the belfry's foundations.
        int left=level==2 && face==3 ? -49:-73;
        int end=level==2 && face==2 ? 52:73;
        int right=Math.min(end,-73+(int)(146*built));
        if (right<-71) return;
        int gap=breach(face);
        int broken=damage>=2 ? 10+4*damage:0;
        if (fort>.06) {
            int height=Math.clamp((int)((fort-.06)*163),0,81);
            if (face==0 && broken>0) {
                // Both the gateway and the damage gap remain open on the deep wall.
                wallRun(g,p,-71,-22,gap,broken,5,41-height,41,0xa28e80);
                wallRun(g,p,22,71,gap,broken,5,41-height,41,0xa28e80);
            } else wallRun(g,p,-71,71,face==0 ? 0:gap,face==0 ? 22:broken,5,41-height,41,0xa28e80);
        }
        // This walkable-looking crown is an opaque 3D sill; it has inside and outside faces.
        if (level==2 && t2AnnexJoint(face,left,right)) {
            wallRun(g,p,left,Math.min(right,-ANNEX_V-ANNEX_HALF),gap,broken,6,-43,-23,0xa18b77);
            wallRun(g,p,Math.max(left,-ANNEX_V+ANNEX_HALF),right,gap,broken,6,-43,-23,0xa18b77);
        } else wallRun(g,p,left,right,gap,broken,6,-43,-23,0xa18b77);
        for (int u : new int[]{-65,65}) {
            if (u-7<left || u+7>right ||
                    level==2 && t2AnnexJoint(face,u-7,u+7) ||
                    broken>0 && Math.abs(gap-u)<broken+5) continue;
            int rise=(int)(70*built);
            wallPrism(g,p,u-7,u+7,68,6,40-rise,40,0x806758);
        }
        var teeth=new java.util.ArrayList<Integer>();
        for (int u=-66;u+5<=right;u+=18) {
            if (u-5<left || level==2 && t2AnnexJoint(face,u-5,u+5) ||
                    broken>0 && Math.abs(gap-u)<broken+4) continue;
            teeth.add(u);
        }
        teeth.sort(java.util.Comparator.comparingInt(u->p.depth(u,68)));
        for (int u:teeth) {
            // Merlons have real depth, not the thin edge of a one-sided rectangle.
            wallPrism(g,p,u-5,u+5,68,5,-56,-39,0xbba684);
        }
    }

    private static final int T2_CANOPY_HALF=32;
    private static final int T2_CANOPY_BACK=74, T2_CANOPY_FRONT=91;

    private static double mix(double a, double b, double t) {
        return a+(b-a)*t;
    }

    private static void t2EntranceRoof(Graphics2D g, Projection p) {
        // The lean-to starts at the outer face of the front crown (v=68 +/- 6).
        // One footprint for the flashing, tiles and eave; nothing extends into the wall.
        final int y0=-26, y1=-15;
        double x0=groundX(p,-T2_CANOPY_HALF,T2_CANOPY_BACK);
        double x1=groundX(p,T2_CANOPY_HALF,T2_CANOPY_BACK);
        double x2=groundX(p,T2_CANOPY_HALF,T2_CANOPY_FRONT);
        double x3=groundX(p,-T2_CANOPY_HALF,T2_CANOPY_FRONT);
        double b0=y0+(p.cos*T2_CANOPY_BACK+p.sin*T2_CANOPY_HALF)*HALL_PITCH;
        double b1=y0+(p.cos*T2_CANOPY_BACK-p.sin*T2_CANOPY_HALF)*HALL_PITCH;
        double b2=y1+(p.cos*T2_CANOPY_FRONT-p.sin*T2_CANOPY_HALF)*HALL_PITCH;
        double b3=y1+(p.cos*T2_CANOPY_FRONT+p.sin*T2_CANOPY_HALF)*HALL_PITCH;
        double cross=(x1-x0)*(b3-b0)-(b1-b0)*(x3-x0);
        if (cross<0) {
            poly(g,0x594034,x0,b0+3,x1,b1+3,x2,b2+3,x3,b3+3);
        } else {
            poly(g,TILE_BLUE,x0,b0,x1,b1,x2,b2,x3,b3);
            for (int row=0; row<3; row++) {
                double t=row/3., end=(row+1)/3.;
                double lx=mix(x0,x3,t), ly=mix(b0,b3,t);
                double rx=mix(x1,x2,t), ry=mix(b1,b2,t);
                line(g,0x5478a1,1.3,lx,ly,rx,ry);
                for (int tile=1; tile<6; tile++) {
                    double u=(tile+(row%2)*.48)/6;
                    line(g,0x25466e,1,mix(lx,rx,u),mix(ly,ry,u),
                            mix(mix(x0,x3,end),mix(x1,x2,end),u),
                            mix(mix(b0,b3,end),mix(b1,b2,end),u));
                }
            }
        }
        if (p.cos>0) roofEdge(g,x3,b3,x2,b2,3,0x66442f);
        if (p.sin>0) roofEdge(g,x0,b0,x3,b3,3,0x66442f);
        if (p.sin<0) roofEdge(g,x1,b1,x2,b2,3,0x66442f);
    }

    private static void tierTwoGate(Graphics2D g, Projection p, int phase, int tick, int damage) {
        var gate=(Graphics2D)g.create();
        gate.translate(p.sin*STONE_GATE_ORIGIN_V,p.cos*STONE_GATE_ORIGIN_V*HALL_PITCH);
        int eave=-22;
        for (int u:new int[]{-24,24}) {
            var pier=(Graphics2D)gate.create();
            pier.translate(p.x(u,8),p.depth(u,8)*HALL_PITCH);
            solidBox(pier,p,7,4,-18,GROUND_Y,0xa68a75);
            pier.dispose();
        }
        if (p.cos>.001) {
            var front=p.face(gate,STONE_GATE_FRONT);
            int open=doorOpening(phase);
            oval(front,INK,0,9,21,21);
            box(front,INK,-21,8,42,34);
            for (int side:new int[]{-1,1}) {
                for (int j=open;j<21;j+=5)
                    box(front,shade(0x773f31,j),side*j-2,5,4,36);
                box(front,BRASS,side<0 ? -20:open,30,20-open,3);
                torch(front,side*27,31,tick,.78);
            }
            front.dispose();
        }
        if (damage==3) roofDamage(gate,p,eave,29);
        gate.dispose();
        if (damage<3) t2EntranceRoof(g,p);
    }

    private static void perimeterFace(Graphics2D g, Projection p, int face, int level, int phase, int tick,
                                      double built, double fort, int damage, boolean workshop) {
        if (level==1) fenceSection(g,p,face,damage,workshop);
        stoneBoundary(g,p,face,level,built,fort,damage);
        if (p.cos<.001) return;
        var f=p.face(g,KEEP_GATE_V);
        var intact=f.getClip();
        int gap=breach(face);
        if (damage >= 2 && level>1) {
            int r=damage==2 ? 13:23;
            int bottom=damage==2 ? 12:34;
            var wall=new java.awt.geom.Area(new java.awt.Rectangle(-90,-80,180,140));
            var hole=new java.awt.Polygon(
                    new int[]{gap-r,gap+r,gap+r,gap+r-7,gap+r-7,gap-5,gap-5,gap-r+4,gap-r+4,gap-r},
                    new int[]{-65,-65,-30,-30,bottom,bottom,bottom-9,bottom-9,-18,-18},10);
            wall.subtract(new java.awt.geom.Area(hole));
            f.clip(wall);
        }
        if (fort>.4) {
            for (int i=-48;i<=48;i+=24) {
                if (face==0 && Math.abs(i)<=24) continue;
                box(f,INK,i-3,-22,6,18);
                box(f,BRASS,i-1,-18,2,12);
            }
        }
        f.setClip(intact);
        if (damage > 0) BuildingDamage.rubble(f,gap,46,damage,.95);
        if (damage >= 2) {
            for (int i=-2; i<=2; i++)
                blocks(f,gap+9*i,33+Math.abs(i)*2,10,7,6,level == 1 ? BEAM : 0x947f6d);
            line(f,INK,6,gap-8,39,gap+13,29);
            line(f,EDGE,3,gap-8,38,gap+13,28);
            BuildingDamage.hearth(f,gap,31,idleFrame(tick)+face*5+4,damage,.85);
        }
        if (face == 0 && level==3) {
            int open=doorOpening(phase);
            entrance(f,0,40,open,tick);
            if (fort>.25) gatehouse(f,0,40,open,tick,Math.min(1,(fort-.25)*1.6));
        }
        f.dispose();
    }

    private static double cottageRoofHeight(double u, boolean stepped) {
        if (stepped) return REBUILT_EAVE-REBUILT_PITCH*(1-Math.min(1,Math.abs(u)/REBUILT_SPAN));
        // The T1 ridge runs along v; its eaves use hall()'s 55 + 5 span.
        return -24-44*(1-Math.min(1,Math.abs(u)/60.));
    }

    private record RoofVertex(double x,double y,double depth) {}

    /** Local depth clip for the load-bearing stair box. */
    private static final class CottageRoofClip {
        private final Projection view;
        private final java.util.List<RoofVertex[]> faces=new java.util.ArrayList<>(8);

        CottageRoofClip(Projection view, boolean stepped) {
            this.view=view;
            int span=stepped ? REBUILT_SPAN : 60;
            int back=stepped ? REBUILT_CENTER-REBUILT_LENGTH : -51;
            int front=stepped ? REBUILT_CENTER+REBUILT_LENGTH : 51;
            int eave=stepped ? REBUILT_EAVE : -24;
            int peak=-68;
            for (int u:new int[]{-span,span}) {
                faces.add(new RoofVertex[]{vertex(0,back,peak),vertex(u,back,eave),
                        vertex(u,front,eave),vertex(0,front,peak)});
                // Include the vertical rake board and the four-unit fascia.
                for (int v:new int[]{back,front})
                    faces.add(new RoofVertex[]{vertex(0,v,peak),vertex(u,v,eave),
                            vertex(u,v,eave+4),vertex(0,v,peak+4)});
                faces.add(new RoofVertex[]{vertex(u,back,eave),vertex(u,front,eave),
                        vertex(u,front,eave+4),vertex(u,back,eave+4)});
            }
        }

        RoofVertex vertex(double u,double v,double h) {
            var depth=view.exactDepth(u,v);
            return new RoofVertex(view.exactX(u,v),h+HALL_PITCH*depth,depth);
        }

        private double ahead(RoofVertex roof,boolean constantU,double coordinate) {
            double atU=view.cos*roof.x-view.sin*roof.depth;
            double atV=view.sin*roof.x+view.cos*roof.depth;
            // Substitute the fixed world coordinate of the hardware face
            // to get its depth along the same screen ray as this roof vertex.
            double lead=constantU ? (coordinate-atU)/view.sin : (atV-coordinate)/view.cos;
            return lead-.04; // The true contact edge remains on the timber.
        }

        void against(Graphics2D g,java.awt.Shape face,boolean constantU,double coordinate) {
            double axis=constantU ? view.sin:view.cos;
            if (Math.abs(axis)<1e-8) return;
            var visible=new java.awt.geom.Area(face);
            var extent=visible.getBounds2D();
            for (var roof:faces) {
                var inFront=new java.awt.geom.Path2D.Double();
                int count=0;
                for (int i=0;i<roof.length;i++) {
                    var a=roof[i]; var b=roof[(i+1)%roof.length];
                    double da=ahead(a,constantU,coordinate), db=ahead(b,constantU,coordinate);
                    if (da>=0) {
                        if (count++==0) inFront.moveTo(a.x,a.y); else inFront.lineTo(a.x,a.y);
                    }
                    if ((da>=0)!=(db>=0)) {
                        double t=da/(da-db);
                        double x=mix(a.x,b.x,t), y=mix(a.y,b.y,t);
                        if (count++==0) inFront.moveTo(x,y); else inFront.lineTo(x,y);
                    }
                }
                if (count>=3) {
                    inFront.closePath();
                    if (inFront.getBounds2D().intersects(extent))
                        visible.subtract(new java.awt.geom.Area(inFront));
                }
            }
            g.clip(visible);
        }
    }

    private static void cottageStairwell(Graphics2D g, Projection p, CottageRoofClip roof, int u, int v, int half, boolean stepped) {
        // A timber curb supports the entire deck and encloses the access
        // hatch, instead of four unrelated legs descending into the tiles.
        int left=u-half+2, right=u+half-2, back=v-half+1, front=v+half;
        int[] us={left,right,right,left}, vs={back,back,front,front};
        for (int i=0; i<4; i++) {
            int j=(i+1)&3;
            double x0=p.exactX(us[i],vs[i]), x1=p.exactX(us[j],vs[j]);
            if (x0<=x1) continue;
            double d0=p.exactDepth(us[i],vs[i])*HALL_PITCH, d1=p.exactDepth(us[j],vs[j])*HALL_PITCH;
            double y0=cottageRoofHeight(us[i],stepped)+d0, y1=cottageRoofHeight(us[j],stepped)+d1;
            var wall=(Graphics2D)g.create();
            var face=new java.awt.geom.Path2D.Double();
            face.moveTo(x0,-73+d0);
            face.lineTo(x1,-73+d1);
            face.lineTo(x1,y1);
            face.lineTo(x0,y0);
            face.closePath();
            // The shaft meets the tiles flush; round stroke caps cannot
            // escape the physical face and leave lines across the roof.
            boolean constantU=us[i]==us[j];
            roof.against(wall,face,constantU,constantU ? us[i]:vs[i]);
            poly(wall,i%2==0 ? 0x895335:0x613a28,x0,-73+d0,x1,-73+d1,x1,y1,x0,y0);
            int boards=(i%2==0 ? right-left:front-back)/5;
            for (int board=1; board<boards; board++) {
                double t=board/(double)boards;
                double x=x0+(x1-x0)*t, depth=d0+(d1-d0)*t;
                double bottom=y0+(y1-y0)*t;
                line(wall,0x553623,1,x,-73+depth,x,bottom);
            }
            line(wall,0x56352a,3.8,x0,-71+d0,x1,-71+d1);
            line(wall,0xaf774c,.9,x0,-69.8+d0,x1,-69.8+d1);
            // Keep the frame within the shaft silhouette.
            // A centred wide stroke keeps half its width after face clipping.
            wall.setColor(color(INK));
            wall.setStroke(new BasicStroke(3.2f,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER));
            wall.draw(face);
            // The dark flashing belongs to the stair shaft's foot, NOT the
            // tower eave. Draw it inside the face and behind the opaque slope.
            line(wall,INK,2.7,x0,y0-.95,x1,y1-.95);
            line(wall,0xb47c50,.85,x0,y0-2.55,x1,y1-2.55);
            wall.dispose();
        }
    }

    private static void clipCottageSlope(Graphics2D g, Projection p, int u, boolean stepped) {
        // For hardware on the far half of the pitched roof, the visible near
        // slope is a genuine occluder, not something painted underneath it.
        if (p.sin*u<=0) return;
        var near=p.sin>0 ? p.next().next().next():p.next();
        int span=stepped ? REBUILT_SPAN : 60;
        int eave=stepped ? REBUILT_EAVE : -24;
        int pitch=stepped ? REBUILT_PITCH : 44;
        int length=stepped ? REBUILT_LENGTH+1 : 52;
        var plane=roofProjection(near,span,eave,pitch);
        if (stepped) {
            var at=new java.awt.geom.AffineTransform();
            at.translate(p.exactX(0, REBUILT_CENTER), p.exactDepth(0, REBUILT_CENTER)*HALL_PITCH);
            at.concatenate(plane);
            plane=at;
        }
        var roof=plane.createTransformedShape(new java.awt.geom.Rectangle2D.Double(-length,0,2*length,pitch+2));
        var visible=new java.awt.geom.Area(new java.awt.Rectangle(-ART_HALF_WIDTH,-290,2*ART_HALF_WIDTH,440));
        visible.subtract(new java.awt.geom.Area(roof));
        g.clip(visible);
    }

    private static final int COTTAGE_BELL_U=-18, COTTAGE_BELL_V=-29;
    private static final int COTTAGE_FLUE_U=30, COTTAGE_FLUE_V=12;

    private static final int COTTAGE_FLUE_LIP=6;

    private static java.awt.geom.Path2D flueQuad(Projection p,int halfU,int halfV,double y) {
        var path=new java.awt.geom.Path2D.Double();
        path.moveTo(p.exactX(-halfU,-halfV),y+p.exactDepth(-halfU,-halfV)*HALL_PITCH);
        path.lineTo(p.exactX(halfU,-halfV),y+p.exactDepth(halfU,-halfV)*HALL_PITCH);
        path.lineTo(p.exactX(halfU,halfV),y+p.exactDepth(halfU,halfV)*HALL_PITCH);
        path.lineTo(p.exactX(-halfU,halfV),y+p.exactDepth(-halfU,halfV)*HALL_PITCH);
        path.closePath();
        return path;
    }

    private static void cottageFlueHead(Graphics2D g,Projection p,int top,int tick) {
        int lip=top-COTTAGE_FLUE_LIP;
        solidBox(g,p,11,10,lip,top+2,0x684d40);

        // A stone ring, not an opaque lid. The dark well and the lower
        // inside corners are clipped to the actual opening at every heading.
        var mouth=flueQuad(p,7,6,lip);
        var ring=new java.awt.geom.Area(flueQuad(p,11,10,lip));
        ring.subtract(new java.awt.geom.Area(mouth));
        g.setColor(color(0x9c7c64));
        g.fill(ring);

        var throat=(Graphics2D)g.create();
        throat.clip(mouth);
        throat.setColor(color(0x211c22));
        throat.fill(mouth);
        var side=p;
        for (int i=0;i<4;i++,side=side.next()) {
            if (side.cos>=0) continue;
            int width=(i&1)==0 ? 7:6, depth=(i&1)==0 ? 6:7;
            double x0=side.exactX(-width,depth), x1=side.exactX(width,depth);
            double y0=lip+side.exactDepth(-width,depth)*HALL_PITCH;
            double y1=lip+side.exactDepth(width,depth)*HALL_PITCH;
            poly(throat,(i&1)==0 ? 0x49332b:0x5b4034,x0,y0,x1,y1,x1,y1+4,x0,y0+4);
            line(throat,0x2d2424,.7,x0,y0+1.6,x1,y1+1.6);
        }
        // The small haze stays in the throat; the larger puffs are drawn
        // separately so their layer doesn't switch when the camera orbits.
        if (idleFrame(tick)%4==0) oval(throat,0x368b8177,0,lip,1.8,1.05);
        throat.dispose();
        var edging=(Graphics2D)g.create();
        edging.clip(ring);
        edging.setColor(color(0xb78f70));
        edging.setStroke(new BasicStroke(1.7f,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER));
        edging.draw(flueQuad(p,11,10,lip));
        edging.setColor(color(0x583e32));
        edging.setStroke(new BasicStroke(1.25f,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER));
        edging.draw(mouth);
        edging.dispose();
    }

    private static void cottageChimney(Graphics2D g, Projection p, int tick, boolean stepped) {
        var chimney=(Graphics2D)g.create();
        clipCottageSlope(chimney,p,COTTAGE_FLUE_U,stepped);
        int u=COTTAGE_FLUE_U, v=COTTAGE_FLUE_V;
        double x=p.exactX(u,v);
        double depth=p.exactDepth(u,v)*HALL_PITCH;
        int top=(int)Math.round(cottageRoofHeight(u,stepped))-48;
        // A thin lead apron lies on the same roof plane as the tile courses.
        int[] fu={u-11,u+11,u+11,u-11}, fv={v-10,v-10,v+10,v+10};
        var apron=new double[8];
        for (int i=0; i<4; i++) {
            apron[2*i]=p.exactX(fu[i],fv[i]);
            apron[2*i+1]=cottageRoofHeight(fu[i],stepped)+p.exactDepth(fu[i],fv[i])*HALL_PITCH;
        }
        poly(chimney,0x684d45,apron);
        int[] us={u-9,u+9,u+9,u-9}, vs={v-8,v-8,v+8,v+8};
        Projection right=p.next(), rear=right.next(), left=rear.next();
        Projection[] sides={rear,right,p,left};
        for (int i=0; i<4; i++) {
            int j=(i+1)&3;
            double x0=p.exactX(us[i],vs[i]), x1=p.exactX(us[j],vs[j]);
            if (x0<=x1) continue;
            double d0=p.exactDepth(us[i],vs[i])*HALL_PITCH, d1=p.exactDepth(us[j],vs[j])*HALL_PITCH;
            double b0=cottageRoofHeight(us[i],stepped)+d0+1, b1=cottageRoofHeight(us[j],stepped)+d1+1;
            var wall=(Graphics2D)chimney.create();
            var cut=new java.awt.geom.Path2D.Double();
            cut.moveTo(x0,top+d0);
            cut.lineTo(x1,top+d1);
            cut.lineTo(x1,b1);
            cut.lineTo(x0,b0);
            cut.closePath();
            wall.clip(cut);
            wall.translate(x,depth);
            var f=sides[i].face(wall,i%2==0 ? 8:9);
            int half=i%2==0 ? 9:8;
            blocks(f,-half-1,top-1,2*half+2,61,8,i%2==0 ? 0x985e50:0x814b42);
            f.dispose();
            wall.dispose();
            // The lead flashing, like the brickwork, terminates on the roof pitch.
            line(chimney,0x603a30,2.1,x0,b0,x1,b1);
            line(chimney,0xb87850,1,x0,b0+1.5,x1,b1+1.5);
        }
        var cap=(Graphics2D)chimney.create();
        cap.translate(x,depth);
        cottageFlueHead(cap,p,top,tick);
        cap.dispose();
        chimney.dispose();
    }

    private static void cottageSmoke(Graphics2D g, Projection p, int tick, boolean stepped) {
        int u=COTTAGE_FLUE_U, v=COTTAGE_FLUE_V;
        double x=p.exactX(u,v), depth=p.exactDepth(u,v)*HALL_PITCH;
        double top=Math.round(cottageRoofHeight(u,stepped))-48;
        for (int i=0; i<4; i++) {
            double k = Math.floorMod(idleFrame(tick)+i*4,Animation.POSES)/(double)Animation.POSES;
            double lift=2+52*k, spread=1.75+8*k;
            oval(g, ((int)(87-76*k)<<24)|0xd7bd9e,x+k*k*23,
                    top-COTTAGE_FLUE_LIP+depth-lift,spread,spread*.92);
        }
    }

    private static void cottageEaveOutline(Graphics2D g, Projection p, int half, double eave) {
        for (int i=0;i<4;i++,p=p.next()) {
            if (p.cos<=0) continue;
            double x0=p.exactX(-half,half), x1=p.exactX(half,half);
            double y0=eave+p.exactDepth(-half,half)*HALL_PITCH;
            double y1=eave+p.exactDepth(half,half)*HALL_PITCH;
            // Keep the strip within the four-unit fascia of towerRoof.
            poly(g,INK,x0,y0+2.35,x1,y1+2.35,x1,y1+4,x0,y0+4);
        }
    }

    private static void cottage(Graphics2D g, Projection p, int age, int tick, int damage, TeamLivery livery, boolean stepped) {
        // The two fixtures occupy opposite roof corners. At their overlap the
        // nearer fixture must exchange places with the farther one on the return orbit.
        boolean flueInFront = p.exactDepth(COTTAGE_FLUE_U,COTTAGE_FLUE_V)>p.exactDepth(COTTAGE_BELL_U,COTTAGE_BELL_V);
        cottageSmoke(g,p,tick,stepped);
        if (!flueInFront) cottageChimney(g,p,tick,stepped);
        int towerU=COTTAGE_BELL_U, towerV=COTTAGE_BELL_V;
        double x=p.exactX(towerU,towerV);
        double foot=p.exactDepth(towerU,towerV)*HALL_PITCH-68;
        cottageStairwell(g,p,new CottageRoofClip(p,stepped),towerU,towerV,19,stepped);
        var tower=(Graphics2D)g.create();
        tower.translate(x,0);
        bellFrame(tower,p,19,foot-5,age,true);
        if (damage==3) roofDamage(tower,p,foot-48,27);
        else {
            double apex=foot-73;
            towerRoof(tower,p,27,foot-48,25,livery.paint(COTTAGE_TILE),false);
            cottageEaveOutline(tower,p,27,foot-48);
            // The old cloth started only 13 units above the apex and was
            // 20 units tall: it extended through the roof even at rest.
            double flagTop=apex-39;
            line(tower,BEAM,2.4,0,apex-.6,0,flagTop-2);
            pennant(tower,p.next().next(),0,flagTop,tick,livery);
        }
        tower.dispose();
        if (flueInFront) cottageChimney(g,p,tick,stepped);
    }

    // Local heights stay upright. Camera depth controls the order of the
    // wings, their contact shadows and the visible side of each tower.
    private record Layer(int x, double depth, int delay, boolean debris,
                         java.util.function.DoubleUnaryOperator surface,
                         java.util.function.Consumer<Graphics2D> paint,
                         YardDepth.Surface volume) {
        Layer(int x,double depth,int delay,boolean debris,java.util.function.DoubleUnaryOperator surface,
              java.util.function.Consumer<Graphics2D> paint) {
            this(x,depth,delay,debris,surface,paint,null);
        }
        Layer(int x, int depth, int delay, java.util.function.DoubleUnaryOperator surface,
              java.util.function.Consumer<Graphics2D> paint) {
            this(x,depth,delay,true,surface,paint);
        }

        void draw(Graphics2D g, int ruin) {
            if (ruin <= delay) {
                paint.accept(g);
                return;
            }
            // Each part drops to its own footing. Keep the floor and debris stationary.
            double t = Math.min(1,(ruin-delay)/9.);
            int base = 41+(int)(depth*.46);
            if (t < 1) {
                var part = (Graphics2D)g.create();
                part.clipRect(-ART_HALF_WIDTH,-290,2*ART_HALF_WIDTH,290+base+(x == 0 ? 37 : 5));
                part.translate(x,base+360*t*t);
                part.rotate((x < 0 ? -1 : 1)*t*.26);
                part.translate(-x,-base);
                paint.accept(part);
                part.dispose();
            }
            if (t>.38 && debris) {
                double size = Math.min(1,(t-.38)*2);
                BuildingDamage.rubble(g,x,base,3,size*(x == 0 ? 1.65 : .94));
                double fade = (Animation.POSES-1-ruin)/7.;
                if (fade>0) BuildingDamage.hearth(g,x-4,base-12,ruin+delay,3,Math.min(1,fade)*size);
            }
        }
    }

    // Front depth of an orthographically projected footprint on a screen column.
    static double boxFront(double cos, double sin, int u, int v, int width, int length, double x) {
        double center=cos*u+sin*v;
        double extent=Math.abs(cos)*width+Math.abs(sin)*length;
        x=Math.clamp(x,center-extent,center+extent);
        double du=Math.abs(sin)<1e-8 ? Double.POSITIVE_INFINITY:
                Math.max((cos*x-u-width)/sin,(cos*x-u+width)/sin);
        double dv=Math.abs(cos)<1e-8 ? Double.POSITIVE_INFINITY:
                Math.max((v-length-sin*x)/cos,(v+length-sin*x)/cos);
        return Math.min(du,dv);
    }

    private static java.util.function.DoubleUnaryOperator boxFront(Projection p, int u, int v,
                                                                    int width, int length) {
        return x -> boxFront(p.cos,p.sin,u,v,width,length,x);
    }

    private static Layer yardLayer(Projection p,int u,int v,int hu,int hv,YardDepth.Surface volume,
                                   java.util.function.Consumer<Graphics2D> paint) {
        return new Layer(p.x(u,v),p.exactDepth(u,v),3,false,boxFront(p,u,v,hu,hv),paint,volume);
    }

    private static Layer yardHouse(Projection p,HallRooms.Room r,boolean across,int span,int length,
                                   int eave,int pitch,java.util.function.Consumer<Graphics2D> paint) {
        return yardLayer(p,r.u(),r.v(),r.halfU(),r.halfV(),YardDepth.house(p,r,across,span,length,eave,pitch),paint);
    }

    static double roundFront(double centerX, double centerDepth, double radius, double x) {
        double d=x-centerX;
        return centerDepth+Math.sqrt(Math.max(0,radius*radius-d*d));
    }

    private record HallFrame(GameEntity hall, double heading, int tick, int phase, int level,
                             int damage, int age, int impact, double progress) {}

    /** Composite opaque pieces in screen bands, so intersecting volumes never swap as whole sprites. */
    private static final class HallOcclusion {
        private static final int X=ART_HALF_WIDTH, Y=290, HEIGHT=440;
        private static final double SCALE=1.25;
        private static final int W=(int)(2*X*SCALE), H=(int)(HEIGHT*SCALE);
        private record Cached(HallFrame frame, java.awt.image.BufferedImage image) {}
        private final java.util.LinkedHashMap<GameEntity,Cached> frames=new java.util.LinkedHashMap<>(4,.75f,true);
        private final java.util.ArrayList<java.awt.image.BufferedImage> parts=new java.util.ArrayList<>();
        private final int[] oldOrder=new int[26], order=new int[26];
        private final double[] depth=new double[26];

        private static java.awt.image.BufferedImage buffer() {
            return new java.awt.image.BufferedImage(W,H,java.awt.image.BufferedImage.TYPE_INT_ARGB_PRE);
        }

        private static void clear(Graphics2D g) {
            g.setComposite(java.awt.AlphaComposite.Clear);
            g.fillRect(0,0,W,H);
            g.setComposite(java.awt.AlphaComposite.SrcOver);
        }

        void draw(Graphics2D out, HallFrame frame, java.util.List<Layer> layers, boolean yard) {
            var cached=frames.get(frame.hall);
            if (cached!=null && cached.frame.equals(frame)) {
                out.drawImage(cached.image,-X,-Y,2*X,HEIGHT,null);
                return;
            }
            if (cached==null && frames.size()>=3) frames.pollFirstEntry();
            var result=cached==null ? buffer():cached.image;
            int n=layers.size();
            while (parts.size()<n) parts.add(buffer());
            for (int i=0;i<n;i++) {
                var g=Art.brush(parts.get(i));
                clear(g);
                g.scale(SCALE,SCALE);
                g.translate(X,Y);
                layers.get(i).paint.accept(g);
                g.dispose();
            }
            if (yard) {
                yardComposite(result,layers);
                frames.put(frame.hall,new Cached(frame,result));
                out.drawImage(result,-X,-Y,2*X,HEIGHT,null);
                return;
            }
            var target=result.createGraphics();
            clear(target);
            int start=0;
            for (int col=0;col<W;col++) {
                double x=(col+.5)/SCALE-X;
                for (int i=0;i<n;i++) {
                    depth[i]=layers.get(i).surface.applyAsDouble(x);
                    int j=i;
                    while (j>0 && depth[order[j-1]]>depth[i]) {
                        order[j]=order[j-1];
                        j--;
                    }
                    order[j]=i;
                }
                boolean change=col==0;
                for (int i=0;i<n && !change;i++) change=oldOrder[i]!=order[i];
                if (change) {
                    if (col>start) strip(target,n,start,col);
                    System.arraycopy(order,0,oldOrder,0,n);
                    start=col;
                }
            }
            strip(target,n,start,W);
            target.dispose();
            frames.put(frame.hall,new Cached(frame,result));
            out.drawImage(result,-X,-Y,2*X,HEIGHT,null);
        }

        private static int[] pixels(java.awt.image.BufferedImage image) {
            return ((java.awt.image.DataBufferInt)image.getRaster().getDataBuffer()).getData();
        }

        private void yardComposite(java.awt.image.BufferedImage result,java.util.List<Layer> layers) {
            int n=layers.size();
            int[][] src=new int[n][];
            double[][] fallback=new double[n][W];
            var volumes=new YardDepth.Surface[n];
            for(int i=0;i<n;i++) {
                src[i]=pixels(parts.get(i));
                var layer=layers.get(i);
                volumes[i]=layer.volume;
                for(int col=0;col<W;col++)
                    fallback[i][col]=layer.surface.applyAsDouble((col+.5)/SCALE-X);
            }
            int[] dst=pixels(result), order=new int[n], samples=new int[n];
            double[] score=new double[n];
            for(int row=0;row<H;row++) {
                double y=(row+.5)/SCALE-Y;
                for(int col=0;col<W;col++) {
                    int idx=row*W+col,count=0;
                    double x=(col+.5)/SCALE-X;
                    for(int i=0;i<n;i++) {
                        int pixel=src[i][idx];
                        if(pixel==0) continue;
                        samples[i]=pixel;
                        double z=volumes[i]==null ? fallback[i][col]:volumes[i].front(x,y);
                        // Outlines and air (smoke / light) may extend just beyond their mesh.
                        score[i]=Double.isFinite(z) ? z:fallback[i][col];
                        int j=count++;
                        while(j>0 && score[order[j-1]]>score[i]) {
                            order[j]=order[j-1];
                            j--;
                        }
                        order[j]=i;
                    }
                    int pixel=0;
                    for(int j=count-1;j>=0;j--) if((samples[order[j]]>>>24)==255) {
                        pixel=samples[order[j]];
                        // An opaque front surface blocks all lower layers.
                        for(int k=j+1;k<count;k++) pixel=over(samples[order[k]],pixel);
                        break;
                    }
                    if(pixel==0) for(int j=0;j<count;j++) pixel=over(samples[order[j]],pixel);
                    dst[idx]=pixel;
                }
            }
        }

        private static int over(int front,int back) {
            int t=255-(front>>>24);
            int a=(front>>>24)+((back>>>24)*t+127)/255;
            int r=((front>>>16)&255)+(((back>>>16)&255)*t+127)/255;
            int g=((front>>>8)&255)+(((back>>>8)&255)*t+127)/255;
            int b=(front&255)+((back&255)*t+127)/255;
            return a<<24 | r<<16 | g<<8 | b;
        }

        private void strip(Graphics2D g, int n, int a, int b) {
            for (int i=0;i<n;i++) g.drawImage(parts.get(oldOrder[i]),a,0,b,H,a,0,b,H,null);
        }
    }

    private static final ThreadLocal<HallOcclusion> occlusion=ThreadLocal.withInitial(HallOcclusion::new);

    private static void solidBox(Graphics2D g, Projection p, int halfU, int halfV,
                                 int top, int base, int material) {
        var face=p;
        for (int i=0; i<4; i++, face=face.next()) {
            if (face.cos<.001) continue;
            int width=i%2==0 ? halfU:halfV;
            var wall=face.face(g,i%2==0 ? halfV:halfU);
            blocks(wall,-width,top,width*2,base-top,7,shade(material,i%2==0 ? 4:-14));
            wall.dispose();
        }
        var cap=(Graphics2D)g.create();
        cap.translate(0,top);
        cap.transform(new java.awt.geom.AffineTransform(p.cos,-.46*p.sin,p.sin,.46*p.cos,0,0));
        box(cap,shade(material,24),-halfU,-halfV,halfU*2,halfV*2);
        cap.dispose();
    }

    private static final int DONJON_HALF=29;
    private static final int AISLE_OUTER=61, AISLE_LENGTH=57;

    private static void fortressAisle(Graphics2D g, Projection p, int side, int tick, int damage) {
        final int half=(AISLE_OUTER-DONJON_HALF)/2;
        final int center=side*(DONJON_HALF+half);
        final int eave=-75, pitch=36;
        var wing=(Graphics2D)g.create();
        wing.translate(p.cos*center,-p.sin*center*HALL_PITCH);
        // The wing is a closed stone volume, including beneath the roofing
        // and on the inner side against the donjon.
        var ceiling=(Graphics2D)wing.create();
        ceiling.translate(0,eave);
        ceiling.transform(new java.awt.geom.AffineTransform(p.cos,-HALL_PITCH*p.sin,p.sin,HALL_PITCH*p.cos,0,0));
        box(ceiling,0x514842,-half,-AISLE_LENGTH,2*half,2*AISLE_LENGTH);
        ceiling.dispose();
        Projection face=p;
        for (int i=0; i<4; i++,face=face.next()) {
            if (face.cos<.001) continue;
            boolean inside=i==(side>0 ? 3:1);
            boolean end=i%2==0;
            int width=end ? half:AISLE_LENGTH;
            var wall=face.face(wing,end ? AISLE_LENGTH:half);
            blocks(wall,-width,eave,2*width,GROUND_Y-eave,12,i%2==0 ? 0x9e8e7c:0x82766c);
            if (end) {
                poly(wall,0x927c6a,-half,eave,half,eave,0,eave-pitch);
                for (int row=8; row<pitch; row+=8) {
                    int begin=(int)(-half*(1-row/(double)pitch));
                    int finish=-begin;
                    line(wall,0x594e48,1.3,begin,eave-row,finish,eave-row);
                }
            }
            int windows=inside ? 0:end ? 1:4;
            for (int j=0; j<windows; j++) {
                int at=windows==1 ? 0:(2*j+1-windows)*13;
                box(wall,INK,at-4,eave+15,8,19);
                box(wall,GOLD,at-2,eave+18,4,13);
            }
            if (damage>1 && i==0) BuildingDamage.hearth(wall,0,eave+48,idleFrame(tick),damage,.65);
            wall.dispose();
        }
        // A true double pitch stays readable when an aisle is seen from
        // the rear or the inner side beside the donjon.
        gabledRoof(wing,p,half+1,AISLE_LENGTH+2,eave,pitch,TILE_BLUE,2);
        wing.dispose();
    }

    private static void donjon(Graphics2D g, Projection p, double progress, int damage, int tick) {
        var tower=(Graphics2D)g.create();
        // The central donjon's axis coincides with the courtyard pivot.
        int y=-30;
        int courses=Math.clamp((int)((progress-.08)*12),0,8);
        if (progress>=.65) {
            // Fixed center footprint and a continuous shaft down to the shared foundation.
            int top=progress>=.99 ? y-112:y-24-courses*11;
            towerWalls(tower,p,top,GROUND_Y,DONJON_HALF,0x91857c,tick,damage,true,false);
        } else {
            int foundation=Math.clamp((int)(progress*310),0,25);
            if (foundation>0) {
                Projection side=p;
                for (int i=0; i<4; i++, side=side.next()) {
                    if (side.cos<.001) continue;
                    var base=side.face(tower,DONJON_HALF);
                    blocks(base,-DONJON_HALF,y-foundation,DONJON_HALF*2,foundation,12,0x82736f);
                    base.dispose();
                }
            }
            var stones=(Graphics2D)tower.create();
            stones.clipRect(-49,y-24-courses*11-16,98,courses*11+32);
            if (courses>0) towerWalls(stones,p,y-112,y-24,DONJON_HALF,0x91857c,tick,damage,true,false);
            stones.dispose();
        }
        if (courses==8) {
            var roof=(Graphics2D)tower.create();
            int rows=Math.clamp((int)((progress-.76)*548),0,124);
            if (progress<.985) roof.clipRect(-65,y-94-rows,130,rows);
            towerRoof(roof,p,36,y-112,91,0x253d71,true);
            roof.dispose();
            if (progress>=.96) {
                diamond(tower,GOLD,0,y-210,8);
                line(tower,0xf8d489,2,0,y-209,0,y-227);
            }
        }
        tower.dispose();
    }

    static int collapseFrame(GameEntity hall) {
        int left = hall.collapseUntil-hall.location.world.m.tick;
        if (left<=0 || hall.collapseStage!=Regalia.health(hall)) return -1;
        return (Mission.SECOND-left)*Animation.POSES/Mission.SECOND;
    }

    // Fragments travel in the local coordinates of the struck wall. Height
    // follows a ballistic arc, then a short bounce and a fading dust plume.
    private static void collapse(Graphics2D g, Projection p, int level, int damage, int frame) {
        double time = (frame+.5)/Animation.POSES;
        boolean glass = damage == 1;
        for (int face=0; face<4; face++, p=p.next()) {
            if (p.cos < .001) continue;
            int window = face == 0 ? -35 : face == 2 ? -26 : -39;
            int start = glass ? window : breach(face);
            int high = glass ? level == 1 ? -5 : -52 : level == 1 ? 19 : -50;
            int depth = glass ? level == 1 ? 51 : 60 : 71;
            for (int i=0; i<5+damage*3; i++) {
                double t = Math.clamp((time-i%3*.04)*1.45,0,1.3);
                double arc = Math.min(t,1);
                int u = start+(int)Math.round(((i*19+face*13)%43-21)*(.36+.78*t));
                int v = depth+(int)Math.round((80-depth+i%6)*arc);
                double floor = 43+p.depth(u,v)*.46;
                double bounce = Math.max(0,1-Math.abs(t-1.15)/.15);
                double y = floor-(43-high)*(1-arc*arc)-62*arc*(1-arc)-6*bounce;
                var chip = (Graphics2D)g.create();
                chip.translate(p.x(u,v),y);
                chip.rotate(i+(i%2==0 ? 1 : -1)*arc*(4+i%5));
                int size = glass ? 2 : 3+i%3;
                int c = glass ? 0x9bd5de : level == 1 ? 0xa6643a : 0x9c8171;
                poly(chip,INK,-size-1,-size,size,-size-1,size+1,size,-size,size+1);
                poly(chip,c,-size,-size,size,-size+1,size-1,size,-size+1,size);
                line(chip,glass ? PAPER : 0xeec191,1.5,-size,-size,size-1,-size+1);
                chip.dispose();
            }
            if (time>.49) {
                double t = (time-.49)/.51;
                int alpha = (int)((glass ? 85 : 149)*Math.sin(t*Math.PI));
                for (int i=-2; i<=2; i++) {
                    int u = start+(int)(i*(5+12*t));
                    oval(g,(alpha<<24)|0xba9974,p.x(u,82),42+p.depth(u,82)*.46-t*(29-i*i*3),
                            5+12*t,4+10*t);
                }
            }
        }
    }

    static void draw(Graphics2D g, GameEntity e, double heading, int phase, int clock) {
        draw(g,e,heading,phase,clock,SideColors.PLAYERS);
    }

    static void draw(Graphics2D g, GameEntity e, double heading, int phase, int clock, SideColors colors) {
        paint(g,e,heading,phase,clock,-1,colors);
    }

    private static void wreckage(Graphics2D g, Projection p, int tier, int frame) {
        var debris = (Graphics2D)g.create();
        debris.setComposite(java.awt.AlphaComposite.SrcOver.derive(Math.min(1,(frame-6)/5f)));
        int beam = tier==1 ? 0x9e5432 : 0x365583;
        for (int i=0; i<6; i++) {
            int u = i*22-57, v = i%2==0 ? 31 : -37;
            int x = p.x(u,v), y = 36+(int)(p.depth(u,v)*.46);
            int dx = p.x(u+23,v-25)-x;
            int dy = (int)((p.depth(u+23,v-25)-p.depth(u,v))*.46)-11;
            line(debris,INK,9,x,y,x+dx,y+dy);
            line(debris,beam,5,x,y,x+dx,y+dy);
            line(debris,tier==1 ? EDGE : BRASS,2,x,y-2,x+dx,y+dy-2);
        }
        if (tier==1) {
            for (int i=-3; i<=3; i++) {
                int x = p.x(i*16,66), y = 40+(int)(p.depth(i*16,66)*.46);
                int h = 12+(i+3)*11%22;
                line(debris,INK,11,x,y,x+i*2,y-h);
                line(debris,BEAM,7,x,y,x+i*2,y-h);
                line(debris,EDGE,3,x+i*2-3,y-h,x+i*2+3,y-h+3);
            }
        } else {
            for (int side : new int[]{-1,1}) {
                int x = p.x(side*62,60), y = 40+(int)(p.depth(side*62,60)*.46);
                int h = tier==3 ? 32+side*7 : 18;
                if (tier==3) {
                    oval(debris,INK,x,y,23,10);
                    blocks(debris,x-22,y-h,44,h,9,0xa18b72);
                    oval(debris,BRASS,x,y-h,22,9);
                    oval(debris,INK,x,y-h,16,6);
                    blocks(debris,x-22,y-h-12,13,12,8,0x897465);
                    diamond(debris,0x981f26,x,y-h+12,6);
                } else blocks(debris,x-13,y-h,26,h,10,0xa58b70);
            }
        }
        int x = p.x(-49,-35), y = 26+(int)(p.depth(-49,-35)*.46);
        poly(debris,INK,x-15,y-4,x-2,y-14,x+12,y-10,x+6,y+9,x-10,y+7);
        poly(debris,0xbb6a24,x-13,y-4,x-1,y-11,x+10,y-9,x+5,y+7,x-9,y+5);
        line(debris,GOLD,3,x+9,y-9,x+4,y+7);
        debris.dispose();
    }

    static int ruinFrame(Mission m) {
        return Math.min(Animation.POSES-1,(m.tick-m.keep.destroyedAt)/2);
    }

    static void site(Graphics2D g, Mission m, double heading, int frame) {
        site(g,m,heading,frame,SideColors.PLAYERS);
    }

    static void site(Graphics2D g, Mission m, double heading, int frame, SideColors colors) {
        if (m.ruins.workTime==0) {
            destruction(g,m.keep,heading,frame,colors);
            return;
        }
        int phase = m.ruins.workTime*Animation.POSES/Repair.duration(m);
        double built = (phase+1.)/Animation.POSES;
        destruction(g,m.keep,heading,Animation.POSES-1,colors);
        var house = (Graphics2D)g.create();
        int rise = (int)(built*(m.keep.hallTier()==1 ? 275 : 375));
        house.clipRect(-ART_HALF_WIDTH,100-rise,2*ART_HALF_WIDTH,rise);
        paint(house,m.keep,heading,-1,m.tick,-1,colors);
        house.dispose();
        // Lift the work platform with the top course, including the last roof courses.
        int deck = 77-(int)(rise*.74);
        int half = 79-phase*2;
        for (int s : new int[]{-1,1}) {
            int post = s*(half-4);
            line(g,INK,7,post,47,post,deck-9);
            line(g,EDGE,3,post,47,post,deck-9);
            line(g,BEAM,5,post,deck+24,post-s*21,deck);
        }
        box(g,INK,-half,deck,2*half,8);
        box(g,EDGE,-half,deck,2*half,3);
        Kingdom.scaffold(g,-30,69,((int)Math.round(heading/Camera.QUARTER)) & 3,m.keep.hallTier(),built);
    }

    static void destruction(Graphics2D g, GameEntity e, double heading, int frame) {
        destruction(g,e,heading,frame,SideColors.PLAYERS);
    }

    static void destruction(Graphics2D g, GameEntity e, double heading, int frame, SideColors colors) {
        paint(g,e,heading,-1,frame*3,frame,colors);
    }

    private static double upgradeProgress(GameEntity e) {
        var tech=e.location.world.m.technology;
        var study=tech.studying(e);
        return tech.upgrading(e) ? 1-tech.remaining(e.owner,study)/(double)study.duration : 0;
    }

    private static int hallLevel(int tier, double progress) {
        return tier+(progress >= (tier==1 ? .24:.65) ? 1:0);
    }

    private static boolean yard(GameEntity e) {
        return HallYard.ENABLED && e.width() >= GamePrototype.Keep.width
                && hallLevel(e.hallTier(), upgradeProgress(e)) == 1;
    }

    private static void paint(Graphics2D g, GameEntity e, double heading, int phase, int clock, int ruin, SideColors colors) {
        var p = Projection.at(heading);
        int tick = idleFrame(clock)*3;
        int damage = ruin<0 && !e.alive() ? 0 : Regalia.health(e);
        var mission=e.location.world.m;
        var tech=mission.technology;
        int tier = e.hallTier();
        double progress = upgradeProgress(e);
        double built = tier >= 2 ? 1 : Math.clamp((progress-.12)*1.6,0,1);
        double fort = tier == 3 ? 1 : tier == 2 ? progress : 0;
        int level = hallLevel(tier,progress);
        TeamLivery livery=level==1 ? colors.inWorld(mission,e.owner):TeamLivery.BLUE;
        int age = ruin < 0 ? ringing(e) : -1;
        boolean workshop = level == 1 && yard(e);
        if (e.width()<GamePrototype.Keep.width) foundation(g,p,e.plinth);
        else if (ruin<0) oval(g,0x33171119,0,42,106,38);
        int bx = p.x(BELFRY_U,BELFRY_V), bd = p.depth(BELFRY_U,BELFRY_V);
        int gx = p.x(ANNEX_U,ANNEX_V), gd = p.depth(ANNEX_U,ANNEX_V);
        var layers = new java.util.ArrayList<Layer>(10);
        if (level==3) {
            // The body, left aisle and right aisle are physically adjacent.
            // Their visibility is resolved independently, with no overlapping longhouse sprite.
            for (int side : new int[]{-1,1}) {
                int half=(AISLE_OUTER-DONJON_HALF)/2;
                int u=side*(DONJON_HALF+half);
                layers.add(new Layer(p.x(u,0),p.depth(u,0),3,boxFront(p,u,0,half,AISLE_LENGTH),
                        part -> fortressAisle(part,p,side,tick,damage)));
            }
            layers.add(new Layer(0,0,3,boxFront(p,0,0,DONJON_HALF,DONJON_HALF),
                    part -> donjon(part,p,fort,damage,tick)));
        } else if (workshop) {
            var core=HallRooms.HALL;
            layers.add(yardHouse(p,core,false,REBUILT_HALF+4,REBUILT_LENGTH,REBUILT_EAVE,REBUILT_PITCH,
                    part -> steppedCore(part,p,tick,damage,livery)));
            int flagV=core.minV()-3;
            layers.add(yardLayer(p,core.u(),flagV,16,5,
                    YardDepth.box(p,core.u(),flagV,16,4,-58,-36),part -> yardBanner(part,p,tick,livery)));
            layers.add(yardHouse(p,HallRooms.VESTIBULE,false,25,11,-23,34,
                    part -> steppedEntry(part,p,damage,livery)));
            var tools=HallRooms.TOOL_BAY;
            double m=toolRoofHeight(1)-toolRoofHeight(0), b=toolRoofHeight(0);
            layers.add(yardLayer(p,tools.u(),tools.v(),tools.halfU(),tools.halfV(),
                    YardDepth.slopedWall(p,tools,m,b),part -> {
                        toolBay(part,p,damage,livery);
                        if(damage>=3) {
                            // Its roof has already failed. This secondary fire
                            // reads when the main slopes are hidden by the tower.
                            var source=hallPart(part,p,tools.u(),tools.v()+3);
                            BuildingDamage.hearth(source,0,-12,tick/3+9,damage,.68);
                            source.dispose();
                        }
                    }));
            var steps=HallRooms.TOOL_STEPS;
            var stairMesh=HallYard.toolSteps(p);
            layers.add(yardLayer(p,steps.u(),steps.v(),steps.halfU(),steps.halfV(),
                    stairMesh.surface(),stairMesh::paint));
            if (damage<3) {
                layers.add(yardLayer(p,tools.u(),tools.v(),tools.halfU()+2,tools.halfV()+2,
                        YardDepth.slopedRoof(p,tools,m,b),part -> toolRoof(part,p,livery)));
                var saddle=HallYard.toolSaddle(p,livery);
                layers.add(yardLayer(p,tools.u(),tools.minV()-4,tools.halfU()+2,3,
                        saddle.surface(),saddle::paint));
            }
            var pantry=HallRooms.PANTRY;
            layers.add(yardHouse(p,pantry,true,pantry.halfV()+2,pantry.halfU()+2,PANTRY_EAVE,PANTRY_PITCH,
                    part -> transverseChamber(part,p,tick,damage,livery)));
            int stepV=pantry.maxV()+3;
            layers.add(yardLayer(p,pantry.u(),stepV,9,3,YardDepth.box(p,pantry.u(),stepV,9,3,33,40),
                    part -> {
                        var step=hallPart(part,p,pantry.u(),stepV);
                        solidBox(step,p,9,3,33,40,0x907860);
                        step.dispose();
                    }));
            layers.add(yardLayer(p,FLUE_U,FLUE_V,6,5,YardDepth.union(
                    YardDepth.box(p,FLUE_U,FLUE_V,FLUE_HALF_U,FLUE_HALF_V,FLUE_CAP,FLUE_BASE),
                    YardDepth.box(p,FLUE_U,FLUE_V,11,10,FLUE_CAP-COTTAGE_FLUE_LIP,FLUE_CAP+2)),
                    part -> pantryStack(part,p,tick)));
            layers.add(yardLayer(p,FLUE_U,FLUE_V,1,1,null,part -> pantrySmoke(part,p,tick)));
            var stair=HallRooms.STAIRS;
            layers.add(yardLayer(p,stair.u(),stair.v(),24,24,YardDepth.union(
                    YardDepth.box(p,stair.u(),stair.v(),stair.halfU()+1,stair.halfV()+1,-83,41),
                    YardDepth.box(p,stair.u(),stair.v(),18,18,-132,-83),
                    YardDepth.box(p,stair.u(),stair.v(),24,24,-155,-130)),
                    part -> groundedBellStair(part,p,age,tick,damage,livery)));
            var wing=HallRooms.COUNCIL;
            layers.add(yardHouse(p,wing,true,wing.halfV()+3,wing.halfU()+3,-21,19,
                    part -> councilBay(part,p,damage,livery)));
            var grain=HallRooms.GRAIN;
            layers.add(yardHouse(p,grain,true,grain.halfV()+3,grain.halfU()+2,6,18,
                    part -> rearGrainStore(part,p,damage,livery)));
            var apron=HallRooms.GRAIN_APRON;
            var ramp=HallYard.grainRamp(p);
            layers.add(yardLayer(p,apron.u(),apron.v(),apron.halfU()+1,apron.halfV(),
                    ramp.surface(),ramp::paint));
            int workV=HallRooms.WORK.v(), workHalf=HallRooms.WORK.halfV();
            layers.add(yardLayer(p,-45,workV,9,workHalf,YardDepth.box(p,-45,workV,9,workHalf,-34,41),
                    part -> workshopRoot(part,p,damage,livery)));
        } else {
            layers.add(new Layer(0,0,3,boxFront(p,0,0,level==1 ? 55:61,level==1 ? 46:57),part -> {
                hall(part,p,level,tick,damage,phase,livery);
                if (level==1) cottage(part,p,age,tick,damage,livery,false);
                if (fort>0) donjon(part,p,fort,damage,tick);
            }));
        }
        Projection boundary=p;
        for (int id=0; id<4; id++, boundary=boundary.next()) {
            int face=id;
            Projection side=boundary;
            int center=workshop ? HallRooms.PALISADE:level==1 ? PALISADE_GATE_V:68;
            int width=workshop ? HallRooms.PALISADE-4:level==1 ? 67:73;
            double d=level==1 ? side.exactDepth(0,center):side.depth(0,center);
            layers.add(new Layer(side.x(0,center),d,3,false,boxFront(side,0,center,width,level==1 ? 4:6),
                    part -> {
                         if (workshop) expandedFence(part,side,face,damage);
                         else perimeterFace(part,side,face,level,phase,tick,built,fort,damage,false);
                     }));
        }
        if (level==1) {
            int v=55;
            layers.add(new Layer(p.x(0,v),p.exactDepth(0,v),3,false,boxFront(p,0,v,24,13),
                    part -> tierOneEntrance(part,p,phase,tick,damage,livery)));
            int rim=workshop ? HallRooms.PALISADE:71;
            for (int u:new int[]{-rim,rim}) for (int cornerV:new int[]{-rim,rim}) {
                layers.add(new Layer(p.x(u,cornerV),p.exactDepth(u,cornerV),3,false,
                        boxFront(p,u,cornerV,4,4),
                        part -> fencePicket(part,p,u,cornerV,4,4,14)));
            }
        }
        if (workshop) {
            var work=HallRooms.WORK;
            var shop=HallYard.workshop(p,damage);
            layers.add(yardLayer(p,work.u(),work.v(),work.halfU(),work.halfV(),shop.surface(),shop::paint));
            layers.add(yardLayer(p,-66,work.v(),31,work.halfV(),YardDepth.shed(p),
                    part -> yardCanopy(part,p,livery,damage)));
            layers.add(new Layer(p.x(HallYard.STOCK_U, HallYard.STOCK_V),
                    p.exactDepth(HallYard.STOCK_U, HallYard.STOCK_V), 3, false,
                    boxFront(p, HallYard.STOCK_U, HallYard.STOCK_V, HallYard.STOCK_W, HallYard.STOCK_L),
                    part -> HallYard.stores(part, p, damage)));
            layers.add(new Layer(p.x(HallYard.WATER_U, HallYard.WATER_V),
                    p.exactDepth(HallYard.WATER_U, HallYard.WATER_V), 3, false,
                    boxFront(p, HallYard.WATER_U, HallYard.WATER_V, HallYard.WATER_W, HallYard.WATER_L),
                    part -> HallYard.waterStation(part, p, damage)));
            var prep=HallRooms.PREP;
            layers.add(new Layer(p.x(prep.u(),prep.v()),p.exactDepth(prep.u(),prep.v()),3,false,
                    boxFront(p,prep.u(),prep.v(),prep.halfU(),prep.halfV()),
                    part -> HallYard.timberPrep(part,p,damage)));
            var timber=HallRooms.TIMBER;
            layers.add(new Layer(p.x(timber.u(),timber.v()),p.exactDepth(timber.u(),timber.v()),3,false,
                    boxFront(p,timber.u(),timber.v(),timber.halfU(),timber.halfV()),
                    part -> HallYard.timberPlatform(part,p,damage)));
        }
        if (level==2) {
            int canopyCenter=(T2_CANOPY_BACK+T2_CANOPY_FRONT)/2;
            layers.add(new Layer(p.x(0,canopyCenter),p.depth(0,canopyCenter),3,false,
                    boxFront(p,0,canopyCenter,T2_CANOPY_HALF,T2_CANOPY_FRONT-canopyCenter),
                    part -> tierTwoGate(part,p,phase,tick,damage)));
        }
        if (level == 1) {
            if (progress>.025) {
                int height = (int)((progress-.025)*680);
                layers.add(new Layer(bx,bd,4,boxFront(p,-70,-67,22,22),part -> blocks(part,bx-21,40+(int)(bd*.46)-height,42,height,11,0x907361)));
            }
        } else {
            oval(g,0x73211928,bx+9,40+bd*.46,35,12);
            oval(g,0x73211928,gx+9,40+gd*.46,36,13);
            layers.add(new Layer(gx,gd,1,boxFront(p,ANNEX_U,ANNEX_V,ANNEX_HALF,ANNEX_HALF),part -> {
                var annex=(Graphics2D)part.create();
                annex.translate(p.cos*ANNEX_U+p.sin*ANNEX_V,
                        (p.cos*ANNEX_V-p.sin*ANNEX_U)*HALL_PITCH+GROUND_Y-70);
                if (fort<.6) gallery(annex,p,tick,built,false,damage);
                else gallery(annex,p,tick,.75+.25*fort,true,damage);
                annex.dispose();
            }));
            layers.add(new Layer(bx,bd,4,boxFront(p,BELFRY_U,BELFRY_V,21,21),
                    part -> belfry(part,p,age,tick,level,damage)));
        }
        if (fort > .06) {
            for (int side : new int[]{-1,1}) {
                int depth = p.depth(side*68,65);
                int x = p.x(side*68,65);
                int foot = 40+(int)(depth*.46);
                oval(g,0x73211928,x+8,foot,38,12);
                layers.add(new Layer(x,depth,side+1,u -> roundFront(x,depth,33,u),part -> bastion(part,p,x,foot,tick,Math.min(1,(fort-.06)*1.6))));
            }
        }
        layers.sort(java.util.Comparator.comparingDouble(Layer::depth));
        if (workshop && ruin>=0) {
            if (ruin==0) {
                occlusion.get().draw(g,new HallFrame(e,heading,tick,phase,level,damage,-1,-1,progress),layers,true);
            } else {
                if (ruin>=5) T1YardRuin.foundation(g,p);
                for (var layer : layers) {
                    T1YardRuin.fallingPiece(g,p,layer.x,layer.depth,ruin,layer.surface,layer.paint);
                }
                T1YardRuin.settled(g,p,ruin,livery);
                T1YardRuin.dust(g,p,ruin,damage);
                if (ruin>=7) T1YardRuin.smoke(g,p,mission.tick);
            }
        } else {
            if ((level>=2 || workshop) && ruin<0)
                occlusion.get().draw(g,new HallFrame(e,heading,tick,phase,level,damage,age,collapseFrame(e),progress),layers,workshop);
            else for (var layer : layers) layer.draw(g,ruin);
            if (ruin>=7) wreckage(g,p,level,ruin);
            int falling = ruin < 0 ? collapseFrame(e) : ruin;
            if (falling>=0) {
                if (workshop) T1YardRuin.impact(g,p,damage,falling,livery);
                else collapse(g,p,level,damage,falling);
            }
        }
        if (workshop && ruin<0 && damage>=3) damagedYardSmoke(g,p,mission.tick);
        if (ruin < 0 && tech.upgrading(e)) Kingdom.scaffold(g,-30,69,p.sin<0 ? 2 : 0,tier,progress);
    }
}
