package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;

class Panorama {
    static BufferedImage draw()
    {
        BufferedImage image=new BufferedImage(640,360,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=pixels(image);
        Random r=new Random(74);
        grad(g,0x151327,0x704258,0,0,1280,260);
        grad(g,0x704258,0xf78e49,0,260,1280,206);
        light(g,0x94ff9d59,789,312,300);
        for(int i=0;i<420;i++)
            box(g,0x92fbdeac,r.nextInt(1280),r.nextInt(240),2,r.nextInt(2)+1);
        oval(g,0xffdc90,782,261,64,64);
        oval(g,0xffedb5,782,259,59,59);
        for(int i=0;i<60;i++)
        {
            int x=r.nextInt(1250),y=100+r.nextInt(265);
            for(int j=0;j<8;j++)
                box(g,i%2==0 ? 0x22583850:0x24fe9f66,x+r.nextInt(120),y+r.nextInt(15),r.nextInt(124)+10,2+r.nextInt(5));
        }
        for(int i=0;i<4;i++)
        {
            int c=new int[]{0x9b5250,0x63384b,0x362b40,0x241e30}[i];
            int y=355+i*41;
            int v=y;
            for(int x=0;x<=1280;x+=2)
            {
                v=Math.clamp(v+r.nextInt(11)-5,y-40,y+32);
                int top=v+(int)(30*Math.cos(x*.023+i*5)+29*Math.sin(x*.011+2*i));
                box(g,c,x,top,2,Math.max(0,535-top));
                if(i>=2 && x%6==0) tree(g,x,top+7,13+r.nextInt(i*8),c);
            }
            grad(g,0x01fa7340,0x66ce5542,0,y,1280,154);
        }
        grad(g,0x995344,0x181b30,0,509,1280,211);
        for(int i=0;i<3200;i++)
        {
            int y=509+r.nextInt(212),x=r.nextInt(1280);
            int c=Math.abs(x-756)<r.nextInt(97)+4 ? 0x97ffb554:i%2==0 ? 0x82643349:0x7d281f36;
            box(g,c,x,y,2+r.nextInt(30),2);
        }
        // A watch on the far bank, seen from a vaulted gate.
        for(int i=0;i<2;i++)
        {
            for(int x=440;x<1280;x+=2)
            {
                double d=Math.abs(x-748);
                if(d<70+i*56) continue;
                int t=520-(int)(d*.21)+r.nextInt(8)+i*36;
                int c=i==0 ? 0x241e2e:0x161824;
                box(g,c,x,t,2,50+Math.max(0,(d-120)*.29));
                if(x%6==0) tree(g,x,t,21+r.nextInt(61)+i*12,c);
            }
        }
        poly(g,0x1b1821,808,598,875,425,1024,322,1208,458,1239,640,938,624);
        for(int i=0;i<110;i++)
        {
            int x=865+r.nextInt(213),y=418+r.nextInt(106);
            poly(g,i%3==0 ? 0x433042:0x2d2330,x,y,x+12,y-19,x+24,y-6,x-16,y+45);
        }
        g.translate(-41,24);
        turret(g,938,420,65,161);
        turret(g,1028,394,72,189);
        turret(g,980,415,87,229);
        turret(g,895,455,39,103);
        turret(g,1052,465,52,101);
        line(g,0x201723,3,980,112,980,57);
        poly(g,0x9b3024,981,56,1006,60,1019,58,1042,65,1031,67,1039,79,1006,80,981,75);
        diamond(g,0xffb64c,993,68,6);
        g.translate(41,-24);
        for(int i=0;i<9;i++)
        {
            int x=624+r.nextInt(139),y=206+r.nextInt(98),s=r.nextInt(7)+6;
            poly(g,0x302032,x-s,y-5,x-3,y-3,x,y,x+s,y-5,x,y+3);
        }
        for(int i=0;i<2;i++)
        {
            int c=i==0 ? 0x11151e:0x0c101b;
            for(int x=0;x<=1280;x+=10)
                if(Math.abs(x-724)>176+i*123) tree(g,x,735,r.nextInt(236)+133,c);
        }
        // Worn voussoirs, a carved pier and a lit iron basket.
        for(int i=0;i<19;i++)
        {
            double a=Math.PI*i/19,b=Math.PI*(i+1)/19;
            double radius=479+r.nextInt(13);
            poly(g,0x19151c,712+radius*Math.cos(a),478-479*Math.sin(a),
                    712+radius*Math.cos(b),478-479*Math.sin(b),712+825*Math.cos(b),478-815*Math.sin(b),
                    712+825*Math.cos(a),478-815*Math.sin(a));
            poly(g,shade(0x36262a,r.nextInt(14)-9),
                    712+(radius+18)*Math.cos(a),467-488*Math.sin(a),
                    712+(radius+18)*Math.cos(b-.009),467-488*Math.sin(b-.009),
                    712+683*Math.cos(b-.009),467-684*Math.sin(b-.009),
                    712+683*Math.cos(a),467-684*Math.sin(a));
        }
        blocks(g,0,0,520,720,52,0x28202a);
        blocks(g,1100,0,180,720,36,0x382831);
        for(int x:new int[]{512,1104})
        {
            blocks(g,x-54,0,108,665,40,0x403037);
            box(g,0x8314111c,x-54,0,21,672);
            line(g,0x6a483d,4,x+29,0,x+29,665);
            for(int y:new int[]{86,160,526,606})
            {
                blocks(g,x-76,y,150,30,30,0x483337);
                box(g,0x17111a,x-81,y+28,164,9);
                line(g,0x765040,4,x-78,y,x+75,y);
                for(int u=-55;u<=55;u+=22)
                {
                    diamond(g,0x201923,x+u,y+14,11);
                    diamond(g,0x694544,x+u,y+14,6);
                }
            }
        }
        for(int i=0;i<2200;i++)
            box(g,i%3==0 ? 0x41120b19:0x23db8a51,1050+r.nextInt(230),r.nextInt(720),r.nextInt(8)+1,r.nextInt(12)+1);
        for(int x:new int[]{1042,1085,1190,1244,548,490})
        {
            int v=x;
            for(int y=0;y<80+x%191;y+=7)
            {
                v+=r.nextInt(7)-3;
                line(g,0x202021,3,v,y,v+2,y+8);
                diamond(g,r.nextBoolean() ? 0x31332a:0x4a4829,v+r.nextInt(18)-8,y+12,3+r.nextInt(6));
            }
        }
        for(int y=665;y<720;y+=20) blocks(g,0,y,1280,20,20,0x261b22);
        box(g,0x16121a,1060,482,78,185);
        blocks(g,1054,484,88,182,32,0x483034);
        for(int y:new int[]{482,622,640}) blocks(g,1030,y,136,18,18,0x654138);
        light(g,0x85e65d13,1096,402,258);
        light(g,0x83ff8525,1080,655,156);
        for(int i=0;i<150;i++)
        {
            int x=966+r.nextInt(244),y=665+r.nextInt(58);
            box(g,0x53ff9c3e,x,y,r.nextInt(23),2);
        }
        g.setPaint(new GradientPaint(360,0,color(0xe30b0913),709,0,color(0x010f0e15)));
        g.fillRect(0,0,1280,720);
        grad(g,0x010d0b10,0xa5080710,0,586,1280,134);
        g.dispose();
        return finish(image,5);
    }

    static void hearth(Graphics2D g, int tick)
    {
        torch(g,1098,430,tick,4.4);
        poly(g,0x100d17,1028,419,1168,419,1132,482,1061,482);
        for(int j=-3;j<=3;j++)
        {
            line(g,0xa24a23,7,1098+j*19,428,1098+j*10,468);
            line(g,0xff9928,3,1098+j*19,429,1098+j*10,465);
        }
        for(int i=0;i<3;i++)
        {
            int w=72-i*12,y=415+i*27;
            box(g,0x19131b,1098-w,y,w*2,12);
            box(g,0xd97532,1098-w,y,w*2,3);
        }
    }

    private static void turret(Graphics2D g,int x,int y,int w,int h)
    {
        int top=y-h;
        blocks(g,x-w/2,top,w,h,10,0x513a40);
        box(g,0x89100e1d,x,top,w/2,h);
        box(g,0x70e48052,x-w/2,top,6,h);
        for(int i=-1;i<2;i++)
            for(int j=28;j<h-20;j+=44)
            {
                int u=x+i*w/4,v=top+j;
                box(g,0x15111b,u-5,v-5,10,21);
                if((x+i+j)%3!=0)
                {
                    box(g,0xff9a34,u-2,v,4,12);
                    light(g,0x91ff742a,u,v+5,16);
                    box(g,0xffde6f,u-1,v+2,2,8);
                }
            }
        box(g,0x19121e,x-w*.62,top-5,w*1.24,17);
        poly(g,0x131221,x-w*.69,top,x,top-w*1.34,x+w*.69,top);
        poly(g,0x342537,x-w*.68,top,x,top-w*1.34,x-6,top);
        for(int i=1;i<=9;i++)
            line(g,0x553742,2,x-w*.066*i,top-w*1.34+w*.13*i,x,top-w*1.34+w*.13*i);
        line(g,0xb05a3b,2,x-w*.69,top,x,top-w*1.34);
        diamond(g,0xe68b3d,x,top-w*1.34,4);
    }

    private static void tree(Graphics2D g, int x, int y, int h, int c)
    {
        line(g,c,h*.027,x,y,x,y-h);
        for(int i=1;i<=8;i++)
        {
            double w=h*i*.024, v=y-h+h*i*.118;
            poly(g,c,x,v-h*.22,x-w*.62,v-h*.081,x-w,v,x-w*.23,v-h*.035,x,v,
                    x+w*.44,v-h*.027,x+w,v,x+w*.53,v-h*.112);
        }
    }
}
