package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static GamePackage.Art.*;

// Paint directly on a coarse pixel grid. Light, surface texture and the UI
// use separate resolutions so labels can stay legible on a small display.
class PixelArt {
    static Graphics2D pixels(BufferedImage image)
    {
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.scale(.5,.5);
        return g;
    }

    static int shade(int c, int amount)
    {
        int r=Math.clamp((c>>16&255)+amount,0,255);
        int g=Math.clamp((c>>8&255)+amount,0,255);
        int b=Math.clamp((c&255)+amount,0,255);
        return (r<<16)|(g<<8)|b;
    }

    static BufferedImage finish(BufferedImage image, int grain)
    {
        int width=image.getWidth(),height=image.getHeight();
        Random random=new Random(4096);
        for(int y=0;y<height;y++)
            for(int x=0;x<width;x++)
            {
                int rgb=image.getRGB(x,y);
                if((rgb>>>24)==0) continue;
                int dither=(x+y)%2==0 ? 2:-2;
                int noise=random.nextInt(grain*2+1)-grain;
                int c=shade(rgb,noise+dither);
                image.setRGB(x,y,(rgb&0xff000000)|(c&0xf8f8f8)|0x030304);
            }
        BufferedImage out=new BufferedImage(width*2,height*2,image.getType());
        Graphics2D g=out.createGraphics();
        g.drawImage(image,0,0,width*2,height*2,null);
        g.dispose();
        return out;
    }

    static void blocks(Graphics2D g, int x, int y, int width, int height, int row, int c)
    {
        Random r=new Random(x*373L+y);
        box(g,0x211c23,x,y,width,height);
        for(int j=0;j<height;j+=row)
        {
            int h=Math.min(row,height-j);
            for(int i=0;i<width;)
            {
                int w=Math.min(width-i,row+r.nextInt(2*row));
                int base=shade(c,r.nextInt(27)-13);
                box(g,base,x+i,y+j,w-1,h-1);
                line(g,shade(base,22),1,x+i,y+j,x+i+w-2,y+j);
                for(int k=0;k<w*h/38;k++)
                {
                    int u=x+i+r.nextInt(w),v=y+j+r.nextInt(h);
                    box(g,shade(base,r.nextInt(42)-24),u,v,1+r.nextInt(4),2);
                }
                i+=w;
            }
        }
    }

    static void torch(Graphics2D g, int x, int y, int tick, double size)
    {
        Graphics2D f=(Graphics2D)g.create();
        f.translate(x,y);
        f.scale(size,size);
        int t=tick/2+x,lean=(int)(4*Math.sin(t*.85));
        light(f,0x55ff6514,0,-12,80+lean);
        light(f,0x91ff9815,0,-9,41+lean);
        line(f,0x211821,7,0,18,0,-5);
        line(f,0x9b5631,2,-1,17,-1,0);
        box(f,0x3e2723,-6,-3,13,9);
        line(f,0xf5a248,2,-6,-3,6,-3);
        for(int i=-1;i<2;++i)
        {
            int h=17+(int)(6*Math.cos(t*1.6+i*5))-Math.abs(i)*3;
            poly(f,0xf55413,-5,-4,i*6-3,-10,i*4+lean,-h-9,i*6+4,-13,5,-4);
            poly(f,0xffb514,-4,-4,i*5-2,-12,i*5+lean,-h-4,i*5+2,-11,4,-4);
        }
        poly(f,0xfffec1,-4,-4,-3,-9,lean,-20,4,-10,3,-4);
        for(int i=0;i<6;++i)
        {
            int z=Math.floorMod(tick*2+17*i+x,52);
            box(f,z<27 ? 0xffc64a:0xdf5c1e,Math.sin(z*.12+i)*z*.29,-z-10,1.2,1.2);
        }
        f.dispose();
    }

    static void bevel(Graphics2D g, int x, int y, int w, int h, int trim)
    {
        frame(g,0x0f0b10,x-2,y-2,w+4,h+4);
        frame(g,0x261919,x-1,y-1,w+2,h+2);
        frame(g,trim,x,y,w,h);
        box(g,0x34ffe7ad,x+1,y+1,w-2,2);
        box(g,0x970c090d,x+1,y+h-3,w-2,3);
        for(int u:new int[]{x+2,x+w-5})
            for(int v:new int[]{y+2,y+h-5})
            {
                box(g,0x120f16,u-1,v-1,5,5);
                box(g,trim,u,v,3,3);
                box(g,0xffda92,u,v,2,1);
            }
    }

    static BufferedImage slate(int w, int h)
    {
        BufferedImage image=new BufferedImage(w/2,h/2,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=pixels(image);
        grad(g,0x342b2c,0x17141c,0,0,w,h);
        Random r=new Random(32);
        for(int i=0;i<w*h/58;i++)
        {
            int x=r.nextInt(w),y=r.nextInt(h);
            box(g,i%2==0 ? 0x1dbe7745:0x350d0a11,x,y,r.nextInt(14)+1,r.nextInt(6)+1);
        }
        g.dispose();
        return finish(image,3);
    }
}
