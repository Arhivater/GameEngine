package GamePackage;

import java.awt.*;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

class Sprites {
    static final int FOOT_X=68, FOOT_Y=84;
    private record Pose(GamePrototype type, int dir, GameEntity.Motion motion, int frame, int look, int finish,
                        int grade, int gesture, int stage, boolean burdened) {}
    private final java.util.LinkedHashMap<Pose,BufferedImage> cache=new java.util.LinkedHashMap<>(256,.75f,true) {
        protected boolean removeEldestEntry(java.util.Map.Entry<Pose,BufferedImage> e) { return size()>720; }
    };
    private final HashMap<Integer,BufferedImage[]> faces=new HashMap<>();

    BufferedImage sprite(GamePrototype type, int direction, GameEntity.Motion motion, int frame)
    {
        return cache.computeIfAbsent(new Pose(type,direction,motion,motion==WALK && !type.air ? frame*6:frame,0,0,0,0,0,false),Sprites::draw);
    }

    static int look(GameEntity e)
    {
        if(e.origin==Captain || e.origin==Scout || e.origin==Chief) return 0;
        int side=e.location.world==null ? 0:e.location.world.m.battle.side(e);
        return (side*2+(e.location.world!=null && e.owner==e.location.world.m.enemy ? 1:0))*5+e.id%5;
    }

    BufferedImage sprite(GameEntity e) {return sprite(e,0);}

    BufferedImage sprite(GameEntity e,int mode) {
        Camera camera=e.location.world==null ? null:new Camera(e.location.world.m);
        return sprite(e,mode,camera);
    }

    BufferedImage sprite(GameEntity e,int mode,Camera camera) {
        int look=look(e),frame=e.frame(),finish=0,grade=0,gesture=0,stage=0;
        int direction=camera==null ? e.shownFacing:camera.unitFacing(e);
        int now=e.location.world==null ? 0:e.location.world.m.tick;
        var motion=e.motion;
        if(Gait.moving(e) && !e.origin.air) {
            frame=Gait.frame(camera==null ? Gait.progress(e,0):camera.walkProgress(e));
            grade=Gait.riseDelta(e);
        } else if(motion==IDLE) {
            if(e.workTime>0) {
                motion=WORK;
                frame=(now/3+e.id)&7;
            } else if(!e.origin.air) {
                var idle=IdleAct.pose(e,now);
                frame=idle.breath();
                gesture=idle.gesture();
                stage=idle.stage();
            } else frame=(now/3+e.id)&7;
        }
        if(Kingdom.human(e)) {
            look+=100;
            finish=e.location.world.m.aftermath.pose(e,now,mode);
            if(now<e.hurtUntil) look+=20;
            if(e.torch) look+=40;
        }
        boolean burdened=motion==WALK && e.transport!=0;
        return cache.computeIfAbsent(new Pose(e.origin,direction,motion,frame,look,finish,grade,gesture,stage,burdened),Sprites::draw);
    }

    private static int cloth(GamePrototype t,int look)
    {
        if(look>=100) return PixelArt.shade(0x285eaa,new int[]{0,-12,12,22,-6}[look%5]);
        int base=look/5%2==1 ? 0xc13e25:look/10==1 ? 0x318668:look/10==2 ? 0x7d58bc:cloth(t);
        return PixelArt.shade(base,new int[]{0,-17,13,22,-9}[look%5]);
    }

    static int cloth(GamePrototype t)
    {
        if(t==Worker) return 0xc07d3b;
        if(t==Scout) return 0x40934a;
        if(t==Archer) return 0x2a8997;
        if(t.Alignment==Race.Tagr) return 0xc5351f;
        return 0x366abb;
    }

    static int hair(GamePrototype t)
    {
        if(t==Scout) return 0x184b42;
        if(t==Captain) return 0x813725;
        if(t==Worker) return 0x7e452b;
        if(t==Archer) return 0x493022;
        return 0x30292b;
    }

    // Local right/forward offsets projected onto the map. The two sides
    // change depth order independently of the face and the back equipment.
    private static BufferedImage draw(Pose p)
    {
        BufferedImage image=new BufferedImage(FOOT_X,54,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=PixelArt.pixels(image);
        g.translate(FOOT_X,FOOT_Y);
        g.scale(1.13,1);
        GamePrototype t=p.type;
        boolean tagr=t.Alignment==Race.Tagr || p.look/10==2;
        boolean captain=t==Captain, guard=t==Guard || captain;
        double angle=p.dir*Math.PI/8, fx=Math.cos(angle), fy=Math.sin(angle);
        boolean walking=p.motion==WALK && !t.air;
        double gait=walking ? Gait.phase(p.frame):0;
        double cycle=walking ? gait*2*Math.PI:p.motion==IDLE && !t.air ? p.frame*Math.PI/8:p.frame*Math.PI/4;
        double stride=walking ? Math.cos(cycle):0;
        double phase=p.frame<=4 ? p.frame/4.:1-(p.frame-4)/3.;
        double swing=p.motion==ATTACK ? phase*phase:p.motion==WORK ? phase:0;
        double cast=p.motion==HEAL ? Math.sin(phase*Math.PI/2):0;
        if(t.air)
        {
            for(int side:new int[]{-1,1})
            {
                double tip=side*(32+Math.cos(cycle)*6),v=-30+Math.sin(cycle)*14;
                poly(g,INK,0,-36,tip,v-10,tip*.7,v+5,side*4,-14);
                poly(g,0x855446,0,-33,tip*.9,v-6,tip*.65,v+3,side*4,-18);
                line(g,GOLD,2,side*4,-32,tip*.9,v-5);
            }
            oval(g,INK,0,-25,10,15);
            oval(g,0xd66a35,fx*5,-28+fy*6,7,9);
            diamond(g,GOLD,fx*11,-28+fy*12,4);
            g.dispose();
            return PixelArt.finish(image,2);
        }
        boolean human=p.look>=100;
        int coat=cloth(t,p.look), trim=captain || t==Chief ? GOLD:0xc2d5d5;

        if(t==Warden)
        {
            for(int sign:new int[]{-1,1})
                for(int j=0;j<3;j++)
                {
                    int glow=p.look/10==1 ? GREEN:p.look/10==2 ? 0x9ca5fc:GOLD;
                    poly(g,INK,sign*10,-24,sign*(17+j*2),-46+j*7,sign*19,-18);
                    line(g,glow,2,sign*11,-24,sign*(16+j*2),-44+j*7);
                }
        }
        double widthScale=1.13, heightScale=1;
        if(human) {
            widthScale*=t==Guard || t==Warden ? 1.13:1.04;
            heightScale*=1.10;
        }
        if(tagr) {
            widthScale*=1.08;
            heightScale*=1.01;
        }
        if(t==Worker) {
            widthScale*=.96;
            heightScale*=.96;
        }
        if(t.gesture==GamePrototype.Gesture.RIDER) mount(g,p,fx,fy,gait,walking);
        g.scale(widthScale/1.13,heightScale);
        double gesture=p.gesture==0 ? 0:IdleAct.envelope(p.stage);
        double breath=p.motion==IDLE && p.gesture==0 ? Math.sin(cycle)*1.25:0;
        double lift=walking ? (1-Math.pow(Math.sin(cycle),2))*(p.burdened ? 1.5:2.9):0;
        double sway=walking ? Math.cos(cycle)*1.7:gesture*Math.sin(p.stage*Math.PI/6)*1.2;
        double lean=walking ? (p.burdened ? 4.5:2)*fx:gesture*fx;
        double distance=Gait.distance(p.dir);
        for(int side:new int[]{fx<0 ? 1:-1,fx<0 ? -1:1})
        {
            Gait.Foot foot=walking ? Gait.foot(gait+(side==1 ? .5:0),distance,Gait.clearance(t.gesture,p.burdened))
                    :new Gait.Foot(0,0,true);
            if(t.gesture==GamePrototype.Gesture.RIDER) {
                line(g,INK,6,side*fy*4,-20,side*fy*7,-9-side*fx*2);
                line(g,0x76513a,3,side*fy*4,-20,side*fy*7,-9-side*fx*2);
                continue;
            }
            double x=side*fy*6+fx*foot.along()/widthScale;
            double y=-side*fx*3+(Game.PITCH*(fy-p.grade/distance)*foot.along()-foot.lift())/heightScale;
            double hipX=side*fy*4+lean,hipY=-17-lift+breath+sway*.34;
            leg(g,hipX,hipY,x,y,fx,fy,foot.planted(),side);
        }
        g.translate(lean+fy*sway+fx*swing*3,-lift+breath+sway*.34+swing*(p.motion==WORK ? 6:2));
        if(human)
        {
            double capeSway=Math.sin(cycle-.9);
            if(p.finish!=0) {
                double recoil=switch(p.finish) {
                    case 1 -> .21;
                    case 2 -> -.22;
                    case 3 -> .32;
                    case 4 -> .12;
                    default -> -.13;
                };
                g.translate(0,-14);
                g.rotate(recoil*swing*(fx<0 ? -1:1));
                g.translate(0,14);
            }
            g.translate(p.look/20%2==0 ? -fx*4:0,0);
            if(fy>=0 && t!=Worker) Regalia.cape(g,fx,fy,capeSway,coat);
        }
        if(!human && fy>=0 && t!=Worker)
            poly(g,INK,-7,-34,8,-33,12-fx*10,-8+stride*2,-fx*12,-12,-12-fx*9,-7-stride*2);
        if(!human && fy>=0 && t!=Worker)
            poly(g,coat,-6,-33,7,-32,10-fx*10,-10+stride*2,-fx*11,-14,-10-fx*9,-9-stride*2);
        int far=fx>=0 ? 1:-1;
        arm(g,p,far,fx,fy,stride,swing,cast);
        poly(g,INK,-11,-32,0,-36,11,-32,8,-24,11,-12,0,-9,-11,-12,-8,-24);
        poly(g,coat,-9,-31,0,-34,9,-31,7,-22,9,-14,0,-11,-9,-14,-7,-22);
        poly(g,0x550b1824,0,-34,9,-31,7,-22,9,-14,0,-11);
        if(guard)
        {
            poly(g,0x738a99,-8,-31,0,-33,8,-31,6,-23,fx*4,-19,-6,-23);
            poly(g,0xc0d7dc,-7,-30,fx*4,-31,fx*4,-21,-6,-24);
            diamond(g,GOLD,fx*4,-26,2.4);
        }
        for(int i=-2;i<=2;i++)
        {
            line(g,0x801c1621,1.7,i*3,-18,i*4,-13);
            box(g,0xefa35c,i*3,-21,1.8,1.4);
        }
        line(g,0x422924,4,-8,-19,8,-19);
        diamond(g,BRASS,fx*6,-19,2.2);
        if(tagr)
        {
            line(g,0x462e25,4,-8,-30,7,-19);
            for(int i=-2;i<=2;++i) oval(g,0xd5b88a,4*i,-31+Math.abs(i),3,3);
        }
        if(!human && fy<0 && t!=Worker)
        {
            poly(g,INK,-9,-32,9,-32,12-fx*5,-8,-fx*6,-11,-11-fx*6,-7);
            poly(g,coat,-8,-32,8,-32,10-fx*5,-11,-fx*6,-13,-9-fx*6,-10);
            poly(g,0x520b1920,-3,-30,-7-fx*5,-12,0,-15,2,-30);
            diamond(g,trim,-fx*5,-24,3);
        }
        if(!human && fy<0 && t!=Worker)
        {
            for(int i=-2;i<3;i++) line(g,0x64121722,2,i*2.5,-26,i*4-fx*5,-13);
            line(g,0xf7b65a,1.5,-9-fx*6,-10,-fx*6,-13);
        }
        if(human)
        {
            if(fy<0 && t!=Worker) Regalia.cape(g,fx,fy,Math.sin(cycle-.9),coat);
            else {
                poly(g,coat,-6,-26,6,-26,6,-10,0,-6,-6,-10);
                line(g,GOLD,2,-5,-11,0,-8);line(g,GOLD,2,0,-8,5,-11);
                diamond(g,0xffdb79,fx*3,-23,3);
                if(p.look%5>=2) line(g,0x8bc4e6,2,-4,-19,-4,-13);
            }
            diamond(g,p.look/5%2==1 ? RED:GOLD,fx*5,-31,3);
        }
        if(t.bow())
        {
            line(g,0x603e29,5,-fx*8-4,-21,-fx*8+4,-37);
            for(int i=0;i<3;i++)
                line(g,0xffdc9e,1.7,-fx*8+3+i,-34,-fx*8+4+i*2,-42);
        }
        if(t==Priest || t==Warden)
        {
            double px=fy>=0 ? -16:16;
            double tip=px+fx*6+gesture*(p.gesture==1 ? -5:4);
            double top=-47-6*cast-gesture*(p.gesture==1 ? 3:8);
            line(g,0x523029,4,px,-4,tip,top+1);
            diamond(g,GOLD,tip,top,6);
            diamond(g,t==Priest ? PAPER:0x769fff,tip,top,4);
        }
        if(t==Worker || t==Sapper)
        {
            double x=-fx*9;
            oval(g,0x3e3024,x,-24,8,9);
            box(g,0x996439,x-6,-30,12,12);
            box(g,0xe6b057,x-6,-30,12,4);
            box(g,0x523426,x-1,-30,2,12);
        }
        Graphics2D h=(Graphics2D)g.create();
        line(g,0x332332,8,0,-31,fx,-37);
        h.translate(fx*(1+3*swing+gesture*1.5),-39+fy*1.6+gesture*2.7);
        h.scale(1.07,1.04);
        if(human) h.rotate(Math.sin(cycle-.3)*.035+(p.look/20%2==0 ? -.16:0));
        head(h,t,fx,fy,human && p.motion==IDLE && p.frame==6 ? .68:0,p.look);
        h.dispose();
        arm(g,p,-far,fx,fy,stride,swing,cast);
        if(cast>0)
        {
            light(g,0xb374ffb0,0,-42,27);
            line(g,0xb8ffce,3,0,-53,0,-41);
            line(g,0xb8ffce,3,-6,-47,6,-47);
            for(int i=-2;i<=2;i++) diamond(g,0xc1ffbd,i*7,-26-16*cast+i*2,1.8);
        }
        g.dispose();
        // One pixel of dark silhouette keeps equipment visible on lit ground.
        for(int y=1;y<image.getHeight()-1;y++)
            for(int x=1;x<image.getWidth()-1;x++)
                if(image.getRGB(x,y)==0 && (opaque(image,x-1,y) || opaque(image,x+1,y)
                        || opaque(image,x,y+1) || opaque(image,x,y-1)))
                    image.setRGB(x,y,0xe5120c15);
        return PixelArt.finish(image,2);
    }

    private static void leg(Graphics2D g,double hx,double hy,double x,double y,double fx,double fy,
                            boolean support,int side) {
        double bend=support ? 2:5;
        double kx=(hx+x)*.5+fx*bend,ky=(hy+y)*.5+fy*bend*.5;
        int leather=side<0 ? 0x7d614d:0x5d493f;
        line(g,INK,7,hx,hy,kx,ky);
        line(g,leather,4,hx,hy,kx,ky);
        line(g,INK,6,kx,ky,x,y-3);
        line(g,0xa18262,3,kx,ky,x,y-3);
        double toe=3.3*fx, toeY=1.7*fy;
        poly(g,INK,x-3,y-4,x+toe-2,y+toeY-5,x+toe+3,y+toeY-2,x+toe+3,y+toeY+1,x-3,y+1);
        line(g,0xb59670,1.3,x-1,y-2,x+toe+1,y+toeY-2);
    }

    private static void mount(Graphics2D g,Pose p,double fx,double fy,double gait,boolean walking) {
        double d=Gait.distance(p.dir), clearance=Gait.clearance(GamePrototype.Gesture.RIDER,false);
        for(int side:new int[]{-1,1}) for(int end:new int[]{-1,1}) {
            double lead=end*15;
            Gait.Foot tap=walking ? Gait.foot(gait+(side==end ? 0:.5),d,clearance):new Gait.Foot(0,0,true);
            double x=fx*lead+side*fy*8, y=fy*lead*Game.PITCH-side*fx*3;
            double a=x+fx*tap.along()/1.13,b=y+Game.PITCH*(fy-p.grade/d)*tap.along()-tap.lift();
            double k=(a+x)/2-fx*end*4,j=(b+y-13)/2;
            line(g,INK,6,x,y-15,k,j);
            line(g,0x7a5135,3,x,y-15,k,j);
            line(g,INK,5,k,j,a,b-1);
            line(g,side<0 ? 0xa97747:0x714b34,2.4,k,j,a,b-1);
            line(g,0x362b2d,3,a-2,b,a+2,b);
        }
        oval(g,INK,0,-15,21,13);
        oval(g,0x754028,0,-16,19,10);
        oval(g,INK,fx*21,-20+8*fy,9,10);
        oval(g,0xa5603d,fx*21,-20+8*fy,7,8);
        for(int side:new int[]{-1,1})
            line(g,GOLD,2,fx*20+side*4,-19+8*fy,fx*24+side*6,-23+8*fy);
    }

    private static boolean opaque(BufferedImage image, int x, int y)
    {
        return image.getRGB(x,y)>>>24==255;
    }

    private static void arm(Graphics2D g, Pose p, int side, double fx, double fy,
                            double stride, double swing, double cast)
    {
        GamePrototype t=p.type;
        boolean tagr=t.Alignment==Race.Tagr, bow=t.bow(), main=side==-1;
        double reach=3-stride*side*5+(main ? 12:5)*swing;
        if(bow && !main) reach=10+swing*7;
        if(bow && main) reach=4-swing*7;
        double x=side*fy*12+fx*reach, y=-21+fy*reach*.52-side*fx*5-17*cast-6*swing;
        if(p.finish!=0)
        {
            // Recover from a high cut, backhand, thrust, shield bash or rising cut.
            // Bow hand and string separate on release. Casters trace a sign instead.
            double forward,lift;
            if(bow)
            {
                forward=main ? -11:4;
                lift=switch(p.finish) {
                    case 1 -> -10;
                    case 2 -> 9;
                    case 3 -> main ? 8:-4;
                    case 4 -> main ? -9:4;
                    default -> 0;
                };
            }
            else if(t==Priest || t==Warden)
            {
                double a=(p.finish-1)*Math.PI*.4+side*swing;
                forward=10*Math.cos(a);
                lift=12*Math.sin(a)-5;
            }
            else
            {
                forward=switch(p.finish) {
                    case 2 -> -6;
                    case 3 -> main ? 9:-6;
                    case 4 -> main ? -14:14;
                    default -> 2;
                };
                lift=switch(p.finish) {
                    case 1 -> 12;
                    case 2 -> -6;
                    case 4 -> main ? 9:-5;
                    case 5 -> -13;
                    default -> 3;
                };
            }
            x+=fx*forward*swing;
            y+=(lift+fy*forward*.52)*swing;
        }
        double inspect=p.gesture==0 ? 0:IdleAct.envelope(p.stage);
        double rub=inspect*Math.sin(p.stage*Math.PI/2);
        double facing=fx<0 ? -1:1;
        if(inspect>0) {
            switch(t.gesture) {
                case SWORD, AXE -> {
                    x+=facing*(main ? 5:9)*inspect;
                    y-=main ? 4*inspect:9*inspect+rub*4;
                }
                case BOW -> {
                    x+=facing*(main ? -6:5)*inspect;
                    y-=(main ? 4:8)*inspect;
                    if(p.gesture==2 && main) y-=rub*3;
                }
                case TOOL -> {
                    x+=facing*(main ? 4:-5)*inspect;
                    y-=(p.gesture==1 ? 8:5)*inspect+rub*2;
                }
                case STAFF -> {
                    x+=facing*(main ? 3:7)*inspect;
                    y-=main ? 3*inspect:8*inspect+rub*2;
                }
                case RIDER -> { x+=facing*6*inspect; y-=3*inspect+rub; }
            }
        }
        double sx=side*fy*9, sy=-30-side*fx*4;
        line(g,INK,8,sx,sy,x,y);
        line(g,cloth(t,p.look),5,sx,sy,x,y);
        oval(g,INK,sx,sy,5.5,4.7);
        oval(g,tagr ? 0x855338:t==Worker ? 0xf1bc6e:0x91aab3,sx,sy-1,4.4,3.4);
        line(g,tagr ? BRASS:PAPER,1.4,sx-3,sy-2,sx+2,sy-3);
        if(p.look>=100 && !main && p.look>=140) {
            line(g,0xab683c,4,x,y,x+fy*6,y-19);
            diamond(g,0xff9a32,x+fy*6,y-21,6);
        }
        else if(p.look>=100 && main && (t==Worker || t==Sapper))
        {
            var tool=(Graphics2D)g.create();
            tool.translate(x,y);
            double a=fx>=0 ? 1:-1;
            tool.rotate(a*(switch(p.finish){case 1 -> .6;case 2 -> -1.7;case 3 -> -.9;case 4 -> 1.1;case 5 -> -2.3;default -> 0;})*swing);
            tool.rotate(a*(.45+stride*.16+inspect*(p.gesture==1 ? -.78:.38)+(p.motion==WORK || p.motion==ATTACK ? 2*swing-(p.frame==2 ? 1.3:0):0)));
            line(tool,INK,5,0,6,0,-24);
            line(tool,0xec9855,2,0,5,0,-24);
            poly(tool,INK,-14,-18,-9,-25,0,-28,10,-25,15,-18,3,-22,-5,-22);
            poly(tool,0x9bb7c8,-13,-19,-7,-24,0,-26,9,-24,13,-19,4,-23,-5,-23);
            line(tool,PAPER,2,-7,-24,1,-26);
            if(t==Sapper) box(tool,0x9ca5b0,-11,-30,18,11);
            tool.dispose();
        }
        else if(main && !bow && (inspect==0 ||
                t.gesture!=GamePrototype.Gesture.STAFF && t.gesture!=GamePrototype.Gesture.RIDER))
        {
            double angle=-1.05+stride*.18;
            if(inspect>0) angle+=(p.gesture==1 ? .81:-.57)*inspect;
            if(p.motion==ATTACK || p.motion==WORK)
            {
                double windup=p.frame<=2 ? p.frame*.5:p.frame<=4 ? (4-p.frame)*.5:0;
                angle+=swing*(p.motion==WORK ? 1.72:1.28)-windup*(p.motion==WORK ? 1.52:1.08);
            }
            if(p.finish!=0) angle+=swing*switch(p.finish) {
                case 1 -> .68;
                case 2 -> -2.6;
                case 3 -> -.23;
                case 4 -> 1.7;
                default -> -1.4;
            };
            double len=t==Worker ? 16:tagr ? 19:23;
            double u=x+fx*Math.cos(angle)*len+side*fy*6;
            u+=fx*(tagr || t==Worker ? 12:6)*(1-swing);
            double v=y+Math.sin(angle)*len+fy*Math.cos(angle)*len*.52;
            line(g,INK,5,x,y,u,v);
            line(g,tagr || t==Worker ? 0xc68a54:0xe1f2eb,2.7,x,y,u,v);
            if(tagr || t==Worker)
            {
                double d=fx<0 ? -1:1;
                poly(g,INK,u-d*4,v-3,u+d*7,v-7,u+d*8,v+6,u-d*4,v+3);
                poly(g,0x9daeb4,u-d*3,v-2,u+d*6,v-5,u+d*7,v+4,u-d*3,v+2);
                line(g,PAPER,2,u+d*6,v-5,u+d*7,v+4);
            }
            else line(g,GOLD,2.6,x-5,y-3,x+4,y-5);
            if(inspect>.55 && p.gesture==1) {
                double d=.54+.22*Math.sin(p.stage*Math.PI/2);
                double a=x+(u-x)*d,b=y+(v-y)*d;
                line(g,INK,4,a-3,b+2,a+3,b-3);
                line(g,0xb39c89,2,a-2,b+1,a+3,b-2);
            }
        }
        if(inspect>0 && main && t.gesture==GamePrototype.Gesture.RIDER)
            line(g,0xe3aa68,1.8,x,y,fx*(p.gesture==1 ? 19:25),-20+7*fy);
        if(!main && p.look<140 && (t==Captain || t==Guard))
        {
            double w=(p.look>=100 ? 7:5)+Math.abs(fy)*4;
            poly(g,INK,x-w-1,y-9,x,y-12,x+w+1,y-9,x+w,y+5,x,y+12,x-w,y+5);
            poly(g,BRASS,x-w,y-8,x,y-10,x+w,y-8,x+w-1,y+4,x,y+10,x-w+1,y+4);
            poly(g,0x264574,x-w+2,y-7,x,y-8,x+w-2,y-7,x+w-3,y+3,x,y+8,x-w+3,y+3);
            line(g,0xffda73,1.6,x,y-8,x,y+7);
            line(g,0xffca73,1.5,x-3,y-2,x+3,y-2);
            diamond(g,GOLD,x,y-1,3);
            return;
        }
        if(!main && bow)
        {
            double u=x-6*fx, w=11*fy;
            double tension=x-12*fx*swing-facing*(p.gesture==1 ? 9:4)*inspect;
            line(g,PAPER,1,u-w,y-15,tension,y);
            line(g,PAPER,1,u+w,y+15,tension,y);
            QuadCurve2D arc=new QuadCurve2D.Double(u-w,y-15,x+fx*13+2,y,u+w,y+15);
            g.setStroke(new BasicStroke(4));
            g.setColor(color(INK)); g.draw(arc);
            g.setStroke(new BasicStroke(2));
            g.setColor(color(GOLD)); g.draw(arc);
            if(swing>0) line(g,PAPER,1.6,x-10*fx,y-5*fy,x+fx*12,y+6*fy);
            else if(inspect>.4 && p.gesture==2)
                line(g,0xefcf9e,1.6,tension-facing*7,y+6,x+facing*10,y-2);
        }
        oval(g,INK,x,y,3.7,3.7);
        oval(g,tagr ? 0x996445:0xeaac72,x,y,2.7,2.7);
    }

    // The small sprite and the animated close-up use the same features and
    // headgear. Angular colour planes give the torch side a warm rim.
    static void head(Graphics2D g, GamePrototype t, double fx, double fy, double blink,int look)
    {
        boolean tagr=t.Alignment==Race.Tagr || look/10==2, hood=t.bow() || t==Priest,
                helm=t==Guard || t==Captain || t==Sapper || t==Warden;
        boolean scout=t==Scout;
        int variant=look%5;
        int hair=new int[]{hair(t),0x652e1d,0xc17c37,0x38212a,0x958173}[variant], mid=tagr ? 0x915e3c:scout ? 0xb18555:0xd08b5f;
        int lit=tagr ? 0xd89051:scout ? 0xe9b86c:0xffbc7b;
        int dark=tagr ? 0x553139:0x86453a, deep=0x341e28;
        if(look>=100)
        {
            mid=PixelArt.shade(mid,new int[]{0,-25,10,-9,16}[variant]);
            lit=PixelArt.shade(lit,new int[]{0,-18,8,-10,13}[variant]);
        }
        if(tagr) g.scale(1.13,1.04);
        double a=fx*3.4;
        if(hood || t==Captain)
        {
            poly(g,INK,-10,-4,-7,-9,6,-9,10,-3,10,12,4,9,-4,9,-11,13,-9,4);
            poly(g,hair,-9,-3,7,-4,9,10,3,7,-3,8,-9,11);
        }
        poly(g,INK,-9,-3,-7,-8,-2,-10,5,-9,9,-5,9,3,6,8,2,11,-4,10,-8,6);
        poly(g,hair,-8,-4,-5,-9,4,-9,8,-5,8,3,5,8,0,10,-6,8,-8,5);
        if(fy>-.5)
        {
            double w=7-1.6*Math.abs(fx);
            double j=tagr ? 6.4:4.7;
            for(int s:new int[]{-1,1})
            {
                if(s*fx>.85) continue;
                poly(g,dark,a+s*(w-1),0,a+s*(w+1.6),-.5,a+s*w,4.7,a+s*(w-1),4.5);
            }
            poly(g,dark,a-w,-4,a+w,-4,a+w,2,a+j,7,a+2,9.5,a-2,9,a-j,7,a-w,3);
            poly(g,mid,a-w,-4,a+4,-3,a+3,.5,a+1,3,a+3,6,a+2,8.5,a-2,8.5,a-j,6,a-w,2);
            poly(g,lit,a-w,-4,a+1,-2,a-2,-.8,a-w+1,-.4);
            poly(g,lit,a-w,1.5,a-1.6,2.4,a-3.5,4.5,a-w+1,4);
            poly(g,0x603326,a-j,4.5,a-1.2,4.4,a-3.6,5.1,a-4.1,7);
            poly(g,0x562831,a+2,4.5,a+w,2,a+4.5,6,a+3,6.8);
            for(int s:new int[]{-1,1})
            {
                if(s*fx>.85) continue;
                double x=a+s*(3.25-Math.abs(fx)*.9);
                poly(g,deep,x-s*2,-.2,x+s*2.9,-1.7,x+s*1.6,1.4,x-s*1.6,1.7);
                line(g,hair,tagr ? 1.8:1,x-s*1.6,-.65,x+s*2,-1.6);
                if(blink<1)
                {
                    poly(g,0xffddb4,x-s*1.4,1.15,x+s*1.5,.1,x+s,1.3,x,1.65);
                    box(g,scout ? 0x2fc470:tagr ? 0xf18622:0x281f26,x-.55+.4*fx,.45,1.2,1.1);
                    box(g,PAPER,x+.25,.47,.45,.45);
                    if(blink>0)
                    {
                        box(g,dark,x-1.6,-.6,3.3,blink*2.35);
                        line(g,deep,.42,x-1.6,blink*1.5,x+1.6,blink*1.5-.3);
                    }
                }
                else line(g,dark,.8,x-1.7,1,x+1.7,1);
                line(g,0x8e4731,.4,x-s*.65,2,x+s*1.8,1.55);
            }
            double nose=a+1.9*fx;
            poly(g,dark,a,-.7,nose+1.6,3.8,nose-.4,4.3,nose-1.5,3.4);
            poly(g,lit,a-1,-1,nose,2.2,nose+.4,3.4,nose-1.3,3.3);
            if((t==Guard || t==Worker || t==Chief) && (look<100 || variant!=3))
            {
                poly(g,hair,a-w,1,a-4,5,a,4,a+4,5,a+w,1,a+5,9,a+1,11.5,a-5,9);
                for(int i=-4;i<2;++i)
                    line(g,t==Worker ? 0xbd6732:0x5d4034,.5,a+i,6,a+i+.6,8+(i&1));
            }
            line(g,deep,.8,a-2,6,a+2.6,5.6);
            if(t==Captain || scout)
            {
                line(g,0xa44736,.65,a-1.9,5.7,a+1.5,5.35);
                line(g,0xf6a166,.55,a-.9,6.6,a+1,6.5);
            }
            if(tagr) for(int s:new int[]{-1,1})
                poly(g,0xffdb94,a+s*3,6.5,a+s*3.8,3.6,a+s*4.4,6);
            if(t==Captain)
            {
                line(g,0x90352c,.5,a-5.3,-1.8,a-4,4);
                for(int i=0;i<5;i++)
                {
                    oval(g,0x652821,a-8+i*.35,5+i*1.72,1.5,1.4);
                    line(g,0xda6432,.69,a-9.3+i*.35,4+i*1.72,a-8+i*.35,5+i*1.72);
                }
            }
            if(scout) for(int i=0;i<3;i++) diamond(g,0x94d461,a-6+i,2+i*.55,.6);
        }
        if(helm)
        {
            poly(g,INK,-10,0,-9,-7,-4,-11,3,-11,9,-7,10,-1,a,-2);
            poly(g,0x445470,-9,-1,-8,-7,-3,-10,3,-10,8,-6,9,-1,a,-3);
            poly(g,0x8ba1ac,-8,-1,-8,-6,-3,-10,0,-10,a,-3.3);
            poly(g,0xffd18a,-8,-2,-8,-6,-3,-10,-6,-5,-6,-3);
            poly(g,0x232e4a,a,-4,3,-10,8,-6,9,-1);
            line(g,0xc17b35,1.6,-9,-1.2,a,-3.6);
            line(g,0xffe895,.6,-9,-1.9,a,-4.2);
            line(g,0xab6534,1.4,a,-3.6,9,-2);
            for(int s:new int[]{-1,1})
            {
                int c=s<0 ? 0x82786c:0x293249;
                poly(g,c,s*9,-3,s*7,-2,s*6,7,s*9,4);
                diamond(g,0xe9ba64,s*7.7,.1,.91);
            }
            if(t==Captain)
            {
                poly(g,0x572723,0,-9,-4-fx*9,-16,-11-fx*6,-12,-7-fx*7,-19,0,-18,3,-13);
                poly(g,0xc65a21,0,-9,-4-fx*9,-16,-9-fx*6,-14,-6-fx*7,-18,0,-17,2,-13);
                line(g,GOLD,1.3,0,-12,-5-fx*6,-16);
                line(g,0xf89a2e,1,-1,-17,-8-fx*5,-17);
            }
            if(t==Warden)
            {
                for(int i=-1;i<=1;i++)
                    poly(g,GOLD,i*5-3,-8,i*7,-15-Math.abs(i),i*5+3,-8);
                diamond(g,0x729eeb,0,-9,2);
            }
            if(variant%2==1)
            {
                poly(g,INK,-3,-9,1,-16,8,-14,2,-11,2,-9);
                poly(g,variant==1 ? BRASS:0x74afbc,-2,-10,1,-15,6,-14,0,-12);
            }
            if(variant>=2) line(g,variant==4 ? 0x885735:GOLD,1.3,0,-10,a,-2);
            diamond(g,GOLD,a,-4,2);
            diamond(g,0x703125,a,-4,1);
        }
        else if(t==Worker)
        {
            if(variant>0) line(g,hair,2,-7,4,-5,7+variant);
            oval(g,INK,-fx,-5,12,3);
            oval(g,0xdb973d,-fx,-6,12,2.8);
            poly(g,0xba7135,-8,-6,-6,-12,0,-14,6,-12,8,-5);
            poly(g,0x784327,0,-14,6,-12,8,-5,0,-6);
            if(variant!=0) line(g,cloth(t,look),2,-7,-7,7,-7);
            if(variant%2==0) poly(g,0xead46b,4,-8,7,-15,9,-15,7,-9);
            line(g,0xffdd85,1.25,-6,-11,1,-13);
            line(g,0x533023,1.7,-8,-7,7,-7);
            line(g,0xffd373,.65,-11,-6,-4,-5);
        }
        else if(hood)
        {
            poly(g,INK,-11,11,-11,-4,-7,-11,1,-14,9,-9,11,0,10,12,a+6,-2,a,-4,a-6,-2);
            poly(g,cloth(t,look),-10,9,-10,-4,-6,-10,1,-13,8,-8,10,0,9,10,a+6,-3,a,-5,a-6,-3);
            poly(g,0x9b13232c,1,-13,8,-8,10,0,9,10,a+6,-3,a,-5);
            line(g,scout ? 0xbce578:0x81d0c3,1,-9,0,a,-5);
            if(scout)
            {
                for(int s:new int[]{-1,1})
                {
                    poly(g,0x79932c,s*6,-6,s*14,-15,s*11,-6,s*8,-3);
                    line(g,0xf1e691,.7,s*6,-5,s*12,-12);
                    poly(g,0x396037,s*6,-7,s*8,-15,s*4,-10,s*5,-5);
                }
                diamond(g,0xffd686,a,-5,2);
            }
        }
        else {
            poly(g,0x302629,-8,-3,-6,-10,-3,-9,0,-15,4,-12,8,-5);
            line(g,0xa22d28,2.5,-8,-3,8,-4);
            line(g,0xe25b29,.75,-8,-4,3,-5);
            if(t==Chief)
            {
                poly(g,0xce5434,-5,-7,-10,-16,-4,-13,0,-19,5,-11,4,-6);
                poly(g,0x822320,-5,-7,-6,-13,-2,-10,0,-17,1,-7);
                diamond(g,GOLD,a,-4,2);
            }
            line(g,BRASS,1.4,-8,2,-8,4);
        }
    }

    BufferedImage portrait(GamePrototype type, int tick)
    {
        return portrait(type,tick,0);
    }

    BufferedImage portrait(GameEntity e,int tick)
    {
        return Kingdom.human(e) ? Regalia.face(e,tick):portrait(e.origin,tick,look(e));
    }

    private BufferedImage portrait(GamePrototype type,int tick,int look)
    {
        int frame=tick%84;
        BufferedImage[] frames=faces.computeIfAbsent(java.util.Arrays.asList(Types).indexOf(type)*32+look,t -> new BufferedImage[84]);
        if(frames[frame]!=null) return frames[frame];
        BufferedImage image=new BufferedImage(72,72,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=PixelArt.pixels(image);
        grad(g,0x1d1922,0x272238,0,0,144,144);
        light(g,0xe3e46b23,15,54,102);
        light(g,0x696978a5,130,100,78);
        double nod=Math.sin(frame*Math.PI/42);
        g.translate(72,73+nod*1.45);
        g.scale(4.05,4.05);
        int coat=cloth(type,look);
        poly(g,INK,-23,18,-15,11,-6,9,7,9,17,12,22,18,0,21);
        poly(g,coat,-23,19,-15,12,-7,9,6,9,17,12,22,19,0,21);
        for(int s:new int[]{-1,1})
        {
            poly(g,0x161b29,s*4,11,s*14,9,s*19,13,s*14,14,s*12,18,s*8,18);
            poly(g,s<0 ? 0x847267:0x414763,s*5,11,s*14,9.6,s*18,12,s*11,14);
            line(g,s<0 ? GOLD:0x817462,.7,s*7,11,s*14,9.6);
            line(g,BRASS,.8,s*4,15,s*11,12);
            diamond(g,GOLD,s*10,13,1.25);
        }
        poly(g,INK,-9,5,8,6,10,12,0,17,-10,11);
        poly(g,0x64362c,-5,5,5,5,5,11,0,13,-5,9);
        poly(g,coat,-10,10,-2,13,8,10,3,14,0,15);
        diamond(g,GOLD,0,15,2.2);
        diamond(g,0x854230,0,15,1);
        g.rotate(nod*.018);
        double blink=Math.max(0,1-Math.abs(frame-66)/3.);
        head(g,type,.28+nod*.045,.95,blink,look);
        g.dispose();
        return frames[frame]=PixelArt.finish(image,6);
    }
}
