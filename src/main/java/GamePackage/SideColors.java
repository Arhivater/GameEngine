package GamePackage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Local presentation only. Never read by the simulation or saved in a mission. */
enum SideColors {
    PLAYERS(0, "Цвета игроков"),
    MINIMAP(1, "Стороны на мини-карте"),
    WORLD(2, "Стороны везде");

    enum Side {
        OWN("Ваш"), ALLY("Союзный"), ENEMY("Противник"), NEUTRAL("Нейтральный");

        final String label;

        Side(String label) {
            this.label = label;
        }
    }

    private final int settingsId;
    final String label;

    SideColors(int settingsId, String label) {
        this.settingsId = settingsId;
        this.label = label;
    }

    SideColors next() {
        return switch (this) {
            case PLAYERS -> MINIMAP;
            case MINIMAP -> WORLD;
            case WORLD -> PLAYERS;
        };
    }

    static Side side(Mission mission, Player owner) {
        if (owner == mission.TheHuman) return Side.OWN;
        if (owner == mission.enemy) return Side.ENEMY;
        // The current game has no allied player slots. Don't treat nature as a side in combat.
        return Side.NEUTRAL;
    }

    TeamLivery inWorld(Mission mission, Player owner) {
        return this == WORLD ? tacticalLivery(side(mission, owner)) : TeamLivery.forOwner(mission, owner);
    }

    private static TeamLivery tacticalLivery(Side side) {
        return switch (side) {
            case OWN -> TeamLivery.BLUE;
            case ALLY -> TeamLivery.TEAL;
            case ENEMY -> TeamLivery.RED;
            case NEUTRAL -> TeamLivery.NEUTRAL;
        };
    }

    int onMap(Mission mission, Player owner) {
        if (this == PLAYERS) return TeamLivery.forOwner(mission, owner).swatch();
        return switch (side(mission, owner)) {
            case OWN -> 0xf3f8ff;
            case ALLY -> 0x62ded0;
            case ENEMY -> 0xff6153;
            case NEUTRAL -> 0xaaaeb8;
        };
    }

    private static Path file(SaveGame saves) {
        return saves.directory.resolve("side-colors.dat");
    }

    static SideColors read(SaveGame saves) {
        try (var input = Files.newInputStream(file(saves))) {
            int id = input.read();
            if (input.read() == -1) {
                for (SideColors mode : values())
                    if (mode.settingsId == id) return mode;
            }
        } catch (IOException ignored) { }
        return PLAYERS;
    }

    void write(SaveGame saves) throws IOException {
        saves.replace(file(saves), new byte[]{(byte) settingsId});
    }
}
