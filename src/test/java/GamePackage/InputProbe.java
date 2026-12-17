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
 } finally {g.dispose();}
 });
 }
}
