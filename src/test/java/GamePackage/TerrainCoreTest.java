package GamePackage;

import static GamePackage.GamePrototype.Worker;

class TerrainCoreTest {
    private static void automatic(int width, int height, int x, int y) {
        Map map = new Map(width, height);
        Player owner = new Player(0, 0, 0);
        GameEntity foot = new GameEntity(Worker, map, owner, x, y, 0, true);
        GameEntity cart = new GameEntity(Worker, map, owner, x, y, 0, true);
        cart.transport = 1;
        map.altitude[x+1][y-2] = 1;
        map.altitude[x+1][y] = 1;
        map.altitude[x+1][y+1] = 1;
        map.altitude[x+2][y+1] = 2;
        Elevation.attach(map, TerrainLayout.AUTO);
        assert map.canStep(foot, x, y-2, 0) && !map.canStep(cart, x, y-2, 0);
        assert map.canStep(cart, x, y, 0) && map.canStep(cart, x+1, y+1, 4);
        assert !map.canStep(foot, x+1, y, 7);
        assert !map.canStep(foot, x+2, y, 6);
        assert map.altitude[x+2][y+1] == 2;
    }

    private static void custom() {
        Map map = new Map(28, 19);
        TerrainLayout data = TerrainLayout.parse("""
                TESIL-TERRAIN 1
                area 4 5 17 12 0
                area 10 5 16 12 1
                ramp trail 9 10 E 1 foot
                ramp road 9 6 E 2 cargo
                """);
        Elevation.attach(map, data);
        Player owner = new Player(0, 0, 0);
        GameEntity cart = new GameEntity(Worker, map, owner, 9, 6, 0, true);
        cart.transport = 1;
        assert map.canStep(cart, 9, 6, 0) && map.canStep(cart, 9, 7, 0);
        assert !map.canStep(cart, 9, 10, 0) && !map.canStep(cart, 9, 11, 0);
        assert !map.canStep(cart, 9, 8, 1);
        Map invalid = new Map(28, 19);
        invalid.water[10][7] = true;
        try {
            Elevation.attach(invalid, data);
            throw new AssertionError("A ramp cannot touch water.");
        } catch (IllegalArgumentException ex) {
            assert invalid.elevation == null && invalid.altitude[10][6] == 0;
        }
    }

    private static void scenarios() throws Exception {
        for (int size : new int[]{80, -112, 112, 128}) {
            Mission auto = Skirmish.withTerrain(size, 1627, 0, 2, TerrainLayout.AUTO);
            assert auto.GameMap.elevation != null && auto.world.cave.elevation == null;
            Mission loaded = SaveGame.decode(SaveGame.encode(auto));
            assert loaded.terrain() == TerrainLayout.AUTO && loaded.GameMap.width == Math.abs(size);
            assert loaded.restart().terrain() == TerrainLayout.AUTO;
        }
        for (int size : new int[]{112, 128})
            for (int seed = 1627; seed < 1635; seed++) {
                Mission generated = Skirmish.withTerrain(size, seed, 0, 2, TerrainLayout.AUTO);
                assert generated.layout.seed == seed && generated.terrain() == TerrainLayout.AUTO;
            }
        TerrainLayout data = TerrainLayout.parse("""
                TESIL-TERRAIN 1
                area 22 22 28 29 0
                area 25 22 27 27 1
                ramp trail 24 24 E 1 foot
                ramp road 25 28 N 2 cargo
                """);
        Mission custom = Skirmish.withTerrain(80, 0, 0, 2, data);
        Mission restored = SaveGame.decode(SaveGame.encode(custom));
        assert restored.terrain().source().equals(data.source());
        assert restored.GameMap.altitude[26][24] == 1;
        assert !restored.GameMap.climb(1, 24, 24, 25, 24);
        assert restored.GameMap.climb(1, 25, 28, 25, 27);
    }

    private static void initialMaps() throws Exception {
        Mission authored = new Mission(false, TerrainLayout.parse("TESIL-TERRAIN 1\narea 24 38 25 39 2"));
        assert authored.GameMap.altitude[24][38] == 2;
        for (int size : new int[]{-112, 128}) {
            Skirmish base = size < 0 ? new Skirmish() : new Skirmish(size, 1627);
            int x = base.left + 1, y = base.landing;
            String source = """
                    TESIL-MAP 1
                    size %d %d
                    gate %d %d
                    area 4 5 17 12 0
                    area 10 5 16 12 1
                    ramp trail 9 10 E 1 foot
                    ramp road 9 6 E 2 cargo
                    """.formatted(base.size, base.size, x, y);
            source += "surface " + base.left + " " + base.landing + " water\n";
            TerrainLayout data = TerrainLayout.parse(source);
            Mission m = Skirmish.withTerrain(size, base.seed, 0, 2, data);
            assert m.world.gates.size() == 1 && m.world.gateAt(x, y) != null;
            assert m.GameMap.altitude[10][10] == 1;
            assert m.GameMap.climb(0, 9, 10, 10, 10);
            assert !m.GameMap.climb(1, 9, 10, 10, 10);
            assert m.GameMap.climb(1, 9, 6, 10, 6);
            Mission copy = SaveGame.decode(SaveGame.encode(m));
            assert copy.terrain().source().equals(source);
            assert copy.restart().world.gateAt(x, y) != null;
            GameEntity worker = m.spawn(Worker, m.GameMap, m.TheHuman, x, y, 0);
            assert m.world.cross(worker, m.world.gateAt(x, y));
            assert worker.location == m.world.cave && m.GameMap.GroundLevel[x][y] == null;
        }
        String crossing = "TESIL-MAP 1\nsize 80 80\ngate 33 38\nAUTO\n";
        Mission footOnly = new Mission(false, TerrainLayout.parse(crossing + "surface 33 38 narrow"));
        assert footOnly.GameMap.free(33, 38) && !footOnly.GameMap.allowsCargo(1, 33, 38);
        try {
            Skirmish.withTerrain(80, 0, 0, 2, TerrainLayout.parse(crossing + "surface 33 38 narrow"));
            throw new AssertionError("Cart route missing");
        } catch (IllegalArgumentException ex) {
            assert ex.getMessage().contains(Rules.transport[1]) : ex.getMessage();
        }
        try {
            Skirmish.withTerrain(80, 0, 0, 2, TerrainLayout.parse(crossing + "cave 2 2 floor\nrelic 2 2"));
            throw new AssertionError("Isolated relic");
        } catch (IllegalArgumentException ex) {
            assert ex.getMessage().contains("(2,2)") : ex.getMessage();
        }
        Mission m = new Mission(28, 19);
        m.world.cave.floor[5][6] = Map.BEDROCK;
        String header = "TESIL-MAP 1\nsize 28 19\ngate 2 3\n";
        for (String invalid : new String[]{"gate 28 0", "gate 5 6", "gate 2 3", "area 1 1 3 19 2",
                "ramp bad 27 3 E 1 foot", "gate -1 0"}) {
            try {
                TerrainLayout data = TerrainLayout.parse(header + "surface 3 4 water\nsurface 3 4 mud\ncave 1 1 bedrock\narea 0 0 27 18 2\n" + invalid);
                m.world.initialize(data);
                throw new AssertionError(invalid);
            } catch (IllegalArgumentException ex) {
                assert m.world.gates.isEmpty() && m.GameMap.elevation == null;
                assert m.GameMap.altitude[1][1] == 0;
                assert !m.GameMap.water[3][4] && m.GameMap.floor[3][4] == Map.FLOOR;
                assert m.world.cave.floor[1][1] == Map.FLOOR;
            }
        }
        m.world.initialize(TerrainLayout.parse(header + "AUTO"));
        assert m.world.gateAt(2, 3) != null && m.GameMap.elevation.layout.automatic;
    }

    public static void main(String[] args) throws Exception {
        automatic(22, 16, 5, 6);
        automatic(47, 29, 23, 16);
        custom();
        initialMaps();
        scenarios();
        System.out.println("OK • one terrain core on arbitrary grids, authored and generated maps, automatic and explicit ramps after save/reload");
    }
}
