package GamePackage;

import java.awt.EventQueue;
import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;

class SideColorsProbe {
    private static void paint(Game game) {
        InputProbe.paint(game);
    }

    private static void click(Game game, int x, int y) {
        game.view.dispatchEvent(new MouseEvent(game.view,MouseEvent.MOUSE_PRESSED,1,0,x,y,
                1,false,MouseEvent.BUTTON1));
        game.view.dispatchEvent(new MouseEvent(game.view,MouseEvent.MOUSE_RELEASED,2,0,x,y,
                1,false,MouseEvent.BUTTON1));
    }

    private static void altA(Game game) {
        var key = game.getKeyListeners()[0];
        key.keyPressed(new KeyEvent(game,KeyEvent.KEY_PRESSED,1,InputEvent.ALT_DOWN_MASK,
                KeyEvent.VK_A,'a'));
        key.keyReleased(new KeyEvent(game,KeyEvent.KEY_RELEASED,2,0,KeyEvent.VK_A,'a'));
    }

    private static void capture(Game game, Path folder, String name) throws Exception {
        if (folder == null) return;
        var image = new BufferedImage(Game.WIDTH,Game.HEIGHT,BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        game.view.paint(g);
        g.dispose();
        Files.createDirectories(folder);
        ImageIO.write(image,"png",folder.resolve(name+".png").toFile());
    }

    private static void check(Game game, Path folder) throws Exception {
        InputProbe.teamColourMenu(game);
        game.menu();
        InputProbe.button(game,930,640);
        capture(game,folder,"lobby");
        InputProbe.button(game,900,352);
        Mission m = game.mission;
        assert m.trial && m.playerLivery==TeamLivery.RED;
        game.center(m.keep);
        m.select(m.keep);
        int x = (int)Hud.SIDE_COLORS_BUTTON.getCenterX();
        int y = (int)Hud.SIDE_COLORS_BUTTON.getCenterY();
        game.view.mouse=new Point(x,y);
        paint(game);
        var saved=SaveGame.encode(m);
        var before=MinimapProbe.pixels(game);
        capture(game,folder,"mode-1");
        click(game,x,y);
        assert game.sideColors==SideColors.MINIMAP && game.mission==m && m.active()==m.keep;
        assert !Arrays.equals(before,MinimapProbe.pixels(game));
        var tactical=MinimapProbe.pixels(game);
        capture(game,folder,"mode-2");
        altA(game);
        assert game.sideColors==SideColors.WORLD && Arrays.equals(tactical,MinimapProbe.pixels(game));
        capture(game,folder,"mode-3");
        game.key(KeyEvent.VK_A);
        assert game.sideColors==SideColors.WORLD : "ordinary A was intercepted";
        assert SideColors.read(game.saves)==SideColors.WORLD;
        assert Arrays.equals(saved,SaveGame.encode(m)) : "display choice changed the save";
        click(game,x,y);
        assert game.sideColors==SideColors.PLAYERS && Arrays.equals(before,MinimapProbe.pixels(game));
        int cameraX=m.cameraX,cameraY=m.cameraY;
        click(game,Hud.mini.x+Hud.mini.width-8,Hud.mini.y+9);
        assert game.sideColors==SideColors.PLAYERS && (m.cameraX!=cameraX || m.cameraY!=cameraY);
        System.out.println("OK • skirmish colour, click, Alt+A, ordinary A, HUD markers and minimap navigation");
    }

    public static void main(String[] args) throws Exception {
        Path folder = args.length==0 ? null:Path.of(args[0]);
        EventQueue.invokeAndWait(()->{
            var game = new Game();
            game.timer.stop();
            game.view.setSize(Game.WIDTH,Game.HEIGHT);
            try {
                check(game,folder);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            } finally {
                game.dispose();
            }
        });
    }
}
