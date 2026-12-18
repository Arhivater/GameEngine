package GamePackage;

// Stable basis IDs match the four existing world builders. The editor's
// signed menu choices never appear in the file.
record MapBase(int id, int seed) {
    MapBase {
        if (id < 0 || id > 3 || id != Skirmish.GENERATION && seed != 0) {
            throw new IllegalArgumentException("Неизвестная основа карты.");
        }
    }

    static MapBase of(Skirmish plan) {
        if (plan == null) {
            return new MapBase(0, 0);
        }
        if (plan.authored) {
            return new MapBase(plan.terraced ? 3 : 2, 0);
        }
        return new MapBase(Skirmish.GENERATION, plan.seed);
    }

    int choice(int width) {
        return switch (id) {
            case 0 -> Crossing.WIDTH;
            case 2 -> -112;
            case 3 -> -113;
            default -> width;
        };
    }

    String header(int size) {
        return "TESIL-MAP 1\nsize " + size + " " + size + "\nbase " + id + " " + seed + "\n";
    }
}
