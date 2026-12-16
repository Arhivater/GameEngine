package GamePackage;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;

class Landscape {
    static final int TILE=60;
    private static final int[] GRASS={0x489db447,0x41678537,0x428eab51,0x3c517133,0x457a994d};

    static BufferedImage terrain(Mission m)
    {
        BufferedImage image=new BufferedImage(1500,1500,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=brush(image);
        Random r=new Random(24);
        grad(g,0x7d964a,0x758844,0,0,1500,1500);
        for(int i=0;i<4200;i++)
            oval(g,GRASS[r.nextInt(GRASS.length)],r.nextInt(1500),r.nextInt(1500),12+r.nextInt(53),8+r.nextInt(26));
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
        for(int i=0;i<5;i++)
        {
            g.setStroke(new BasicStroke(106-i*12,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.setColor(color(0x42977542+i*0x00090806));
            g.draw(road);
        }
        for(int i=0;i<24500;i++)
        {
            int x=r.nextInt(1500),y=r.nextInt(1500);
            oval(g,i%2==0 ? 0x33303c26:0x47d9d683,x,y,r.nextInt(4)+1,1.3);
            if(i%5==1 && new Color(image.getRGB(x,y)).getRed()<150)
            {
                line(g,0x88576a30,1.6,x,y,x-2,y-4);
                line(g,0x999cbf57,1.6,x,y,x+2,y-6);
                if(i%23==1) oval(g,0xffdb73,x+2,y-6,1.7,1.7);
            }
        }
        for(int y=0;y<1500;y++)
        {
            double w=59+Math.sin(y*.025)*3+Math.cos(y*.11)*2+r.nextInt(5);
            for(int i=0;i<5;i++)
                box(g,new int[]{0x566031,0xc1ac68,0x765d3d,0x67b696,0x388f89}[i],
                        780-w-12+5*i,y,2*w+24-10*i,1.2);
        }
        for(int i=0;i<3800;i++)
        {
            int x=r.nextInt(102)+729,y=r.nextInt(1500);
            line(g,i%3==0 ? 0x4cbbf0d7:0x50225b71,1+r.nextInt(3),x,y,x+7+r.nextInt(12),y+1);
        }
        for(int[] bridge:new int[][]{{300,120},{660,180},{1140,120}})
        {
            int y=bridge[0],h=bridge[1];
            box(g,0x69312417,696,y+6,172,h);
            for(int x=696;x<864;x+=12)
            {
                box(g,0x563e32,x,y,12,h);
                box(g,r.nextBoolean() ? 0xbb8651:0xaa7448,x+1,y+2,10,h-4);
                line(g,0x66edc683,2,x+3,y+1,x+3,y+h-4);
                for(int k=0;k<4;k++)
                {
                    int v=y+10+r.nextInt(h-40);
                    line(g,0x66312118,1,x+5,v,x+6,v+21);
                }
            }
            for(int v:new int[]{y,y+h})
            {
                line(g,0x513b2b,8,696,v,864,v);
                line(g,0xc49052,4,696,v-2,864,v-2);
                for(int x=696;x<=864;x+=42)
                {
                    oval(g,0x482f22,x,v,6,7);
                    oval(g,0xe6b879,x,v-4,5,4);
                }
            }
        }
        for(GameEntity e:m.nature.PlayerEntity)
        {
            int x=e.centerX()*30,y=e.centerY()*30;
            if(e.origin==Mine) mine(g,x,y);
            if(e.origin==Rock) rock(g,x,y+17,28);
            if(e.origin==Pine) pine(g,x,y+47,106+r.nextInt(15));
        }
        g.dispose();
        return image;
    }

    private static void pine(Graphics2D g, int x, int y, int h)
    {
        oval(g,0x65314123,x+10,y-2,36,13);
        line(g,0x432d24,12,x,y,x,y-50);
        line(g,0x9d6943,5,x-3,y,x-3,y-50);
        for(int i=0;i<4;i++)
        {
            int w=34-i*5,v=y-15-i*17;
            int top=i==3 ? y-h:v-55;
            poly(g,0x193b32,x,top,x+w,v-5,x+w/2,v-5,x+w*2/3,v+1,x,v-3,x-w*.6,v+1,x-w*.5,v-6,x-w,v-2);
            poly(g,i<2 ? 0x245943:0x317453,x,top,x+w-5,v-10,x+w/3,v-11,x+1,v-5,x-w/2,v-9,x-w+4,v-8);
            poly(g,i<2 ? 0x478352:0x6ea554,x,top,x-4,v-18,x-16,v-10,x-13,v-18,x-w+3,v-7);
            line(g,0x86b45e,2,x-2,top+6,x-w/2,v-20);
        }
    }

    private static void rock(Graphics2D g, int x, int y, int r)
    {
        oval(g,0x54332924,x,y,r+3,r*.31);
        poly(g,0x434a46,x-r,y-4,x-r*.6,y-r,x+r*.4,y-r*1.25,x+r,y-4,x+.4*r,y+3,x-r*.6,y);
        poly(g,0x747c6c,x-r,y-5,x-r*.6,y-r,x+r*.4,y-r*1.25,x+.5*r,y-r*.4,x,y);
        poly(g,0xa9ac91,x-r*.9,y-7,x-r*.6,y-r,x+r*.4,y-r*1.25,x,y-r*.7);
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
        box(g,0x96836a,x-w/2,y-h,w,h-3);
        box(g,0xbfab8a,x-w/2,y-h,w*.55,h-4);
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
            box(g,0xffb949,x+i*w*.22-2,y-h+18,3,11);
        }
        poly(g,0x152b40,x-w*.69,y-h,x,y-h-w*.83,x+w*.69,y-h);
        poly(g,0x447196,x-w*.6,y-h-3,x,y-h-w*.8,x+w*.58,y-h-3);
        poly(g,0x27405f,x,y-h-3,x,y-h-w*.8,x+w*.58,y-h-3);
        for(int i=1;i<=3;i++)
            line(g,0x8996c0cb,1.7,x-w*.14*i,y-h-w*.8+w*.19*i,x+w*.14*i,y-h-w*.8+w*.19*i);
        diamond(g,GOLD,x,y-h-w*.8,3);
    }

    static void building(Graphics2D g, GameEntity e, int tick)
    {
        int x=e.centerX()*30,y=e.centerY()*30;
        oval(g,0x65262a20,x+3,y+37,e.origin.width*31,48);
        if(e.origin==Keep)
        {
            tower(g,x,y+34,80,105);
            flag(g,x,y-161,BLUE,tick);
            tower(g,x-56,y+64,46,87);
            tower(g,x+56,y+64,46,87);
            box(g,0x504237,x-39,y,78,67);
            box(g,0xbda381,x-36,y+4,72,60);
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
                line(g,BRASS,3,u-w*.84,v-32,u+w*.84,v-32);
            }
            for(int i=-10;i<=10;i++) if(Math.abs(i)>2)
            {
                int u=x+i*11,v=y+67-Math.abs(i);
                poly(g,0x4a3023,u-6,v,u-5,v-33,u,v-44,u+5,v-33,u+6,v);
                line(g,0xa66a46,5,u-2,v-32,u-2,v-4);
            }
            flag(g,x,y-164,RED,tick);
        }
    }
}
