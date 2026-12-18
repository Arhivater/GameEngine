package GamePackage;

import static GamePackage.GamePrototype.Worker;

class GeneratedTerracesTest {
    private static int distance(Mission m, int side, int index, int transport) {
        Skirmish layout = m.layout;
        Map map = m.GameMap;
        int x = side == 0 ? layout.west + 2 : layout.east - 3;
        var worker = new GameEntity(Worker, map, side == 0 ? m.TheHuman : m.enemy, x, layout.row, 0, true);
        worker.transport = transport;
        int[] gold = layout.deposits[side + index];
        int u = gold[0] + 1, v = gold[1] + 2;
        map.validating = true;
        try {
            var path = map.setPath(worker, u, v, null, 0);
            assert path != null : layout.seed + " / " + side + " / " + transport;
            return path.size();
        } finally {
            map.validating = false;
        }
    }

    private static void measure(int size) throws Exception {
        int near = 0, foot = 0, cart = 0, difference = 0;
        for (int seed = 1627; seed < 1643; seed++) {
            Skirmish base = new Skirmish(size, seed);
            TerrainLayout plan = base.resourceTerraces();
            Mission m = Skirmish.withTerrain(size, seed, 0, 2, plan);
            assert m.layout.seed == seed && m.world.gates.size() == 3;
            assert m.GameMap.floor[base.mid][base.ford] == Map.FORD;
            assert !m.GameMap.allowsCargo(1, base.mid, base.ford);
            assert m.GameMap.water[base.mid][0];
            assert !m.GameMap.water[base.mid][base.bridges[0]];
            int[] paired = new int[2];
            for (int side = 0; side < 2; side++) {
                near += distance(m, side, 0, 1);
                foot += distance(m, side, 2, 0);
                paired[side] = distance(m, side, 2, 1);
                cart += paired[side];
                int[] gold = base.deposits[side + 2];
                assert m.GameMap.altitude[gold[0]][gold[1]] == 1;
                int x = gold[0] + (side == 0 ? 4 : -3), y = gold[1] + 1;
                int u = x + (side == 0 ? -1 : 1);
                assert m.GameMap.climb(0, x, y, u, y) && !m.GameMap.climb(1, x, y, u, y);
                assert m.GameMap.climb(1, gold[0] - 2, y + 3, gold[0] - 2, y + 2);
            }
            difference = Math.max(difference, Math.abs(paired[0] - paired[1]));
            if (seed == 1627) {
                Mission restored = SaveGame.decode(SaveGame.encode(m));
                assert restored.restart().terrain().source().equals(plan.source());
                assert distance(restored, 0, 2, 1) == paired[0];
            }
        }
        System.out.printf(java.util.Locale.ROOT,
                "%d • mean steps to starting gold %.1f, terrace foot %.1f, cart %.1f, max cart gap %d%n",
                size, near / 32.0, foot / 32.0, cart / 32.0, difference);
    }

    public static void main(String[] args) throws Exception {
        measure(112);
        measure(128);
    }
}
