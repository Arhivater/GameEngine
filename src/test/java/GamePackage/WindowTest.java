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
        double scale=Math.min(view.getWidth()/1280.,view.getHeight()/720.);
        int px=(int)(view.getWidth()/2.+(x-640)*scale);
        int py=(int)(view.getHeight()/2.+(y-360)*scale);
        view.dispatchEvent(new MouseEvent(view,action,0,0,px,py,1,false,button));
    }

    private static void click(int x, int y, int button)
    {
        paint();
        mouse(MouseEvent.MOUSE_PRESSED,x,y,button);
        mouse(MouseEvent.MOUSE_RELEASED,x,y,button);
    }

    private static void left(int x, int y) { click(x,y,1); }
    private static void right(int x, int y) { click(x,y,3); }
    private static void advance(int count) { for(int i=0;i<count;i++) game.tick(); }

    private static void write() throws IOException
    {
        left(330,421);
        assert game.screen==MENU && game.notice.contains("пока нет");
        left(330,485);
        left(620,367);
        assert game.full && game.isUndecorated() && game.saves.fullScreen();
        left(620,470);
        left(330,355);
        assert game.screen==BRIEFING;
        left(895,620);
        assert game.screen==PLAY;
        Mission m=game.mission;
        left(210,260); right(60,172);
        left(210,380); right(86,470);
        advance(280);
        assert m.delivered==3;
        left(840,620); left(995,620);
        mouse(MouseEvent.MOUSE_PRESSED,420,211,1);
        mouse(MouseEvent.MOUSE_RELEASED,560,418,1);
        assert m.selected.size()==3;
        left(637,385);
        assert m.selected.isEmpty();
        advance(750);
        assert m.stage==3 && m.wave==1 && m.recruited==2;
        game.key(KeyEvent.VK_1);
        game.key(KeyEvent.VK_Q);
        left(995,620);
        advance(5);
        assert m.training==95 && m.selected.stream().anyMatch(e -> e.cooldown>0);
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
        assert game.full && game.screen==MENU;
        left(330,485);
        left(615,300);
        assert !game.full && !game.isUndecorated() && !game.saves.fullScreen();
        left(620,470);
        left(330,421);
        assert game.screen==PLAY;
        Mission m=game.mission;
        assert Arrays.equals(SaveGame.encode(m),Files.readAllBytes(game.saves.slot));
        advance(105);
        assert m.wave==1 && m.recruited==3;
        game.key(KeyEvent.VK_1);
        game.key(KeyEvent.VK_END);
        right(1040,299);
        advance(1300);
        assert game.screen==VICTORY;
        left(470,485);
        assert game.screen==PLAY && game.mission.tick==0;
        game.key(KeyEvent.VK_1);
        game.center(210,330);
        right(210,302);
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
