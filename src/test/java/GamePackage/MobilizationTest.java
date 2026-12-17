package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;

class MobilizationTest {
    private static GameEntity unit(Mission m, int id) {
        return m.TheHuman.PlayerEntity.stream().filter(e -> e.id == id).findFirst().orElseThrow();
    }

    private static void waitFor(Mission m, GameEntity e, GamePrototype type) {
        for (int i = 0; i < 145 && e.origin != type; i++) m.step();
        assert e.origin == type : e.x + "," + e.y + " " + m.hint;
    }

    private static void scenario(Mission m) throws Exception {
        GameEntity worker = m.TheHuman.PlayerEntity.stream().filter(GameEntity::worker).findFirst().orElseThrow();
        int workerId = worker.id;
        GameEntity second = m.TheHuman.PlayerEntity.stream().filter(e -> e.origin == Worker && e.id != workerId)
                .findFirst().orElseThrow();
        ((Picker)second.getAbility("GoldPicker")).amount = 13;
        int n = m.workers(), used = m.sites.used(), gold = m.TheHuman.Gold;
        int id = worker.id, secondId = second.id;
        worker.HitPoints = 40;
        m.select(worker);
        assert m.mobilization.call(m.keep);
        assert worker.order.command() == MUSTER && worker.origin == Worker && second.order == null;
        assert !m.mobilization.call(m.keep);
        m = SaveGame.decode(SaveGame.encode(m));
        worker = unit(m, id);
        assert worker.order.command() == MUSTER;
        waitFor(m, worker, Militia);
        assert m.workers() == n && m.sites.used() == used;
        assert m.TheHuman.Gold == gold && unit(m, secondId).cargo().amount == 13;
        assert worker.id == id && worker.HitPoints == 40 && worker.cargo() == null && !worker.worker();
        assert m.battle.armor(worker) >= 1 && worker.origin.canHit(Guard) && !worker.origin.canHit(Flyer);
        assert !m.hire(Worker);
        m = SaveGame.decode(SaveGame.encode(m));
        worker = unit(m, id);
        assert worker.origin == Militia && worker.militiaUntil > m.tick && m.keep.musterReady > m.tick;
        assert m.mobilization.recall(m.keep);
        assert worker.order.command() == BACK_TO_WORK;
        waitFor(m, worker, Worker);
        assert worker.worker() && worker.HitPoints == 40 && worker.getAbility("GoldPicker") != null;
        assert !m.mobilization.call(m.keep);
    }

    private static void duration() {
        Mission m = Trials.start(0, 2);
        GameEntity w = m.TheHuman.PlayerEntity.stream().filter(e -> e.origin == Worker).findFirst().orElseThrow();
        assert m.mobilization.call(m.keep);
        waitFor(m, w, Militia);
        int deadline = w.militiaUntil;
        GameEntity target = m.spawn(Grunt, m.GameMap, m.enemy, w.x-1, w.y, 0);
        int hp = target.HitPoints;
        m.select(w);
        m.world.survey();
        m.issue(ATTACK, target.x, target.y, target, false);
        for (int i = 0; i < 75 && target.HitPoints == hp; i++) m.step();
        assert target.HitPoints < hp;
        target.inflictDamage(target.HitPoints);
        assert w.alive();
        while (m.tick < deadline) m.step();
        assert w.origin == Worker && w.militiaUntil == 0;
    }

    public static void main(String[] args) throws Exception {
        scenario(Trials.start(0, 2));
        scenario(Skirmish.start(128, 1627, 0, 2));
        duration();
        Mission elves = Trials.start(1, 2);
        Mission orcs = Trials.start(2, 1);
        assert !elves.mobilization.call(elves.keep) && !orcs.mobilization.call(orcs.keep);
        System.out.println("OK • hall muster, same identity/HP/cap, safe cargo, combat, recall, expiry, cooldown and save/load");
    }
}
