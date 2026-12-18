package GamePackage;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import static GamePackage.Art.*;
import static GamePackage.Kingdom.*;
import static GamePackage.PixelArt.*;

/** The bell hangs on the same corner of the longhouse at every fortification level. */
final class TownHall {
    private static final int TILE_BLUE = 0x305488, PLASTER = 0xdfae77;
    private static final int[] TOWER_X = {-59, -64, 59, 64};

    static int ringing(GameEntity hall) {
        if (hall.musterReady == 0) return -1;
        int age = hall.location.world.m.tick - (hall.musterReady - Mobilization.COOLDOWN);
        return age >= 0 && age < 4*Mission.SECOND ? age : -1;
    }

    static int bellFrame(int age) {
        return age < 0 ? -1 : (age % Mission.SECOND)*Animation.POSES/Mission.SECOND;
    }

    private static void bell(Graphics2D g, int x, int y, int age) {
        var bell = (Graphics2D)g.create();
        bell.translate(x, y);
        int frame = bellFrame(age);
        double a = frame*2*Math.PI/Animation.POSES;
        double decay = age < 0 ? 0 : Math.min(1,(4*Mission.SECOND-age)/(double)Mission.SECOND);
        double pulse = Math.sin(a)*decay;
        double clapper = Math.sin(a-.84)*decay;
        bell.rotate(.67*pulse);
        line(bell,INK,4,0,9,-7*clapper,23);
        oval(bell,0xffd469,-7*clapper,23,3,3);
        poly(bell,INK,-5,0,5,0,10,14,14,20,-14,20,-10,14);
        poly(bell,0xbb6a24,-4,1,4,1,8,15,12,18,-12,18,-8,15);
        poly(bell,0xffd867,-3,2,1,2,-1,15,-7,15);
        line(bell,0xffed9b,2,-10,17,10,17);
        bell.dispose();
        if (age < Mission.SECOND/4 || age >= 4*Mission.SECOND-Mission.SECOND/4) return;
        int t = Math.floorMod(frame-Animation.POSES/4,Animation.POSES/2);
        int r = 22+4*t;
        light(g, ((100-9*t)<<24)|0xffb33e, x, y+15, r+12);
        g.setColor(color(((234-23*t)<<24)|0xffde80));
        g.setStroke(new BasicStroke(3));
        for (int start : new int[]{-34,146}) g.drawArc(x-r,y+14-r,r*2,r*2,start,68);
    }

    private static void belfry(Graphics2D g, int x, int foot, int age, int tick, int level) {
        int y = -132;
        Depth.flank(g,x+21,y,foot,14,16,30,21,TILE_BLUE);
        if (level == 1) {
            box(g,BEAM,x-21,y,42,foot-y);
            for (int i=y; i<foot-6; i+=7) box(g,shade(0x995031,i%11),x-20,i,40,5);
            for (int s : new int[]{-1,1}) {
                int u = x+s*17;
                line(g,INK,7,u,y,u,foot);
                line(g,EDGE,3,u,y,u,foot);
                for (int i=y+6; i<foot-39; i+=35) line(g,0x5d3128,4,u,i,x-s*17,i+32);
            }
        } else blocks(g,x-21,y,42,foot-y,12,0xad9985);
        box(g,0x641d182c,x+7,y,14,foot-y);
        for (int i = y+20; i < foot-12; i+=32) {
            box(g,INK,x-7,i,8,18);
            box(g,0xffb540,x-5,i+3,4,12);
        }
        box(g,INK,x-27,y-39,54,39);
        box(g,0x593337,x-17,y-35,34,32);
        for (int s : new int[]{-1,1}) {
            int u = x+s*22;
            line(g,BEAM,7,u,y-40,u,y+1);
            line(g,EDGE,2,u-2,y-39,u-2,y);
            line(g,BEAM,6,u,y+18,u+8*s,y+3);
            line(g,GOLD,2,u-6*s,y-35,u,y-26);
        }
        box(g,INK,x-33,y-2,66,9);
        box(g,EDGE,x-32,y-1,64,3);
        roof(g,x,y-43,62,47,level == 1 ? 0x844734 : 0x284675);
        if (level >= 2) banner(g,x,y+9,53,tick);
        if (level == 3) {
            for (int s : new int[]{-1,1}) {
                line(g,GOLD,3,x+s*30,y-43,x+s*6,y-90);
                diamond(g,GOLD,x+s*30,y-46,4);
            }
        }
        line(g,GOLD,3,x,y-65,x,y-112);
        Landscape.flag(g,x,y-111,0x2362a6,tick);
        diamond(g,0xffda73,x,y-116,5);
        bell(g,x,y-32,age);
    }

    private static void wing(Graphics2D g, int x, int foot, int tick) {
        int y = foot-65;
        blocks(g,x-24,y,48,65,11,0x9e7561);
        for (int s : new int[]{-1,1}) {
            box(g,BEAM,x+s*17-4,y,8,65);
            box(g,EDGE,x+s*17-3,y,2,65);
            box(g,INK,x+s*6-4,y+11,8,19);
            box(g,0xffbd55,x+s*6-3,y+13,5,15);
        }
        blocks(g,x-11,y-76,22,57,9,0x8e5147);
        box(g,INK,x-14,y-78,28,8);
        for (int i=0; i<4; i++) {
            double u = Math.floorMod(tick+17*i,68)/68.;
            oval(g, ((int)(75-63*u)<<24)|0xd7bd9e, x+u*u*22, y-82-u*43, 4+u*7, 5+u*5);
        }
        roof(g,x,y,69,43,0x864532);
        for (int i=-2; i<=2; i++)
            poly(g,i%2==0 ? 0xc76837:0xf2c579,x+i*11-6,y+34,x+i*11+6,y+34,
                    x+i*12+6,y+45,x+i*12,y+50,x+i*12-6,y+45);
        for (int i=-1; i<=1; i++) {
            box(g,BEAM,x+i*12-5,foot-13,11,13);
            box(g,EDGE,x+i*12-4,foot-12,9,3);
        }
    }

    private static void gable(Graphics2D g, int x, int y) {
        poly(g,INK,x-53,y+7,x,y-66,x+53,y+7);
        poly(g,PLASTER,x-42,y,x,y-54,x+42,y);
        for (int s : new int[]{-1,1}) {
            line(g,BEAM,7,x,y-55,x+48*s,y+6);
            line(g,0xffc15c,3,x,y-62,x+50*s,y+3);
            line(g,BEAM,5,x+s*20,y-25,x+s*20,y);
        }
        line(g,BEAM,7,x-43,y,x+43,y);
        oval(g,INK,x,y-21,18,18);
        oval(g,0xffaa34,x,y-21,14,14);
        for (int i=0; i<8; i++) {
            double a = Math.PI*i/4;
            line(g,BEAM,2,x,y-21,x+14*Math.cos(a),y-21+14*Math.sin(a));
        }
        diamond(g,PAPER,x,y-21,6);
        light(g,0x97ffb546,x,y-21,30);
        diamond(g,GOLD,x,y-64,5);
    }

    private static void entrance(Graphics2D g, int x, int y, int open, int tick) {
        blocks(g,x-31,y-60,62,59,12,0x94684f);
        oval(g,INK,x,y-32,20,23);
        box(g,INK,x-20,y-33,40,34);
        for (int s : new int[]{-1,1}) {
            for (int j=open; j<20; j+=5) box(g,shade(0x773f31,j),x+s*j-2,y-38,4,38);
            for (int j=0; j<2; j++) box(g,BRASS,x+(s<0 ? -20:open),y-11-j*20,20-open,3);
            torch(g,x+s*28,y-8,tick,.8);
        }
        roof(g,x,y-55,78,32,TILE_BLUE);
        poly(g,INK,x-15,y-68,x+15,y-68,x+12,y-45,x,y-37,x-12,y-45);
        poly(g,AZURE,x-12,y-65,x+12,y-65,x+9,y-47,x,y-41,x-9,y-47);
        diamond(g,GOLD,x,y-55,8);
        diamond(g,PAPER,x,y-55,4);
        for (int j=0;j<4;j++) box(g,shade(0xb78d63,-j*11),x-24-j*2,y+j*4,48+j*4,3);
    }

    private static void banner(Graphics2D g, int x, int y, int length, int tick) {
        double wave = Math.sin(tick*.12+x)*2.5;
        line(g,GOLD,3,x-12,y,x+12,y);
        poly(g,INK,x-11,y+2,x+11,y+2,x+9+wave,y+length-6,x+wave,y+length,x-10+wave,y+length-6);
        poly(g,0x18477f,x-9,y+2,x+9,y+2,x+7+wave,y+length-8,x+wave,y+length-3,x-8+wave,y+length-8);
        line(g,0x5b94c4,2,x-6,y+4,x-5+wave,y+length-10);
        diamond(g,GOLD,x,y+14,6);
        line(g,GOLD,2,x,y+10,x+wave*.6,y+length-11);
    }

    private static void gallery(Graphics2D g, int x, int tick, double built, boolean fortress) {
        var wing = (Graphics2D)g.create();
        int top = fortress ? -109 : -65;
        int height = (int)((78-top+79)*built);
        wing.clipRect(x-48,78-height,96,height);
        Depth.flank(wing,x+25,top,70,12,16,30,25,TILE_BLUE);
        blocks(wing,x-25,top,50,70-top,11,0xac9881);
        box(wing,0x681b1630,x+9,top,16,70-top);
        for (int s : new int[]{-1,1}) {
            int u = x+17*s;
            blocks(wing,u-6,16,12,57,12,0x887366);
            box(wing,0xf3cb8b,u-7,16,14,4);
        }
        for (int j=top+20; j<14; j+=37) {
            for (int s : new int[]{-1,1}) {
                int u = x+s*9;
                box(wing,INK,u-4,j,8,21);
                box(wing,0xffcb69,u-2,j+3,4,14);
            }
        }
        box(wing,INK,x-30,top-5,60,15);
        for (int i=-2; i<=2; i++) blocks(wing,x+i*12-5,top-11,10,19,9,0xc3ac8e);
        if (fortress) {
            roof(wing,x,top-14,67,48,0x264778);
            for (int s : new int[]{-1,1})
                line(wing,GOLD,2,x+s*32,top-14,x+s*6,top-62);
            diamond(wing,GOLD,x,top-66,6);
        } else {
            for (int s : new int[]{-1,1}) line(wing,BEAM,6,x+s*21,top-13,x+s*21,top-40);
            roof(wing,x,top-39,69,32,TILE_BLUE);
        }
        banner(wing,x,top+9,fortress ? 60:43,tick);
        wing.dispose();
    }

    private static void gatehouse(Graphics2D g, int x, int y, int open, int tick, double built) {
        var gate = (Graphics2D)g.create();
        gate.clipRect(x-57,y-(int)(130*built),114,140);
        blocks(gate,x-40,y-74,80,74,13,0xb6a28e);
        oval(gate,INK,x,y-34,26,30);
        box(gate,INK,x-26,y-34,52,36);
        for (int i=-4; i<=4; i++) {
            int u = x+i*5;
            int top = y-52+Math.abs(i)*3;
            box(gate,0x884331,u-2,top,4,y-top);
            line(gate,0x44343b,3,u,top,u,top+31-open*2);
            diamond(gate,BRASS,u,top+31-open*2,3);
        }
        for (int s : new int[]{-1,1}) {
            int u = x+34*s;
            blocks(gate,u-10,y-78,20,78,11,0x9b8982);
            roof(gate,u,y-79,29,25,TILE_BLUE);
            diamond(gate,GOLD,u,y-108,4);
            torch(gate,u,y-13,tick,.88);
        }
        box(gate,0x39263a,x-26,y-87,52,15);
        for (int i=-2; i<=2; i++) blocks(gate,x+i*10-4,y-92,8,18,8,0xc3ad94);
        diamond(gate,INK,x,y-74,16);
        diamond(gate,GOLD,x,y-74,13);
        diamond(gate,0x903329,x,y-74,9);
        diamond(gate,PAPER,x,y-74,4);
        gate.dispose();
    }

    private static void homestead(Graphics2D g, int angle, int age, int tick, int phase) {
        int side = Integer.signum(TOWER_X[angle]);
        int x = side*34;
        blocks(g,-85,8,170,36,9,0x716056);
        for (int s : new int[]{-1, 1}) {
            int u = s*74;
            oval(g,0x30292b,u,16,19,11);
            for (int i=0; i<5; i++) {
                int v = u+(i%3-1)*8;
                int h = 2-i*5;
                oval(g,0x24352b,v,h,10,13);
                oval(g,0x49623c,v-2,h-4,9,8);
                oval(g,0x7d893e,v-4,h-7,5,3);
            }
            if (s*side > 0) {
                box(g,BEAM,u-10,15,20,18);
                box(g,EDGE,u-9,16,18,3);
                line(g,0xbd8049,3,u-8,29,u+7,17);
            }
        }
        box(g,INK,x-22,-121,44,47);
        for (int s : new int[]{-1,1}) {
            line(g,BEAM,7,x+s*20,-120,x+s*20,-79);
            line(g,EDGE,2,x+s*20-2,-120,x+s*20-2,-79);
        }
        roof(g,x,-123,59,25,0x854032);
        Landscape.flag(g,x,-161,AZURE,tick);
        int door = switch (angle) { case 0 -> 49; case 2 -> -49; default -> 0; };
        int bottom = angle == 1 ? 44 : 33;
        Depth.flank(g,56,-23,bottom,19,24,44,56,0x8c4433);
        box(g,BEAM,-59,-29,115,bottom+29);
        for (int j=-23; j<bottom-5; j+=7) box(g,shade(0xb86737,j%19),-56,j,111,5);
        for (int s : new int[]{-1,1}) {
            line(g,INK,7,s*53,-22,s*53,bottom);
            line(g,EDGE,3,s*53,-22,s*53,bottom);
            box(g,BEAM,s*34-12,-12,24,31);
            for (int k : new int[]{-1,1}) box(g,GOLD,s*34+k*4-3,-7,6,16);
            box(g,EDGE,s*34-13,12,26,4);
        }
        for (int s : new int[]{-1,1})
            line(g,BEAM,6,x+s*18,-85,x+s*18,-45);
        roof(g,0,-29,143,50,0x96462d);
        box(g,BEAM,x-26,-85,52,5);
        int u = -side*40;
        blocks(g,u-10,-93,20,36,9,0x8e5147);
        box(g,INK,u-13,-97,26,7);
        for (int i=0; i<4; i++) {
            double k = Math.floorMod(tick+17*i,68)/68.;
            oval(g, ((int)(75-63*k)<<24)|0xd7bd9e,u+k*k*23,-99-k*38,4+k*6,5+k*5);
        }
        if (angle != 3) {
            box(g,INK,door-17,bottom-39,34,40);
            for (int j=-2; j<=2; j++)
                if (phase < 0 || Math.abs(j) > 1) box(g,0x844431,door+j*6-2,bottom-37,5,37);
            roof(g,door,bottom-45,61,23,0x693331);
            diamond(g,GOLD,door,bottom-44,9);
            diamond(g,AZURE,door,bottom-44,6);
            torch(g,door-20,bottom-5,tick,.68);
            for (int i=0;i<5;i++) box(g,shade(0xac7753,-7*i),door-20-i,bottom+i*5,40+i*2,4);
        } else banner(g,0,-18,45,tick);
        for (int s : new int[]{-1,1}) {
            if (s*door > 0) continue;
            for (int i=0; i<6; i++) {
                int a = s*(38+i*8), b = 56+(i%3)*2;
                poly(g,INK,a-5,78,a-5,b,a,b-7,a+5,b,a+5,78);
                box(g,0x9d5736,a-3,b,6,18);
                line(g,EDGE,2,a-2,b,a-2,73);
            }
            line(g,BEAM,5,s*32,68,s*83,68);
        }
        bell(g,x,-114,age);
    }

    private static void bastion(Graphics2D g, int x, int foot, int tick, double built) {
        var tower = (Graphics2D)g.create();
        int high = foot-137;
        tower.clipRect(x-39, foot-(int)(built*178),78,185);
        oval(tower,INK,x,foot,34,11);
        for (int i=0; i<12; i++) {
            int v = foot-i*11;
            oval(tower,INK,x,v,32,10);
            oval(tower,0xc0ad95,x,v-2,31,9);
            box(tower,0xc0ad95,x-31,v-12,62,12);
            for (int j=-30; j<31; j++) {
                int depth = (int)(8*Math.sqrt(1-j*j/961.));
                int edge = Math.floorMod(j+10*(i%2),20);
                int tone = edge < 2 ? -74 : j < -24 ? -21 : j < -8 ? 24 : j < 6 ? 0 : j < 21 ? -39 : -76;
                box(tower,shade(0xc5b39a,tone),x+j,v+depth-10,1,10);
            }
        }
        for (int i=-1; i<=1; i++) {
            int u=x+i*19, v=high+27-Math.abs(i)*3;
            oval(tower,INK,u,v,5,6);
            box(tower,INK,u-5,v,10,26);
            box(tower,0xffbc47,u-2,v,4,22);
        }
        oval(tower,INK,x,high+3,38,13);
        oval(tower,0xeac88d,x,high,37,12);
        oval(tower,0x523946,x,high-3,32,10);
        for (int i=-2; i<=2; i++) {
            int u = x+i*15,v = high-8-i*i*2;
            blocks(tower,u-6,v,12,18,9,0xd1bb9c);
            box(tower,GOLD,u-6,v,12,3);
        }
        box(tower,INK,x-16,high+58,32,5);
        int y = high+61;
        int drift = (int)(3*Math.sin(tick*.12+x));
        poly(tower,GOLD,x-13,y,x+13,y,x+13+drift,y+49,x+drift,y+62,x-13+drift,y+49);
        poly(tower,0x8c2635,x-11,y,x+11,y,x+11+drift,y+47,x+drift,y+57,x-11+drift,y+47);
        line(tower,0xde6040,3,x-8,y+3,x-8+drift,y+44);
        diamond(tower,GOLD,x,y+21,8);
        diamond(tower,PAPER,x,y+21,4);
        line(tower,GOLD,2,x,y+28,x+drift,y+47);
        tower.dispose();
    }

    static void draw(Graphics2D g, GameEntity e, int angle, int phase, int tick) {
        blocks(g,-85,41,170,41,8,0x6a5654);
        for (int s : new int[]{-1,1}) {
            line(g,BEAM,5,s*84,52,s*84,79);
            box(g,EDGE,s*84-3,72,6,6);
        }
        int x = TOWER_X[angle];
        int side = Integer.signum(x);
        boolean near = angle == 0 || angle == 3;
        var tech = e.location.world.m.technology;
        int tier = tech.tier(e.owner);
        var study = tech.studying(e);
        double progress = tech.upgrading(e) ? 1-tech.remaining(e.owner,study)/(double)study.duration : 0;
        double gallery = tier >= 2 ? 1 : Math.clamp((progress-.12)*1.6,0,1);
        double fort = tier == 3 ? 1 : tier == 2 ? progress : 0;
        int level = tier + (progress >= .65 ? 1 : 0);
        int age = ringing(e);
        if (tier == 1 && progress < .24) {
            homestead(g,angle,age,tick,phase);
            if (progress > .025) {
                int height = (int)((progress-.025)*680);
                blocks(g,x-21,(near ? 71 : 13)-height,42,height,11,0x907361);
            }
            Kingdom.battlements(g,e,-22,69,angle);
            return;
        }
        int foot = near ? 71 : 13;
        if (!near) {
            blocks(g,x-21,foot,42,55,11,0x806054);
            for (int i = -1; i <= 1; i++) {
                box(g,BEAM,x+i*13-5,33,10,35);
                box(g,EDGE,x+i*13-4,33,3,35);
            }
            roof(g,x,32,49,21,level == 1 ? 0x844734 : TILE_BLUE);
        }
        if (!near) belfry(g,x,foot,age,tick,level);
        if (near && gallery < 1) wing(g,-x,21,tick);
        int center = -side*10;
        Depth.flank(g,center+54,-49,65,21,30,65,54,level == 1 ? 0x774039 : TILE_BLUE);
        blocks(g,center-59,-50,118,116,13,0x907361);
        box(g,PLASTER,center-59,-46,118,62);
        for (int i=-2; i<=2; i++) {
            int u = center+23*i;
            line(g,BEAM,6,u,-45,u,65);
            line(g,EDGE,2,u-2,-44,u-2,65);
            box(g,INK,u+4,-28,12,25);
            box(g,0xffbd5a,u+6,-25,8,18);
            line(g,BEAM,2,u+4,-15,u+16,-15);
        }
        box(g,BEAM,center-60,9,120,7);
        roof(g,center,-50,138,76,level == 1 ? 0x774039:TILE_BLUE);
        gable(g,center,-34);
        if (!near && gallery < 1) wing(g,-x,69,tick);
        if (gallery > 0) gallery(g,-x,tick,gallery,false);
        if (fort > .1) gallery(g,-x,tick,Math.min(1,(fort-.1)*1.35),true);
        if (near) belfry(g,x,foot,age,tick,level);
        if (fort > .06) {
            double built = Math.min(1,(fort-.06)*1.6);
            blocks(g,-85,62-(int)(built*104),170,(int)(built*104),14,0xa28e80);
            for (int s : new int[]{-1,1})
                bastion(g,s*72,s == side && near ? 78:62,tick,built);
        }
        Kingdom.battlements(g,e,-22,69,angle);
        int door = switch (angle) { case 0 -> 56; case 1 -> 0; case 2 -> -56; default -> 0; };
        if (angle != 3) {
            int open = phase<0 ? 1 : phase==1 || phase==2 ? 13 : 6;
            int y = angle == 1 ? 76 : 62;
            entrance(g,door,y,open,tick);
            if (fort > .25) gatehouse(g,door,y,open,tick,Math.min(1,(fort-.25)*1.6));
        }
        else {
            roof(g,0,27,83,31,0x794336);
            for (int i=-1; i<=1; i++) {
                box(g,INK,i*16-5,39,10,17);
                box(g,GOLD,i*16-3,41,6,13);
            }
        }
    }
}
