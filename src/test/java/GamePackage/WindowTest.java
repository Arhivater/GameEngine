package GamePackage;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import static GamePackage.Game.Screen.*;

// Run in two separate desktop JVMs. Exercise the same Swing input handlers
// with an accelerated simulation clock, without changing any mission state.
public class WindowTest {
    private static Game game;

    private static void paint()
    {
        BufferedImage screen=new BufferedImage(game.view.getWidth(),game.view.getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=screen.createGraphics();
        game.view.paint(g);
        g.dispose();
    }

    private static void mouse(int action, int x, int y, int button)
    {
        View view=game.view;
        int width=game.screen==PLAY ? 1920:1280,height=game.screen==PLAY ? 1080:720;
        double scale=Math.min(view.getWidth()/(double)width,view.getHeight()/(double)height);
        int px=(int)(view.getWidth()/2.+(x-width/2.)*scale);
        int py=(int)(view.getHeight()/2.+(y-height/2.)*scale);
        view.dispatchEvent(new MouseEvent(view,action,0,shift ? MouseEvent.SHIFT_DOWN_MASK:0,px,py,1,false,button));
    }

    private static boolean shift;

    private static void world(int x,int y,int button)
    {
        click((int)((x-game.mission.cameraX)*Game.ZOOM),(int)((y-game.mission.cameraY)*Game.GROUND_Y)+Game.TOP,button);
    }

    private static void pick(GameEntity e)
    {
        world(View.x(e),View.y(e)-23,1);
        assert game.mission.active()==e;
    }

    private static void click(int x, int y, int button)
    {
        paint();
        mouse(MouseEvent.MOUSE_PRESSED,x,y,button);
        mouse(MouseEvent.MOUSE_RELEASED,x,y,button);
    }

    private static void left(int x, int y) { click(x,y,1); }
    private static void right(int x, int y) { click(x,y,3); }
    private static void left(Rectangle area) {
        left((int)area.getCenterX(),(int)area.getCenterY());
    }

    private static void command(String id) {
        left(Hud.commandCell(game.controls.actions.get(id).slot()));
    }

    private static void advance(int count) { for(int i=0;i<count;i++) game.tick(); }

    private static void write() throws IOException
    {
        left(330,421);
        assert game.screen==MENU && game.notice.contains("пока нет");
        left(330,485);
        left(620,325);
        assert game.full && game.isUndecorated() && game.saves.fullScreen();
        left(620,470);
        left(330,355);
        assert game.screen==BRIEFING;
        left(895,620);
        assert game.screen==PLAY;
        Mission m=game.mission;
        for(int[] size:new int[][]{{1920,1080},{1366,768}})
        {
            game.view.setSize(size[0],size[1]);
            left(1300,34);assert m.selected.size()==3;
            GameEntity second=m.selectedByType().get(1);
            left(Hud.cardCell(1));assert m.active()==second;
            shift=true;left(Hud.cardCell(1));shift=false;
            assert m.selected.size()==2 && !m.selected.contains(second);
            var active=m.active().origin;
            game.key(KeyEvent.VK_TAB);assert m.active().origin!=active;
            left(1490,34);assert m.selected.size()==2 && m.active().worker();
            mouse(MouseEvent.MOUSE_PRESSED,320,165,1);
            mouse(MouseEvent.MOUSE_RELEASED,1220,783,1);
            assert m.selected.size()==5 : m.selected.size();
            left(1610,34);assert m.active()==m.keep;
            left(1780,103);assert m.world.layer==1;
            left(1780,103);assert m.world.layer==0;
        }
        pick(m.GameMap.GroundLevel[m.keep.x-1][40]);
        game.key('K');game.key('C');game.key('R');assert game.angle==1;
        game.keys.add(KeyEvent.VK_SHIFT);game.key('R');game.keys.clear();assert game.angle==0;
        game.key(KeyEvent.VK_ESCAPE);assert game.screen==PLAY && game.placing==null;
        world(25*60+17,39*60+10,3);
        assert m.active().order.command()==Mission.Command.BUILD;
        pick(m.GameMap.GroundLevel[m.keep.x-1][42]);
        world(25*60+30,43*60+34,3);
        advance(280);assert m.delivered==3 : m.hint;
        game.key('B');command("hire1");assert m.queue.size()==1;
        command("RALLY");assert game.targeting==Mission.Command.RALLY;
        world(34*60+30,41*60+30,1);
        assert m.rallyX==34 && m.rallyY==41;
        advance(320);
        game.key('B');game.key('C');advance(340);
        assert m.wave==1 && m.recruited==2;
        game.key(KeyEvent.VK_F3);game.key('Q');
        assert m.selected.stream().anyMatch(e -> e.cooldown>0);
        game.key('B');game.key('V');advance(5);
        assert m.training==95;
        game.key(KeyEvent.VK_F3);game.key('M');
        assert game.targeting==Mission.Command.MOVE;
        game.key(KeyEvent.VK_ESCAPE);assert game.screen==PLAY && game.targeting==null;
        game.controls.keys.get("army")[1]=KeyEvent.VK_F8;
        game.controls.write(game.controls.profile());
        for(int code:new int[]{KeyEvent.VK_Q,0x1000000+0x419})
            assert Controls.stroke(new KeyEvent(game,KeyEvent.KEY_PRESSED,0,0,code,'й'))=='Q';
        var handler=game.getKeyListeners()[0];
        KeyEvent speed=new KeyEvent(game,KeyEvent.KEY_PRESSED,1,0,KeyEvent.VK_F2,KeyEvent.CHAR_UNDEFINED);
        handler.keyPressed(speed);handler.keyPressed(speed);handler.keyReleased(speed);
        assert m.battle.speed==2;
        game.key(KeyEvent.VK_F1);
        assert game.screen==HELP;
        byte[] before=SaveGame.encode(m);
        advance(200);
        paint(); paint();
        assert Arrays.equals(before,SaveGame.encode(m));
        left(600,587);
        assert game.screen==PAUSE;
        left(610,340);
        advance(100);
        assert Arrays.equals(before,Files.readAllBytes(game.saves.slot));
        left(610,475);
        assert game.screen==MENU;
        System.out.println("OK: menu, fullscreen, briefing, selection, harvest, raid, pause, help, save");
    }

    private static void read() throws IOException
    {
        assert game.full && game.screen==MENU && game.controls.is("army",KeyEvent.VK_F8);
        left(330,485);
        left(615,265);
        assert !game.full && !game.isUndecorated() && !game.saves.fullScreen();
        left(620,470);
        left(330,421);
        assert game.screen==PLAY;
        Mission m=game.mission;
        assert Arrays.equals(SaveGame.encode(m),Files.readAllBytes(game.saves.slot));
        advance(105);
        assert m.wave==1 && m.recruited==3;
        game.key(KeyEvent.VK_F8);
        assert m.selected.size()>=4;
        game.key(KeyEvent.VK_END);
        game.key('J');world(50*60+25,33*60+26,1);
        advance(210);
        if(m.world.visible(m.camp)) world(52*60+20,33*60+20,3);
        advance(1000);
        assert game.screen==VICTORY;
        left(470,485);
        assert game.screen==PLAY && game.mission.tick==0;
        game.key(KeyEvent.VK_1);
        game.center(22*60,34*60);
        world(20*60+30,32*60+30,3);
        advance(1600);
        assert game.screen==DEFEAT;
        left(460,485);
        assert game.screen==PLAY && game.mission.tick==0 && game.mission.keep.HitPoints==480;
        game.key(KeyEvent.VK_ESCAPE);
        left(610,475);
        Files.writeString(game.saves.slot,"corrupt");
        left(330,421);
        assert game.screen==MENU && game.notice.contains("повреждён");
        System.out.println("OK: new JVM, windowed, resume, victory, restart, defeat, restart, corrupt slot");
    }

    public static void main(String[] args) throws Exception
    {
        EventQueue.invokeAndWait(()->{
            game=new Game();
            game.timer.stop();
            try {
                if(args[0].equals("write")) write();
                else read();
            } catch(IOException ex) { throw new AssertionError(ex); }
            finally { game.dispose(); }
        });
    }
}
