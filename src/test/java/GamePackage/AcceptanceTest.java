package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Scenario.Key.*;
import static GamePackage.MissionTest.*;

class AcceptanceTest {
    static void rules() throws Exception
    {
        Mission a=new Mission(),b=new Mission();
        b.rules.set(DAY,35).set(DUSK,15).set(NIGHT,30).set(DAWN,20).set(START,2)
                .set(LIMIT,15).set(LIGHT,3).set(DIG_COST,7).set(DIG,42).set(ACCURACY,87);
        assert a.battle.phase()==0 && b.battle.phase()==2 && b.battle.left()==30;
        assert b.sites.cap()==15 && a.sites.cap()==16;
        assert a.hire(Archer) && b.hire(Archer);
        assert a.sites.reserved()==1 && b.sites.reserved()==3;
        b=resume(b);
        assert b.sites.cap()==15 && b.sites.reserved()==3 && b.rules.get(DIG_COST)==7 && b.rules.get(DIG)==42;
        assert b.battle.accuracy(find(b.TheHuman,Guard))==87;
        run(b,800);
        assert b.battle.phase()==3 && b.battle.left()==10 && b.battle.daylight()==.5;
        run(b,200);assert b.battle.phase()==0 && b.battle.left()==35;
        assert a.battle.left()==150;
        System.out.println("OK • independent map presets, time, prices, capacity, queue, v5 snapshot");
    }

    static void knowledge() throws Exception
    {
        for(int layer=0;layer<=1;layer++)
        {
            Mission m=new Mission(false);
            m.keep=m.add(Keep,8,7);m.camp=m.add(Camp,68,65);
            Map a=layer==0 ? m.GameMap:m.world.cave;
            for(int i=20;i<=32;i++) for(int j=20;j<=24;j++) a.floor[i][j]=Map.FLOOR;
            GameEntity guard=m.spawn(Guard,a,m.TheHuman,22,22,0);
            a.observe(0,22,22);a.observe(0,23,22);a.observe(0,27,22);
            var path=a.setPath(guard,27,22,null,0);
            assert path!=null && path.size()==1;
            a.water[24][22]=true;
            assert path.equals(a.setPath(guard,27,22,null,0));
            a.water[24][22]=false;
            for(int i=22;i<=27;i++) a.observe(0,i,22);
            a.stamp++;
            var known=a.setPath(guard,27,22,null,0);
            assert known.size()==5;
            a.floor[24][22]=Map.SOFT;
            assert known.equals(a.setPath(guard,27,22,null,0));
            a.observe(0,24,22);
            assert !known.equals(a.setPath(guard,27,22,null,0));
            assert !a.known(1,24,22);
            a.floor[23][21]=Map.BEDROCK;
            assert !a.line(22,21,24,21) && !a.line(22,21,23,22);
        }
        System.out.println("OK • unknown water and remembered passages on both layers, walls and closed corners");
    }

    static void traffic() throws Exception
    {
        Mission a=new Mission();
        var out=a.spawn(Worker,a.world.cave,a.TheHuman,33,38,0);
        out.transport=1;
        var in=a.add(Worker,33,38);
        in.transport=2;
        a.world.survey();
        in.order=new Mission.Order(Mission.Command.MOVE,33,38,null,1);
        out.order=new Mission.Order(Mission.Command.MOVE,33,38,null,0);
        run(a,30);
        assert in.location.depth==1 && out.location.depth==0;
        Mission b=new Mission(false);
        b.keep=b.add(Keep,8,7);b.camp=b.add(Camp,68,65);
        var w=b.add(Worker,33,38);
        w.transport=3;
        for(var gate:b.world.gates)
        {
            if(gate.x==45) continue;
            for(int i=-1;i<=1;i++) for(int j=-1;j<=1;j++)
                if(b.world.cave.free(gate.x+i,gate.y+j))
                    b.spawn(Rock,b.world.cave,b.nature,gate.x+i,gate.y+j,0);
        }
        for(int i=0;i<80;i++) for(int j=0;j<80;j++) b.GameMap.observe(0,i,j);
        for(var gate:b.world.gates) b.GameMap.objects[0][b.GameMap.index(gate.x,gate.y)]|=64;
        b.world.survey();
        b.select(w);b.order(33,38,null);
        run(b,5);
        assert b.world.gateAt(33,38).retry[0]>b.tick;
        b=resume(b);
        run(b,620);
        assert b.active().location.depth==1 : "crossing reroute";
        System.out.println("OK • opposite traffic and alternate exit with two blocked stairs");
    }

    static void check() throws Exception
    {
        rules();knowledge();traffic();
    }
}
