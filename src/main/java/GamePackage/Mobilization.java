package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;

final class Mobilization {
    static final int DURATION = 40 * Mission.SECOND;
    static final int COOLDOWN = 60 * Mission.SECOND;
    static final int RADIUS = 7;

    private final Mission m;

    Mobilization(Mission m) {
        this.m = m;
    }

    boolean availableAt(GameEntity hall) {
        return hall != null && hall.alive() && hall.building == 0 && hall.location.depth == 0
                && (hall.origin == Keep || hall == m.camp) && m.battle.side(hall) == 0
                && (hall.owner == m.TheHuman || hall.owner == m.enemy);
    }

    private boolean eligible(GameEntity e, GameEntity hall) {
        return e.alive() && e.origin == Worker && e.location == hall.location && e.owner == hall.owner
                && e.cargo() == null && e != m.logistics.carrier && e.transport == 0
                && (e.order == null || e.order.command() != MUSTER);
    }

    int count(GameEntity hall, boolean recall) {
        if (!availableAt(hall)) return 0;
        int n = 0;
        for (GameEntity e : hall.owner.PlayerEntity) {
            if (recall) {
                if (e.alive() && e.location == hall.location && (e.origin == Militia || waiting(e, hall))) n++;
            } else if (eligible(e, hall) && e.distanceTo(hall) <= RADIUS) {
                n++;
            }
        }
        return n;
    }

    private boolean waiting(GameEntity e, GameEntity hall) {
        return e.order != null && e.order.command() == MUSTER && e.order.target() == hall;
    }

    boolean call(GameEntity hall) {
        if (m.technology.upgrading(hall) || count(hall, false) == 0 || hall.musterReady > m.tick) return false;
        int n = 0;
        for (GameEntity e : hall.owner.PlayerEntity)
            if (eligible(e, hall) && e.distanceTo(hall) <= RADIUS) {
                e.stop();
                m.begin(e, new Mission.Order(MUSTER, hall.x, hall.y, hall));
                n++;
            }
        hall.musterReady = m.tick + COOLDOWN;
        if (hall.owner == m.TheHuman) m.say("Мобилизация: к заставе идут рабочие (" + n + ").", 3);
        return true;
    }

    boolean recall(GameEntity hall) {
        if (m.technology.upgrading(hall) || count(hall, true) == 0) return false;
        for (GameEntity e : hall.owner.PlayerEntity) {
            if (!e.alive() || e.location != hall.location) continue;
            if (waiting(e, hall)) e.stop();
            else if (e.origin == Militia) {
                e.stop();
                m.begin(e, new Mission.Order(BACK_TO_WORK, hall.x, hall.y, hall));
            }
        }
        if (hall.owner == m.TheHuman) m.say("Ополченцы возвращаются к заставе.", 3);
        return true;
    }

    void expire(GameEntity e) {
        if (e.origin == Militia && e.militiaUntil <= m.tick) revert(e);
    }

    private void revert(GameEntity e) {
        e.stop();
        e.origin = Worker;
        e.militiaUntil = 0;
    }

    boolean act(GameEntity e) {
        Mission.Order order = e.order;
        if (order == null || order.command() != MUSTER && order.command() != BACK_TO_WORK) return false;
        GameEntity hall = order.target();
        boolean arm = order.command() == MUSTER;
        if (!availableAt(hall) || hall.owner != e.owner || hall.location != e.location
                || (arm ? e.origin != Worker || e.transport != 0 || e.cargo() != null || e == m.logistics.carrier
                        : e.origin != Militia)) {
            e.stop();
            return true;
        }
        if (e.distanceTo(hall) > 1) {
            m.advance(e, hall.x, hall.y, hall, 1);
            return true;
        }
        if (arm) {
            e.stop();
            e.origin = Militia;
            e.militiaUntil = m.tick + DURATION;
        } else revert(e);
        return true;
    }
}
