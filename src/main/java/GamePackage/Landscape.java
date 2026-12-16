package GamePackage;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;
import static GamePackage.GamePrototype.*;

class Landscape {
    static final int TILE=60;
    private static final int[][] sconces={{687,660},{873,660},{687,840},{873,840},
            {687,300},{873,420},{687,1140},{873,1260},{95,623},{277,798},{384,798},
            {1254,394},{1052,608},{996,916},{367,555},{1392,706},{136,936},{240,1123},{1170,1264}};

    // Layer low-frequency patches with clusters of individual stones and blades.
    private static double noise(int x, int y, int scale)
    {
        int a=x/scale,b=y/scale;
        double u=x%scale/(double)scale,v=y%scale/(double)scale;
        return (hash(a,b)*(1-u)+hash(a+1,b)*u)*(1-v)
                +(hash(a,b+1)*(1-u)+hash(a+1,b+1)*u)*v;
    }

    private static double hash(int x, int y)
    {
        int n=(x*227+y*277)*49357;
        n=(n^(n>>>16))*1597334677;
        return (n&255)/255.-.5;
    }

    static BufferedImage terrain(Mission m)
    {
        BufferedImage image=new BufferedImage(750,750,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=pixels(image);
        Random r=new Random(24);
        Path2D road=new Path2D.Double();
        road.moveTo(-20,750);
        road.curveTo(220,770,420,730,760,750);
        road.curveTo(1120,760,1110,630,1260,350);
        road.moveTo(760,750);
        road.curveTo(1130,760,1210,680,1560,780);
        road.moveTo(310,750);
        road.curveTo(275,533,110,620,85,564);
        road.moveTo(450,750);
        road.curveTo(585,580,600,370,750,348);
        road.lineTo(1240,312);
        road.moveTo(250,780);
        road.curveTo(90,1150,600,1205,820,1200);
        road.lineTo(1550,1150);
        for(int i=0;i<8;i++)
        {
            g.setStroke(new BasicStroke(143-i*15,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.setColor(new Color(29+i*30,0,0));
            g.draw(road);
        }
        for(int y=0;y<750;y++)
            for(int x=0;x<750;x++)
            {
                double field=86*noise(x,y,52)+42*noise(x,y,16)+26*noise(x,y,4);
                double dirt=(image.getRGB(x,y)>>16&255)+field*1.6+noise(x,y,8)*53;
                int base=field>8 ? 0x524831:0x3e392c;
                if(dirt>86) base=dirt>145 ? 0x925c3e:0x66412f;
                if(Math.abs(x-390)<36) base=0x594036;
                image.setRGB(x,y,shade(base,(int)(field*.52)));
            }
        // Only the centre of the old causeway is still paved.
        for(int y=0;y<1488;y+=18)
            for(int x=(y/18%2)*14;x<1470;x+=30)
            {
                if((image.getRGB(x/2+7,y/2+4)>>16&255)<115 || r.nextInt(8)==0) continue;
                slab(g,r,x,y);
            }
        for(int i=0;i<7900;i++)
        {
            int x=r.nextInt(1490)+4,y=r.nextInt(1490)+4;
            int c=image.getRGB(x/2,y/2);
            if((c>>16&255)>94)
            {
                int w=r.nextInt(11)+2;
                box(g,0x63211a22,x,y,w,4);
                box(g,0x42c59563,x,y-2,w-1,2);
            }
            else {
                for(int j=0;j<4;j++)
                {
                    int u=x+r.nextInt(14),v=y+r.nextInt(9);
                    line(g,0x861c2020,2,u,v,u-2,v-5);
                    line(g,r.nextBoolean() ? 0x96747727:0x86677934,2,u+2,v,u+4,v-4-r.nextInt(6));
                }
                if(i%17==0) box(g,0xd18c45,x+5,y-7,4,3);
                if(i%11==0) fern(g,r,x,y);
            }
        }
        // The narrow dark banks and stepped reflections keep water distinct at dusk.
        for(int y=0;y<1500;y+=2)
        {
            int w=56+(int)(Math.sin(y*.025)*3+Math.cos(y*.11)*2)+r.nextInt(5);
            for(int i=0;i<4;i++)
                box(g,new int[]{0x302331,0x171929,0x566162,0x25354b}[i],
                        780-w-12+5*i,y,2*w+24-10*i,2);
        }
        for(int i=0;i<4300;i++)
        {
            int x=r.nextInt(102)+729,y=r.nextInt(1500);
            box(g,i%3==0 ? 0x5481a3a2:0x68141e38,x,y,6+r.nextInt(20),2+r.nextInt(3));
        }
        for(int y=0;y<1500;y+=15)
            for(int x:new int[]{714,846})
            {
                int u=x+r.nextInt(12);
                oval(g,0x281e27,u,y,9,7);
                oval(g,0x564744,u-2,y-3,7,5);
                box(g,0x886b57,u-6,y-7,7,2);
            }

        for(int[] bridge:new int[][]{{300,120},{660,180},{1140,120}})
        {
            int y=bridge[0],h=bridge[1];
            box(g,0xb5171220,690,y+12,184,h);
            for(int x=696;x<864;x+=12)
            {
                box(g,0x251e20,x,y,12,h);
                box(g,shade(0x774a32,r.nextInt(25)-12),x+1,y+2,10,h-4);
                line(g,0x8be4a058,2,x+3,y+1,x+3,y+h-4);
                for(int k=0;k<11;k++)
                {
                    int v=y+10+r.nextInt(h-40),u=x+3+r.nextInt(7);
                    line(g,0x82442220,1,u,v,u,v+r.nextInt(30));
                }
                for(int v:new int[]{y+16,y+h-16}) box(g,0x201923,x+4,v,4,4);
            }
            for(int v:new int[]{y,y+h})
            {
                blocks(g,683,v-8,194,16,16,0x6f5750);
                for(int x:new int[]{687,873})
                {
                    box(g,0x241924,x-20,v+10,40,9);
                    blocks(g,x-16,v-29,33,40,10,0x885d4a);
                    box(g,0x6a201524,x+8,v-25,8,36);
                    box(g,0x282028,x-19,v-27,39,9);
                    box(g,0x996c49,x-19,v-30,39,5);
                    diamond(g,0x35222a,x,v-3,9);
                    diamond(g,0xbf8841,x,v-3,5);
                }
            }
        }
        for(GameEntity e:m.entities())
        {
            int x=e.centerX()*30,y=e.centerY()*30;
            if(e.mobile()) continue;
            int w=e.origin.width*28;
            oval(g,0x65130f1b,x+26,y+24,w+25,41);
            poly(g,0x55191521,x-w,y+26,x+w,y+26,x+w+48,y+98,x+33,y+82);
            if(e.origin==Mine) mine(g,x,y);
            if(e.origin==Rock)
            {
                rock(g,x,y+17,32);
                rock(g,x-18,y+22,15);
                rock(g,x+22,y+22,10);
                fern(g,r,x-2,y+22);
            }
            if(e.origin==Pine) pine(g,x,y+47,106+r.nextInt(15));
        }
        for(GameEntity e:new GameEntity[]{m.keep,m.camp})
        {
            int x=e.centerX()*30,y=e.centerY()*30;
            light(g,0x44ed7532,x,y,244);
            building(g,e);
        }
        supplies(g,262,816);
        supplies(g,395,816);
        supplies(g,1355,375);
        g.dispose();
        illuminate(image);
        return finish(image,3);
    }

    private static void supplies(Graphics2D g, int x, int y)
    {
        oval(g,0x91251b23,x+4,y,26,6);
        box(g,0x2d1c21,x-20,y-25,28,25);
        box(g,0x704126,x-18,y-23,24,21);
        for(int i=1;i<=3;i++) box(g,0x422525,x-18+6*i,y-22,2,20);
        for(int v:new int[]{y-23,y-6}) box(g,0xbe7938,x-18,v,24,4);
        line(g,0xb97337,4,x-16,y-4,x+4,y-22);
        oval(g,0x2e1d1b,x+9,y-8,11,14);
        box(g,0x945333,x+1,y-17,16,19);
        for(int i=0;i<3;i++) line(g,0x583128,2,x+4+i*5,y-14,x+4+i*5,y);
        for(int v:new int[]{y-12,y-3}) box(g,0x33262b,x-1,v,20,3);
        oval(g,0x2c1f1b,x+9,y-18,10,5);
        oval(g,0xe29d4b,x+9,y-19,9,4);
        oval(g,0x835032,x+9,y-19,6,3);
    }

    private static void slab(Graphics2D g, Random r, int x, int y)
    {
        int base=shade(0x92674b,r.nextInt(27)-13);
        int a=2+r.nextInt(5),b=2+r.nextInt(5);
        poly(g,0x513028,x,y+3,x+a,y,x+28,y,x+29,y+14,x+26,y+18,x+2,y+18);
        poly(g,base,x+1,y+a,x+a,y,x+27,y,x+28,y+14,x+25,y+16,x+2,y+15);
        line(g,shade(base,23),2,x+a,y+1,x+27-b,y+1);
        line(g,shade(base,-17),2,x+26,y+4,x+26,y+12);
        for(int i=0;i<6;i++)
            box(g,shade(base,r.nextInt(32)-18),x+4+r.nextInt(18),y+2+r.nextInt(11),2+r.nextInt(6),2);
        if(r.nextInt(5)==0)
        {
            line(g,0x704128,1,x+8,y,x+12,y+7);
            line(g,0x704128,1,x+12,y+7,x+8,y+10);
        }
    }

    private static void fern(Graphics2D g, Random r, int x, int y)
    {
        oval(g,0x771b1420,x,y,13,4);
        for(int i=-2;i<=2;++i)
        {
            int u=x+i*7,v=y-15+Math.abs(i)*4-r.nextInt(6);
            int c=shade(0x75752f,r.nextInt(38)-24);
            poly(g,0x292621,x-2,y,u-6,v+3,u,v-3,u+5,v+2,x+1,y+2);
            poly(g,c,x,y,u-5,v+1,u,v-1,u+4,v+2);
            line(g,shade(c,36),2,u,v,u-(u-x)/3,v+4);
        }
    }

    // Compute the light on the materials once. An additive glow alone would
    // flatten the brickwork, so the diffuse term scales with the albedo.
    private static void illuminate(BufferedImage image)
    {
        float[][] light=new float[750][750];
        for(int[] p:sconces)
        {
            int u=p[0]/2,v=p[1]/2-12;
            int radius=96;
            for(int y=Math.max(0,v-radius);y<Math.min(750,v+radius);y++)
                for(int x=Math.max(0,u-radius);x<Math.min(750,u+radius);x++)
                {
                    double f=Math.max(0,1-Math.hypot(x-u,y-v)/radius);
                    light[y][x]+=f*f;
                }
        }
        for(int y=0;y<750;y++)
            for(int x=0;x<750;x++)
            {
                int rgb=image.getRGB(x,y);
                double l=Math.min(1.16,light[y][x]);
                double ambient=.56+noise(x,y,86)*.38;
                int red=(int)((rgb>>16&255)*(ambient+1.1*l)+22*l+4);
                int green=(int)((rgb>>8&255)*(ambient*.94+.8*l)+8*l+2);
                int blue=(int)((rgb&255)*(ambient+.28*l)+10);
                image.setRGB(x,y,Math.min(255,red)<<16|Math.min(255,green)<<8|Math.min(255,blue));
            }
    }

    static void firelight(Graphics2D g, Mission m)
    {
        for(int[] p:sconces)
            if(p[1]>m.cameraY-90 && p[1]<m.cameraY+608)
                torch(g,p[0],p[1]-27,m.tick,1);
        for(int[] p:sconces)
        {
            if(p[0]!=687 && p[0]!=873) continue;
            int side=p[0]==687 ? 1:-1;
            for(int i=0;i<18;i++)
            {
                int v=p[1]+(p[1]==300 || p[1]==660 || p[1]==1140 ? -1:1)*(12+i*4);
                if(!m.GameMap.water[12][v/TILE]) continue;
                int u=780-side*(44-i/2)+(int)(8*Math.sin(m.tick*.18+i*7));
                int alpha=(19-i)*7;
                box(g,(alpha<<24)|0xff993a,u-9,v,12+i*11%17,2);
            }
        }
        for(GameEntity e:new GameEntity[]{m.keep,m.camp})
            flag(g,e.centerX()*30,e.centerY()*30-161,e==m.keep ? BLUE:RED,m.tick);
        for(int i=0;i<64;i++)
        {
            int y=(i*163+m.tick*2)%1500,x=733+i*43%84;
            if(m.GameMap.water[12][y/TILE]) box(g,0x7982979e,x,y,4+i%12,2);
        }
    }

    private static void pine(Graphics2D g, int x, int y, int h)
    {
        Random r=new Random(x*37L+y);
        line(g,0x23151b,14,x,y,x,y-50);
        line(g,0x70412b,5,x-3,y,x,y-55);
        for(int i=0;i<8;i++)
        {
            int w=37-i*4,v=y-11-i*12;
            int top=i==7 ? y-h:v-44;
            poly(g,0x0e1e21,x,top,x+w,v-5,x+w/2,v-5,x+w*2/3,v+1,x,v-3,x-w*.6,v+1,x-w*.5,v-6,x-w,v-2);
            for(int j=0;j<28;j++)
            {
                int u=x+r.nextInt(2*w)-w,b=v-r.nextInt(11)-Math.abs(u-x)/8;
                int c=u<x ? 0x516433:0x233d30;
                line(g,shade(c,r.nextInt(24)-14+i*2),3,x+(u-x)/2,b-16,u,b);
                box(g,u<x ? 0x919945:0x34472d,u,b-3,3,3);
            }
        }
    }
    private static void rock(Graphics2D g, int x, int y, int r)
    {
        oval(g,0x54332924,x,y,r+3,r*.31);
        poly(g,0x201d27,x-r,y-4,x-r*.6,y-r,x+r*.4,y-r*1.25,x+r,y-4,x+.4*r,y+3,x-r*.6,y);
        poly(g,0x52444a,x-r,y-5,x-r*.6,y-r,x+r*.4,y-r*1.25,x+.5*r,y-r*.4,x,y);
        poly(g,0x976f54,x-r*.9,y-7,x-r*.6,y-r,x+r*.4,y-r*1.25,x,y-r*.7);
        poly(g,0x43333a,x+r*.4,y-r*1.25,x+r*.8,y-r*.52,x+r*.45,y-r*.24,x,y-r*.47);
        line(g,0xb79066,2,x-r*.59,y-r,x+r*.31,y-r*1.23);
        line(g,0x392730,2,x-r*.2,y-r*.64,x-r*.33,y-r*.45);
        line(g,0x392730,2,x-r*.33,y-r*.45,x-r*.22,y-r*.15);
        Random random=new Random(x+y);
        for(int i=0;i<r;i++)
        {
            int u=x-r/2+random.nextInt(r),v=y-r+random.nextInt(r/2);
            box(g,i%3==0 ? 0x568b963a:0x4329191b,u,v,3+random.nextInt(4),2);
        }
    }

    private static void mine(Graphics2D g, int x, int y)
    {
        rock(g,x,y+32,58);
        rock(g,x-20,y,28);
        box(g,0x29251f,x-20,y-5,40,44);
        for(int s:new int[]{-1,1})
        {
            line(g,0x4e301e,11,x+22*s,y-9,x+22*s,y+37);
            line(g,0xc48343,6,x+22*s,y-9,x+22*s,y+37);
            line(g,0x573b29,4,x+9*s,y+28,x+16*s,y+54);
        }
        line(g,0x412b22,12,x-30,y-8,x+30,y-8);
        line(g,0xd19651,7,x-30,y-10,x+30,y-10);
        for(int i=0;i<8;i++)
        {
            int a=x+26+(i*19)%28,b=y+18+(i*23)%22;
            diamond(g,0x654927,a,b,10);
            diamond(g,0xffbf36,a,b-1,8);
            diamond(g,0xffed94,a-1,b-3,4);
        }
        light(g,0x9affbc3e,x,y+20,26);
    }

    static void flag(Graphics2D g, int x, int y, int c, int tick)
    {
        double dy=3*Math.sin(tick*.14);
        line(g,0x392c22,3,x,y-4,x,y+42);
        poly(g,c,x,y,x+18,y+3,x+36,y+dy,x+30,y+10+dy,x+37,y+20+dy,x+17,y+23,x,y+20);
        diamond(g,GOLD,x+13,y+11,5);
        diamond(g,BRASS,x,y-4,3);
    }

    static void tower(Graphics2D g, int x, int y, int w, int h)
    {
        box(g,0x32363c,x-w/2-2,y-h,w+4,h);
        blocks(g,x-w/2,y-h,w,h-3,10,0x796160);
        box(g,0x7f27192b,x+4,y-h,w*.44,h-4);
        box(g,0x53dc8347,x-w/2,y-h,w*.18,h-4);
        for(int i=9;i<h;i+=10)
        {
            line(g,0x806c5948,1,x-w/2,y-i,x+w/2,y-i);
            for(int j=-w/2+i%20;j<w/2;j+=20) line(g,0x806c5948,1,j+x,y-i,j+x,y-i-9);
        }
        box(g,0x554634,x-w/2-4,y-h-1,w+8,9);
        box(g,0xd4bf8d,x-w/2-4,y-h-1,w+8,4);
        for(int i=-1;i<2;i+=2)
        {
            box(g,INK,x+i*w*.22-3,y-h+16,6,15);
            box(g,0xffbb42,x+i*w*.22-2,y-h+18,4,11);
            light(g,0x94ff8719,x+i*w/4,y-h+22,18);
        }
        poly(g,0x152b40,x-w*.69,y-h,x,y-h-w*.83,x+w*.69,y-h);
        poly(g,0x446287,x-w*.6,y-h-3,x,y-h-w*.8,x+w*.58,y-h-3);
        poly(g,0x17253b,x,y-h-3,x,y-h-w*.8,x+w*.58,y-h-3);
        for(int i=1;i<w*.8/6;i++)
        {
            int u=x-5*i, v=(int)(y-h-w*.8+6*i);
            line(g,0x9a10142a,2,u,v,x+5*i,v);
            line(g,0x8989b1cf,1,u,v-2,x,v-2);
            for(int j=u+3;j<x+5*i;j+=10) box(g,0x86213247,j,v-6,2,6);
        }
        diamond(g,GOLD,x,y-h-w*.8,3);
    }

    static void building(Graphics2D g, GameEntity e)
    {
        int x=e.centerX()*30,y=e.centerY()*30;
        oval(g,0x65262a20,x+3,y+37,e.origin.width*31,48);
        if(e.origin==Keep)
        {
            tower(g,x,y+34,80,105);

            tower(g,x-56,y+64,46,87);
            tower(g,x+56,y+64,46,87);
            box(g,0x504237,x-39,y,78,67);
            blocks(g,x-36,y+4,72,60,10,0x99684b);
            for(int i=-3;i<=3;i++) box(g,0xe1c496,x+11*i-4,y-8,8,14);
            oval(g,0x49332b,x,y+36,23,22);
            box(g,0x49332b,x-23,y+36,46,32);
            for(int i=-3;i<=3;i++) line(g,0x866043,4,x+i*6,y+23+Math.abs(i)*2,x+i*6,y+65);
            box(g,0x302a29,x-21,y+46,42,4);
            for(int a:new int[]{-56,56})
            {
                poly(g,0x285881,x+a-12,y+15,x+a+12,y+15,x+a+12,y+47,x+a,y+57,x+a-12,y+47);
                diamond(g,GOLD,x+a,y+33,7);
            }
        }
        else {
            for(int i=-1;i<=1;i++)
            {
                int u=x+i*64, v=y+25+Math.abs(i)*18, w=i==0 ? 70:47;
                line(g,0x54392d,6,u-15,v-w*2,u+30,v);
                line(g,0x54392d,6,u+15,v-w*2,u-30,v);
                poly(g,0x56352c,u-w,v,u-w*.87,v-31,u,v-w*1.9,u+w*.87,v-31,u+w,v);
                poly(g,0xcd643b,u-w*.87,v-34,u,v-w*1.85,u+w*.87,v-34);
                poly(g,0xe99857,u-w*.8,v-37,u,v-w*1.85,u-w*.3,v-37);
                poly(g,0x8e3729,u+w*.8,v-37,u,v-w*1.85,u+w*.22,v-37);
                poly(g,INK,u-16,v,u,v-w*.96,u+16,v);
                for(int sign:new int[]{-1,1})
                {
                    line(g,0x874624,2,u,v-w*1.85,u+w*.42*sign,v-34);
                    line(g,0x632625,3,u+sign*7,v-w*1.51,u+sign*(w-4),v-5);
                    for(int j=0;j<4;j++) diamond(g,0xffbd63,u+sign*(14+j*7),v-28,3);
                }
                line(g,BRASS,3,u-w*.84,v-32,u+w*.84,v-32);
            }
            for(int i=-10;i<=10;i++) if(Math.abs(i)>2)
            {
                int u=x+i*11,v=y+67-Math.abs(i);
                poly(g,0x4a3023,u-6,v,u-5,v-33,u,v-44,u+5,v-33,u+6,v);
                line(g,0xa66a46,5,u-2,v-32,u-2,v-4);
            }

        }
    }
}
