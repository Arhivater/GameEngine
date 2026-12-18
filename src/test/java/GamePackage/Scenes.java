package GamePackage;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static GamePackage.GamePrototype.*;
import static GamePackage.MissionTest.*;

// Reproducible captures of the actual Swing view, including staged lighting,
// a group of new recruits and exploration fixtures. No shipping game options.
public class Scenes {
    static Game game;
    static void frame(String name,int width,int height) throws Exception
    {
        game.view.setSize(width,height);
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        game.view.paint(g);
        for(int i=0;i<500 && game.view.ground!=null && !game.view.ground.ready();i++) Thread.sleep(10);
        game.view.paint(g);
        g.dispose();
        ImageIO.write(image,"png",new File("build/"+name+".png"));
        if(name.startsWith("battle") || name.equals("gallery"))
        {
            long start=System.nanoTime();
            g=image.createGraphics();
            for(int i=0;i<25;i++) game.view.paint(g);
            g.dispose();
            System.out.printf("%s • warm Java2D %.1f ms per repaint%n",name,(System.nanoTime()-start)/25e6);
        }
    }

    static void capture() throws Exception
    {
        frame("title",1366,768);
        Mission m=new Mission();
        game.startMission(m);
        frame("after",1920,1080);
        m.selectArmy(false);
        frame("squad",1366,768);
        gather(m);
        run(m,290);m.hire(Guard);m.hire(Archer);
        run(m,675);m.selectArmy(false);
        game.center(35*60,41*60+30);
        frame("battle-day",1920,1080);
        m.tick+=3600;m.nextWave+=3600;m.world.survey();
        frame("battle-night",1920,1080);
        m=new Mission();game.startMission(m);
        m.select(m.GameMap.GroundLevel[m.keep.x-1][42]);
        game.center(29*60,43*60+30);
        game.placing=Field;game.buildingMenu=true;
        game.view.mouse=new Point((int)((28*60+15-m.cameraX)*Game.ZOOM),(int)((43*60+20-m.cameraY)*Game.GROUND_Y)+Game.TOP);
        frame("slope",1366,768);
        game.placing=null;game.buildingMenu=false;
        assert m.sites.build(Field,28,43,0);
        run(m,310);assert find(m.TheHuman,Field).building==0;
        m.select(find(m.TheHuman,Field));
        frame("field",1366,768);
        m=new Mission();game.startMission(m);
        m.select(find(m.TheHuman,Worker));m.logistics.equip(m.active());m.order(33,38,null);
        run(m,120);m.world.switchTo(1);m.order(40,38,null);run(m,95);m.order(40,33,null);run(m,86);
        m.issue(Mission.Command.DIG,40,32,null,false);run(m,41);
        m.issue(Mission.Command.SHORE,40,32,null,false);run(m,20);
        for(int[] p:new int[][]{{37,34},{43,34},{40,37},{39,29},{41,29}})
            m.spawn(Lamp,m.map(),m.TheHuman,p[0],p[1],0);
        m.spawn(Guard,m.map(),m.TheHuman,39,30,0);
        m.spawn(Archer,m.map(),m.TheHuman,42,34,0);
        m.world.survey();m.hintUntil=0;
        game.center(40*60+30,33*60);
        frame("gallery",1366,768);
        m=ExpeditionTest.relic(0);game.startMission(m);
        m.order(33,38,null);run(m,190);m.world.switchTo(0);
        var shrine=find(m.TheHuman,Shrine);
        m.order(shrine.x,shrine.y,shrine);
        for(int i=0;i<300 && m.active().workTime==0;i++) m.step();
        run(m,35);assert m.active().workTime>0;
        game.center(30*60,43*60);
        frame("ritual",1366,768);
        m=new Mission();game.startMission(m);
        var scout=m.add(Flyer,42,41);m.world.survey();
        scout.inflictDamage(999);m.world.survey();
        game.center(43*60,41*60);
        m.hintUntil=0;
        frame("fog",1366,768);
        m=new Mission();game.startMission(m);
        m.select(null);m.hintUntil=0;
        for(int i=0;i<5;i++)
        {
            var guard=m.add(Guard,26+i,34);
            m.selected.add(guard);
        }
        m.world.survey();
        game.center(28*60,34*60);
        frame("variants",1366,768);
    }

    public static void main(String[] args) throws Exception
    {
        EventQueue.invokeAndWait(()->{
            game=new Game();game.timer.stop();
            try { capture(); }
            catch(Exception e) { throw new RuntimeException(e); }
            finally { game.dispose(); }
        });
    }
}
