package GamePackage;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import static GamePackage.GamePrototype.*;

final class Technology {
    enum Tech {
        PROSPECTING("prospecting", "Методика золотоискателя", Scenario.Key.RESEARCH, 6 * Mission.SECOND,
                List.of(Keep, Camp), List.of(), Mission.Command.SEARCH);

        final String id, title;
        final Scenario.Key goldCost;
        final int duration;
        final List<GamePrototype> buildings;
        final List<Tech> prerequisites;
        final Mission.Command unlocked;

        Tech(String id, String title, Scenario.Key goldCost, int duration, List<GamePrototype> buildings,
                List<Tech> prerequisites, Mission.Command unlocked) {
            this.id = id;
            this.title = title;
            this.goldCost = goldCost;
            this.duration = duration;
            this.buildings = buildings;
            this.prerequisites = prerequisites;
            this.unlocked = unlocked;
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
        for (Tech tech : progress(owner).learned)
            if (tech.unlocked == command) return true;
        return false;
    }

    int goldCost(Tech tech) {
        return m.rules.get(tech.goldCost);
    }

    int remaining(Player owner, Tech tech) {
        Study study = progress(owner).study;
        return study != null && study.tech == tech ? study.remaining : 0;
    }

    String blocked(Player owner, GameEntity building, Tech tech) {
        if (owner != m.TheHuman && owner != m.enemy) return "Эта сторона не изучает технологии.";
        Progress state = progress(owner);
        if (state.learned.contains(tech)) return "Уже изучено.";
        if (!ready(owner, building, tech)) return "Нужна своя готовая застава.";
        if (state.study != null) return "Исследуется: " + state.study.tech.title + ".";
        for (Tech need : tech.prerequisites)
            if (!state.learned.contains(need)) return "Сначала изучите: " + need.title + ".";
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
        progress(owner).study = new Study(tech, building, tech.duration);
        if (owner == m.TheHuman) m.say("Начато исследование: " + tech.title + ".", 3);
        return true;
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
                state.learned.add(study.tech);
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
                if (!state.learned.containsAll(tech.prerequisites)) throw new IOException();
            String id = in.readUTF();
            if (id.isEmpty()) continue;
            Tech tech = Tech.byId(id);
            int index = in.readInt(), remaining = in.readInt();
            if (index < 0 || index >= all.size() || remaining < 1 || remaining > tech.duration
                    || !ready(owner, all.get(index), tech) || state.learned.contains(tech)
                    || !state.learned.containsAll(tech.prerequisites)) throw new IOException();
            state.study = new Study(tech, all.get(index), remaining);
        }
    }
}
