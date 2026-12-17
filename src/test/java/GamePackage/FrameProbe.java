package GamePackage;

import java.awt.EventQueue;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import static GamePackage.GamePrototype.*;

// Diagnostic only. Do not compare the software renderer to a player's display.
public class FrameProbe {
    static void measure(Game g,int size,int width,int height,boolean night)
    {
        Mission m=size==80 ? new Mission():Skirmish.start(128,1627,0,2);
        m.rules.set(Scenario.Key.START,night ? 2:0);
        int x=size==80 ? 33:m.layout.west+3,y=size==80 ? 41:m.layout.row;
        var pos=m.freeSpace(x+1,y,null,false);
        m.spawn(Guard,m.GameMap,m.enemy,pos[0],pos[1],0);
        int u=size==80 ? 39:m.galleryX(),v=m.galleryY();
        m.spawn(Guard,m.world.cave,m.TheHuman,u,v,0);
        m.spawn(Guard,m.world.cave,m.enemy,u+1,v,0);
        m.world.survey();
        g.startMission(m);
        g.view.setSize(width,height);
        var image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        var out=image.createGraphics();
        try {
            for(int depth=0;depth<2;depth++)
            {
                m.world.switchTo(depth);
                g.center((depth==0 ? x:u)*60,(depth==0 ? y:v)*60);
                long[] samples=new long[32];
                int rolls=m.battle.rolls;
                for(int i=-8;i<samples.length;i++)
                {
                    long start=System.nanoTime();
                    g.tick();
                    g.view.paint(out);
                    if(i>=0) samples[i]=System.nanoTime()-start;
                }
                assert m.battle.rolls>rolls;
                Arrays.sort(samples);
                System.out.printf(java.util.Locale.ROOT,"%d %d %s %d median %.1f p95 %.1f ms%n",
                        size,width,night ? "night":"day",depth,samples[16]/1e6,samples[30]/1e6);
            }
        } finally { out.dispose(); }
    }

    public static void main(String[] args) throws Exception
    {
        EventQueue.invokeAndWait(()->{
            Game g=new Game();g.timer.stop();
            try {
                for(int size:new int[]{80,128})
                    for(int width:new int[]{1366,1920})
                        for(boolean night:new boolean[]{false,true})
                            measure(g,size,width,width==1366 ? 768:1080,night);
            } finally { g.dispose(); }
        });
    }
}
