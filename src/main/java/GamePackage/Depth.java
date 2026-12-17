package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.List;
import static GamePackage.GamePrototype.*;
import static GamePackage.Art.*;
import static GamePackage.PixelArt.*;

/** Painter order uses the moving feet, or the near edge of a fixed footprint. */
final class Depth {
    private final BufferedImage layer=new BufferedImage(600,680,BufferedImage.TYPE_INT_ARGB_PRE);

    private final java.util.LinkedHashMap<Integer,BufferedImage> trees=new java.util.LinkedHashMap<>(64,.75f,true) {
        protected boolean removeEldestEntry(java.util.Map.Entry<Integer,BufferedImage> e) {return size()>192;}
    };

    void object(Graphics2D world,Mission m,GameEntity e,List<GameEntity> visible,Camera camera) {
        int x=e.centerX()*30,y=e.centerY()*30,base=camera.foot(e);
        Point center=camera.local(x,y);
        int treeY=y+camera.height(e)/2-6;
        int half=camera.width(e)/2;
        Graphics2D floor=(Graphics2D)world.create();
        if(e.origin==Lamp) Kingdom.clipLight(floor,e,4);
        Graphics2D g=camera.upright(floor,x,y);
        floor.dispose();
        int height=e.origin==Pine ? 160:e.origin==Field ? 190:e.origin==Lamp ? 65:320;
        // Cut a local translucent window only where a foreground object covers a unit.
        // Composite the finished object once, so overlapping shingles don't build opacity.
        BufferedImage tree=e.origin==Pine ? trees.computeIfAbsent(x*16384+treeY,key->{
            var im=new BufferedImage(136,208,BufferedImage.TYPE_INT_ARGB_PRE);
            var brush=im.createGraphics();
            brush.translate(68-x,180-treeY);
            contact(brush,x,treeY,24);
            Kingdom.tree(brush,x,treeY);
            brush.dispose();
            return im;
        }):null;
        boolean overlap=false;
        for(var unit:visible) {
            if(!unit.mobile() || camera.foot(unit)>=base) continue;
            Point feet=camera.local(camera.unitX(unit),camera.unitY(unit));
            if(feet.y+19-camera.unitRise(unit)>=base-height && Math.abs(center.x-feet.x)<=half+67) {
                overlap=true;
                break;
            }
        }
        if(!overlap) {
            if(tree!=null) g.drawImage(tree,x-68,treeY-180,null);
            else Workshop.structure(g,e,m.tick,camera);
            g.dispose();
            return;
        }
        Graphics2D f=layer.createGraphics();
        f.setComposite(AlphaComposite.Clear);
        f.fillRect(0,0,layer.getWidth(),layer.getHeight());
        f.setComposite(AlphaComposite.SrcOver);
        f.translate(300-x,385-y);
        if(tree!=null) f.drawImage(tree,x-68,treeY-180,null);
        else Workshop.structure(f,e,m.tick,camera);
        for(var unit:visible) {
            if(!unit.mobile() || camera.foot(unit)>=base) continue;
            Point feet=camera.local(camera.unitX(unit),camera.unitY(unit));
            int u=x+feet.x-center.x,v=y+feet.y-center.y+19-camera.unitRise(unit);
            if(Math.abs(x-u)>half+67 || feet.y+19-camera.unitRise(unit)<base-height) continue;
            f.setComposite(AlphaComposite.DstOut);
            for(int i=0;i<6;i++) {
                f.setColor(new Color(0,0,0,unit==m.active() ? 63:43));
                f.fillOval(u-47+i*4,v-113+i*4,94-8*i,147-i*8);
            }
        }
        f.dispose();
        g.drawImage(layer,x-300,y-385,null);
        g.dispose();
    }

    static void contact(Graphics2D g,int x,int y,int radius) {
        for(int i=4;i>=0;i--) oval(g,0x3913091b,x+i*2,y+2,radius+i*4,4+i*4);
    }

    // Receding masonry and roof planes share a single depth vector.
    static void flank(Graphics2D g,int x,int top,int bottom,int run,int rise,int roof,int half,int color) {
        poly(g,INK,x,top,x+run,top-rise,x+run,bottom-rise,x,bottom);
        for(int i=0;i<run;i++) {
            int u=x+i,v=top-i*rise/run;
            for(int j=0;j<bottom-top;j+=13) {
                int k=(i+j/13%2*9)%18;
                int c=k<2 ? 0x251d30:shade(0x513a3c,(i/18+j/13)%3*5-i*14/run);
                box(g,c,u,v+j,1,Math.min(11,bottom-top-j));
                box(g,0x785349,u,v+j,1,2);
            }
        }
        for(int i=9;i<run-3;i+=18) {
            int u=x+i,v=top-i*rise/run;
            box(g,INK,u-4,v+14,9,25);
            box(g,0xef8839,u-2,v+17,4,17);
            box(g,0xffdc84,u-2,v+23,2,9);
            line(g,0x241d2c,2,u-3,v+26,u+3,v+23);
        }
        poly(g,INK,x-half,top-roof,x-half+run,top-roof-rise,x+run+6,top-rise,x+5,top+7);
        for(int i=0;i<roof;i+=8) {
            int a=x-half+half*i/roof,b=top-roof+i;
            int d=half*8/roof;
            poly(g,shade(color,-8+i%3*6),a,b,a+run,b-rise,a+run+d,b-rise+7,a+d,b+7);
            line(g,shade(color,44),2,a+d,b+6,a+d+run,b+6-rise);
            for(int j=5+i%3;j<run;j+=12)
                line(g,0x66171b32,2,a+j,b-rise*j/run,a+j+d,b-rise*j/run+6);
        }
        line(g,BRASS,3,x-half,top-roof,x-half+run,top-roof-rise);
        line(g,0xb06539,5,x,top+3,x+run,top+3-rise);
        line(g,0x30222b,5,x+run,top+7-rise,x+run,bottom-rise);
    }

    static void terrace(Graphics2D g,int w,int h,int lift) {
        int x=-w/2,y=h/2-lift-9;
        blocks(g,x,y,w,lift+10,10,0x644442);
        for(int i=0;i<w;i+=24) {
            box(g,0x312431,x+i,y,7,lift+9);
            box(g,0xa47445,x+i,y,4,lift+6);
            box(g,0xe5a553,x+i,y,7,3);
        }
        box(g,0xe2a85d,x,y,w,4);
        box(g,0x80160f20,x,y+5,w,5);
    }
}
