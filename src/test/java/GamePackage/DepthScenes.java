package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.MissionTest.*;

// Run the identical camera script with either version's game.jar first on the classpath.
public class DepthScenes {
    static void snap(Game g,String name,int x,int y,int w,int h) throws Exception {
        var image=new BufferedImage(1920,1080,BufferedImage.TYPE_INT_RGB);
        g.view.setSize(1920,1080);
        var p=image.createGraphics();
        g.view.paint(p);
        for(int i=0;i<500 && !g.view.ground.ready();i++) Thread.sleep(10);
        g.view.paint(p);
        p.dispose();
        File dir=new File("build/"+System.getProperty("scene","depth"));
        dir.mkdirs();
        ImageIO.write(image.getSubimage(x,y,w,h),"png",new File(dir,name+".png"));
    }
    static void capture(Game g) throws Exception {
        Mission m=HumanScenes.village();
        var field=find(m.TheHuman,Field);
        var w=m.TheHuman.PlayerEntity.stream().filter(e->e.origin==Worker && e.transport==1).findFirst().orElseThrow();
        m.select(w);
        g.startMission(m);
        g.center(26*60,40*60+30);
        snap(g,"mine",0,0,1920,1080);
        if(Boolean.getBoolean("sequence")) {
            for(int i=0;i<36;i++) {
                if(i==0) m.issue(Mission.Command.MOVE,24,41,null,false);
                if(i==15) m.issue(Mission.Command.MOVE,27,42,null,false);
                if(i==29) m.issue(Mission.Command.MOVE,26,40,null,false);
                snap(g,"walk%02d".formatted(i),590,215,790,435);
                run(m,2);
            }
            m.issue(Mission.Command.MOVE,32,39,null,false);
            for(int i=0;i<34;i++) {
                snap(g,"behind%02d".formatted(i),850,160,675,500);
                run(m,2);
            }
            int[] hp={65,48,29,12,29,48,65};
            for(int i=0;i<hp.length;i++){
                w.HitPoints=hp[i];
                for(int j=0;j<4;j++) {
                    snap(g,"face%02d".formatted(i*4+j),0,830,380,245);
                    run(m,3);
                }
            }
        }
        m=HumanScenes.village();g.startMission(m);
        g.center(30*60,42*60);
        field=find(m.TheHuman,Field);
        while(Kingdom.cycle(field,m.tick)!=3 || m.tick%55!=2) m.step();
        snap(g,"hill",0,0,1920,1080);
        if(Boolean.getBoolean("sequence")) {
            while(Kingdom.cycle(field,m.tick)!=0) m.step();
            for(int i=0;i<44;i++) {
                snap(g,"farm%02d".formatted(i),580,310,760,490);
                run(m,5);
            }
        }
    }
    public static void main(String[] args)throws Exception {
        EventQueue.invokeAndWait(()->{
            Game g=new Game();g.timer.stop();
            try {capture(g);} catch(Exception e){throw new RuntimeException(e);}
            finally {g.dispose();}
        });
    }
}
