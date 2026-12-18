package GamePackage;

import java.nio.file.Files;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

class MapEditorTest {
    private static void edit(int size) throws Exception {
        MapEditor editor = new MapEditor(size, 1627);
        Mission original = editor.copy();
        var tools = (JPanel)editor.getComponent(0);
        var layer = (JComboBox<?>)tools.getComponent(1);
        var brush = (JComboBox<?>)tools.getComponent(2);
        if (original.terrain().automatic) {
            brush.setSelectedItem("Высота 1");
            editor.paintCell(3, 3);
            assert editor.copy().GameMap.altitude[3][3] == 1;
            editor.undo();
            assert editor.copy().terrain().automatic;
        }
        layer.setSelectedIndex(1);
        brush.setSelectedItem("floor");
        editor.paintCell(2, 2);
        assert editor.copy().world.cave.floor[2][2] == Map.FLOOR;
        editor.undo();
        assert editor.copy().world.cave.floor[2][2] == Map.BEDROCK;
        editor.redo();
        brush.setSelectedItem("Переход");
        editor.paintCell(2, 2);
        editor.undo();
        layer.setSelectedIndex(0);
        brush.setSelectedItem("mud");
        editor.paintCell(3, 3);
        brush.setSelectedItem("player guard");
        editor.paintCell(1, 1);
        brush.setSelectedItem("nature rock");
        editor.paintCell(1, 1);
        try {
            editor.copy();
            throw new AssertionError("Overlapping placements");
        } catch (IllegalArgumentException ex) {
            assert ex.getMessage().contains("(1,1)");
        }
        editor.undo();
        editor.paintCell(1, 4);
        brush.setSelectedItem("enemy tower");
        editor.paintCell(0, 7);
        if (original.layout != null) {
            var gold = original.sites.deposits.get(2);
            brush.setSelectedItem("Залежь 2");
            editor.paintCell(gold.x + 1, gold.y);
            layer.setSelectedIndex(1);
            brush.setSelectedItem("Тесирит");
            editor.paintCell(original.logistics.relicX + 1, original.logistics.relicY);
        }
        Mission changed = editor.copy();
        assert changed.GameMap.GroundLevel[1][1].owner == changed.TheHuman;
        assert changed.GameMap.GroundLevel[1][4].origin == GamePrototype.Rock;
        assert changed.GameMap.GroundLevel[1][8].owner == changed.enemy;
        assert changed.restart().GameMap.GroundLevel[0][7].origin == GamePrototype.Tower;
        if (original.layout != null) {
            Mission restored = SaveGame.decode(SaveGame.encode(changed));
            assert restored.sites.deposits.get(2).x == original.sites.deposits.get(2).x + 1;
            assert restored.restart().logistics.relicX == original.logistics.relicX + 1;
        }
        assert changed.GameMap.floor[3][3] == Map.MUD;
        assert original.world.cave.floor[2][2] == Map.BEDROCK;
        assert changed.faction == 0 && changed.rival == 2;
        var dir = Files.createTempDirectory("map-editor");
        var path = dir.resolve("copy.terrain");
        try {
            editor.save(path);
            try {
                editor.save(path);
                throw new AssertionError("Overwrote existing file");
            } catch (java.nio.file.FileAlreadyExistsException expected) {
                assert Files.readString(path).equals(changed.terrain().source());
            }
            var other = new MapEditor(size == 80 ? 128 : 80, -77);
            other.load(path);
            Mission reopened = other.copy();
            assert reopened.terrain().source().equals(changed.terrain().source());
            assert reopened.GameMap.width == changed.GameMap.width;
            assert MapBase.of(reopened.layout).equals(MapBase.of(changed.layout));
        } finally {
            Files.deleteIfExists(path);
            Files.delete(dir);
        }
    }

    private static void playCopy(int size) throws Exception {
        MapEditor editor = new MapEditor(size, 1627);
        var base = editor.copy().layout;
        var tools = (JPanel)editor.getComponent(0);
        var layer = (JComboBox<?>)tools.getComponent(1);
        var brush = (JComboBox<?>)tools.getComponent(2);
        EditorProbe.find(editor, "Террасы у золота").doClick();
        brush.setSelectedItem("Переход");
        editor.paintCell(base.left, base.landing);
        editor.paintCell(base.left + 1, base.landing);
        int x = base.west - 5, y = base.row - 2;
        brush.setSelectedItem("Залежь 0");
        editor.paintCell(x, y);
        layer.setSelectedIndex(1);
        brush.setSelectedItem("Тесирит");
        editor.paintCell(base.mid + 1, base.ruins);
        var dir = Files.createTempDirectory("edited-skirmish");
        var path = dir.resolve("play.terrain");
        try {
            editor.save(path);
            MapEditor second = new MapEditor(80, 0);
            second.load(path);
            Mission m = second.copy();
            assert m.faction == 0 && m.rival == 2 && m.layout.seed == base.seed;
            assert m.terrain().ramps.size() == 4;
            assert m.world.gateAt(base.left, base.landing) == null;
            assert m.world.gateAt(base.left + 1, base.landing) != null;
            assert m.logistics.relicX == base.mid + 1 && m.logistics.relicY == base.ruins;
            assert m.sites.deposits.get(0).known == 1;
            int start = m.TheHuman.Gold;
            m.select(MissionTest.find(m.TheHuman, GamePrototype.Worker));
            m.order(x, y, null);
            MissionTest.run(m, 250);
            assert m.TheHuman.Gold > start && MissionTest.find(m.TheHuman, GamePrototype.Shaft).alive();
            assert Files.readString(path).equals(m.terrain().source());
        } finally {
            Files.deleteIfExists(path);
            Files.delete(dir);
        }
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                playCopy(112);
                playCopy(128);
                for (int size : new int[]{80, -112, -113, 112, 128}) {
                    edit(size);
                }
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });
        System.out.println("OK • map editor on five bases, layers, undo/redo, separate copies and safe export");
    }
}
