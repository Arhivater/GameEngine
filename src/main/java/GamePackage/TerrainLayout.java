package GamePackage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

final class TerrainLayout {
    static final int TEXT_LIMIT = 16384;
    static final TerrainLayout AUTO = new TerrainLayout("AUTO", List.of(), List.of(), null, true);
    record Area(int x, int y, int u, int v, int height) {}
    record Ramp(String id, int x, int y, int dx, int dy, int width, boolean cargo) {}

    private final String source;
    final List<Area> areas;
    final List<Ramp> ramps;

    final InitialMap initial;
    final List<InitialMap.Cell> surfaceEdits;
    private final java.util.BitSet decks = new java.util.BitSet();
    final boolean automatic;

    private TerrainLayout(String source, List<Area> areas, List<Ramp> ramps, InitialMap initial, boolean automatic) {
        this.initial = initial;
        var edits = new java.util.LinkedHashMap<Integer, InitialMap.Cell>();
        if (initial != null) {
            for (var cell : initial.cells()) {
                if (!cell.cave()) {
                    int index = cell.y() * initial.width() + cell.x();
                    edits.put(index, cell);
                    decks.set(index, cell.bridge());
                }
            }
        }
        surfaceEdits = List.copyOf(edits.values());
        this.automatic = automatic;
        this.source = source;
        this.areas = List.copyOf(areas);
        this.ramps = List.copyOf(ramps);
    }

    boolean bridge(int x, int y) {
        return initial != null && decks.get(y * initial.width() + x);
    }

    String source() {
        return source;
    }

    static TerrainLayout parse(String source) {
        if (source.length() > TEXT_LIMIT) throw new IllegalArgumentException("Слишком большой файл рельефа.");
        if (source.equals("AUTO")) return AUTO;
        var areas = new ArrayList<Area>();
        var ramps = new ArrayList<Ramp>();
        var ids = new HashSet<String>();
        MapBase base = null;
        var entrances = new ArrayList<InitialMap.Position>();
        var deposits = new java.util.HashMap<Integer, InitialMap.Position>();
        InitialMap.Position relic = null;
        var placements = new ArrayList<Placement>();
        var cells = new ArrayList<InitialMap.Cell>();
        int widthMap = 0, heightMap = 0;
        boolean level = false, automatic = false;
        boolean header = false;
        int lineNo = 0;
        for (String line : source.split("\\R")) {
            lineNo++;
            line = line.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            try {
                String[] parts = line.split("\\s+");
                if (!header) {
                    level = line.equals("TESIL-MAP 1");
                    if (!level && !line.equals("TESIL-TERRAIN 1")) throw new IllegalArgumentException();
                    header = true;
                } else if (level && widthMap == 0) {
                    if (!parts[0].equals("size") || parts.length != 3) {
                        throw new IllegalArgumentException();
                    }
                    widthMap = number(parts[1]);
                    heightMap = number(parts[2]);
                    if (widthMap == 0 || heightMap == 0) {
                        throw new IllegalArgumentException();
                    }
                } else if (level && base == null && parts[0].equals("base") && parts.length == 3) {
                    base = new MapBase(number(parts[1]), Integer.parseInt(parts[2]));
                } else if (level && parts[0].equals("gate") && parts.length == 3) {
                    entrances.add(new InitialMap.Position(number(parts[1]), number(parts[2])));
                } else if (level && parts.length == 4 && (parts[0].equals("surface") || parts[0].equals("cave"))) {
                    cells.add(InitialMap.Cell.read(parts));
                } else if (level && parts[0].equals("deposit") && parts.length == 4) {
                    deposits.put(number(parts[1]), new InitialMap.Position(number(parts[2]), number(parts[3])));
                } else if (level && parts[0].equals("relic") && parts.length == 3) {
                    relic = new InitialMap.Position(number(parts[1]), number(parts[2]));
                } else if (level && parts[0].equals("spawn") && parts.length == 5) {
                    placements.add(Placement.read(parts));
                } else if (level && line.equals("AUTO") && !automatic) {
                    automatic = true;
                } else if (parts[0].equals("area") && parts.length == 6) {
                    int x = number(parts[1]), y = number(parts[2]), u = number(parts[3]), v = number(parts[4]);
                    int h = number(parts[5]);
                    if (areas.size() >= 128 || u < x || v < y || h > 8) throw new IllegalArgumentException();
                    areas.add(new Area(x, y, u, v, h));
                } else if (parts[0].equals("ramp") && parts.length == 7) {
                    String id = parts[1];
                    if (ramps.size() >= 256 || !id.matches("[A-Za-z0-9_-]{1,48}") || !ids.add(id))
                        throw new IllegalArgumentException();
                    int direction = List.of("E", "N", "W", "S").indexOf(parts[4]);
                    int width = number(parts[5]);
                    boolean cargo = parts[6].equals("cargo");
                    if (direction < 0 || width < 1 || width > 12 || cargo && width < 2
                            || !cargo && !parts[6].equals("foot")) throw new IllegalArgumentException();
                    ramps.add(new Ramp(id, number(parts[2]), number(parts[3]), Map.dx[direction * 2],
                            Map.dy[direction * 2], width, cargo));
                } else {
                    throw new IllegalArgumentException();
                }
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Некорректный рельеф: строка " + lineNo, ex);
            }
        }
        if (automatic && (!areas.isEmpty() || !ramps.isEmpty())) {
            throw new IllegalArgumentException("AUTO несовместим с заданными высотами и подъёмами.");
        }
        if (!automatic && areas.isEmpty()) throw new IllegalArgumentException("В рельефе нет областей.");
        InitialMap initial = level ? new InitialMap(widthMap, heightMap, base, entrances, cells, deposits, relic, placements) : null;
        return new TerrainLayout(source, areas, ramps, initial, automatic);
    }

    private static int number(String value) {
        int n = Integer.parseInt(value);
        if (n < 0 || n > 1024) throw new IllegalArgumentException();
        return n;
    }

    static TerrainLayout terraces() {
        return BuiltIn.TERRACES;
    }

    private static class BuiltIn {
        static final TerrainLayout TERRACES = read();

        private static TerrainLayout read() {
            try (InputStream in = TerrainLayout.class.getResourceAsStream("/terrain/twin-terraces.terrain")) {
                if (in == null) throw new IOException("Missing default terrain asset");
                return parse(new String(in.readNBytes(TEXT_LIMIT + 1), StandardCharsets.UTF_8));
            } catch (IOException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
