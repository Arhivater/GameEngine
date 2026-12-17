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
 static void lighting(Game g) {
     Mission m=AcceptanceTest.site();
     m.tick=3700;m.nextWave=5000;
     g.startMission(m);
     Map cave=m.world.cave;
     var worker=m.spawn(Worker,cave,m.TheHuman,34,38,0);
     var guard=m.spawn(Guard,cave,m.TheHuman,35,38,0);
     var escort=m.add(Guard,31,41);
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
 m.select(m.GameMap.GroundLevel[27][40]);g.key('O');assert g.targeting==Mission.Command.LAMP;
 g.key(KeyEvent.VK_ESCAPE);g.key('B');g.key('J');assert m.logistics.research;
 m.select(m.GameMap.GroundLevel[27][40]);m.order(33,38,null);for(int j=0;j<110;j++)g.tick();g.key('L');paint(g);
 assert g.view.hud.auto(new Point(1500,875)) && m.active().auto;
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
 lighting(g);
 } finally {g.dispose();}
 });
 }
}
