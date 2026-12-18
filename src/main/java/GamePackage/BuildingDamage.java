package GamePackage;

import java.awt.Graphics2D;
import java.awt.AlphaComposite;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;

/** Uses the same HP bands as Regalia. Rendering never changes hit points. */
final class BuildingDamage {
    static boolean structure(GamePrototype type) {
        return type == Camp || type.building != Building.NONE && type != Mine;
    }

    private static void fracture(Graphics2D g, int x, int y, int sign, boolean crop) {
        oval(g,0x7930201b,x,y+7,15,10);
        if (crop) {
            for (int i = -2; i <= 2; i++)
                line(g,0x412620,3,x+i*5,y+10,x+i*5+sign*7,y+3);
            return;
        }
        int[] path = {0, 0, 6, 8, 2, 13, 10, 23, 8, 30};
        for (int i = 2; i < path.length; i+=2) {
            int u = x+sign*path[i-2], v = y+path[i-1];
            line(g,0xd89767,4,u+1,v,x+sign*path[i]+1,y+path[i+1]);
            line(g,INK,3,u,v,x+sign*path[i],y+path[i+1]);
        }
        line(g,INK,2,x+2*sign,y+13,x-8*sign,y+18);
    }

    static void hearth(Graphics2D graphics, int x, int y, int frame, int damage, double scale) {
        if (damage < 2) return;
        var g = (Graphics2D)graphics.create();
        g.translate(x,y);
        g.scale(scale,scale);
        smoke(g,0,0,Math.floorMod(frame,Animation.POSES),damage == 3);
        g.dispose();
    }

    private static void smoke(Graphics2D g, int x, int y, int frame, boolean fire) {
        for (int i = 0; i < 5; i++) {
            double t = (frame+i*3)%Animation.POSES/(double)Animation.POSES;
            int opacity = (int)((fire ? 176 : 134)*(1-t));
            oval(g,(opacity<<24)|0x302b34,x+18*t*t+4*Math.sin(i+5*t),y-56*t,6+10*t,6+12*t);
        }
        if (!fire) return;
        double phase = frame*2*Math.PI/Animation.POSES;
        light(g,0x99ff6423,x,y-9,38+(int)(4*Math.sin(phase)));
        oval(g,0x9d4c2016,x,y,16,5);
        for (int i = -2; i <= 2; i++) {
            double wave = phase+i*2.35;
            double u = x+i*5+Math.sin(wave);
            double h = 32+6*Math.cos(wave)+4*Math.sin(2*wave)-7*Math.abs(i);
            double bend = 5*Math.sin(wave)+3;
            double mid = u-3*Math.cos(wave);
            poly(g,0xe64619,u-6,y,u-5,y-h*.33,mid-3,y-h*.58,u+bend,y-h,
                    mid+3,y-h*.51,u+6,y-6,u+4,y+2);
            poly(g,0xff9823,u-4,y,mid-2,y-h*.5,u+bend*.7,y-h*.8,
                    mid+2,y-h*.43,u+4,y,u,y+3);
            poly(g,0xffec8b,u-3,y,mid,y-h*.45,u+3,y+1);
            double rise = Math.floorMod(frame+i*3,Animation.POSES)/(double)Animation.POSES;
            diamond(g,GOLD,u+10*rise+3*Math.sin(wave),y-17-36*rise,2*(1-rise));
        }
    }

    // Cut only the structure layer. The terrain and units behind a breach stay intact.
    private static final int X = 210, Y = 316;
    private static final ThreadLocal<BufferedImage> layer = ThreadLocal.withInitial(() ->
            new BufferedImage(2*X,520,BufferedImage.TYPE_INT_ARGB_PRE));

    static void render(Graphics2D g, GameEntity e, int cx, int cy, int width, int height, int tick,
                       Consumer<Graphics2D> paint) {
        int stage = Regalia.health(e);
        if (stage == 0 || !structure(e.origin)) {
            paint.accept(g);
            return;
        }
        var image = layer.get();
        var local = Art.brush(image);
        local.setComposite(AlphaComposite.Clear);
        local.fillRect(0,0,image.getWidth(),image.getHeight());
        local.setComposite(AlphaComposite.SrcOver);
        local.translate(X-cx,Y-cy);
        paint.accept(local);
        local.translate(cx,cy);

        boolean light = e.origin == Lamp;
        int direction = e.id%2 == 0 ? 1 : -1;
        int x = light ? 1 : direction*Math.min(44,width/4);
        int y = roofLine(image,x);
        // Narrow or tapered structures can end well inside their footprint.
        while (y == Integer.MAX_VALUE && x != 0) {
            x /= 2;
            y = roofLine(image,x);
        }
        if (y != Integer.MAX_VALUE) {
            breach(local,x,y,stage,light ? .30 : Math.min(1,width/140.));
            if (stage == 3 && !light && Math.abs(x) >= 24) {
                int opposite = roofLine(image,-x);
                if (opposite != Integer.MAX_VALUE) breach(local,-x,opposite,2,1.0);
            }
        }
        int foot = light ? 13 : height/2-5;
        int spread = light ? 4 : Math.min(57,width/3);
        rubble(local,direction*spread,foot,stage,light ? .4 : Math.min(1.25,width/100.));
        if (stage == 3 && !light) rubble(local,-direction*spread,foot,2,1.0);
        effects(local,e,width,tick,stage);
        local.dispose();
        g.drawImage(image,cx-X,cy-Y,null);
    }

    private static int roofLine(BufferedImage image, int x) {
        // Ignore thin poles, smoke, ambient light and the contact shadow.
        for (int y=-255; y<70; y++) {
            int solid = 0;
            for (int dx=-6; dx<=6; dx+=3) {
                if ((image.getRGB(X+x+dx,Y+y)>>>24)>225 &&
                        (image.getRGB(X+x+dx,Y+y+10)>>>24)>225) solid++;
            }
            if (solid>=4) return y;
        }
        return Integer.MAX_VALUE;
    }

    private static void breach(Graphics2D g, int x, int y, int stage, double scale) {
        var cut = (Graphics2D)g.create();
        cut.translate(x,y);
        cut.scale((x<0 ? -1 : 1)*scale,scale);
        int r = stage*11, d = stage*21;
        cut.setComposite(AlphaComposite.Clear);
        poly(cut,0xffffff,-r,-360,r+5,-360,r+3,d*.4,r-3,d*.42,r-5,d-4,2,d+4,
                -4,d,-r+4,d*.75,-r+6,d*.48,-r,d*.36);
        cut.setComposite(AlphaComposite.SrcOver);
        poly(cut,0x211920,-r,d*.36,-r+8,d*.5,-4,d*.68,4,d*.55,r-3,d*.42,
                r-5,d+1,3,d+9,-r+2,d*.83);
        line(cut,0xa57452,3,-r+1,d*.4,-6,d*.65);
        line(cut,0x6a4839,4,0,d*.85,r-5,d*.53);
        if (stage >= 2) {
            line(cut,INK,7,-r+6,d*.58,-r+2,2);
            line(cut,0xb77942,3,-r+6,d*.58,-r+2,2);
            line(cut,INK,6,6,d*.7,r-5,d*.25);
            line(cut,0xd18c52,2,6,d*.7,r-5,d*.25);
        }
        cut.dispose();
    }

    static void rubble(Graphics2D g, int x, int y, int stage, double scale) {
        var pile = (Graphics2D)g.create();
        pile.translate(x,y);
        pile.scale(scale,scale);
        oval(pile,0x84151a21,0,2,stage*11,stage*4);
        for (int i=0; i<stage*5; i++) {
            int u = (i*13+5)%(stage*19)-stage*9+i%3*3;
            int v = (i*7)%11-5-i*stage/2;
            int r = 2+stage+i%5;
            poly(pile,INK,u-r-2,v,u-r,v-r-1,u+2,v-r-2,u+r+2,v,u+2,v+4,u-r,v+3);
            poly(pile,i%3==0 ? 0x9d7351 : 0x83716a,u-r,v,u-r+2,v-r,u+2,v-r,u+r,v,u,v+2);
            line(pile,0xd5b18c,1.5,u-r+2,v-r,u+1,v-r);
        }
        if (stage >= 2) {
            line(pile,INK,7,-19,4,7,-5);
            line(pile,0xb67943,4,-19,3,7,-6);
        }
        pile.dispose();
    }

    private static void effects(Graphics2D graphics, GameEntity e, int width, int tick, int stage) {
        boolean field = e.origin == Field;
        int d = Math.min(42,width/5);
        var g = (Graphics2D)graphics.create();
        if (e.origin == Lamp) g.scale(.43,.43);
        int y = field || e.building > 0 ? 0 : -20;
        fracture(g,-d,y,1,field);
        int frame = Math.floorMod(tick/2+e.id,Animation.POSES);
        if (stage >= 2) {
            fracture(g,d,y+8,-1,field);
            smoke(g,-d,y,frame,stage == 3);
        }
        if (stage == 3) {
            oval(g,0xaf30171a,d,y+18,18,8);
            smoke(g,d,y+14,(frame+7)%Animation.POSES,true);
        }
        g.dispose();
    }
}
