package GamePackage;

import java.util.List;
import static GamePackage.GamePrototype.*;

record Placement(String side, GamePrototype type, int x, int y) {
    static final List<GamePrototype> units = List.of(Worker, Guard, Archer, Sapper, Rider, Priest, Flyer);
    static final List<GamePrototype> buildings = List.of(Field, Tower, Shop, Shrine, Barracks);
    static final List<GamePrototype> objects = List.of(Rock, Pine);

    static Placement read(String[] fields) {
        try {
            GamePrototype type = GamePrototype.type(fields[2]);
            String side = fields[1];
            if (side.equals("nature") ? !objects.contains(type)
                    : !List.of("player", "enemy").contains(side) || !units.contains(type) && !buildings.contains(type)) {
                throw new IllegalArgumentException();
            }
            return new Placement(side, type, Integer.parseInt(fields[3]), Integer.parseInt(fields[4]));
        } catch (java.io.IOException ex) {
            throw new IllegalArgumentException(ex);
        }
    }

    void bounds(int width, int height) {
        if (x < 0 || y < 0 || x > width - type.width || y > height - type.height) {
            throw new IllegalArgumentException("Объект вне карты (" + x + "," + y + ").");
        }
    }

    GameEntity spawn(Mission mission) {
        Player owner = switch (side) {
            case "player" -> mission.TheHuman;
            case "enemy" -> mission.enemy;
            default -> mission.nature;
        };
        Map map = mission.GameMap;
        for (int i = x; i < x + type.width; i++) {
            for (int j = y; j < y + type.height; j++) {
                if (!map.free(i, j, type.air) || mission.world.gateAt(i, j) != null) {
                    throw new IllegalArgumentException("Занята клетка (" + i + "," + j + ").");
                }
                if (buildings.contains(type) && (!mission.sites.foundation(x, y, i, j)
                        || map.floor[i][j] == Map.FORD || map.floor[i][j] == Map.STEEP
                        || map.floor[i][j] == Map.NARROW || map.altitude[x][y] != map.altitude[i][j])) {
                    throw new IllegalArgumentException("Неверное основание (" + i + "," + j + ").");
                }
                if (!type.air && !units.contains(type)) {
                    for (var gold : mission.sites.deposits) {
                        if (i >= gold.x && i < gold.x + Shaft.width && j >= gold.y && j < gold.y + Shaft.height) {
                            throw new IllegalArgumentException("Занята залежь (" + i + "," + j + ").");
                        }
                    }
                }
            }
        }
        return mission.spawn(type, map, owner, x, y, 0);
    }
}
