package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import static GamePackage.Art.*;
import static GamePackage.GamePrototype.*;

final class Regalia {
    static void cape(Graphics2D g,double fx,double fy,double wave,int coat)
    {
        double hem=-fx*12+wave*3;
        poly(g,INK,-10,-34,10,-34,hem+14,-7+wave,hem,-9,hem-14,-5-wave);
        poly(g,coat,-9,-32,9,-32,hem+12,-9+wave,hem,-12,hem-12,-7-wave);
        for(int i=-2;i<=2;i++)
            line(g,i<0 ? 0x577fbb:0x18386a,2,i*3,-29,hem+i*4,-12-Math.abs(i));
        line(g,GOLD,2,hem-11,-9-wave,hem,-12);
        line(g,GOLD,2,hem,-12,hem+11,-10+wave);
        if(fy<0) diamond(g,GOLD,hem*.6,-22,4);
    }

    static int health(GameEntity e)
    {
        return Math.clamp(4-(4*e.HitPoints+e.origin.HitPointsMax-1)/e.origin.HitPointsMax,0,3);
    }

    static void priestCollar(Graphics2D g) {
        poly(g,INK,-24,24,-19,14,-13,10,-7,9,7,9,13,10,19,14,24,24);
        poly(g,0x55274f,-24,24,-18,14,-12,11,-7,10,7,10,12,11,18,14,24,24);
        for(int side:new int[]{-1,1}) {
            poly(g,0xead8c7,side*7,9,side*14,10,side*20,13,side*17,16,side*12,15);
            line(g,0xf2bd84,1,side*8,10,side*13,14);
            line(g,0xf2bd84,1,side*13,14,side*18,14);
        }
        var front=(Graphics2D)g.create();
        front.translate(0,17.2);
        front.scale(1.43,1.07);
        priestBodice(front,.94);
        front.dispose();
    }

    static void priestBodice(Graphics2D g,double front) {
        if(front<0) {
            poly(g,0x6a365d,-7,-5,7,-5,6,6,-6,6);
            line(g,0xd18caa,1,-5,-4,0,-1);
            line(g,0xd18caa,1,0,-1,5,-4);
            return;
        }
        poly(g,0xd89b7e,-5.7,-5.3,-2.5,-6.8,2.5,-6.8,5.7,-5.3,6.1,-1.7,0,2.1,-6.1,-1.7);
        var cut=new java.awt.geom.Path2D.Double();
        cut.moveTo(-7.3,2.4);
        cut.quadTo(-8,-3.3,-4.4,-3.9);
        cut.quadTo(-1.6,-4.3,0,-.8);
        cut.quadTo(1.6,-4.3,4.4,-3.9);
        cut.quadTo(8,-3.3,7.3,2.4);
        cut.lineTo(5.2,6.8);
        cut.lineTo(0,8.5);
        cut.lineTo(-5.2,6.8);
        cut.closePath();
        g.setColor(color(0x632851));
        g.fill(cut);
        g.setColor(color(0xe4ae78));
        g.setStroke(new BasicStroke(.78f));
        g.draw(cut);
        g.setColor(color(0xb46791));
        var highlight=new java.awt.geom.Path2D.Double();
        for(int side:new int[]{-1,1}) {
            highlight.reset();
            highlight.moveTo(side*.9,.4);
            highlight.quadTo(side*4.4,-3.7,side*6.1,-.8);
            highlight.quadTo(side*7.6,1.8,side*5,2.4);
            highlight.quadTo(side*2.7,2.1,side*.9,.4);
            g.fill(highlight);
        }
        line(g,0xab638d,.8,0,2,0,7);
        diamond(g,0xffd69a,0,2.3,1.5);
    }

    static BufferedImage face(GameEntity e,int tick)
    {
        // Unequipped health determines visible wounds, so switching gear
        // alone cannot add or remove scars or change the breathing cycle.
        int max=Sprites.faceType(e.origin).HitPointsMax;
        int stage=Math.clamp(4-(4*e.HitPoints+max-1)/max,0,3),look=100+Sprites.look(e);
        double cycle=(tick+e.id*5)*(.075+.02*stage);
        double breath=Math.sin(cycle),turn=Math.sin(tick*.039+e.id);
        int hit=Math.clamp(e.hurtUntil-tick,0,8);
        var image=new BufferedImage(80,80,BufferedImage.TYPE_INT_RGB);
        var g=PixelArt.pixels(image);
        grad(g,0x3e3348,0x101329,0,0,160,160);
        light(g,0xdafb8c34,14,55,108);
        light(g,0x993574c3,151,72,81);
        g.translate(80,e.origin==Priest ? 61:78);
        double size=e.origin==Priest ? 3.62:4.35;
        g.scale(size,size);
        var shoulders=(Graphics2D)g.create();
        shoulders.translate(-turn*.8,Math.sin(cycle-.85)*.45);
        if(e.origin==Priest) priestCollar(shoulders);
        else {
            poly(shoulders,INK,-22,19,-18,12,-8,8,7,8,18,12,22,19);
            poly(shoulders,0x28569f,-22,19,-17,13,-8,9,7,9,17,13,22,19);
            for(int s:new int[]{-1,1})
            {
                if(e.origin==Worker) {
                    line(shoulders,0xa87345,2,s*8,9,s*13,18);
                    line(shoulders,0xc59459,.7,s*8.6,10,s*13.4,18);
                    continue;
                }
                if(e.origin==Militia) {
                    poly(shoulders,0x534840,s*5,12,s*12,9,s*18,13,s*12,17);
                    poly(shoulders,0x829194,s*5,12,s*12,9.5,s*17,13,s*12,15.5);
                    line(shoulders,0xbf9a64,.8,s*6,12,s*12,10);
                    continue;
                }
                poly(shoulders,s<0 ? 0x959bad:0x435078,s*5,12,s*12,9,s*18,13,s*12,17);
                line(shoulders,s<0 ? 0xffdb93:0xbe8248,.8,s*6,12,s*12,10);
                line(shoulders,0xe9a250,.8,s*12,10,s*17,13);
                diamond(shoulders,GOLD,s*10,13,1.3);
            }
            poly(shoulders,0x391e29,-7,7,7,7,6,13,0,16,-7,12);
            poly(shoulders,0x3474b6,-10,10,0,13,10,10,0,17);
            diamond(shoulders,GOLD,0,15,2);
        }
        shoulders.dispose();
        var h=(Graphics2D)g.create();
        h.translate(turn-hit*.18,breath*(.33+stage*.1)+stage*.4);
        h.rotate(turn*.035-.018*stage-hit*.015);
        double fx=.22+turn*.12;
        double blink=Math.max(0,1-Math.abs((tick+e.id)%81-66)/3.);
        Sprites.head(h,e.origin,fx,.95,Math.min(1,blink+stage*.12+hit*.11),look,Sprites.facePreset(e));
        double a=3.4*fx;
        if(stage>=1)
        {
            line(h,0x932830,.65,a-5,2,a-3.7,4.4);
            line(h,0xffaa74,.35,a-5.3,2,a-4.1,4.4);
        }
        if(stage>=2)
        {
            poly(h,0x87421d39,a+1,1,a+5,.4,a+4,3.8,a+2,3.5);
            line(h,0x6a2630,.7,a+2,6,a+2.6,8.5);
            line(h,INK,.65,a-1.6,5.9,a+.6,5.5);
            line(h,INK,.65,a+.6,5.5,a+1.9,6.2);
        }
        if(stage==3)
        {
            oval(h,0x42192a,a,6.3,2.1,1.2);
            line(h,0xead6ae,.48,a-1,5.8,a+1,5.8);
            line(h,0x692432,.81,a-4,-3.3,a-2.7,.4);
            line(h,0x90312c,.55,a-2.7,1,a-2.1,3.7+breath*.45);
            line(h,0x652536,.65,a+2,7,a+1.4,10);
        }
        if(e.poisonUntil>tick)
        {
            line(h,0x54733f,.49,a+6,-2,a+5,1.6);
            line(h,0x638d41,.49,a+5,1.6,a+6,3);
            line(h,0x72944a,.42,a+5,1.6,a+3.4,2.3);
            line(h,0x72944a,.38,a+6,3,a+4.4,4.5);
        }
        h.dispose();
        if(e.rootUntil>tick)
            for(int s:new int[]{-1,1})
                for(int i=0;i<8;i++)
                {
                    double x=s*(16-i%3),y=18-i*2.7;
                    line(g,INK,2,x,y,x-s*2,y-3);
                    line(g,0xa37038,1.2,x,y,x-s*2,y-3);
                    if(i%2==0) diamond(g,0x99bf56,x-s*2,y-3,1.25);
                }
        else if(e.protectedUntil>tick && e.poisonUntil<=tick)
            for(int s:new int[]{-1,1}) diamond(g,0x9fdfff,15*s,12+breath,1.5);
        g.dispose();
        return PixelArt.finish(image,4);
    }
}
