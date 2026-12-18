package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.GameEntity.Motion.*;

/** H-A10. Each paid impact restores up to five HP. */
final class Repair {
    static final int RANGE = 5, AMOUNT = 5, LIMIT = 6, COOLDOWN = 8*Mission.SECOND;

    static boolean worker(GameEntity e) {
        return e != null && e.origin == Worker && e.alive() && Kingdom.human(e);
    }

    static boolean repairing(GameEntity e) {
        return e.order != null && (e.order.command() == REPAIR || e.order.command() == AUTO_REPAIR);
    }

    static int duration(Mission m) {
        int ticks = Keep.buildTime();
        int tier = m.keep.hallTier();
        if (tier>=2) ticks += Technology.Tech.VOIVODESHIP.duration;
        if (tier>=3) ticks += Technology.Tech.FORTRESS.duration;
        return ticks/2;
    }

    static boolean restoring(GameEntity worker) {
        return repairing(worker) && worker.order.target()!=null && worker.order.target().origin==Ruins;
    }

    // Only a manual order starts reconstruction. Work belongs to the site, so
    // changing the builder cannot reset it or give several ticks of work at once.
    static void restore(Mission m, GameEntity e) {
        var site = e.order.target();
        if (site!=m.ruins || !available(m,e,site) || e.distanceTo(site)!=1) {
            e.clearAction();
            return;
        }
        if (--e.cadre<=0) e.start(WORK,Mission.SECOND);
        if (++site.workTime < duration(m)) return;
        e.clearAction();
        int cooldown = m.keep.musterReady;
        int tier = m.keep.hallTier();
        site.inflictDamage(site.HitPoints);
        m.keep = m.spawn(Keep,m.GameMap,e.owner,site.x,site.y,site.rotation);
        if (e.owner==m.enemy) m.keep.capturedTier = tier;
        m.keep.plinth = site.plinth;
        m.keep.HitPoints = m.keep.maxHealth();
        m.keep.musterReady = cooldown;
        if (m.hasKeep()) {
            m.effect(m.keep,"Ратуша восстановлена",Art.GOLD);
            m.say("Ратуша восстановлена. Найм и приказы снова доступны.",4);
        } else if (m.world.visible(m.keep)) m.say("Противник восстановил ратушу и занял её.",4);
    }

    static boolean target(GameEntity e, GameEntity site) {
        if (worker(e) && site!=null && site.origin==Ruins) {
            var m = e.location.world.m;
            return site.alive() && site.location==e.location && site==m.ruins
                    && (e.owner==m.TheHuman || e.owner==m.enemy) && m.battle.side(e)==m.battle.side(m.keep);
        }
        return worker(e) && site != null && site.owner == e.owner && site.location == e.location
                && BuildingDamage.structure(site.origin) && site.building == 0 && site.alive()
                && site.HitPoints < site.maxHealth();
    }

    private static boolean reserved(GameEntity e, GameEntity site) {
        if (site.origin == Ruins) {
            var m = site.location.world.m;
            var rival = e.owner==m.TheHuman ? m.enemy : m.TheHuman;
            for (var other : rival.PlayerEntity)
                if (other.alive() && restoring(other) && other.order.target()==site) return true;
        }
        for (var other : e.owner.PlayerEntity) {
            if (other != e && other.alive() && repairing(other) && other.order.target() == site) return true;
        }
        return false;
    }

    static boolean available(Mission m, GameEntity e, GameEntity site) {
        return target(e,site) && e != m.logistics.carrier && e.cooldown == 0
                && (site==m.ruins || e.owner.Wood>0) && !reserved(e,site);
    }

    static void claim(Mission m) {
        var site = m.ruins;
        if (site==null || !m.world.seen(1,site)) return;
        for (var e : m.enemy.PlayerEntity) {
            if (!available(m,e,site) || e.cargo()!=null || e.motion!=IDLE || !e.orders.isEmpty()
                    || e.order!=null && e.order.command()!=GATHER) continue;
            if (e.distanceTo(site)>1 && e.location.setPath(e,site.x,site.y,site,1)==null) continue;
            m.begin(e,new Mission.Order(REPAIR,site.x,site.y,site));
            return;
        }
    }

    static void toggle(Mission m) {
        if (!worker(m.active())) return;
        boolean on = !m.active().autoRepair;
        for (var e : m.selected) {
            if (!worker(e)) continue;
            e.autoRepair = on;
            if (!on && e.order != null && e.order.command() == AUTO_REPAIR) e.clearAction();
        }
        m.say(on ? "Авторемонт включён." : "Авторемонт выключен.",2);
    }

    private static GameEntity nearby(Mission m, GameEntity e) {
        GameEntity best = null;
        int range = Math.min(RANGE, m.battle.vision(e,7));
        for (var site : e.owner.PlayerEntity) {
            if (!available(m,e,site)) continue;
            int distance = e.distanceTo(site);
            if (distance > range) continue;
            int x = Math.clamp(e.x,site.x,site.x+site.width()-1);
            int y = Math.clamp(e.y,site.y,site.y+site.height()-1);
            if (!e.location.line(e.x,e.y,x,y)) continue;
            if (best != null && (distance > e.distanceTo(best) || distance == e.distanceTo(best)
                    && site.HitPoints*best.maxHealth() >= best.HitPoints*site.maxHealth())) continue;
            if (distance > 1) {
                var path = e.location.setPath(e,site.x,site.y,site,1);
                if (path == null || path.isEmpty()) continue;
            }
            best = site;
        }
        return best;
    }

    static boolean act(Mission m, GameEntity e) {
        if (e.autoRepair && e.order == null && e.orders.isEmpty() && worker(e) && e.owner == m.TheHuman
                && e.cooldown == 0 && e.cargo() == null && e != m.logistics.carrier && e.owner.Wood > 0
                && (m.tick+e.id)%5 == 0) {
            var site = nearby(m,e);
            if (site != null) m.begin(e,new Mission.Order(AUTO_REPAIR,site.x,site.y,site,e.location.depth));
        }
        if (!repairing(e)) return false;
        var site = e.order.target();
        if (!available(m,e,site) || e.workTime >= LIMIT) {
            e.clearAction();
            return true;
        }
        if (e.distanceTo(site) > 1) {
            m.advance(e,site.x,site.y,site,1);
            return true;
        }
        e.face(site);
        e.opponent = site;
        e.start(WORK,Mission.SECOND);
        if (site==m.ruins) restore(m,e);
        return true;
    }

    static void impact(Mission m, GameEntity e) {
        var site = e.order.target();
        if (!available(m,e,site) || e.distanceTo(site) != 1 || e.workTime >= LIMIT) {
            e.clearAction();
            return;
        }
        int restored = Math.min(AMOUNT,site.maxHealth()-site.HitPoints);
        site.HitPoints += restored;
        e.owner.Wood--;
        e.workTime++;
        m.effect(site,"+"+restored,Art.GOLD);
    }
}
