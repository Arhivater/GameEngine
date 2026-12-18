package GamePackage;

import java.awt.*;
import java.util.Random;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;
import static GamePackage.GamePrototype.*;

// Village of the First Kingdom. Ground coordinates are never used as sprite heights.
final class Kingdom {
    static final int SHADE=0x141324,BEAM=0x663933,EDGE=0xd58947,AZURE=0x315c98;
    static boolean human(GameEntity e)
    {
        return e.origin.Alignment==GamePrototype.Race.Human && e.location.world!=null &&
                e.location.world.m.battle.side(e)==0;
    }

    static void clipLight(Graphics2D g,GameEntity e,int r)
    {
        Map map=e.location;
        var path=new java.awt.geom.Path2D.Float();
        for(int x=e.x-r;x<=e.x+r;x++) for(int y=e.y-r;y<=e.y+r;y++)
            if(map.visible(0,x,y) && map.line(e.x,e.y,x,y) &&
                    (!map.wall(x,y) || x==e.x && y==e.y))
                path.append(new Rectangle(x*60,y*60,60,60),false);
        g.clip(path);
    }

    static void tree(Graphics2D g,int x,int y)
    {
        Random r=new Random(4711L*x+137*y);
        int kind=r.nextInt(6),h=118+kind*7,lean=r.nextInt(17)-8;
        int green=new int[]{0x386150,0x405941,0x235356,0x526135,0x345550,0x476039}[kind];
        line(g,SHADE,15,x,y,x+lean,y-h+20);
        line(g,0x754133,9,x-1,y,x+lean,y-h+20);
        line(g,0xbd7640,3,x-3,y,x+lean-2,y-h+20);
        for(int i=0;i<5;i++)
        {
            int u=x+lean*i/4,v=y-27-i*(h-67)/4,w=44-i*6+kind%3*3;
            poly(g,0x10232d,u-w-4,v,u,v-64,u+w+3,v+4,u+3,v+15);
            for(int j=0;j<20;j++)
            {
                int dx=r.nextInt(2*w)-w,top=v-42+Math.abs(dx)*37/w;
                int a=top+r.nextInt(14),c=shade(green,-28+i*5-dx/3+r.nextInt(14));
                poly(g,c,u+dx-12,a+14,u+dx/2,a-20,u+dx+10,a+9);
                line(g,shade(c,25),3,u+dx-9,a+8,u+dx/2,a-15);
                if(j%5==1) box(g,shade(c,52),u+dx-6,a+6,5,3);
            }
        }
        for(int s:new int[]{-1,1}) line(g,0x764030,4,x,y-9,x+13*s,y+4);
    }

    static void ground(Graphics2D g,Mission m)
    {
        Map map=m.map();
        TerrainLayout terrain=m.terrain();
        Rectangle clip=Camera.clip(g,map);
        for(int x=clip.x/60;x<Math.min(map.width,(clip.x+clip.width)/60+2);x++)
            for(int y=clip.y/60;y<Math.min(map.height,(clip.y+clip.height)/60+2);y++)
            {
                if(!map.visible(0,x,y)) continue;
                int seed=(x*73856093 ^ y*19349663)&0x7fffffff;
                int u=x*60,v=y*60;
                if(map.depth==1)
                {
                    if(map.wall(x,y))
                    {
                        if(map.floor[x][y]==Map.BEDROCK && y+1<map.height && map.visible(0,x,y+1) && !map.wall(x,y+1))
                        {
                            box(g,0x6510132d,u,v,60,55);
                            for(int i=0;i<5;i++)
                            {
                                int height=11+(seed/127+i*21)%18;
                                box(g,0x222033,u+12*i,v+55-height,12,height);
                                box(g,0x4a4254,u+12*i,v+55-height,11,3);
                                box(g,0x393348,u+12*i,v+58-height,4,height-4);
                            }
                            if(x%4==0)
                            {
                                g.setColor(color(0x766175));g.setStroke(new BasicStroke(6));
                                g.drawArc(u+9,v+9,42,51,0,180);
                                box(g,0x1c1c32,u+12,v+32,36,23);
                                for(int i=0;i<4;i++) box(g,0x68505b,u+14+i*9,v+30,3,25);
                            }
                        }
                        continue;
                    }
                    if(y>0 && map.wall(x,y-1)) {
                        box(g,0x780c0d23,u,v,60,16);
                        if(x%3==0)
                        {
                            blocks(g,u+2,v-49,16,56,12,0x57495d);
                            box(g,0x907359,u-2,v-46,24,5);
                            box(g,0x302336,u,v,22,9);
                        }
                    }
                    if(x==m.galleryX() && y>m.galleryY() || y==m.galleryY()+4)
                    {
                        boolean vertical=y!=m.galleryY()+4;
                        for(int i=0;i<3;i++)
                        {
                            int t=8+i*20;
                            box(g,0x9a483345,u+(vertical ? 11:t),v+(vertical ? t:11),vertical ? 38:6,vertical ? 6:38);
                        }
                        for(int t:new int[]{17,40})
                        {
                            box(g,0xaa989099,u+(vertical ? t:0),v+(vertical ? 0:t),vertical ? 3:60,vertical ? 60:3);
                            box(g,0x61202b44,u+(vertical ? t+3:0),v+(vertical ? 0:t+3),vertical ? 4:60,vertical ? 60:4);
                        }
                    }
                    if(y==m.galleryY() && Math.abs(x-m.galleryX())<=2)
                    {
                        for(int i:new int[]{8,48}) {
                            box(g,0x211c28,u+i,v+45,7,17);
                            box(g,0xcc8d54,u+i,v+44,7,4);
                        }
                        line(g,0x302133,4,u,v+46,u+60,v+46);
                        line(g,0xc17c45,1,u,v+44,u+60,v+44);
                    }
                    continue;
                }
                if(map.water[x][y] || map.solid(x,y) || map.floor[x][y]!=Map.FLOOR) continue;
                if(terrain!=null && terrain.bridge(x,y)) continue;
                boolean wet=x>0 && map.water[x-1][y] || x+1<map.width && map.water[x+1][y];
                int kind=seed%10;
                if(!wet && (kind<3 || Math.abs(y-(m.layout==null ? 41:m.layout.row))<=1)) continue;
                int hue=wet ? 0x589583:map.altitude[x][y]>0 ? 0xa29653:0x778749;
                for(int i=0;i<(wet ? 8:kind%3+1);i++)
                {
                    int tx=u+6+(seed/41+i*23)%49,ty=v+7+(seed/673+i*17)%47;
                    int sway=(int)(2.4*Math.sin(m.tick*.08+x*.7+y+i*.2));
                    for(int j=-1;j<=1;j++)
                    {
                        int h=(wet ? 15:5)+kind-j*j*3;
                        line(g,0x85202e29,3,tx+j*3,ty,tx+j*6+sway,ty-h);
                        line(g,shade(hue,12*j-14),2,tx+j*3,ty-4,tx+j*6+sway,ty-h-2);
                    }
                    if(kind==9) diamond(g,0xeeb856,tx+sway,ty-13,2);
                }
            }
        // Separate the warm playable foreground from the far bank.
        Camera camera=new Camera(m);
        Point far=camera.unproject(0,0);
        Graphics2D haze=camera.upright(g,far.x,far.y);
        grad(haze,map.depth==1 ? 0x62162442:0x46213958,0x01131b35,far.x,far.y,Game.WORLD_W,Game.WORLD_H/2);
        haze.dispose();
    }

    static void cart(Graphics2D g,GameEntity e,int x,int y,int facing,double progress)
    {
        double angle=facing*Math.PI/8;
        double dx=Math.cos(angle),dy=Math.sin(angle);
        int cx=x-(int)Math.round(dx*37+dy*15),cy=y-(int)Math.round(dy*28);
        int spread=(int)Math.round(9+Math.abs(dy)*5);
        Depth.contact(g,cx,cy+3,18);
        for(int s:new int[]{-1,1}) line(g,0xa2653e,4,cx+s*7,cy-7,x+s*6,y-16);
        poly(g,INK,cx-19,cy-25,cx-9,cy-37,cx+26,cy-37,cx+19,cy-25);
        poly(g,0x875332,cx+18,cy-26,cx+26,cy-37,cx+26,cy-16,cx+18,cy-5);
        line(g,0xe39c4a,3,cx-9,cy-36,cx+26,cy-36);
        box(g,SHADE,cx-18,cy-26,36,23);
        for(int i=0;i<3;i++) box(g,shade(0xbc7843,-i*14),cx-16,cy-24+6*i,32,5);
        if(e.cargo()!=null) for(int i=-2;i<=2;i++)
            diamond(g,e.cargo() instanceof GoldPicker ? GOLD:0x9dab76,cx+6*i,cy-26+Math.abs(i)*2-4,6);
        for(int i:new int[]{-spread,spread}) {
            oval(g,SHADE,cx+i,cy-6,9,12);
            oval(g,0x9c5e38,cx+i,cy-6,7,9);
            double fraction=Gait.moving(e) ? progress-Gait.progress(e,0):0;
            double f=(e.wheelDistance+fraction*Gait.distance(facing))/10;
            for(int spoke=0;spoke<4;spoke++) {
                double a=f+spoke*Math.PI/2;
                line(g,INK,1.4,cx+i,cy-6,cx+i+6*Math.cos(a),cy-6+8*Math.sin(a));
            }
            diamond(g,GOLD,cx+i,cy-6,3);
        }
        if(e==e.location.world.m.logistics.carrier && e.workTime==0) Workshop.crystal(g,cx,cy-32);
    }

    static int cycle(GameEntity e,int tick)
    {
        var m=e.location.world.m;
        if(tick==0) return -1;
        var study=m.technology.studying(e);
        if(study!=null) return 4*(study.duration-m.technology.remaining(e.owner,study))/study.duration;
        if(e.origin==Field) return (tick/55+e.id)&3;
        if(e.origin==Shaft)
            for(var w:e.owner.PlayerEntity)
                if(w.order!=null && w.order.target()==e && w.order.command()==Mission.Command.GATHER)
                    return w.cargo()==null ? w.location.depth==0 ? 0:1:w.location.depth==1 ? 2:3;
        if(!m.producers.isEmpty() && m.producers.peek()==e) return Math.min(3,4*(m.trainingTime()-m.training)/m.trainingTime());
        if(e.origin==Shrine && m.logistics.carrier!=null && m.logistics.carrier.order!=null &&
                m.logistics.carrier.order.target()==e) return tick/6%4;
        if(e.origin==Tower)
            for(var t:(e.owner==m.enemy ? m.TheHuman:m.enemy).PlayerEntity)
                if(t.mobile() && e.location==t.location && t.distanceTo(e)<=5 && m.world.visible(t)) return tick%25*4/25;
        if(e.origin==Shop)
            for(var t:e.owner.PlayerEntity) if(t.transport!=0 && t.distanceTo(e)<=2) return tick/7%4;
        return -1;
    }

    static void house(Graphics2D g,GameEntity e,int tick,Camera camera)
    {
        int cx=e.centerX()*30,cy=e.centerY()*30;
        int w=camera==null ? e.width()*60:camera.width(e),h=camera==null ? e.height()*60:camera.height(e);
        int angle=camera==null ? e.rotation:camera.orientation(e);
        var m=e.location.world.m;
        int p=cycle(e,tick);
        var t=e.origin;
        Graphics2D f=(Graphics2D)g.create();
        f.translate(cx,cy);
        oval(f,0x90121120,11,22,w*.6,h*.5);
        Depth.contact(f,0,h/2,w/2-4);
        poly(f,0x56100d1f,-w/2,h/2,w/2,h/2,w/2+68,h/2-46,w/2+26,-h/2,-w/2,-h/2);
        int slab=e.plinth ? 23:10;
        blocks(f,-w/2+3,h/2-slab,w-6,slab,9,0x756052);
        if (t != Keep) box(f,0x362634,-w/2+4,-h/2+5,w-8,h-slab);
        if(t==Field) {
            int lift=e.plinth ? 26:8;
            Depth.terrace(f,w,h,lift);
            if(e.plinth) {
                poly(f,0x523331,-w/2,h/2-lift,w/2,h/2-lift-14,w/2,h/2-lift+4);
                line(f,0xeba050,4,-w/2,h/2-lift+3,w/2,h/2-lift-14);
            }
            Graphics2D terrace=(Graphics2D)f.create();
            terrace.translate(0,-lift);
            terrace.shear(0,e.plinth ? -.085:0);
            farm(terrace,w,h,p,tick,angle);
            terrace.dispose();
        }
        else if(t==Shaft)
        {
            Graphics2D hoist=(Graphics2D)f.create();
            if(angle==0) mine(hoist,p,tick);
            else mineWall(hoist,angle,p,tick);

            hoist.dispose();
        }
        else if (t == Keep) TownHall.draw(f,e,angle,p,tick);
        else hall(f,e,p,tick,w,h,angle);
        if(t!=Keep && (t!=Shaft || angle!=0))
        {
            int dx=Map.dx[6-2*angle],dy=Map.dy[6-2*angle];
            int x=e.doorX()*60+30-cx,y=e.doorY()*60+30-cy;
            if(camera!=null)
            {
                Point door=camera.local(e.doorX()*60+30,e.doorY()*60+30),center=camera.local(cx,cy);
                x=door.x-center.x;
                y=door.y-center.y;
            }
            for(int i=0;i<6;i++) {
                int a=x-dx*(38-i*6),b=y-dy*(38-i*6);
                line(f,shade(0xc59057,-i*10),5,a-dy*15,b-dx*15,a+dy*15,b+dx*15);
            }
            int u=x-36*dx,v=y-36*dy;
            if(t!=Field && angle!=2)
            {
                box(f,SHADE,u-14,v-31,28,34);
                for(int s:new int[]{-1,1}) {
                    box(f,BEAM,u+s*15-3,v-34,6,36);
                    box(f,EDGE,u+s*15-3,v-34,2,36);
                }
                line(f,0x844732,6,u-20,v-32,u+20,v-32);
                line(f,0xd18b45,2,u-20,v-35,u+20,v-35);
                for(int j=0;j<3;j++) box(f,0xb89c75,u-13-j,v-5+j*4,26+j*2,3);
            }
            diamond(f,GOLD,u,v-31,5);
        }
        if(e.HitPoints<e.maxHealth()*.66)
        {
            for(int i=0;i<5;i++) line(f,INK,4,-33+i%2*9,-37+9*i,-24-i%2*9,-28+9*i);
            if(e.HitPoints<e.maxHealth()/3) torch(f,-23,0,tick,1.4);
        }
        f.dispose();
    }

    private static void farm(Graphics2D g,int w,int h,int p,int tick,int angle)
    {
        int x=-w/2,y=-h/2;
        Random soil=new Random(1373);
        box(g,0x492c2a,x+5,y+6,w-10,h-18);
        for(int i=0;i<w-16;i+=12)
        {
            int u=x+i+12;
            line(g,0x6e422f,9,u,y+9,u,y+h-18);
            line(g,0x955635,3,u-3,y+9,u-3,y+h-18);
            for(int j=0;j<h-30;j+=3)
                box(g,shade(0x865235,soil.nextInt(59)-29),u-4+soil.nextInt(8),y+9+j,3+soil.nextInt(4),3);
            if(p==0 && i>(tick%55)*w/55)
                for(int j=0;j<h-30;j+=6) line(g,0xa36b3f,2,u+soil.nextInt(7),y+9+j,u+4,y+2+j);
            for(int j=0;j<h-30;j+=12)
            {
                int v=y+17+j+soil.nextInt(6);
                if(p==1) diamond(g,0xe6b263,u,v,2);
                if(p>=2 || p<0) {
                    if(p==3 && i<(tick%55)*w/55) continue;
                    for(int k=-1;k<=1;k++) {
                        int top=v-10-soil.nextInt(13),bend=k*4+(int)(3*Math.sin(tick*.09+i*.07+j));
                        line(g,0x43252b,4,u,v,u+bend,top);
                        line(g,p==2 ? 0x6a8638:0xb26b24,3,u,v,u+bend,top);
                        diamond(g,shade(p==2 ? 0xacc653:0xf9bd47,soil.nextInt(45)-19),u+bend,top,3);
                        line(g,0xf5c15a,1,u+bend,top,u+bend+2,top-5);
                    }
                }
            }
        }
        for(int i=0;i<w;i+=24) box(g,0xc07d49,x+i,y+h-24,5,20);
        box(g,0x8a4c32,x,y+h-15,w,5);
        int tx=(angle==0 || angle==1 ? x+39:-x-39),ty=(angle==0 || angle==3 ? y+36:-y-46);
        Depth.flank(g,tx+29,ty-19,ty+24,22,24,39,29,0x8c412b);
        box(g,0x86412d,tx-29,ty-27,58,52);
        for(int i=-26;i<27;i+=9) box(g,0xc47037,tx+i,ty-23,4,43);
        box(g,INK,tx-11,ty,22,25);
        roof(g,tx,ty-19,74,39,0xa04d30);
        box(g,0xffcb69,tx+15,ty-6,7,10);
        light(g,0xaff58a25,tx+18,ty,21);
        line(g,BRASS,3,tx-24,ty-12,tx-10,ty+18);
        for(int i=0;i<3;i++)
        {
            int b=tx+(tx<0 ? 1:-1)*(24+i*12);
            box(g,0xe29b37,b-5,ty+8,11,18);
            box(g,0x90542b,b-5,ty+14,11,4);
            diamond(g,GOLD,b,ty+7,6);
        }
        if(p<0) return;
        int u=x+12+tick%55*(w-28)/55,v=y+h-24;
        oval(g,SHADE,u,v,13,5);
        box(g,AZURE,u-6,v-20,12,18);
        box(g,0xf29a60,u-5,v-28,10,9);
        oval(g,0xd78f34,u,v-29,11,4);
        if(p==0) line(g,EDGE,4,u,v-14,u-18,v);
        if(p==1) for(int i=0;i<5;i++) diamond(g,GOLD,u+4*i,v-14+i*2,2);
        if(p==2) box(g,0x8795a7,u+5,v-14,10,9);
        if(p==3) for(int i=-1;i<2;i++) line(g,GOLD,5,u+9,v-9,u+10+i*5,v-32);
    }

    private static void mineWall(Graphics2D g,int angle,int p,int tick) {
        poly(g,0x2d2935,-56,34,-65,-43,-32,-86,18,-100,62,-57,58,39);
        poly(g,0x585160,-56,-35,-32,-86,18,-100,62,-57,16,-65,-21,-44);
        poly(g,0x413b4a,-21,-44,16,-65,62,-57,58,39,14,25);
        for(int i=0;i<8;i++) {
            int x=-51+i*13,y=-22+(i*19)%39;
            poly(g,shade(0x585161,i%4*5),x-9,y+8,x,y-18,x+10,y-9,x+13,y+8);
        }
        if(angle==2) {
            line(g,BEAM,7,-46,24,-46,-26);
            line(g,BEAM,7,43,27,43,-35);
            line(g,BRASS,3,-49,-23,46,-32);
        } else {
            int side=angle==1 ? -1:1,x=side*45;
            poly(g,INK,x-17,26,x-17,-27,x+17,-39,x+17,21);
            for(int i:new int[]{-18,18}) line(g,BEAM,9,x+i,-28-(i>0 ? 9:0),x+i,25);
            line(g,EDGE,4,x-18,-28,x+18,-37);
            line(g,BRASS,3,x,23,x+side*22,33);
            torch(g,x-side*17,-16,tick,.55);
            if(p>=0) box(g,BRASS,x-8,20-p*6,16,8);
        }
    }

    private static void mine(Graphics2D g,int p,int tick)
    {
        poly(g,0x282233,-59,32,-58,-49,-38,-87,9,-108,54,-66,60,37);
        for(int i=0;i<19;i++)
        {
            int x=i*47%90-45,y=i*31%63-64+Math.abs(x)/2;
            poly(g,shade(0x5c5360,i%5*7),x-14,y+16,x-8,y-10,x+12,y-17,x+15,y+9);
            line(g,0xa48670,3,x-7,y-10,x+12,y-17);
        }
        // A recessed tunnel with timber sets, rock cheeks and a usable loading deck.
        poly(g,0x201c30,35,-79,70,-103,89,-43,80,11,45,43);
        for(int i=0;i<6;i++) {
            int x=39+i*5,y=-58+i*12;
            poly(g,shade(0x51404a,i*4),x,y,x+12,y-34,x+22,y-24,x+18,y+9,x+5,y+21);
            line(g,0xa27b63,3,x,y,x+12,y-34);
        }
        box(g,0x100e20,-35,-55,70,100);
        for(int i=3;i>=0;i--) {
            int u=i*6,v=-51-i*4;
            int c=shade(0x73402b,-i*13);
            box(g,c,u-33,v,7,92);
            box(g,c,u-33,v,60-i*7,7);
            line(g,shade(c,32),2,u-32,v,u-32,v+85);
        }
        poly(g,0x4d3025,-34,41,4,-3,26,-3,34,41);
        for(int j=0;j<10;j++) {
            int y=j*8;
            int left=-5-j*5;
            line(g,shade(0x915033,j*6),6,left,y,28+j*3,y);
            line(g,0x3e2530,2,left,y+3,28+j*3,y+3);
        }
        for(int s:new int[]{-1,1}) {
            line(g,INK,7,13+7*s,-4,27*s,78);
            line(g,0xd8ad7b,3,13+7*s,-4,27*s,78);
            Depth.contact(g,42*s,43,13);
        }
        light(g,0x88fa7321,12,-9,22);
        for(int s:new int[]{-1,1})
        {
            line(g,SHADE,10,s*53,18,s*18,-102);
            line(g,0xa8673a,6,s*53,18,s*18,-102);
            box(g,BEAM,s*32-6,-60,12,99);
            box(g,EDGE,s*32-6,-60,3,99);
            line(g,0xb28964,4,14*s,12,23*s,49);
            torch(g,s*43,6,tick,.8);
        }
        Depth.flank(g,48,-64,40,26,37,42,48,0x764331);
        box(g,BEAM,-54,-64,108,19);
        for(int i=-47;i<53;i+=14) diamond(g,0xcca466,i,-56,3);
        line(g,0x945335,6,-29,-97,28,-97);
        box(g,BEAM,-45,-56,90,13);box(g,EDGE,-45,-56,90,3);
        int y=p<0 ? -13:new int[]{7,30,-15,21}[p];
        line(g,BRASS,3,0,-103,0,y);
        oval(g,INK,0,-95,17,21);oval(g,BRASS,0,-95,13,16);
        double a=p<0 ? 0:tick*.12;
        for(int k=0;k<6;k++) line(g,BEAM,3,0,-95,12*Math.cos(a+k*1.047),-95+15*Math.sin(a+k*1.047));
        box(g,0x9b5932,-16,y,32,18);
        box(g,0xb5abab,-17,y+4,34,4);
        if(p==1) light(g,0xbaff7b23,0,15,28+tick%12);
        if(p>=2) for(int k=-1;k<=1;k++) diamond(g,GOLD,k*9+(p==3 ? 17:0),y-3,6);
    }

    static void roof(Graphics2D g,int x,int y,int w,int h,int c)
    {
        poly(g,INK,x-w/2-5,y+5,x-8,y-h-5,x+9,y-h-5,x+w/2+5,y+5);
        for(int i=0;i<h;i+=7)
        {
            int a=7+(w/2-7)*i/h,b=7+(w/2-7)*Math.min(i+7,h)/h,v=y-h+i;
            poly(g,shade(c,-23),x-a,v,x+a,v,x+b,v+8,x-b,v+8);
            poly(g,shade(c,17-i%3*8),x-a,v,x+2,v,x+5,v+6,x-b,v+6);
            line(g,shade(c,42),2,x-b,v+6,x+4,v+6);
            line(g,shade(c,-5),2,x+4,v+6,x+b,v+6);
            for(int j=-a+2;j<a;j+=11)
                box(g,shade(c,(j*7+i*19)%28),x+j,v+2,7,3);
            for(int j=-a+5+i%4;j<a;j+=12) box(g,0x50161931,x+j,v,2,6);
        }
        box(g,0xe6ae62,x-w/2,y,w,3);
        box(g,0x492434,x-w/2,y+4,w,6);
    }

    static void battlements(Graphics2D g, GameEntity e, int top, int half, int angle) {
        var tech = e.location.world.m.technology;
        int tier = tech.tier(e.owner);
        var study = tech.studying(e);
        boolean upgrading = tech.upgrading(e);
        if (!upgrading && tier == 1) return;
        int y = top - 8;
        double progress = upgrading ? 1 - tech.remaining(e.owner, study)/(double)study.duration : 1;
        int x = Map.dx[angle * 2] * 8;
        if (tier == 3 || study == Technology.Tech.FORTRESS) {
            int foundation = Math.clamp((int)(progress*310), 0, 25);
            if (foundation > 0) blocks(g, x-31, y-foundation, 62, foundation, 12, 0x82736f);
            // Fixed courses of masonry are exposed from the base upwards.
            Graphics2D tower = (Graphics2D)g.create();
            int courses = Math.clamp((int)((progress-.08)*12), 0, 8);
            int stoneTop = y-24-courses*11;
            tower.clipRect(x-36, stoneTop, 90, 11*courses);
            Depth.flank(tower, x+29, y-112, y-25, 16, 22, 38, 29, AZURE);
            blocks(tower, x-29, y-112, 58, 88, 11, 0x91857c);
            box(tower, 0x68231e38, x+7, y-112, 22, 88);
            for (int i = -1; i <= 1; i++) {
                box(tower, INK, x+16*i-4, y-95, 8, 24);
                box(tower, GOLD, x+16*i-2, y-91, 4, 17);
            }
            diamond(tower, INK, x, y-49, 21);
            diamond(tower, GOLD, x, y-49, 18);
            diamond(tower, 0x9a352d, x, y-49, 14);
            diamond(tower, PAPER, x, y-49, 7);
            tower.dispose();
            if (courses == 8) {
                for (int s : new int[]{-1, 1})
                    line(g, EDGE, 4, x+s*32, y-112, x, y-206);
                Graphics2D tiles = (Graphics2D)g.create();
                int rows = Math.clamp((int)((progress-.76)*548), 0, 118);
                tiles.clipRect(x-60, y-103-rows, 120, rows);
                roof(tiles, x, y-112, 83, 91, 0x253d71);
                for (int s : new int[]{-1,1}) {
                    line(tiles, GOLD, 3, x+s*40, y-112, x+s*7, y-203);
                    diamond(tiles, GOLD, x+s*39, y-115, 5);
                }
                line(tiles, GOLD, 3, x, y-112, x, y-203);
                diamond(tiles, GOLD, x, y-146, 9);
                diamond(tiles, 0xb33d2d, x, y-146, 5);
                tiles.dispose();
                if (progress >= .96) {
                    diamond(g, GOLD, x, y-210, 8);
                    line(g, GOLD, 2, x, y-209, x, y-227);
                }
            }
        }
        int width = tier >= 2 ? 2*half : Math.clamp((int)((progress-.05)*4*half), 0, 2*half);
        if (width > 0) {
            Graphics2D wall = (Graphics2D)g.create();
            wall.clipRect(-half, y-2, width, 28);
            blocks(wall, -half, y, 2*half, 23, 12, 0x9b8270);
            wall.dispose();
        }
        int teeth = tier >= 2 ? 10 : (int)((progress-.50)*20);
        for (int i = -half; i < half-8 && teeth-- > 0; i += 19) {
            blocks(g, i, y-14, 12, 16, 8, 0xa69783);
            box(g, 0xe7c991, i, y-14, 12, 3);
            box(g, SHADE, i+3, y+5, 5, 9);
        }
        if (upgrading) scaffold(g, y, half, angle, tier, progress);
    }

    private static void scaffold(Graphics2D g, int y, int half, int angle, int tier, double progress) {
        int side = angle == 2 || angle == 3 ? -1 : 1;
        int mast = side * (half-8);
        int height = tier == 1 ? 76 : 146;
        int deck = y + (tier == 1 ? 28 : -20 - (int)(Math.min(1, progress/.8)*4)*20);
        for (int s : new int[]{-1, 1}) {
            int post = s*(half-24);
            line(g, INK, 7, post, y+62, post, deck-12);
            line(g, EDGE, 3, post, y+62, post, deck-12);
            line(g, BEAM, 5, post, deck+32, post-s*29, deck);
        }
        box(g, BEAM, -half+9, deck, half*2-18, 8);
        box(g, EDGE, -half+9, deck, half*2-18, 2);
        int hook = mast-side*35;
        line(g, INK, 9, mast, y+36, mast, y-height);
        line(g, EDGE, 4, mast, y+36, mast, y-height);
        line(g, BEAM, 5, mast, y-height+32, hook, y-height);
        line(g, EDGE, 6, mast+side*7, y-height, hook-side*6, y-height);
        double cycle = progress * (tier == 1 ? 12 : 16);
        double phase = cycle - Math.floor(cycle);
        double lift = .5 - .5*Math.cos(2*Math.PI*phase);
        int load = y+51 - (int)((y+70-deck)*lift);
        line(g, PAPER, 1.8, hook, y-height, hook, load);
        oval(g, INK, hook, y-height, 6, 6);
        double a = lift*10;
        line(g, GOLD, 2, hook-4*Math.cos(a), y-height-4*Math.sin(a), hook+4*Math.cos(a), y-height+4*Math.sin(a));
        if (phase <= .5) {
            for (int s : new int[]{-1, 1}) line(g, PAPER, 1.5, hook, load, hook+s*11, load+10);
            blocks(g, hook-12, load+9, 24, 11, 11, 0xcbb49a);
        } else diamond(g, BRASS, hook, load, 3);
    }

    static void hall(Graphics2D g,GameEntity e,int p,int tick,int w,int h,int angle)
    {
        var t=e.origin;
        int half=w/2-10,base=h/2-13;
        int height=t==Tower ? 141:t==Shrine ? 113:t==Shop ? 76:82;
        int top=base-height;
        int color=t==Yard ? 0x546377:t==Barracks ? 0x934135:t==Shop ? 0x99492c:t==Shrine ? 0x5a467d:0x284780;
        Depth.flank(g,half,top,base,Math.min(52,w/4),Math.min(60,h/3),
                t==Barracks ? 52:74,half,color);
        blocks(g,-half,top,2*half,height,14,0x826557);
        box(g,0x58171a34,0,top,half,height);
        for(int i=-half+8;i<half;i+=26)
        {
            box(g,BEAM,i-5,top,9,height);
            box(g,0xcb8453,i-4,top,3,height);
            box(g,INK,i+6,top+19,10,24);
            box(g,p<0 ? 0xffae47:0xffd66a,i+8,top+21,6,16);
            light(g,0x9bff7924,i+11,top+30,29);
        }
        box(g,BEAM,-half,top+45,half*2,9);
        box(g,EDGE,-half,top+45,half*2,3);
        int entrance=angle;
        int door=entrance==1 ? -half+17:entrance==3 ? half-17:0;
        int open=p<0 ? 1:p==1 || p==2 ? 13:6;
        if(entrance!=2) {
            box(g,INK,door-17,base-40,34,40);
            for(int s:new int[]{-1,1}) {
                box(g,0x693832,door+(s<0 ? -15:open),base-36,15-open,36);
                box(g,EDGE,door+15*s,base-39,3,39);
            }
        } else blocks(g,-25,base-43,50,43,11,0x826557);
        if(t==Shrine) for(int s:new int[]{-1,1})
        {
            int x=s*(half-12);
            blocks(g,x-18,top-29,36,height+26,12,0x83716c);
            box(g,0x243b78,x-11,top+4,22,48);diamond(g,GOLD,x,top+23,7);
            roof(g,x,top-23,52,58,color);
            torch(g,x,base-16,tick,.72);
        }
        roof(g,0,top,w+4,t==Barracks ? 52:74,color);
        if(t!=Field)
        {
            int side=angle==3 ? -1:1;
            int edge=side*(half-16);
            box(g,0x1b2c52,edge-10,top+6,21,34);
            poly(g,0x325b8f,edge-9,top+8,edge+9,top+8,edge+9,top+42,edge,top+34,edge-9,top+42);
            diamond(g,GOLD,edge,top+19,6);
            if(angle==2) {
                blocks(g,-25,base-41,50,41,11,0x765948);
                box(g,BEAM,-22,base-29,44,8);
            }
        }
        if(t==Tower || t==Shrine) {
            int y=top-74;
            line(g,GOLD,3,0,y-43,0,y);
            Landscape.flag(g,0,y-34,AZURE,tick);
            diamond(g,GOLD,0,y-41,5);
        }
        if (t == Yard) {
            var crane = (Graphics2D)g.create();
            crane.translate(0, top - 8);
            Siege.draw(crane, Math.cos(angle*Math.PI/2+.4), Math.sin(angle*Math.PI/2+.4),
                    tick*.12, p < 0 ? 0 : (p+1)*.18, false);
            crane.dispose();
        }
        if(t==Barracks)
        {
            for(int s:new int[]{-1,1}) {
                line(g,INK,7,27*s,top+21,-27*s,top-29);
                line(g,0xe4c6a0,4,27*s,top+21,-27*s,top-29);
            }
            diamond(g,0xe7a640,0,top,20);
            diamond(g,AZURE,0,top,15);
            if(p>=0) for(int i=0;i<=p;i++) diamond(g,GOLD,-51+i*13,base-10,5);
        }
        if(t==Tower)
        {
            for(int j=-2;j<=2;j++) blocks(g,j*18-7,top+28,14,12,8,0x93786b);
            if(p>=0) {
                int u=-23+p*14;
                box(g,INK,u-7,top+15,14,13);
                line(g,GOLD,4,u,top+20,u-14,top-5);
                if(p==3) diamond(g,PAPER,u-16,top-8,6);
            }
        }
        if(t==Shrine)
        {
            for(int i=0;i<4;i++)
                diamond(g,p>=i ? GOLD:0x5a4f79,-36+i*24,base-52,6);
            light(g,0x667587ff,0,top,64);
        }
        if(t==Shop) {
            blocks(g,-half+14,top-65,25,66,9,0x684338);
            if(p>=0) for(int i=0;i<4;i++) oval(g,0x7050485c,-half+27+i*5,top-69-i*14-p*4,7+i*2,9+i*2);
        }
    }
}
