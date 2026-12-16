package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static GamePackage.Art.*;

class Panorama {
    static BufferedImage draw()
    {
        BufferedImage image=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=brush(image);
        Random r=new Random(71);
        grad(g,0x184250,0xffc882,0,0,1280,338);
        light(g,0xeaffd486,856,248,386);
        oval(g,0xfff0b5,856,248,78,78);
        for(int i=0;i<38;i++)
        {
            int x=r.nextInt(1280),y=100+r.nextInt(230);
            for(int j=0;j<5;j++)
                oval(g,0x23ffe3b2,x+r.nextInt(140),y+r.nextInt(9),r.nextInt(130)+20,r.nextInt(5)+1);
        }
        for(int i=0;i<3;i++)
        {
            int c=new int[]{0xad8970,0x786662,0x414f55}[i];
            int y=285+i*61;
            for(int x=-50;x<1450;x+=65)
            {
                int v=y+r.nextInt(109)-65;
                poly(g,c,x-192,y+160,x-55,v+42,x,v,x+70,v+68,x+209,y+160);
                poly(g,0x35ffda9d,x-85,v+70,x,v,x+22,v+25,x-12,v+17,x-24,v+45,x-36,v+33);
            }
            grad(g,0x01ffca83,0x8eedb879,0,y,1280,119);
        }
        grad(g,0xb7a078,0x35565c,0,470,1280,250);
        for(int i=0;i<550;i++)
        {
            int y=470+r.nextInt(250),x=770+r.nextInt(206)-y/8;
            line(g,0x65ffe1a3,1.4,x,y,x+r.nextInt(62),y);
        }
        for(int i=0;i<3;i++)
        {
            int c=new int[]{0x435858,0x243f43,0x122c31}[i];
            int y=390+i*90;
            for(int x=0;x<=1280;x+=5)
            {
                double d=Math.abs(x-776+i*45);
                if(d<40+i*40) continue;
                int v=y-(int)(d*.21)+r.nextInt(10)+(int)(14*Math.sin(x*.021));
                int base=(int)(y+98+i*25-Math.max(0,175+i*47-d)*.76);
                box(g,c,x,v,6,Math.max(1,base-v));
                tree(g,x,v,16+r.nextInt(39)+i*14,c);
            }
        }
        poly(g,0x192f35,793,720,901,571,977,488,1068,435,1280,454,1280,720);
        poly(g,0x334446,832,702,965,492,1080,463,984,552,973,607,949,586);
        poly(g,0x645343,910,595,964,491,1008,472,972,520);
        poly(g,0x243035,954,531,975,465,1180,435,1180,559,1030,539);
        g.translate(1066,488);
        g.scale(1.35,1.35);
        Landscape.tower(g,0,-12,70,152);
        Landscape.tower(g,51,2,45,103);
        Landscape.tower(g,-45,6,38,78);
        Landscape.flag(g,0,-251,RED,0);
        box(g,0x152a32,-62,0,145,12);
        g.scale(1/1.35,1/1.35);
        g.translate(-1066,-488);
        for(int i=0;i<28;i++) tree(g,1140+r.nextInt(140),580+r.nextInt(80),120+r.nextInt(190),0x152e31);
        for(int i=0;i<26;i++) tree(g,430+r.nextInt(180),738,87+r.nextInt(196),0x10282b);
        tree(g,1254,736,532,0x0c2023);
        tree(g,1170,759,370,0x0e2328);
        for(int i=0;i<8;i++)
        {
            int x=667+r.nextInt(142),y=134+r.nextInt(97),s=r.nextInt(7)+4;
            poly(g,0x443336,x-s,y-3,x-3,y-3,x,y,x+s,y-5,x,y+3);
        }
        g.setPaint(new GradientPaint(321,0,color(0xf0101e22),738,0,color(0x01101e22)));
        g.fillRect(0,0,1280,720);
        grad(g,0x010b1618,0xc809181b,0,500,1280,220);
        for(int i=0;i<60000;i++)
            box(g,i%2==0 ? 0x0cfff6bf:0x100d0b10,r.nextInt(1280),r.nextInt(720),1,1);
        g.dispose();
        return image;
    }

    private static void tree(Graphics2D g, int x, int y, int h, int c)
    {
        line(g,c,h*.027,x,y,x,y-h);
        for(int i=1;i<=7;i++)
        {
            double w=h*i*.024, v=y-h+h*i*.124;
            poly(g,c,x,v-h*.28,x-w*.62,v-h*.081,x-w,v,x-w*.23,v-h*.035,x,v,
                    x+w*.44,v-h*.027,x+w,v,x+w*.53,v-h*.112);
        }
    }
}
