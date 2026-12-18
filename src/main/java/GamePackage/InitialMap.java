package GamePackage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

// Both mouths share a coordinate. Only initial entrances belong to this plan.
record InitialMap(int width, int height, MapBase base, List<Position> entrances, List<Cell> cells,
        java.util.Map<Integer, Position> deposits, Position relic, List<Placement> placements) {
    record Position(int x, int y) {}

    record Cell(boolean cave, int x, int y, byte floor, boolean water, boolean bridge) {
        static Cell read(String[] fields) {
            boolean cave = fields[0].equals("cave");
            byte floor = switch (fields[3]) {
                case "floor" -> Map.FLOOR;
                case "narrow" -> Map.NARROW;
                case "soft" -> Map.SOFT;
                case "bedrock" -> Map.BEDROCK;
                case "water", "bridge" -> Map.FLOOR;
                case "ford" -> Map.FORD;
                case "mud" -> Map.MUD;
                default -> throw new IllegalArgumentException();
            };
            if (cave && !List.of("floor", "narrow", "soft", "bedrock").contains(fields[3])
                    || !cave && floor >= Map.SOFT) {
                throw new IllegalArgumentException();
            }
            return new Cell(cave, Integer.parseInt(fields[1]), Integer.parseInt(fields[2]),
                    floor, fields[3].equals("water"), fields[3].equals("bridge"));
        }

        Cell exchange(Frontier world) {
            Map map = cave ? world.cave : world.m.GameMap;
            Cell previous = new Cell(cave, x, y, map.floor[x][y], map.water[x][y], false);
            map.floor[x][y] = floor;
            map.water[x][y] = water;
            return previous;
        }
    }

    InitialMap {
        entrances = List.copyOf(entrances);
        if (width <= 0 || height <= 0 || entrances.isEmpty() || entrances.size() > 64) {
            throw new IllegalArgumentException("Проверьте размер карты и число переходов (1–64).");
        }
        cells = List.copyOf(cells);
        for (Cell cell : cells) {
            if (cell.x < 0 || cell.y < 0 || cell.x >= width || cell.y >= height) {
                throw new IllegalArgumentException("Клетка за границей карты (" + cell.x + "," + cell.y + ").");
            }
        }
        deposits = java.util.Map.copyOf(deposits);
        for (var entry : deposits.entrySet()) {
            Position p = entry.getValue();
            if (entry.getKey() < 0 || p.x < 1 || p.y < 1 || p.x >= width - 3 || p.y >= height - 3) {
                throw new IllegalArgumentException("Залежь за границей карты (" + p.x + "," + p.y + ").");
            }
        }
        placements = List.copyOf(placements);
        for (var placement : placements) {
            placement.bounds(width, height);
        }
        var seen = new HashSet<Position>();
        for (Position p : entrances) {
            if (p.x < 0 || p.y < 0 || p.x >= width || p.y >= height || !seen.add(p)) {
                throw new IllegalArgumentException("Неверный или повторный переход (" + p.x + "," + p.y + ").");
            }
        }
    }

    void populate(Mission m) {
        var buildings = new ArrayList<GameEntity>();
        for (var placement : placements) {
            GameEntity entity = placement.spawn(m);
            if (Placement.buildings.contains(entity.origin)) {
                buildings.add(entity);
            }
        }
        for (GameEntity building : buildings) {
            Map surface = m.GameMap;
            int x = building.doorX(), y = building.doorY();
            if (surface.solid(x, y) || surface.solid(x, y + 1) || m.world.gateAt(x, y) != null
                    || !surface.climb(0, x, y, x, y + 1)
                    || surface.elevation.slope(x, y) || surface.elevation.slope(x, y + 1)) {
                throw new IllegalArgumentException("Перекрыт выход (" + x + "," + y + ").");
            }
        }
    }

    void apply(Frontier world, TerrainLayout terrain) {
        Map surface = world.m.GameMap;
        if (width != surface.width || height != surface.height || !world.gates.isEmpty()) {
            throw new IllegalArgumentException("Нужна новая карта " + width + "×" + height + ".");
        }
        for (int id : deposits.keySet()) {
            if (id >= world.m.sites.deposits.size()) {
                throw new IllegalArgumentException("Нет залежи " + id + " на этой основе.");
            }
        }
        if (base != null && !base.equals(MapBase.of(world.m.layout))) {
            throw new IllegalArgumentException("Основа карты не совпадает.");
        }
        var previous = new ArrayList<Cell>();
        for (Cell cell : cells) {
            previous.add(cell.exchange(world));
        }
        try {
            for (Position p : entrances) {
                if (!surface.free(p.x, p.y) || !world.cave.free(p.x, p.y)) {
                    throw new IllegalArgumentException("Закрыт переход (" + p.x + "," + p.y + ").");
                }
            }
            if (relic != null && !world.cave.free(relic.x, relic.y)) {
                throw new IllegalArgumentException("Закрыта точка тесирита (" + relic.x + "," + relic.y + ").");
            }
            Elevation.attach(surface, terrain);
        } catch (IllegalArgumentException ex) {
            for (Cell cell : previous.reversed()) {
                cell.exchange(world);
            }
            throw ex;
        }
        for (var entry : deposits.entrySet()) {
            int id = entry.getKey();
            Position p = entry.getValue();
            var sites = world.m.sites.deposits;
            sites.set(id, new Sites.Deposit(p.x, p.y, sites.get(id).gold));
        }
        if (relic != null) {
            world.m.logistics.relicX = relic.x;
            world.m.logistics.relicY = relic.y;
        }
        for (Position p : entrances) {
            world.gate(p.x, p.y, null);
        }
    }
}
