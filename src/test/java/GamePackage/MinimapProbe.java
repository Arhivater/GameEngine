package GamePackage;
import static GamePackage.GamePrototype.*;
import java.util.Arrays;
import java.awt.EventQueue;
import java.awt.image.BufferedImage;
class MinimapProbe {
    static int[] pixels(Game g) {
        var b=new BufferedImage(1920,1080,BufferedImage.TYPE_INT_RGB);
        var graphics=b.createGraphics();
        g.view.paint(graphics);
        graphics.dispose();
        var r=Hud.mini;
        return b.getRGB(r.x,r.y,r.width,r.height,null,0,r.width);
    }
    static void sameWithout(Game g, Mission m, GameEntity w) {
        assert w==m.logistics.carrier && !m.world.visible(w);
        var loaded=pixels(g);
        m.enemy.PlayerEntity.remove(w);
        w.location.GroundLevel[w.x][w.y]=null;
        m.logistics.carrier=null;
        assert Arrays.equals(loaded,pixels(g));
        m.enemy.PlayerEntity.add(w);
        w.location.GroundLevel[w.x][w.y]=w;
        m.logistics.carrier=w;
    }
    static void check(Game g, int layer)throws Exception {
        Mission m=new Mission();
        g.startMission(m);
        m.world.switchTo(layer);
        int x=layer==0?59:40,y=layer==0?61:38;
        var map=m.map();
        var w=m.spawn(Worker,map,m.enemy,x,y,0);
        w.transport=3;
        m.logistics.carrier=w;
        m.world.survey();
        assert !map.known(0,x,y);
        sameWithout(g,m,w);
        var scout=m.spawn(Guard,map,m.TheHuman,x-1,y,0);
        m.world.survey();
        assert m.world.visible(w);
        int[] seen=pixels(g);
        m.enemy.PlayerEntity.remove(w);
        assert !Arrays.equals(seen,pixels(g));
        m.enemy.PlayerEntity.add(w);
        scout.inflictDamage(1000);
        m.world.survey();
        assert map.known(0,x,y);
        sameWithout(g,m,w);
        var copy=MissionTest.resume(m);
        g.startMission(copy);
        sameWithout(g,copy,copy.logistics.carrier);
        System.out.println("OK minimap layer "+layer+" unknown, visible, memory and reload");
    }
    static int[] frame(Game g)
    {
        var b=new BufferedImage(1920,1080,BufferedImage.TYPE_INT_RGB);
        var graphics=b.createGraphics();
        g.view.paint(graphics);
        graphics.dispose();
        return b.getRGB(0,0,1920,1080,null,0,1920);
    }

    static void privacy(Game g) throws Exception
    {
        Mission m=new Mission();
        g.startMission(m);
        g.key(java.awt.event.KeyEvent.VK_END);
        assert !m.world.visible(m.camp) && g.hit(View.x(m.camp),View.y(m.camp))==null;
        m.selectArmy(false);
        m.order(m.camp.x,m.camp.y,m.camp);
        assert m.selected.stream().noneMatch(e->e.target==m.camp);
        m.world.lastX=32;m.world.lastY=28;m.world.lastLayer=0;
        g.key(java.awt.event.KeyEvent.VK_BACK_SPACE);
        assert !m.GameMap.known(0,32,28);
        m.add(Flyer,32,27);
        m.world.survey();m.sites.step();
        assert m.GameMap.visible(0,32,28) && m.sites.deposit(32,28,0)==null;
        assert g.hit(32*60+30,28*60+30)==null;
        var worker=MissionTest.find(m.TheHuman,Worker);
        m.select(worker);
        g.placing=Shaft;
        g.view.mouse=new java.awt.Point(960,450);
        frame(g);
        for(int i=0;i<500 && !g.view.ground.ready();i++) Thread.sleep(10);
        assert g.view.ground.ready();
        var before=frame(g);
        var hidden=m.sites.deposits.remove(1);
        assert hidden.x==32 && hidden.y==28 && hidden.known==0;
        assert Arrays.equals(before,frame(g));
        m.sites.deposits.add(1,hidden);
        g.placing=null;
        m.world.switchTo(1);
        g.center(40*60,38*60);
        var cave=m.map();
        var scout=m.spawn(Guard,cave,m.TheHuman,39,38,0);
        m.world.survey();
        scout.inflictDamage(999);
        m.world.survey();
        int[] memory=frame(g);
        var unit=m.spawn(Guard,cave,m.enemy,40,38,0);
        unit.torch=true;
        m.spawn(Lamp,cave,m.enemy,41,38,0);
        m.effect(unit,"!",Art.RED);
        m.world.survey();
        assert !m.world.visible(unit) && Arrays.equals(memory,frame(g));
        assert g.hit(View.x(unit),View.y(unit)-22)==null;
        System.out.println("OK • End, alarm, hidden deposit with building cursor, hidden torch, lamp and effects");
    }

    public static void main(String[] args)throws Exception {
        EventQueue.invokeAndWait(()->{
            Game g=new Game();
            g.timer.stop();
            g.view.setSize(1920,1080);
            try {check(g,0);check(g,1);privacy(g);}
            catch(Exception e){throw new RuntimeException(e);}
            finally {g.dispose();}
        });
    }
}
