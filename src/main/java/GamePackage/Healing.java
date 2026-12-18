package GamePackage;

import static GamePackage.Mission.Command.HEAL;

record Healing(int amount, int cost, int capacity, int range, int interval) {
    static Healing ability(Mission m, GameEntity caster) {
        return caster == null || caster.origin.healing == null || m.battle.side(caster) == 1
                ? null : caster.origin.healing;
    }

    boolean wounded(GameEntity caster, GameEntity unit) {
        return unit != null && unit.owner == caster.owner && unit.location == caster.location
                && unit.mobile() && unit.alive() && unit.HitPoints < unit.origin.HitPointsMax;
    }

    boolean reachable(GameEntity caster, GameEntity unit) {
        return wounded(caster, unit) && caster.distanceTo(unit) <= range
                && caster.location.line(caster.x, caster.y, unit.x, unit.y);
    }

    private GameEntity choose(Mission m, GameEntity caster) {
        int radius = m.world.sightRadius(caster);
        GameEntity best = null;
        int missing = 0;
        for (GameEntity unit : caster.owner.PlayerEntity) {
            if (!wounded(caster, unit) || !m.world.observes(caster, radius, unit.x, unit.y)
                    || !caster.location.line(caster.x, caster.y, unit.x, unit.y)) {
                continue;
            }
            int need = unit.origin.HitPointsMax - unit.HitPoints;
            for (GameEntity other : caster.owner.PlayerEntity) {
                if (other.patient == unit && other.cadre > other.duration / 2) {
                    need -= other.origin.healing.amount;
                }
            }
            if (need <= 0 || best != null && !best.worker() && unit.worker()) {
                continue;
            }
            // Compare missing fractions without rounding. A closer ally wins ties.
            if (best != null && best.worker() == unit.worker()) {
                int difference = need * best.origin.HitPointsMax - missing * unit.origin.HitPointsMax;
                if (difference < 0 || difference == 0 && caster.distanceTo(unit) >= caster.distanceTo(best)) {
                    continue;
                }
            }
            missing = need;
            best = unit;
        }
        return best;
    }

    boolean act(Mission m, GameEntity caster) {
        var order = caster.order;
        boolean manual = order != null && order.command() == HEAL;
        if (!manual && (!caster.auto || order != null || !caster.orders.isEmpty() || caster.tx != -1 || caster.target != null)) {
            return false;
        }
        if (manual && !wounded(caster, order.target())) {
            caster.clearAction();
            return false;
        }
        if (caster.mana < cost || caster.cooldown > 0) {
            return manual;
        }
        GameEntity unit = manual ? order.target() : choose(m, caster);
        if (unit == null) {
            return false;
        }
        if (!reachable(caster, unit)) {
            m.advance(caster, unit.x, unit.y, unit, caster.distanceTo(unit) > range ? range : 1);
            return true;
        }
        if (manual) {
            caster.order = null;
        }
        caster.path = null;
        caster.blocked = 0;
        caster.opponent = null;
        caster.patient = unit;
        caster.face(unit);
        caster.start(GameEntity.Motion.HEAL, interval);
        caster.cooldown = interval;
        return true;
    }

    void impact(GameEntity caster) {
        GameEntity unit = caster.patient;
        if (!reachable(caster, unit) || caster.mana < cost) {
            caster.patient = null;
            caster.cooldown = interval / 4;
            return;
        }
        int gain = Math.min(amount, unit.origin.HitPointsMax - unit.HitPoints);
        caster.mana -= cost;
        unit.HitPoints += gain;
    }
}
