package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.MissionTest.*;
import java.util.Arrays;

class SkirmishTest {
    static void check() throws Exception
    {
        for(int size:new int[]{112,128})
        {
            for(int i=0;i<16;i++)
            {
                Mission m=Skirmish.start(size,1627+i,i%3,(i+1)%3);
                Skirmish a=m.layout;
                assert a!=null && a.seed==1627+i;
                assert Arrays.equals(SaveGame.encode(m),SaveGame.encode(m.restart()));
                assert m.world.gates.size()==3 && !m.world.cave.known(0,a.left,a.landing);
                assert m.GameMap.remembersGate(0,a.left,a.landing) && !m.GameMap.known(0,a.right,a.landing);
                assert m.sites.deposits.get(0).known==1 && m.sites.deposits.get(1).known==2;
                assert Math.abs(a.approach[0]-a.approach[1])<=35;
                m.select(find(m.TheHuman,Worker));m.order(a.west-5,a.row-3,null);
                run(m,175);
                assert m.TheHuman.Gold>350 && find(m.TheHuman,Shaft).alive();
                if(i==0)
                {
                    Mission invalid=new Mission(new Skirmish(size,1627));
                    invalid.layout.populate(invalid,0,1);
                    for(int j=0;j<size;j++) invalid.GameMap.water[invalid.layout.mid][j]=true;
                    assert !invalid.layout.routes(invalid);
                }
            }
        }
        System.out.println("OK • 32 generated layouts, repeatable restarts, actual mining, blocked maps rejected");
        for(int i=0;i<6;i++)
        {
            Mission m=Skirmish.start(i<3 ? 112:128,1627+i,(i+1)%3,i%3);
            run(m,610);
            Mission copy=resume(m);
            run(m,690);run(copy,690);
            assert Arrays.equals(SaveGame.encode(m),SaveGame.encode(copy)) : "generated replay "+i;
            assert m.logistics.altar!=null && m.logistics.altar.owner==m.enemy;
            assert m.enemy.Gold>0 && m.sites.deposits.get(1).gold<2400;
        }
        for(int side=0;side<3;side++) intercept(side);
        clashes();
        recovery();
        frontier();
        TacticsTest.check();
    }

    // Only player orders and advancing time, including the loss of the convoy.
    static void intercept(int side)
    {
        Mission m=Skirmish.start(128,1627,side,(side+1)%3);
        var a=m.layout;
        var worker=find(m.TheHuman,Worker);
        m.select(worker);m.logistics.equip(worker);m.order(a.left,a.landing,null);
        run(m,155);m.world.switchTo(1);
        assert worker.location==m.map() && worker.transport==side+1;
        m.order(a.turn,a.landing,null);run(m,92);
        m.order(a.turn,a.hall,null);run(m,128);
        m.order(a.mid,a.hall,null);run(m,153);
        m.order(a.mid,a.ruins+3,null);run(m,65);
        m.issue(DIG,a.mid,a.ruins+2,null,false);run(m,45);
        m.issue(SHORE,a.mid,a.ruins+2,null,false);run(m,20);
        m.order(a.mid,a.ruins,null);run(m,55);
        assert m.logistics.carrier==worker;
        m.order(a.right,a.landing,null);run(m,420);
        assert m.world.cave.remembersGate(0,a.right,a.landing);
        m.order(a.right,a.landing,null);
        // Include the installation time and allow the returning crew to pass the woodcutters.
        for(int i=0;i<800 && m.logistics.altar==null;i++) m.step();
        assert worker.location==m.GameMap && !worker.alive() && m.logistics.altar!=null;
        assert m.logistics.altar.owner==m.enemy && m.logistics.carrier==null;
        System.out.println("OK • 128/1627 • "+Rules.transport[side+1]+" • AI intercept and captured installation");
    }

    static void frontier() throws Exception
    {
        for(int code:new int[]{1627,1632,1642})
        {
            Mission m=Skirmish.start(128,code,0,2);
            var a=m.layout;
            m.sites.deposits.get(1).gold=20;
            run(m,450);
            m=resume(m);
            for(int i=0;i<1700 && m.sites.deposits.get(3).gold==4800 && m.sites.deposits.get(5).gold==4800;i++) m.step();
            if(m.sites.deposits.get(3).gold==4800 && m.sites.deposits.get(5).gold==4800)
            {
                for(var w:m.enemy.PlayerEntity) if(w.origin==Worker)
                    System.out.println(code+" worker "+w.x+","+w.y+" layer "+w.location.depth+" "+w.order+" "+w.patrolX);
                throw new AssertionError("Eastern survey "+code+" at "+m.tick);
            }
            Mission b=Skirmish.start(128,code,0,2);
            var guard=find(b.enemy,Guard);
            var gate=b.world.gateAt(a.right,a.landing);
            var second=b.world.gateAt(a.southX,a.southY);
            assert !b.GameMap.remembersGate(1,second.x,second.y);
            b.spawn(Archer,b.GameMap,b.enemy,second.x,second.y,0);
            b.add(Tower,gate.x-2,gate.y-1);
            b.world.survey();
            Expedition.defend(b,guard,null);
            assert gate.retry[1]>b.tick && gate.retry[0]==0;
            assert guard.tx==second.x+1 && guard.ty==second.y+1 : guard.order;
        }
        System.out.println("OK • depleted mine, distant survey, renewed extraction, gate defence on 3 maps");
    }

    static void recovery() throws Exception
    {
        Mission m=Skirmish.start(128,1627,0,2);
        var a=m.layout;
        m.select(find(m.TheHuman,Worker));m.order(a.west-5,a.row-3,null);
        run(m,400);
        assert m.TheHuman.Gold>350 && m.enemy.Gold>150;
        var shaft=find(m.enemy,Shaft);
        int stock=m.sites.deposits.get(1).gold;
        var miner=m.enemy.PlayerEntity.stream().filter(e->e.origin==Worker && e.transport==0).findFirst().orElseThrow();
        shaft.inflictDamage(999);miner.inflictDamage(999);find(m.enemy,Guard).inflictDamage(999);
        run(m,250);
        assert find(m.enemy,Shaft).id!=shaft.id && find(m.enemy,Guard).alive();
        assert m.sites.deposits.get(1).gold<=stock;
        run(m,149);
        int wood=m.enemy.Wood,gold=m.enemy.Gold;
        m.step();
        assert m.enemy.Gold<gold && m.enemy.Wood<wood;
        assert m.enemy.PlayerEntity.stream().anyMatch(e->e.wave==1 && e.origin==Rider);
        Mission copy=resume(m);
        run(m,350);run(copy,350);
        assert Arrays.equals(SaveGame.encode(m),SaveGame.encode(copy));
        assert m.sites.deposits.get(1).gold<stock;
        assert m.enemy.PlayerEntity.stream().anyMatch(e->e.wave==1 && e.distanceTo(m.keep)<10) || m.battle.rolls>0;
        System.out.println("OK • 128/1627 Humans vs Tagrs, two incomes, rebuild after three losses, paid assault, replay");
    }

    // Controlled encounters, not full games. Identical squad sizes in each direction.
    private static void clashes()
    {
        for(int arena=0;arena<3;arena++)
        {
            int[] wins=new int[3];
            for(int side=0;side<3;side++) for(int rival=0;rival<3;rival++)
            {
                if(side==rival) continue;
                Mission m=new Mission(false);
                m.keep=m.add(Keep,8,7);m.camp=m.add(Camp,68,65);
                m.faction=side;m.rival=rival;
                Map map=arena==2 ? m.world.cave:m.GameMap;
                int x=arena==0 ? 39:arena==1 ? 26:37,y=arena==1 ? 42:arena==0 ? 41:38;
                for(int sign:new int[]{-1,1})
                {
                    Player owner=sign<0 ? m.TheHuman:m.enemy;
                    m.spawn(Guard,map,owner,x+sign,y,0);
                    m.spawn(Archer,map,owner,x+2*sign,y,0);
                }
                m.world.survey();run(m,350);
                assert m.battle.rolls>0;
                int ours=m.TheHuman.PlayerEntity.size()-1,theirs=m.enemy.PlayerEntity.size()-1;
                if(ours>theirs) wins[side]++;
                if(theirs>ours) wins[rival]++;
            }
            System.out.println(new String[]{"bridge","field","gallery"}[arena]+" • 6 trials, survivor leads "+Arrays.toString(wins));
        }
    }
}
