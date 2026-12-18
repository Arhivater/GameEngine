package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.MissionTest.*;

// The same orders, focus and UI run against both jars. No screenshot compositing.
public class HumanScenes {
    static void frame(Game game,String name,int width,int height) throws Exception
    {
        game.view.setSize(width,height);
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        game.view.paint(g);
        for(int i=0;i<500 && !game.view.ground.ready();i++) Thread.sleep(10);
        game.view.paint(g);
        g.dispose();
        File dir=new File("build/"+System.getProperty("scene","after"));
        dir.mkdirs();
        ImageIO.write(image,"png",new File(dir,name+".png"));
    }

    static Mission village()
    {
        var m=new Mission();
        m.TheHuman.Wood=500;m.TheHuman.Gold=350;
        var worker=m.GameMap.GroundLevel[m.keep.x-1][40];
        var farmer=m.GameMap.GroundLevel[m.keep.x-1][42];
        m.select(worker);m.logistics.equip(worker);m.order(25,39,null);
        m.select(farmer);
        if(!m.sites.build(Field,28,43,0)) throw new IllegalStateException(m.hint);
        run(m,290);
        var guard=find(m.TheHuman,Guard);
        m.add(Archer,35,42);m.add(Guard,35,41);m.add(Archer,33,42);
        m.add(Sapper,34,43);
        for(int i=0;i<250 && (worker.location!=m.GameMap || worker.cargo()==null);i++) m.step();
        m.world.survey();m.hintUntil=0;m.select(guard);
        return m;
    }

    static void capture(Game g) throws Exception
    {
        var m=village();g.startMission(m);g.center(32*60,41*60+30);
        frame(g,"village",1920,1080);
        m.tick+=3600;m.nextWave+=3600;m.world.survey();
        frame(g,"dusk",1366,768);
        m=new Mission();g.startMission(m);
        m.select(find(m.TheHuman,Worker));m.logistics.equip(m.active());m.order(33,38,null);
        run(m,120);m.world.switchTo(1);m.order(40,38,null);run(m,95);m.order(40,33,null);run(m,86);
        m.issue(Mission.Command.DIG,40,32,null,false);run(m,41);
        m.issue(Mission.Command.SHORE,40,32,null,false);run(m,20);
        for(int[] p:new int[][]{{37,34},{43,34},{40,37},{39,29},{41,29}})
            m.spawn(Lamp,m.map(),m.TheHuman,p[0],p[1],0);
        m.spawn(Guard,m.map(),m.TheHuman,39,30,0);
        m.spawn(Archer,m.map(),m.TheHuman,42,34,0);
        m.world.survey();m.hintUntil=0;
        g.center(40*60+30,33*60);
        frame(g,"gallery",1366,768);
    }

    public static void main(String[] args) throws Exception
    {
        EventQueue.invokeAndWait(()->{
            Game g=new Game();g.timer.stop();
            try {capture(g);} catch(Exception e) {throw new RuntimeException(e);}
            finally {g.dispose();}
        });
    }
}
