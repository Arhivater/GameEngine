package GamePackage;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import javax.swing.*;
import static GamePackage.GamePrototype.*;
class InputProbe {
 static void paint(Game g) {
 BufferedImage i=new BufferedImage(g.view.getWidth(),g.view.getHeight(),1);
 var p=i.createGraphics();g.view.paint(p);p.dispose();
 }
 static JTextField search(Component parent){
 if(parent instanceof JTextField field)return field;
 if(parent instanceof Container c) for(Component child:c.getComponents()) {var f=search(child);if(f!=null)return f;}
 return null;
 }
 static void button(Game g,int x,int y) {
     paint(g);
     g.view.buttons.stream().filter(b->b.bounds().contains(x,y)).findFirst().orElseThrow().action().run();
 }
 static void automaticTerrain(Game g) {
     g.menu();button(g,930,640);button(g,255,167);button(g,955,261);button(g,900,352);
     assert g.mission.GameMap.width==80 && g.mission.terrain()==TerrainLayout.AUTO;
     g.view.autoTerrain=false;
     System.out.println("OK • automatic ramps launch on the original map from the faction menu");
 }
 static void elevation(Game g) {
     g.menu();button(g,930,640);button(g,635,167);button(g,900,352);
     assert g.mission.layout.terraced && g.mission.GameMap.elevation!=null;
     g.center(46*Landscape.TILE,66*Landscape.TILE);
     paint(g);
     System.out.println("OK • terraced skirmish launches through the faction menu and renders the ramps");
 }
 static void mobilization(Game g) {
     Mission m=Trials.start(0,2);
     g.startMission(m);
     g.key('B');g.key('M');
     assert m.keep.musterReady>0;
     for(int i=0;i<80;i++) g.tick();
     assert m.TheHuman.PlayerEntity.stream().anyMatch(e->e.origin==Militia);
     g.key('U');
     for(int i=0;i<80;i++) g.tick();
     assert m.TheHuman.PlayerEntity.stream().noneMatch(e->e.origin==Militia);
     System.out.println("OK • hall summon and recall bindings");
 }
 static void match(Game g) {
     g.menu();button(g,930,640);button(g,930,167);button(g,900,352);
     Mission m=g.mission;
     assert m.layout.size==128 && m.layout.seed==1627 && m.trial && m.rival==2 && m.faction==0;
     m.select(MissionTest.find(m.TheHuman,Worker));m.order(m.layout.west-5,m.layout.row-3,null);
     MissionTest.run(m,155);g.key(KeyEvent.VK_ESCAPE);button(g,510,330);
     g.menu();g.load();
     assert g.mission!=m && g.mission.tick==155 && g.mission.layout.seed==1627;
     for(boolean win:new boolean[]{true,false}) {
         m=g.mission;
         var target=win ? m.camp:m.keep;
         var owner=win ? m.TheHuman:m.enemy;
         var pos=m.freeSpace(target.x-1,target.y,null,false);
         var attacker=m.spawn(Guard,m.GameMap,owner,pos[0],pos[1],0);
         target.HitPoints=1;
         attacker.target=target;
         attacker.order=new Mission.Order(Mission.Command.ATTACK,target.x,target.y,target);
         m.world.survey();
         for(int i=0;i<120 && !m.won && !m.lost;i++) g.tick();
         assert g.screen==(win ? Game.Screen.VICTORY:Game.Screen.DEFEAT) : g.screen;
         button(g,440,480);
         assert g.mission.tick==0 && g.mission.layout.seed==1627 && g.mission.rival==2;
     }
     System.out.println("OK • menu, Humans vs Tagrs 128/1627, save/load, combat end fixtures and restart");
 }
 static void rituals(Game g) {
     for(int side=0;side<3;side++) {
         Mission m=AcceptanceTest.site();m.faction=side;
         var shrine=m.add(Shrine,21,41);
         var w=MissionTest.find(m.TheHuman,Worker);
         w.transport=side+1;
         m.logistics.carrier=w;
         m.world.survey();m.select(w);
         g.startMission(m);g.center(shrine);
         m.order(shrine.x,shrine.y,shrine);
         for(int i=0;i<180 && w.workTime==0;i++) m.step();
         assert w.workTime>0;
         for(int remaining:new int[]{45,15}) {
             MissionTest.run(m,w.workTime-remaining);
             assert w.workTime==remaining && !m.logistics.canRecruit(shrine);
             for(int width:new int[]{1366,1920}) {
                 int height=width==1366 ? 768:1080;
                 g.view.setSize(width,height);
                 var im=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
                 var out=im.createGraphics();g.view.paint(out);out.dispose();
                 double scale=Math.min(width/1920.,height/1080.);
                 int y=(int)Math.round((Game.TOP+(Game.WORLD_H/2-181)*Game.GROUND_Y)*scale);
                 int pixels=0;
                 for(int x=width/2-74;x<width/2+74;x++)
                     if((im.getRGB(x,y)&0xffffff)==Art.GOLD) pixels++;
                 int expected=(int)(120*(1-remaining/60.)*scale*Game.ZOOM);
                 assert Math.abs(expected-pixels)<4 : side+" "+width+" "+pixels+"/"+expected;
             }
         }
         MissionTest.run(m,15);
         assert m.logistics.canRecruit(shrine);
     }
     System.out.println("OK • ritual progress at 25% and 75%, all three factions at 1366 and 1920");
 }
 static void lighting(Game g) {
     Mission m=AcceptanceTest.site();
     m.tick=3700;m.nextWave=5000;
     g.startMission(m);
     Map cave=m.world.cave;
     var worker=m.spawn(Worker,cave,m.TheHuman,34,38,0);
     var guard=m.spawn(Guard,cave,m.TheHuman,35,38,0);
     var escort=m.add(Guard,m.keep.exitX(),m.keep.exitY());
     m.world.survey();m.world.switchTo(1);m.select(worker);
     g.center(34*Landscape.TILE,38*Landscape.TILE);
     assert StatusPanel.stats(m,guard).contains("75%");
     g.key('O');assert g.targeting==Mission.Command.LAMP;
     int wood=m.TheHuman.Wood;
     g.clickGoal(34*Landscape.TILE+10,37*Landscape.TILE+10,null,false,false);
     MissionTest.run(m,25);
     var lamp=cave.GroundLevel[34][37];
     assert lamp!=null && lamp.origin==Lamp && m.TheHuman.Wood==wood-m.rules.get(Scenario.Key.LAMP_COST);
     m.select(worker);m.order(37,38,null);MissionTest.run(m,30);
     m.select(guard);m.order(34,38,null);MissionTest.run(m,20);paint(g);
     assert StatusPanel.stats(m,guard).contains("90%") : StatusPanel.stats(m,guard);
     m.world.tunnel(34,36,34,36);
     m.spawn(Grunt,cave,m.enemy,34,36,0);
     m.world.survey();MissionTest.run(m,160);paint(g);
     assert !lamp.alive() && StatusPanel.stats(m,guard).contains("75%");
     m.world.switchTo(0);m.select(escort);g.key('O');assert escort.torch;
     m.order(33,38,null);MissionTest.run(m,130);
     m.world.switchTo(1);m.select(guard);paint(g);
     assert escort.location==cave && StatusPanel.stats(m,guard).contains("90%");
     System.out.println("OK • night fight at mine entrance, HUD and orders 75 → 90 → 75 → 90%");
 }
    static void healing(Game g) {
        Mission m = new Mission(false);
        m.keep = m.add(Keep, 20, 20);
        m.camp = m.add(Camp, 60, 60);
        var priest = m.add(Priest, 10, 10);
        var flyer = m.spawn(Flyer, m.GameMap, m.TheHuman, 12, 10, 0);
        flyer.HitPoints -= 40;
        m.select(priest);
        m.world.survey();
        g.startMission(m);
        g.center(priest);
        var button = Hud.commandCell(g.controls.actions.get("HEAL").slot());
        Point center = new Point((int)button.getCenterX(), (int)button.getCenterY());
        assert priest.auto && g.view.hud.auto(center) && !priest.auto;
        g.key('Q');
        assert g.targeting == Mission.Command.HEAL;
        g.clickGoal(flyer.x * 60 + 30, flyer.y * 60 + 30, flyer, false, false);
        for (int i = 0; i < 11; i++) {
            g.tick();
            paint(g);
        }
        assert priest.patient == flyer && flyer.HitPoints == Flyer.HitPointsMax - 15;
        for (int i = 0; i < 12; i++) g.tick();
        priest.HitPoints -= 10;
        g.key('Q');
        g.clickGoal(priest.x * 60 + 30, priest.y * 60 + 30, priest, false, false);
        for (int i = 0; i < 11; i++) g.tick();
        assert priest.patient == priest && priest.HitPoints == Priest.HitPointsMax;
        assert g.view.hud.auto(center) && priest.auto;
        System.out.println("OK • priest Q, manual flying target, self-healing, autocast toggle and impact");
    }

    private static void upgrade(Game g) {
        var m = HumanTierTest.start(80);
        g.startMission(m);
        m.select(m.keep);
        paint(g);
        int turn = m.cameraTurn;
        int original = g.view.hud.hallDirection(m);
        assert !g.view.hud.rotateHall(new Point(700,300),1);
        for (int i=1; i<=Animation.DIRECTIONS; i++) {
            assert g.view.hud.rotateHall(new Point(100,920),1);
            assert g.view.hud.hallDirection(m) == (original+i)%Animation.DIRECTIONS;
            assert m.cameraTurn == turn && m.active() == m.keep;
        }
        g.key('H');
        assert m.technology.upgrading(m.keep);
        paint(g);
        for (char key : "ZCVMUTJ".toCharArray()) g.key(key);
        assert m.queue.isEmpty() && m.keep.musterReady == 0 && g.targeting == null;
        g.key('X');
        assert !m.technology.upgrading(m.keep) && m.TheHuman.Gold == 4000;
        g.key('M');
        assert TownHall.ringing(m.keep) == 0;
        paint(g);
        System.out.println("OK • hall upgrade, locked commands, cancellation and mobilization");
        m = HumanTierTest.start(80);
        g.startMission(m);
        var worker = MissionTest.find(m.TheHuman,Worker);
        m.select(worker);
        m.keep.HitPoints -= 40;
        paint(g);
        var repair = Hud.commandCell(g.controls.actions.get("REPAIR").slot());
        var center = new Point((int)repair.getCenterX(),(int)repair.getCenterY());
        assert g.view.hud.auto(center) && worker.autoRepair && !worker.auto;
        paint(g);
        assert g.view.hud.auto(center) && !worker.autoRepair;
        g.key('I');
        assert g.targeting == Mission.Command.REPAIR;
        g.clickGoal(m.keep.x*60,m.keep.y*60,m.keep,false,false);
        assert worker.order.command() == Mission.Command.REPAIR;
        System.out.println("OK • worker repair hotkey and independent auto toggle");
        worker.stop();
        m.keep.inflictDamage(1000);
        g.tick();
        assert g.screen==Game.Screen.PLAY;
        g.key('B');
        assert m.active()==m.ruins;
        paint(g);
        assert g.view.hud.rotateHall(new Point(100,920),1);
        m.select(worker);
        g.key('I');
        g.clickGoal(m.keep.x*60,m.keep.y*60,m.ruins,false,false);
        assert Repair.restoring(worker);
        for (int i=0; i<60; i++) g.tick();
        paint(g);
        assert m.ruins.workTime>0;
        g.menu();
        button(g,930,640);
        button(g,320,635);
        assert g.mission.trial && g.mission.faction==0 && g.mission.rival==0;
        System.out.println("OK • ruins portrait, reconstruction and Humans vs Humans");
    }

    private static void teamColourMenu(Game g) {
        g.menu();
        button(g,310,355);
        assert g.screen==Game.Screen.BRIEFING;
        button(g,605,627); // Fourth swatch: purple.
        button(g,915,619);
        assert g.screen==Game.Screen.PLAY && g.mission.playerLivery==TeamLivery.VIOLET;
        g.menu();
        button(g,935,641);
        assert g.screen==Game.Screen.TRIAL;
        button(g,875,648); // Second swatch: red.
        button(g,320,635); // Humans vs Humans.
        assert g.mission.trial && g.mission.playerLivery==TeamLivery.RED;
        assert TeamLivery.forOwner(g.mission,g.mission.enemy)==TeamLivery.BLUE;
        System.out.println("OK • pre-start player colour in campaign and skirmish");
    }

 public static void main(String[] args)throws Exception{
 EventQueue.invokeAndWait(()->{
 Game g=new Game();g.timer.stop();
 try {
 var m=Trials.start(1,2);g.startMission(m);paint(g);
 var e=m.GameMap.AirLevel[32][39];
 assert e!=null && g.hit(View.x(e),View.y(e)-23)==e;
 assert g.hit(View.x(e),View.y(e)+54)!=e;
 var ground=m.spawn(Guard,m.GameMap,m.TheHuman,32,39,0);
 assert g.hit(View.x(ground),View.y(ground)-23)==ground;
 m.select(m.GameMap.GroundLevel[m.keep.x-1][40]);g.key('O');assert g.targeting==Mission.Command.LAMP;
 g.key(KeyEvent.VK_ESCAPE);g.key('B');g.key('J');
 assert m.technology.remaining(m.TheHuman,Technology.Tech.PROSPECTING)==Technology.Tech.PROSPECTING.duration;
 for(int j=0;j<Technology.Tech.PROSPECTING.duration;j++) g.tick();
 assert m.technology.allows(m.TheHuman,Mission.Command.SEARCH);
 m.select(m.GameMap.GroundLevel[m.keep.x-1][40]);m.order(33,38,null);for(int j=0;j<110;j++)g.tick();g.key('L');paint(g);
 var search=Hud.commandCell(g.controls.actions.get("SEARCH").slot());
 assert g.view.hud.auto(new Point((int)search.getCenterX(),(int)search.getCenterY())) && m.active().auto;
 g.key(KeyEvent.VK_ESCAPE);assert g.screen==Game.Screen.PAUSE;
 var order=m.active().order;
 boolean[] ok={false};
 EventQueue.invokeLater(()->{
 for(Window win:Window.getWindows())if(win instanceof KeyEditor editor){
 var text=search(editor);
 if(text!=null){text.setText("Раскладка К");text.dispatchEvent(new KeyEvent(text,KeyEvent.KEY_PRESSED,123,0,KeyEvent.VK_K,'k'));ok[0]=true;}
 editor.dispose();}
 });
 new KeyEditor(g);
 assert ok[0] && g.screen==Game.Screen.PAUSE && !g.buildingMenu && m.active().order==order;
 System.out.println("OK aerial sprite, shadow, occupancy, surface lamp, auto-search context click, key search isolation");
 lighting(g);match(g);elevation(g);automaticTerrain(g);mobilization(g);rituals(g);KingdomTest.projection(g);healing(g);upgrade(g);teamColourMenu(g);
 } finally {g.dispose();}
 });
 }
}
