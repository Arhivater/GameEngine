package GamePackage;

import java.awt.*;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

class Sprites {
    static final int FOOT_X=54, FOOT_Y=84;
    private record Pose(GamePrototype type, int dir, GameEntity.Motion motion, int frame) {}
    private final HashMap<Pose,BufferedImage> cache=new HashMap<>();
    private final HashMap<GamePrototype,BufferedImage[]> faces=new HashMap<>();

    BufferedImage sprite(GamePrototype type, int direction, GameEntity.Motion motion, int frame)
    {
        return cache.computeIfAbsent(new Pose(type,direction,motion,frame),Sprites::draw);
    }

    static int cloth(GamePrototype t)
    {
        if(t==Worker) return 0xc07d3b;
        if(t==Scout) return 0x318e69;
        if(t==Archer) return 0x2a8997;
        if(t.Alignment==Race.Tagr) return 0xb84032;
        return 0x3064a4;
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
        BufferedImage image=new BufferedImage(108,108,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=brush(image);
        g.translate(FOOT_X,FOOT_Y);
        GamePrototype t=p.type;
        boolean tagr=t.Alignment==Race.Tagr;
        boolean captain=t==Captain, guard=t==Guard || captain;
        double angle=p.dir*Math.PI/8, fx=Math.cos(angle), fy=Math.sin(angle);
        double cycle=p.frame*Math.PI/4;
        double stride=p.motion==WALK ? Math.sin(cycle):0;
        double swing=p.motion==ATTACK || p.motion==WORK ? Math.sin(p.frame*Math.PI/7):0;
        double cast=p.motion==HEAL ? Math.sin(p.frame*Math.PI/7):0;
        int coat=cloth(t), trim=captain || t==Chief ? GOLD:0xc2d5d5;

        if(tagr) g.scale(1.16,1.08);
        if(t==Worker) g.scale(.94,.94);
        double lift=Math.abs(stride)*2;
        for(int side:new int[]{fx<0 ? 1:-1,fx<0 ? -1:1})
        {
            double foot=side*stride*7;
            double x=side*fy*5+fx*foot, y=fy*foot*.52-side*fx*2-Math.max(0,side*stride)*4;
            line(g,INK,7,side*fy*4,-16,x,y-3);
            line(g,0x674536,4,side*fy*4,-15,x,y-3);
            line(g,0x322627,6,x,y-3,x+fx*3,y-2);
            line(g,0xa9744d,1.5,x-2,y-6,x+2,y-6);
        }
        g.translate(fx*swing*3,-lift+swing*2);
        if(fy>=0 && t!=Worker)
            poly(g,INK,-7,-34,8,-33,12-fx*10,-8+stride*2,-fx*12,-12,-12-fx*9,-7-stride*2);
        if(fy>=0 && t!=Worker)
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
        line(g,0x422924,4,-8,-19,8,-19);
        diamond(g,BRASS,fx*6,-19,2.2);
        if(tagr)
        {
            line(g,0x462e25,4,-8,-30,7,-19);
            for(int i=-2;i<=2;++i) oval(g,0xd5b88a,4*i,-31+Math.abs(i),3,3);
        }
        if(fy<0 && t!=Worker)
        {
            poly(g,INK,-9,-32,9,-32,12-fx*5,-8,-fx*6,-11,-11-fx*6,-7);
            poly(g,coat,-8,-32,8,-32,10-fx*5,-11,-fx*6,-13,-9-fx*6,-10);
            poly(g,0x520b1920,-3,-30,-7-fx*5,-12,0,-15,2,-30);
            diamond(g,trim,-fx*5,-24,3);
        }
        if(t.bow())
        {
            line(g,0x603e29,5,-fx*8-4,-21,-fx*8+4,-37);
            for(int i=0;i<3;i++)
                line(g,0xffdc9e,1.7,-fx*8+3+i,-34,-fx*8+4+i*2,-42);
        }
        if(t==Worker)
        {
            double x=-fx*9;
            oval(g,0x3e3024,x,-24,8,9);
            box(g,0x996439,x-6,-30,12,12);
            box(g,0xe6b057,x-6,-30,12,4);
            box(g,0x523426,x-1,-30,2,12);
        }
        Graphics2D h=(Graphics2D)g.create();
        h.translate(fx*(1+3*swing),-39+fy*1.6);
        head(h,t,fx,fy,false);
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
        return image;
    }

    private static void arm(Graphics2D g, Pose p, int side, double fx, double fy,
                            double stride, double swing, double cast)
    {
        GamePrototype t=p.type;
        boolean tagr=t.Alignment==Race.Tagr, bow=t.bow(), main=side==-1;
        double reach=3-stride*side*5+(main ? 14:5)*swing;
        if(bow && !main) reach=10+swing*7;
        if(bow && main) reach=4-swing*7;
        double x=side*fy*12+fx*reach, y=-21+fy*reach*.52-side*fx*5-17*cast-6*swing;
        double sx=side*fy*9, sy=-30-side*fx*4;
        line(g,INK,8,sx,sy,x,y);
        line(g,cloth(t),5,sx,sy,x,y);
        oval(g,INK,sx,sy,5.5,4.7);
        oval(g,tagr ? 0x855338:t==Worker ? 0xf1bc6e:0x91aab3,sx,sy-1,4.4,3.4);
        line(g,tagr ? BRASS:PAPER,1.4,sx-3,sy-2,sx+2,sy-3);
        if(main && !bow)
        {
            double angle=-1.05+stride*.18;
            if(p.motion==ATTACK || p.motion==WORK)
                angle=-1.7+Math.max(0,1-Math.abs(4-p.frame)/3.0)*2.1;
            double len=t==Worker ? 18:23;
            double u=x+fx*Math.cos(angle)*len+side*fy*6;
            if(p.motion==IDLE || p.motion==WALK)
                u+=fx*(tagr || t==Worker ? 10:4);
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
        }
        if(!main && (t==Captain || t==Guard))
        {
            double w=5+Math.abs(fy)*4;
            poly(g,INK,x-w-1,y-9,x,y-12,x+w+1,y-9,x+w,y+5,x,y+12,x-w,y+5);
            poly(g,BRASS,x-w,y-8,x,y-10,x+w,y-8,x+w-1,y+4,x,y+10,x-w+1,y+4);
            poly(g,0x264574,x-w+2,y-7,x,y-8,x+w-2,y-7,x+w-3,y+3,x,y+8,x-w+3,y+3);
            diamond(g,GOLD,x,y-1,3);
            return;
        }
        if(!main && bow)
        {
            double u=x-6*fx, w=11*fy;
            line(g,PAPER,1,u-w,y-15,x-12*fx*swing,y);
            line(g,PAPER,1,u+w,y+15,x-12*fx*swing,y);
            QuadCurve2D arc=new QuadCurve2D.Double(u-w,y-15,x+fx*13+2,y,u+w,y+15);
            g.setStroke(new BasicStroke(4));
            g.setColor(color(INK)); g.draw(arc);
            g.setStroke(new BasicStroke(2));
            g.setColor(color(GOLD)); g.draw(arc);
            if(swing>0) line(g,PAPER,1.6,x-10*fx,y-5*fy,x+fx*12,y+6*fy);
        }
        oval(g,INK,x,y,3.7,3.7);
        oval(g,tagr ? 0x996445:0xeaac72,x,y,2.7,2.7);
    }

    private static void head(Graphics2D g, GamePrototype t, double fx, double fy, boolean blink)
    {
        boolean tagr=t.Alignment==Race.Tagr, hood=t.bow(), helm=t==Guard || t==Captain;
        boolean scout=t==Scout;
        int hair=hair(t), skin=tagr ? 0xb27b51:scout ? 0xc49668:0xf0af76;
        int shade=tagr ? 0x734834:0xb76a4b;
        if(tagr) g.scale(1.17,1);
        double a=fx*3.4;
        if(hood || t==Captain) oval(g,hair,-fx*3,0,10,11);
        oval(g,INK,0,0,9.3,10);
        oval(g,hair,0,0,8.5,9.4);
        if(fy>-.5)
        {
            double w=7.6-1.6*Math.abs(fx);
            double j=tagr ? 6.8:4.7;
            poly(g,shade,a-w,-3,a+w,-3,a+j,7,a+1,9,a-j,7);
            poly(g,skin,a-w,-4,a+w,-4,a+w-1,2,a+1,5,a-j,6);
            poly(g,0x32fff4aa,a-w,-3,a+1,-2,a-2,3,a-w+1,2);
            if(t==Guard || t==Worker || t==Chief)
                poly(g,hair,a-w,1,a-4,5,a,4,a+4,5,a+w,1,a+5,8,a,10,a-5,8);
            for(int s:new int[]{-1,1})
            {
                if(s*fx>.85) continue;
                double x=a+s*(2.9-Math.abs(fx));
                line(g,hair,tagr ? 1.65:1.15,x-s*1.6,.1,x+s*1.8,-1.1);
                if(!blink)
                {
                    oval(g,PAPER,x,1.2,1.65,.85);
                    oval(g,scout ? 0x217168:INK,x+.38*fx,1.15,.85,1);
                    oval(g,0xffffff,x+.28,1,.28,.28);
                }
                line(g,INK,.5,x-1.5,blink ? 1.45:.55,x+1.5,blink ? 1.45:.45);
            }
            poly(g,shade,a+fx,1,a-1.3+fx,3.7,a+1.2+fx,3.6);
            line(g,0x682f29,.55,a-1.8,5.6,a+2,5.4);
            if(tagr) for(int s:new int[]{-1,1})
                poly(g,PAPER,a+s*3,6,a+s*3.8,3.6,a+s*4.4,6);
            if(t==Captain) line(g,0xb15744,.45,a-4,-.9,a-3.1,3.5);
        }
        if(helm)
        {
            poly(g,INK,-10,-1,-9,-7,-4,-11,3,-11,9,-7,10,-1,a,-3);
            poly(g,0x7d99af,-9,-2,-8,-7,-3,-10,3,-10,8,-6,9,-2,a,-4);
            poly(g,0xc5dce1,-8,-3,-6,-7,0,-10,a,-4);
            line(g,BRASS,1.4,-9,-2,a,-3.6);
            line(g,GOLD,1.4,a,-3.6,9,-2);
            if(t==Captain)
            {
                poly(g,INK,0,-9,-4-fx*9,-16,-11-fx*6,-12,-7-fx*7,-19,0,-18,3,-13);
                poly(g,0xe5a344,0,-9,-4-fx*9,-16,-9-fx*6,-14,-6-fx*7,-18,0,-17,2,-13);
                line(g,GOLD,1,0,-12,-5-fx*6,-16);
            }
            diamond(g,GOLD,a,-4,2);
        }
        else if(t==Worker)
        {
            oval(g,INK,-fx,-6,12,4);
            oval(g,0xefbd64,-fx,-7,11.8,3.6);
            oval(g,0xba7135,0,-9,7,4.5);
            line(g,0xffdd85,1.5,-5,-11,1,-12);
            line(g,0x644331,1.7,-6,-7,7,-7);
        }
        else if(hood)
        {
            poly(g,INK,-10,4,-11,-4,-7,-11,1,-14,9,-9,11,0,9,7,a+6,-2,a,-4,a-6,-2);
            poly(g,cloth(t),-9,3,-10,-4,-6,-10,1,-13,8,-8,10,0,9,5,a+6,-3,a,-5,a-6,-3);
            line(g,scout ? 0xbce578:0x81d0c3,1.1,-8,0,a,-5);
            if(scout)
            {
                for(int s:new int[]{-1,1})
                {
                    poly(g,0x85b943,s*6,-6,s*14,-15,s*11,-6,s*8,-3);
                    line(g,0xf1e691,.7,s*6,-5,s*12,-12);
                }
                diamond(g,0xffd686,a,-5,2);
            }
        }
        else {
            poly(g,0x302629,-8,-3,-6,-10,-3,-9,0,-15,4,-12,8,-5);
            line(g,0xa22d28,2.5,-8,-3,8,-4);
            if(t==Chief)
            {
                poly(g,0xce5434,-5,-7,-10,-16,-4,-13,0,-19,5,-11,4,-6);
                diamond(g,GOLD,a,-4,2);
            }
            line(g,BRASS,1.4,-8,2,-8,4);
        }
    }

    BufferedImage portrait(GamePrototype type, int tick)
    {
        int frame=tick/3%28;
        BufferedImage[] frames=faces.computeIfAbsent(type,t -> new BufferedImage[28]);
        if(frames[frame]!=null) return frames[frame];
        BufferedImage image=new BufferedImage(144,144,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=brush(image);
        grad(g,0x142129,cloth(type),0,0,144,144);
        light(g,0x72ffd893,40,54,94);
        double nod=Math.sin(frame*Math.PI/14);
        g.translate(72+nod*2,78+nod*2);
        g.scale(4.4,4.4);
        oval(g,INK,0,20,20,10);
        oval(g,cloth(type),0,21,19,10);
        for(int s:new int[]{-1,1})
        {
            oval(g,0x415764,s*13,15,7,4);
            line(g,BRASS,.8,s*4,14,s*13,11);
        }
        poly(g,INK,-8,6,8,6,10,12,0,15,-10,12);
        poly(g,0x865235,-5,5,5,5,5,10,0,12,-5,10);
        diamond(g,GOLD,0,13,2);
        g.rotate(nod*.045);
        head(g,type,.24+nod*.12,.97,frame==22);
        g.dispose();
        return frames[frame]=image;
    }
}
