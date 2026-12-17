package GamePackage;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import static GamePackage.GamePrototype.*;

class ElevationTest {
    private static final int LOW_X = 43, LOW_Y = 66, TOP_X = 48, TOP_Y = 66;

    private record Cell(int x, int y) {}

    private static List<Cell> path(Map map, GameEntity e, int x, int y) {
        map.validating = true;
        try {
            var steps = map.setPath(e, x, y, null, 0);
            if (steps == null) return List.of();
            int u = e.x, v = e.y;
            List<Cell> cells = new ArrayList<>();
            for (int step : steps) {
                assert map.canStep(e, u, v, step);
                u += Map.dx[step];
                v += Map.dy[step];
                cells.add(new Cell(u, v));
            }
            assert u == x && v == y;
            return cells;
        } finally {
            map.validating = false;
        }
    }

    private static GameEntity probe(Mission m, int x, int y, int transport) {
        GameEntity probe = new GameEntity(Worker, m.GameMap, m.TheHuman, x, y, 0, true);
        probe.transport = transport;
        return probe;
    }

    private static void routes() throws Exception {
        Mission m = Skirmish.terraces(0, 2, true);
        Map map = m.GameMap;
        assert m.layout.terraced && map.elevation != null;
        assert map.altitude[LOW_X][LOW_Y] == 0 && map.altitude[45][66] == 1
                && map.altitude[TOP_X][TOP_Y] == 2;
        GameEntity foot = probe(m, LOW_X, LOW_Y, 0);
        GameEntity cart = probe(m, LOW_X, LOW_Y, 1);
        assert map.canStep(foot, 44, 66, 0) && map.canStep(foot, 45, 66, 4);
        assert !map.canStep(cart, 44, 66, 0) && !map.canStep(cart, 45, 66, 4);
        assert !map.canStep(foot, 44, 65, 0) && !map.canStep(foot, 44, 65, 7);
        var shortPath = path(map, foot, TOP_X, TOP_Y);
        var widePath = path(map, cart, TOP_X, TOP_Y);
        assert shortPath.contains(new Cell(45, 66)) && shortPath.contains(new Cell(47, 66));
        assert widePath.size() > shortPath.size() && widePath.stream().anyMatch(cell -> cell.y == 71);
        assert path(map, probe(m, TOP_X, TOP_Y, 1), LOW_X, LOW_Y).stream().anyMatch(cell -> cell.y == 71);

        GameEntity closesOne = m.spawn(Rock, map, m.nature, 49, 70, 0);
        GameEntity closesOther = m.spawn(Rock, map, m.nature, 50, 70, 0);
        assert path(map, cart, TOP_X, TOP_Y).isEmpty();
        assert !path(map, foot, TOP_X, TOP_Y).isEmpty();
        closesOne.inflictDamage(closesOne.HitPoints);
        assert !path(map, cart, TOP_X, TOP_Y).isEmpty();
        closesOther.inflictDamage(closesOther.HitPoints);
        assert m.world.cave.elevation == null;
        Mission loaded = SaveGame.decode(SaveGame.encode(m));
        assert loaded.layout.terraced && loaded.GameMap.elevation != null;
        assert path(loaded.GameMap, probe(loaded, LOW_X, LOW_Y, 1), TOP_X, TOP_Y).equals(widePath);
        assert loaded.restart().layout.terraced;
        assert Skirmish.terraces(0, 2).GameMap.elevation == null;
    }

    private static void sight() {
        Mission m = Skirmish.terraces(0, 2, true);
        Map map = m.GameMap;
        GameEntity low = m.spawn(Archer, map, m.TheHuman, 44, 64, 0);
        GameEntity high = m.spawn(Guard, map, m.enemy, 47, 65, 0);
        m.world.survey();
        assert !map.visible(0, high.x, high.y);
        assert map.visible(1, low.x, low.y);
        GameEntity eyes = m.spawn(Flyer, map, m.TheHuman, 46, 64, 0);
        m.world.survey();
        assert map.visible(0, high.x, high.y);
        assert !map.canFire(low, high);
        GameEntity upper = m.spawn(Archer, map, m.TheHuman, 49, 65, 0);
        m.world.survey();
        assert map.canFire(upper, high);
        eyes.inflictDamage(eyes.HitPoints);
        upper.inflictDamage(upper.HitPoints);
        m.world.survey();
        assert !map.visible(0, high.x, high.y) && map.known(0, high.x, high.y);
        assert !m.world.seen(0, high);
    }

    private static void convoy() throws Exception {
        Mission m = Skirmish.terraces(0, 2, true);
        GameEntity cart = m.spawn(Worker, m.GameMap, m.TheHuman, LOW_X, LOW_Y, 0);
        cart.transport = 1;
        ((Picker)cart.getAbility("GoldPicker")).amount = 40;
        m.spawn(Guard, m.GameMap, m.TheHuman, 50, 69, 0);
        m.spawn(Guard, m.GameMap, m.TheHuman, 51, 67, 0);
        m.select(cart);
        m.world.survey();
        m.order(TOP_X, TOP_Y, null);
        int startId = cart.id;
        boolean usedHaul = false;
        for (int i = 0; i < 380; i++) {
            if (i == 31) {
                var bytes = SaveGame.encode(m);
                m = SaveGame.decode(bytes);
                assert Arrays.equals(bytes, SaveGame.encode(m));
                cart = m.active();
                assert cart.id == startId && cart.transport == 1;
            }
            m.step();
            if (cart.y == 71) usedHaul = true;
            if (cart.x == TOP_X && cart.y == TOP_Y && cart.order == null) break;
        }
        assert usedHaul && cart.x == TOP_X && cart.y == TOP_Y : cart.x + "," + cart.y + " " + m.hint;
        assert cart.location == m.GameMap && cart.cargo().amount == 40;
        m.world.survey();
        assert !m.sites.plan(cart, Tower, 49, 69, 0).error().isEmpty();
        m.world.survey();
        m.order(48, 68, null);
        MissionTest.run(m, 42);
        var site = m.sites.plan(cart, Shaft, 48, 65, 3);
        assert site.error().isEmpty() : site.error();
    }

    public static void main(String[] args) throws Exception {
        routes();
        sight();
        convoy();
        System.out.println("OK • terraced skirmish, feet and carts, no cliff shortcuts, blockage, visibility, live convoy and reload");
    }
}
