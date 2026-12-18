package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.HumanTierTest.*;
import static GamePackage.Technology.Tech.*;

class RuinsTest {
    private static void block(Mission m, GameEntity site) {
        for (int x=m.keep.x; x<m.keep.x+m.keep.width(); x++) {
            for (int y=m.keep.y; y<m.keep.y+m.keep.height(); y++)
                assert m.GameMap.GroundLevel[x][y] == site;
        }
    }

    private static Mission down(int size, int tier) throws Exception {
        Mission m = start(size);
        if (tier>=2) research(m,m.keep,VOIVODESHIP);
        if (tier==3) {
            research(m,place(m,Shop),ENGINEERING);
            research(m,m.keep,FORTRESS);
        }
        m.nextWave = Mission.INTERVAL;
        m.select(m.keep);
        assert m.hire(Guard);
        if (tier==1) assert m.technology.start(m.TheHuman,m.keep,VOIVODESHIP);
        assert !m.keep.inflictDamage(3000);
        assert m.keep.HitPoints==0 && !m.technology.upgrading(m.keep);
        assert !m.hire(Guard) && m.queue.isEmpty() && !m.mobilization.call(m.keep);
        m.step();
        assert !m.lost && !m.won && m.active()==null;
        m = MissionTest.resume(m);
        assert m.ruins!=null && m.ruins.width()==6 && m.ruins.height()==6;
        assert !Repair.target(MissionTest.find(m.enemy,Worker),m.ruins);
        block(m,m.ruins);
        return m;
    }

    private static void restore(int size, int tier) throws Exception {
        var m = down(size,tier);
        int expected = new int[]{0,650,1110,1730}[tier];
        assert Repair.duration(m)==expected;
        int x=m.keep.x, y=m.keep.y, angle=m.keep.rotation;
        var worker = MissionTest.find(m.TheHuman,Worker);
        worker.autoRepair=true;
        m.TheHuman.Wood=0;
        MissionTest.run(m,36);
        assert m.ruins.workTime==0;
        m.select(worker);
        m.issue(null,x,y,m.ruins,false);
        assert Repair.restoring(worker);
        for (int i=0; i<200 && m.ruins.workTime==0; i++) m.step();
        assert m.ruins.workTime==1 : worker.order;
        MissionTest.run(m,50);
        worker.stop();
        MissionTest.run(m,20);
        assert m.ruins.workTime==51;
        var second = m.TheHuman.PlayerEntity.stream().filter(e -> e!=worker && e.origin==Worker).findFirst().orElseThrow();
        m.select(second);
        m.issue(Mission.Command.REPAIR,x,y,m.ruins,false);
        assert !Repair.available(m,worker,m.ruins);
        for (int i=0; i<200 && m.ruins.workTime==51; i++) m.step();
        assert m.ruins.workTime==52;
        m = MissionTest.resume(m);
        assert m.ruins.workTime==52 && Repair.restoring(m.active());
        MissionTest.run(m,expected-53);
        assert !m.keep.alive() && m.ruins.workTime==expected-1;
        m.step();
        assert m.keep.alive() && m.ruins==null && m.keep.HitPoints==m.keep.maxHealth();
        assert m.keep.x==x && m.keep.y==y && m.keep.rotation==angle && m.technology.tier(m.TheHuman)==tier;
        block(m,m.keep);
        m = MissionTest.resume(m);
        m.select(m.keep);
        m.TheHuman.Wood=100;
        assert m.hire(Guard);
    }

    private static void clear(int size) throws Exception {
        var m = down(size,1);
        m.select(MissionTest.find(m.TheHuman,Barracks));
        assert m.hire(Guard);
        MissionTest.run(m,m.training);
        assert m.queue.isEmpty();
        var guard = MissionTest.find(m.TheHuman,Guard);
        m.select(guard);
        m.issue(null,m.keep.x,m.keep.y,m.ruins,false);
        assert guard.target==m.ruins;
        for (int i=0; i<600 && m.ruins!=null; i++) m.step();
        assert m.ruins==null && !m.lost;
        block(m,null);
        m = MissionTest.resume(m);
        assert m.ruins==null;
        int x = m.keep.x+2, y = m.keep.y+2;
        m.select(MissionTest.find(m.TheHuman,Guard));
        m.issue(Mission.Command.MOVE,x,y,null,false);
        MissionTest.run(m,160);
        assert m.active().x==x && m.active().y==y;
        m = MissionTest.resume(m);
        var win = MissionTest.resume(m);
        win.camp.inflictDamage(10000);
        win.step();
        assert win.won && !win.lost;
        MissionTest.find(m.TheHuman,Barracks).inflictDamage(10000);
        m.step();
        assert !m.lost && m.buildingsLeft()==1;
        MissionTest.find(m.TheHuman,Field).inflictDamage(10000);
        m.step();
        assert m.lost && !m.won && m.active().alive();
    }

    private static void ownership(int size) throws Exception {
        var m = size==80 ? Trials.start(0,0) : Skirmish.start(size,1627,0,0);
        place(m,Field);
        place(m,Barracks);
        m.TheHuman.Gold = m.TheHuman.Wood = 4000;
        research(m,m.keep,VOIVODESHIP);
        for (var unit : new java.util.ArrayList<>(m.TheHuman.PlayerEntity))
            if (unit.mobile() && unit.origin!=Worker) unit.inflictDamage(unit.HitPoints);
        m.nextWave = Mission.INTERVAL;
        m.keep.inflictDamage(1000);
        int x = m.keep.exitX(), y = m.keep.exitY();
        var visitor = m.spawn(Worker,m.GameMap,m.enemy,x,y,0);
        m.world.survey();
        assert Repair.available(m,visitor,m.ruins);
        MissionTest.run(m,25);
        assert Repair.restoring(visitor) && m.ruins.workTime>0;
        assert !Repair.available(m,MissionTest.find(m.TheHuman,Worker),m.ruins);
        m = MissionTest.resume(m);
        MissionTest.run(m,Repair.duration(m)-m.ruins.workTime);
        assert m.keep.owner==m.enemy && m.keep.alive() && !m.hasKeep();
        assert m.keep.hallTier()==2 && m.keep.HitPoints==660 && m.technology.tier(m.enemy)==1;
        assert m.enemy.PlayerEntity.contains(m.keep) && !m.TheHuman.PlayerEntity.contains(m.keep);
        assert !m.lost && !m.hire(Guard);
        m = MissionTest.resume(m);
        assert m.keep.owner==m.enemy && m.keep.hallTier()==2 && m.battle.armor(m.keep)==4;
        m.keep.inflictDamage(1000);
        m.world.survey();
        m = MissionTest.resume(m);
        assert Repair.available(m,MissionTest.find(m.TheHuman,Worker),m.ruins);
        assert Repair.duration(m)==1110;
    }

    public static void main(String[] args) throws Exception {
        for (int size : new int[]{80,128}) {
            ownership(size);
            clear(size);
            for (int tier=1; tier<=3; tier++) restore(size,tier);
        }
        System.out.println("OK • ruins, passage, same-faction capture, restart work, T1–T3 timing, reload and last building on 80/128");
    }
}
