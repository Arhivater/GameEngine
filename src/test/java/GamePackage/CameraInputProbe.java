package GamePackage;

import java.awt.EventQueue;
import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import static GamePackage.Game.*;
import static GamePackage.GamePrototype.*;

public final class CameraInputProbe {
    public static void main(String[] args) throws Exception {
        EventQueue.invokeAndWait(() -> {
            Game game = new Game();
            game.timer.stop();
            try {
                check(game);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            } finally {
                game.dispose();
            }
        });
    }

    static void check(Game game) throws Exception {
        for (int width : new int[]{1366,1920}) {
            int height = width == 1366 ? 768 : 1080;
            for (int kind = 0; kind < 2; kind++) {
                Mission m = kind == 0 ? new Mission() : Skirmish.start(128,1627,0,2);
                game.startMission(m);
                game.view.setSize(width,height);
                GameEntity worker = MissionTest.find(m.TheHuman,Worker);
                game.center(worker);
                int ox = m.cameraX, oy = m.cameraY;
                int[] site = validField(m,worker);
                m.select(null);
                for (int turn = 0; turn < Camera.STEPS; turn++) {
                    if (turn > 0) game.handle(KeyEvent.VK_RIGHT,Controls.ALT | KeyEvent.VK_RIGHT);
                    assert m.cameraTurn == turn && m.cameraX == ox && m.cameraY == oy;
                    m.cameraMotion.advance(System.nanoTime()+2*Camera.TURN_NANOS);
                    Camera camera = new Camera(m);
                    Point p = screen(game,camera.local(View.x(worker),View.groundY(worker)), -23-View.rise(worker));
                    click(game,p,MouseEvent.BUTTON1);
                    assert m.active() == worker : "Worker hit test: " + width + "/" + turn + "/" + m.GameMap.width;
                    Point cell = screen(game,camera.local(site[0]*60+30,site[1]*60+30),0);
                    click(game,cell,MouseEvent.BUTTON3);
                    assert worker.order != null && worker.order.x() == site[0] && worker.order.y() == site[1];
                    game.placing = Field;
                    game.angle = 0;
                    send(game,MouseEvent.MOUSE_MOVED,cell,MouseEvent.NOBUTTON,0);
                    if (turn % 4 == 1 || turn == 7) render(game,null);
                    assert m.sites.plan(worker,Field,site[0],site[1],game.angle).error().isEmpty();
                    if (turn == Camera.STEPS-1) {
                        click(game,cell,MouseEvent.BUTTON1);
                        GameEntity actual = m.GameMap.GroundLevel[site[0]][site[1]];
                        assert actual != null && actual.origin == Field && actual.rotation == 0;
                    }
                    game.placing = null;
                }
                game.handle(KeyEvent.VK_RIGHT,Controls.ALT | KeyEvent.VK_RIGHT);
                assert m.cameraTurn == 0 && m.cameraX == ox && m.cameraY == oy;
                send(game,MouseEvent.MOUSE_PRESSED,new Point(450,300),MouseEvent.BUTTON2,InputEvent.BUTTON2_DOWN_MASK);
                send(game,MouseEvent.MOUSE_DRAGGED,new Point(630,300),MouseEvent.NOBUTTON,InputEvent.BUTTON2_DOWN_MASK);
                send(game,MouseEvent.MOUSE_RELEASED,new Point(630,300),MouseEvent.BUTTON2,0);
                assert m.cameraTurn == 1;
                m.cameraMotion.advance(System.nanoTime()+2*Camera.TURN_NANOS);
                game.pan(30,0);
                assert m.cameraX == ox+Camera.dx(-1,30,0) && m.cameraY == oy+Camera.dy(-1,30,0);
                game.handle(KeyEvent.VK_UP,Controls.ALT | KeyEvent.VK_UP);
                assert m.cameraTurn == 0;
                m.cameraMotion.advance(System.nanoTime()+2*Camera.TURN_NANOS);
                long begin = 100000000L;
                m.cameraMotion.start(0,1,begin);
                m.cameraTurn = 1;
                m.cameraMotion.advance(begin+Camera.TURN_NANOS/2);
                game.center(worker);
                Camera middle = new Camera(m);
                assert middle.heading() == .5;
                render(game,null);
                m.select(null);
                Point sprite = screen(game,middle.local(View.x(worker),View.groundY(worker)), -23-View.rise(worker));
                click(game,sprite,MouseEvent.BUTTON1);
                assert m.active() == worker : "Selection during an eased turn";
            }
        }

        Mission village = HumanScenes.village();
        game.startMission(village);
        game.center(28*60,42*60);
        game.view.setSize(1920,1080);
        String output = System.getProperty("tesil.cameraScreens");
        if (output != null) {
            for (int turn = 0; turn < Camera.STEPS; turn++) {
                if (turn > 0) game.turnCamera(1);
                village.cameraMotion.advance(System.nanoTime()+2*Camera.TURN_NANOS);
                render(game,Path.of(output,"camera-"+turn+".png"));
            }
            game.turnCamera(1);
            village.cameraMotion.advance(System.nanoTime()+2*Camera.TURN_NANOS);
            render(game,Path.of(output,"camera-return.png"));
        }
        if (game.view.ground != null) game.view.ground.close();
        System.out.println("Camera input OK: 16 steps + mid-turn hit, 80/128, 1366/1920, unit, ground order, actual construction, keyboard and mouse");
    }

    private static int[] validField(Mission m,GameEntity worker) {
        m.TheHuman.Gold = m.TheHuman.Wood = 500;
        for (int x = worker.x - 6; x <= worker.x + 5; x++)
            for (int y = worker.y - 5; y <= worker.y + 5; y++)
                if (m.sites.plan(worker,Field,x,y,0).error().isEmpty()) return new int[]{x,y};
        throw new AssertionError("No visible field site");
    }

    private static Point screen(Game game,Point local,int offsetY) {
        double scale = Math.min(game.view.getWidth()/(double)WIDTH,game.view.getHeight()/(double)HEIGHT);
        return new Point((int)Math.round((local.x*ZOOM)*scale+(game.view.getWidth()-WIDTH*scale)/2),
                (int)Math.round((TOP+(local.y+offsetY)*GROUND_Y)*scale+(game.view.getHeight()-HEIGHT*scale)/2));
    }

    private static void send(Game game,int id,Point p,int button,int modifiers) {
        game.view.dispatchEvent(new MouseEvent(game.view,id,0,modifiers,p.x,p.y,1,false,button));
    }

    private static void click(Game game,Point p,int button) {
        send(game,MouseEvent.MOUSE_PRESSED,p,button,0);
        send(game,MouseEvent.MOUSE_RELEASED,p,button,0);
    }

    private static void render(Game game,Path dest) throws Exception {
        var image = new BufferedImage(game.view.getWidth(),game.view.getHeight(),BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        game.view.paint(graphics);
        if (dest != null) {
            for (int i = 0; i < 500 && !game.view.ground.ready(); i++) Thread.sleep(10);
            game.view.paint(graphics);
            Files.createDirectories(dest.getParent());
            ImageIO.write(image,"png",dest.toFile());
        }
        graphics.dispose();
    }
}
