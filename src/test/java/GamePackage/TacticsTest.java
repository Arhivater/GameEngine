package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.MissionTest.*;
import static GamePackage.Mission.Command.*;

class TacticsTest {
    static int assault(boolean protect) throws Exception
    {
        Mission m=AcceptanceTest.site();
        var caster=m.add(Warden,21,41);
        var defender=m.add(Guard,24,41);
        if(protect) m.battle.prepare(caster,caster.x,caster.y);
        run(m,18);
        m.add(Grunt,25,41);
        m.world.survey();
        m=resume(m);
        run(m,70);
        return Guard.HitPointsMax-find(m.TheHuman,Guard).HitPoints;
    }

    static int storm(boolean packed) throws Exception
    {
        Mission m=AcceptanceTest.site();
        m.rival=2;
        var caster=m.spawn(Warden,m.GameMap,m.enemy,21,42,0);
        for(int i=-1;i<=1;i++)
        {
            var e=m.add(Guard,25,42+i*(packed ? 1:4));
            e.order=new Mission.Order(HOLD,e.x,e.y,null);
        }
        m.world.survey();
        assert Expedition.cast(m,caster);
        run(m,18);m=resume(m);run(m,12);
        int tick=m.tick;
        return (int)m.TheHuman.PlayerEntity.stream().filter(e->e.origin==Guard && e.slowUntil>tick).count();
    }

    static void returnTrip(int code) throws Exception
    {
        Mission m=Skirmish.start(128,code,0,2);
        var a=m.layout;
        var gate=m.world.gateAt(a.right,a.landing);
        // Send the original transport through the near entrance and back before the blockade.
        var scout=find(m.enemy,Worker);
        Expedition.transit(m,scout);
        for(int i=0;i<180 && scout.location.depth==0;i++) m.step();
        assert scout.location.depth==1;
        Expedition.transit(m,scout);
        for(int i=0;i<80 && scout.location.depth==1;i++) m.step();
        assert scout.location.depth==0 && m.tick<300;
        m.spawn(Archer,m.GameMap,m.enemy,a.southX,a.southY,0);
        var blockade=m.add(Tower,gate.x-2,gate.y-2);
        m.world.survey();
        run(m,30);
        assert gate.retry[1]>m.tick;
        blockade.inflictDamage(999);
        run(m,50);
        m=resume(m);
        boolean down=false,up=false;
        for(int i=0;i<1650 && m.logistics.altar==null;i++)
        {
            m.step();
            for(var e:m.enemy.PlayerEntity)
                if(e.id==scout.id && e.transport>0)
                {
                    if(e.location.depth==1 && e.distanceFrom(a.right,a.landing)<3) down=true;
                    if(down && e.location.depth==0 && e==m.logistics.carrier) up=true;
                }
        }
        assert down && up && m.logistics.altar!=null : "transit "+code+" "+down+" "+up+" "+m.tick;
        assert find(m.enemy,Guard).distanceFrom(a.right,a.landing)<=3 : "patrol "+code;
        var shrine=m.logistics.altar;
        shrine.inflictDamage(999);
        run(m,1);
        assert m.logistics.freeRelic();
        m=resume(m);
        for(int i=0;i<600 && m.logistics.altar==null;i++) m.step();
        assert m.logistics.altar!=null && m.logistics.altar.id!=shrine.id : "rebuild "+code+" "+m.tick;
        System.out.println("OK • "+code+" patrol returned, mine passage, delivery and second installation at "+m.tick);
    }

    static void check() throws Exception
    {
        int base=assault(false),shield=assault(true),dense=storm(true),spread=storm(false);
        System.out.println("Guard damage "+base+" / "+shield+" • storm hits "+dense+" / "+spread);
        assert base>shield && shield>0 && dense==3 && spread==1;
        for(int code:new int[]{1627,1632,1642}) returnTrip(code);
    }
    public static void main(String[] args) throws Exception { check(); }
}
