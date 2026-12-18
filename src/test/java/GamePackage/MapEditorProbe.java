package GamePackage;

import java.awt.EventQueue;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import javax.swing.JDialog;

class MapEditorProbe {
    private static void run() {
        Game game = new Game();
        game.timer.stop();
        try {
            game.startMission(Trials.start(0, 2));
            game.save();
            byte[] slot = Files.readAllBytes(game.saves.slot);
            game.menu();
            game.showScreen(Game.Screen.TRIAL);
            EventQueue.invokeLater(() -> {
                for (Window window : Window.getWindows()) {
                    if (window instanceof JDialog dialog && dialog.getContentPane() instanceof MapEditor editor) {
                        try {
                            EditorProbe.find(editor, "Люди против Тагров").doClick();
                        } finally {
                            dialog.dispose();
                        }
                    }
                }
            });
            game.key(KeyEvent.VK_F4);
            assert game.screen == Game.Screen.PLAY && game.testingMap;
            assert game.mission.GameMap.width == 128;
            game.save();
            game.startMission(game.mission.restart());
            game.save();
            assert Arrays.equals(slot, Files.readAllBytes(game.saves.slot));
            game.load();
            assert !game.testingMap && game.mission.GameMap.width == 80;
            System.out.println("OK • F4, play copy, slot unchanged through restart, original reloaded");
        } catch (IOException ex) {
            throw new AssertionError(ex);
        } finally {
            game.dispose();
        }
    }

    public static void main(String[] args) throws Exception {
        if (!Boolean.getBoolean("tesil.testProfile")) {
            throw new IllegalStateException("Use an isolated test profile");
        }
        EventQueue.invokeAndWait(MapEditorProbe::run);
    }
}
