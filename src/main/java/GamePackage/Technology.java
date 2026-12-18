package GamePackage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import static GamePackage.GamePrototype.*;

final class Technology {
    enum Tech {
        PROSPECTING("prospecting", "Методика золотоискателя", 40, 0, 6, 5, 'J', Keep, Camp),
        VOIVODESHIP("H-R01", "Воеводство • Т2", 155, 105, 46, 8, 'H', Keep),
        SURVEYING("H-R03", "Землемерная служба", 60, 55, 23, 8, 'N', Shop),
        DRILL("H-R04", "Строевая выучка", 75, 50, 28, 8, 'I', Barracks),
        ENGINEERING("H-R05", "Полевая инженерия", 70, 75, 25, 9, 'P', Shop),
        FORTRESS("H-R02", "Крепость • Т3", 245, 185, 62, 9, 'F', Keep);

        final String id, title;
        final int gold, wood, duration, slot;
        final char key;
        final List<GamePrototype> buildings;

        Tech(String id, String title, int gold, int wood, int seconds, int slot, char key, GamePrototype... at) {
            this.id = id;
            this.title = title;
            this.gold = gold;
            this.wood = wood;
            duration = seconds * Mission.SECOND;
            this.slot = slot;
            this.key = key;
            buildings = List.of(at);
        }

        boolean available(EnumSet<Tech> learned) {
            return switch (this) {
                case PROSPECTING, VOIVODESHIP -> true;
                case FORTRESS -> learned.contains(VOIVODESHIP)
                        && (learned.contains(SURVEYING) || learned.contains(ENGINEERING));
                default -> learned.contains(VOIVODESHIP);
            };
        }

        static Tech byId(String id) throws IOException {
            for (Tech tech : values())
                if (tech.id.equals(id)) return tech;
            throw new IOException("Неизвестная технология: " + id);
        }
    }

    private record Study(Tech tech, GameEntity building, int remaining) {}

    private static class Progress {
        final EnumSet<Tech> learned = EnumSet.noneOf(Tech.class);
        Study study;
    }

    private final Mission m;
    private final Progress[] sides = {new Progress(), new Progress()};

    Technology(Mission m) {
        this.m = m;
    }

    private Progress progress(Player owner) {
        if (owner == m.TheHuman) return sides[0];
        if (owner == m.enemy) return sides[1];
        throw new IllegalArgumentException("У стороны нет исследований");
    }

    private boolean ready(Player owner, GameEntity building, Tech tech) {
        return building != null && building.owner == owner && building.alive() && building.building == 0
                && tech.buildings.contains(building.origin) && owner.PlayerEntity.contains(building);
    }

    boolean allows(Player owner, Mission.Command command) {
        if (owner != m.TheHuman && owner != m.enemy) return false;
        return command == Mission.Command.SEARCH && has(owner, Tech.PROSPECTING);
    }

    boolean humans(Player owner) {
        return m.trial && (owner == m.TheHuman && m.faction == 0 || owner == m.enemy && m.rival == 0);
    }

    boolean has(Player owner, Tech tech) {
        return progress(owner).learned.contains(tech);
    }

    int tier(Player owner) {
        if (!humans(owner)) return 1;
        return has(owner, Tech.FORTRESS) ? 3 : has(owner, Tech.VOIVODESHIP) ? 2 : 1;
    }

    private boolean built(Player owner, GamePrototype type) {
        return owner.PlayerEntity.stream().anyMatch(e -> e.origin == type && e.alive() && e.building == 0);
    }

    String recruitLock(GameEntity producer, GamePrototype type) {
        if (type.advancedProducer() == null) return "";
        if (producer == null || !humans(producer.owner) || producer.origin != type.advancedProducer()
                || !producer.alive() || producer.building > 0 || !producer.owner.PlayerEntity.contains(producer))
            return "Нужно здание • " + type.advancedProducer().name;
        if (type == Trebuchet) {
            if (tier(producer.owner) < 3 || !has(producer.owner, Tech.ENGINEERING)) return "Нужны Т3 и инженерия";
        } else if (!has(producer.owner, Tech.DRILL)) return "Нужна строевая выучка";
        return "";
    }

    String buildingLock(Player owner, GamePrototype type) {
        if (type == Yard) {
            if (!humans(owner) || tier(owner) < 3) return "Нужна крепость (Т3)";
            if (!built(owner, Shop) || !has(owner, Tech.ENGINEERING)) return "Нужны мастерская и инженерия";
        }
        if (!humans(owner)) return "";
        if (type == Tower && !built(owner, Barracks)) return "Нужна казарма";
        if ((type == Shop || type == Shrine) && tier(owner) < 2) return "Нужно воеводство (Т2)";
        return "";
    }

    int goldCost(Tech tech) {
        return tech == Tech.PROSPECTING ? m.rules.get(Scenario.Key.RESEARCH) : tech.gold;
    }

    Tech studying(GameEntity e) {
        if (e.owner != m.TheHuman && e.owner != m.enemy) return null;
        Study study = progress(e.owner).study;
        return study != null && study.building == e ? study.tech : null;
    }

    boolean upgrading(GameEntity hall) {
        if (hall == null || hall.origin != Keep) return false;
        Tech tech = studying(hall);
        return tech == Tech.VOIVODESHIP || tech == Tech.FORTRESS;
    }

    boolean cancelUpgrade(GameEntity hall) {
        if (!upgrading(hall) || hall.owner != m.TheHuman) return false;
        Tech tech = studying(hall);
        progress(hall.owner).study = null;
        hall.owner.Gold += goldCost(tech);
        hall.owner.Wood += tech.wood;
        m.say("Улучшение отменено. Припасы возвращены.", 3);
        return true;
    }

    int remaining(Player owner, Tech tech) {
        Study study = progress(owner).study;
        return study != null && study.tech == tech ? study.remaining : 0;
    }

    String blocked(Player owner, GameEntity building, Tech tech) {
        if (owner != m.TheHuman && owner != m.enemy) return "Эта сторона не изучает технологии.";
        Progress state = progress(owner);
        if (state.learned.contains(tech)) return "Уже изучено.";
        if (!ready(owner, building, tech)) return "Нужно готовое здание: " + tech.buildings.getFirst().name;
        if (tech != Tech.PROSPECTING && !humans(owner)) return "Только для Людей в стычке";
        if (tech == Tech.VOIVODESHIP && (!built(owner, Field) || !built(owner, Barracks))) {
            return "Постройте поле и казарму";
        }
        if (tech == Tech.FORTRESS && (!built(owner, Shop) || !tech.available(state.learned))) {
            return "Т2, мастерская и землемерная служба или инженерия";
        }
        if (state.study != null) return "Исследуется: " + state.study.tech.title + ".";
        if (!tech.available(state.learned)) return "Нужно воеводство (Т2)";
        if (owner.Wood < tech.wood) return "Требуется " + tech.wood + " дерева.";
        if (owner.Gold < goldCost(tech)) return "Требуется " + goldCost(tech) + " золота.";
        return "";
    }

    boolean start(Player owner, GameEntity building, Tech tech) {
        String reason = blocked(owner, building, tech);
        if (!reason.isEmpty()) {
            if (owner == m.TheHuman) m.say(reason, 3);
            return false;
        }
        owner.Gold -= goldCost(tech);
        owner.Wood -= tech.wood;
        progress(owner).study = new Study(tech, building, tech.duration);
        if (owner == m.TheHuman) m.say("Начато исследование: " + tech.title + ".", 3);
        return true;
    }

    void buildingLost(GameEntity building) {
        if (studying(building) != null) progress(building.owner).study = null;
    }

    void step() {
        for (Player owner : new Player[]{m.TheHuman, m.enemy}) {
            Progress state = progress(owner);
            Study study = state.study;
            if (study == null) continue;
            if (!ready(owner, study.building, study.tech)) {
                state.study = null;
                if (owner == m.TheHuman) m.say("Исследование остановлено: здание потеряно.", 3);
            } else if (study.remaining == 1) {
                int oldMax = study.building.maxHealth();
                state.learned.add(study.tech);
                study.building.HitPoints += study.building.maxHealth() - oldMax;
                state.study = null;
                if (owner == m.TheHuman) m.say(study.tech.title + ": исследование завершено.", 4);
            } else {
                state.study = new Study(study.tech, study.building, study.remaining - 1);
            }
        }
    }

    void restoreLegacyProspecting(boolean learned) {
        if (learned) sides[0].learned.add(Tech.PROSPECTING);
    }

    void write(DataOutputStream out, List<GameEntity> all) throws IOException {
        for (Progress state : sides) {
            out.writeInt(state.learned.size());
            for (Tech tech : state.learned) out.writeUTF(tech.id);
            Study study = state.study;
            out.writeUTF(study == null ? "" : study.tech.id);
            if (study != null) {
                out.writeInt(all.indexOf(study.building));
                out.writeInt(study.remaining);
            }
        }
    }

    void read(DataInputStream in, List<GameEntity> all) throws IOException {
        for (Player owner : new Player[]{m.TheHuman, m.enemy}) {
            Progress state = progress(owner);
            int count = in.readInt();
            if (count < 0 || count > Tech.values().length) throw new IOException();
            while (count-- > 0)
                if (!state.learned.add(Tech.byId(in.readUTF()))) throw new IOException();
            for (Tech tech : state.learned)
                if (!tech.available(state.learned) || tech != Tech.PROSPECTING && !humans(owner)) throw new IOException();
            String id = in.readUTF();
            if (id.isEmpty()) continue;
            Tech tech = Tech.byId(id);
            int index = in.readInt(), remaining = in.readInt();
            if (index < 0 || index >= all.size() || remaining < 1 || remaining > tech.duration
                    || !ready(owner, all.get(index), tech) || state.learned.contains(tech)
                    || !tech.available(state.learned) || tech != Tech.PROSPECTING && !humans(owner)) throw new IOException();
            state.study = new Study(tech, all.get(index), remaining);
        }
    }
}
