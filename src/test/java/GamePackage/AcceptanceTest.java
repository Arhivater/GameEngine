package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.Scenario.Key.*;
import static GamePackage.MissionTest.*;

class AcceptanceTest {
    static void rules() throws Exception
    {
        Mission a=new Mission(),b=new Mission();
        b.rules.set(DAY,35).set(DUSK,15).set(NIGHT,30).set(DAWN,20).set(START,2)
                .set(LIMIT,15).set(LIGHT,3).set(DIG_COST,7).set(Scenario.Key.DIG,42).set(ACCURACY,87);
        assert a.battle.phase()==0 && b.battle.phase()==2 && b.battle.left()==30;
        assert b.sites.cap()==15 && a.sites.cap()==16;
        assert a.hire(Archer) && b.hire(Archer);
        assert a.sites.reserved()==1 && b.sites.reserved()==3;
        b=resume(b);
        assert b.sites.cap()==15 && b.sites.reserved()==3 && b.rules.get(DIG_COST)==7 && b.rules.get(Scenario.Key.DIG)==42;
        assert b.battle.accuracy(find(b.TheHuman,Guard))==87;
        run(b,800);
        assert b.battle.phase()==3 && b.battle.left()==10 && b.battle.daylight()==.5;
        run(b,200);assert b.battle.phase()==0 && b.battle.left()==35;
        assert a.battle.left()==150;
        System.out.println("OK • independent map presets, time, prices, capacity, queue, v7 snapshot");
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

    static Mission site()
    {
        Mission a=new Mission(false,null,3); // Compact settlement with the original adjacent construction lots.
        a.keep=a.add(Keep,28,40);a.camp=a.add(Camp,51,32);
        a.rallyX=32;a.rallyY=41;
        for(int x=20;x<30;x++) for(int y=34;y<48;y++) { a.GameMap.altitude[x][y]=0; a.GameMap.floor[x][y]=Map.FLOOR; }
        a.TheHuman.Wood=a.enemy.Wood=500;
        a.TheHuman.Gold=a.enemy.Gold=500;
        a.select(a.add(Worker,26,38));
        a.world.survey();a.sites.step();
        return a;
    }

    static void construction() throws Exception
    {
        for(var t:new GamePrototype[]{Field,Tower,Shop,Shrine,Shaft})
            for(int r=0;r<4;r++)
            {
                Mission m=site();
                var p=m.sites.plan(m.active(),t,24,t==Shaft ? 38:41,r);
                assert p.error().isEmpty() : t.name+" "+r+" "+p;
                assert m.sites.build(t,p.x(),p.y(),r);
                run(m,12);m=resume(m);
                run(m,320);
                var b=find(m.TheHuman,t);
                assert b.rotation==r && b.doorX()==p.u() && b.doorY()==p.v() && b.building==0 : p;
                int dir=6-r*2;
                assert b.distanceFrom(p.u()+Map.dx[dir],p.v()+Map.dy[dir])==2;
                if(t==Shaft) assert m.TheHuman.Gold>500 : "mine "+r;
                if(t==Shrine)
                {
                    m.select(b);assert m.hire(Priest);
                    var blocker=m.add(Guard,b.doorX(),b.doorY());
                    blocker.order=new Mission.Order(Mission.Command.HOLD,0,0,null);
                    run(m,120);
                    assert m.queue.size()==1 && m.TheHuman.Gold==370;
                    blocker.inflictDamage(999);run(m,25);
                    assert m.queue.isEmpty() && m.TheHuman.Gold==370;
                }
            }
        Mission a=site();
        assert a.sites.build(Tower,24,41,0);
        a.sites.cancel(find(a.TheHuman,Tower));
        assert a.TheHuman.Gold==500 && a.TheHuman.Wood==500;
        a.select(find(a.TheHuman,Worker));assert a.sites.build(Tower,24,41,0);
        run(a,55);
        var tower=find(a.TheHuman,Tower);
        assert tower.building>0 && tower.building<Sites.TIME;
        a.sites.cancel(tower);
        assert a.TheHuman.Gold==470 && a.TheHuman.Wood==472;
        System.out.println("OK • 20 rotated buildings with reload, physical shaft, blocked recruitment door, refunds");
    }

    static void ownership() throws Exception
    {
        for(int i=0;i<2;i++)
        {
            Mission m=site();
            var other=m.spawn(Worker,m.GameMap,m.enemy,23,38,0);
            m.world.survey();m.sites.step();
            assert m.sites.deposit(24,38,0).known==3;
            var first=i==0 ? m.active():other;
            var second=i==0 ? other:m.active();
            assert m.sites.build(first,Shaft,24,38,0,false);
            assert !m.sites.build(second,Shaft,24,38,0,false);
            assert first.owner.Wood==470 && second.owner.Wood==500;
            run(m,145);
            var d=m.sites.deposit(24,38,0);
            assert d.gold<2400;
            int remaining=d.gold;
            find(first.owner,Shaft).inflictDamage(999);
            m.world.survey();
            assert m.sites.build(second,Shaft,24,38,0,false);
            assert d.gold==remaining;
            run(m,240);
            assert d.gold<remaining;
        }
        Mission a=new Mission();
        var w=find(a.TheHuman,Worker);
        a.select(w);a.issue(Mission.Command.MOVE,w.x,w.y-1,null,false);
        var first=w.order;
        a.issue(null,25,39,null,true);
        assert first==w.order && w.orders.size()==1 && w.orders.peek().command()==Mission.Command.BUILD : first+" "+w.orders+" "+a.hint;
        run(a,270);assert a.TheHuman.Gold>60;
        System.out.println("OK • both ownership races, stock after capture, queued mine after move");
    }

    static void expansion() throws Exception
    {
        Mission a=new Mission();
        a.select(find(a.TheHuman,Worker));
        assert a.sites.deposit(32,28,0)==null;
        a.order(32,30,null);
        run(a,190);
        assert a.sites.deposit(32,28,0)!=null : a.active().x+","+a.active().y;
        for(int r=0;r<4;r++) if(a.sites.build(Shaft,32,28,r)) break;
        int start=a.TheHuman.Gold;
        for(int i=0;i<320 && a.active().cargo()==null;i++) a.step();
        assert a.active().cargo()!=null && a.TheHuman.Gold==start : a.hint;
        a=resume(a);
        for(int i=0;i<240 && a.TheHuman.Gold==start;i++) a.step();
        assert a.TheHuman.Gold==start+20;
        System.out.println("OK • starting worker discovered expansion, built, loaded and deposited at tick "+a.tick);
    }

    static void growth()
    {
        int[] income=new int[2];
        for(int i=0;i<2;i++)
        {
            Mission a=new Mission();
            a.select(a.GameMap.GroundLevel[a.keep.x-1][42]);a.order(25,39,null);
            a.select(a.GameMap.GroundLevel[a.keep.x-1][40]);
            if(i==1) a.order(32,30,null);
            run(a,190);
            if(i==1)
            {
                boolean built=false;
                for(int r=0;r<4 && !built;r++) built=a.sites.build(Shaft,32,28,r);
                assert built;
            }
            run(a,600);
            income[i]=a.TheHuman.Gold-60-120*Integer.bitCount(a.supplies);
        }
        assert income[1]>income[0] : java.util.Arrays.toString(income);
        System.out.println("OK • delivered gold before raid (no caches) one vs two mines "+java.util.Arrays.toString(income));
    }

    // No unit creation, damage injection, teleportation or free gear.
    // The enemy escorts the captured stone home. Retake it from their ruins.
    static void escort() throws Exception
    {
        for(int side=0;side<3;side++) for(int opponent=0;opponent<3;opponent++)
        {
            if(side==opponent) continue;
            Mission m=ExpeditionTest.relic(side,opponent);
            var original=m.logistics.carrier;
            var shrine=find(m.TheHuman,Shrine);
            m.order(33,38,null);
            m.world.switchTo(0);
            var reserve=m.TheHuman.PlayerEntity.stream().filter(e->e.origin==Worker && e!=original)
                    .findFirst().orElseThrow();
            m.select(reserve);m.order(32,43,null);
            assert m.hire(Archer) && m.hire(Guard) && m.hire(Archer) && m.hire(Archer);
            run(m,180);
            m.select(reserve);m.logistics.equip(reserve);
            assert reserve.transport==side+1;
            m.select(original);m.order(46,41,null);
            m.selectArmy(false);m.issue(MOVE,38,41,null,false);
            run(m,180);
            m.selectArmy(false);m.issue(HOLD,0,0,null,false);
            run(m,110);
            assert !original.alive() : side+" vs "+opponent;
            m.selectArmy(false);m.issue(ADVANCE,48,38,null,false);
            boolean stolen=false;
            for(int j=0;j<15;j++)
            {
                run(m,45);
                if(j==3 || j==6 || j==8) m.heal();
                if(m.logistics.carrier!=null && m.logistics.carrier.owner==m.enemy) stolen=true;
            }
            var target=m.logistics.altar;
            assert stolen && target!=null && target.owner==m.enemy && m.world.visible(target) : side+" vs "+opponent;
            m.selectArmy(false);m.order(target.x,target.y,target);
            for(int j=0;j<10 && target.alive();j++) run(m,45);
            assert m.logistics.freeRelic() : side+" vs "+opponent+" hp "+target.HitPoints;
            m.select(reserve);
            m.order(m.logistics.relicX,m.logistics.relicY,null);
            for(int j=0;j<15 && m.logistics.carrier==null;j++) run(m,40);
            assert m.logistics.carrier==reserve : side+" vs "+opponent+" "+m.hint;
            m.order(shrine.x,shrine.y,shrine);
            m.selectArmy(false);m.issue(ADVANCE,33,41,null,false);
            for(int j=0;j<15 && m.logistics.altar==null;j++) run(m,40);
            assert m.logistics.altar==shrine : side+" vs "+opponent;
            m.select(shrine);
            assert m.hire(Warden) : side+" vs "+opponent+" "+m.hint;
            run(m,140);
            assert m.logistics.elite!=null && m.logistics.elite.owner==m.TheHuman;
            System.out.println("OK • authored convoy "+side+" vs "+opponent+" lost, taken by AI, recovered, installed, elite "+m.tick);
        }
    }

    static void excavation() throws Exception
    {
        Mission a=site();
        Map cave=a.world.cave;
        a.nextWave=Mission.INTERVAL;
        a.world.tunnel(7,16,46,16);
        var w=a.spawn(Worker,cave,a.TheHuman,8,16,0);
        a.world.switchTo(1);a.select(w);
        for(int x=8;x<=40;x++) cave.floor[x][15]=Map.SOFT;
        int wood=a.TheHuman.Wood;
        for(int i=0;i<32;i++)
        {
            a.order(8+i,16,null);run(a,10);
            a.issue(Mission.Command.DIG,8+i,15,null,false);run(a,42);
            assert a.logistics.dug==i+1 : i+" "+a.hint;
        }
        a=resume(a);a.issue(Mission.Command.DIG,40,15,null,false);
        assert a.active().order==null && a.TheHuman.Wood==wood-160;
        assert a.map().floor[40][15]==Map.SOFT && a.map().wall(8,14);
        a=site();
        a.world.tunnel(23,39,26,39);
        a.world.cave.floor[24][38]=Map.SOFT;
        a.spawn(Tower,a.GameMap,a.TheHuman,24,38,0);
        a.select(a.spawn(Worker,a.world.cave,a.TheHuman,24,39,0));
        a.world.switchTo(1);a.world.survey();
        a.issue(Mission.Command.DIG,24,38,null,false);
        assert a.active().order==null && a.map().wall(24,38);
        System.out.println("OK • 32 separate digs, rejected 33rd after reload, bedrock and foundation intact");
    }

    static void integrated() throws Exception
    {
        Mission a=ExpeditionTest.relic(0);
        var carrier=a.active();
        a.order(33,38,null);
        var digger=a.spawn(Worker,a.map(),a.TheHuman,46,34,0);
        a.select(digger);a.world.survey();
        a.issue(Mission.Command.DIG,46,33,null,false);
        var search=a.spawn(Worker,a.map(),a.TheHuman,37,29,0);
        assert a.technology.start(a.TheHuman,a.keep,Technology.Tech.PROSPECTING) : a.hint;
        for(int i=0;i<Technology.Tech.PROSPECTING.duration;i++) a.technology.step();
        a.select(search);a.world.survey();
        a.issue(Mission.Command.SEARCH,38,29,null,false);
        a.spawn(Guard,a.map(),a.TheHuman,39,38,0);
        a.spawn(Grunt,a.map(),a.enemy,40,38,0);
        a.world.switchTo(0);
        var builder=a.spawn(Worker,a.GameMap,a.TheHuman,26,41,0);
        a.select(builder);
        a.add(Grunt,33,42);
        a.world.survey();
        boolean placed=false;
        for(int x=20;x<=35 && !placed;x++) for(int y=34;y<48 && !placed;y++) placed=a.sites.build(Field,x,y,3);
        assert placed : a.hint;
        assert a.hire(Archer);
        run(a,4);
        assert digger.workTime>0 && search.workTime>0 && carrier==a.logistics.carrier;
        assert a.sites.reserved()==1 && a.TheHuman.PlayerEntity.stream().anyMatch(e -> e.origin == Field && e.building > 0 && e.rotation == 3);
        var copy=resume(a);
        run(a,185);run(copy,185);
        assert java.util.Arrays.equals(SaveGame.encode(a),SaveGame.encode(copy));
        assert a.logistics.carrier!=null && a.logistics.altar==null && a.logistics.dug==2;
        System.out.println("OK • both battles, rotated construction, hire, digging, prospecting and loaded convoy, one save");
    }

    static void spells() throws Exception
    {
        Mission a=site();
        var fighter=find(a.TheHuman,Worker);
        var guard=a.add(Guard,26,39);
        var bow=a.add(Archer,27,39);
        a.select(guard);
        assert a.battle.armor(bow)==1;
        a.battle.torch();
        assert guard.torch && a.battle.armor(guard)==0 && a.battle.armor(bow)==0;
        a.select(fighter);a.battle.torch();
        assert !fighter.torch;
        a.battle.affect(guard,0,45,bow.id,1);
        a.battle.affect(guard,1,80,fighter.id,3);
        a.battle.affect(guard,2,65,bow.id,1);
        a.battle.affect(guard,1,120,bow.id,1);
        a.battle.affect(guard,2,70,fighter.id,1);
        assert guard.rootUntil==80 && guard.sourceIds[1]==fighter.id;
        assert guard.slowUntil==70 && guard.sourceIds[2]==fighter.id;
        assert StatusPanel.badges(a,guard).size()==5;
        a.world.survey();a=resume(a);guard=find(a.TheHuman,Guard);
        assert guard.sourceIds[0]==bow.id && guard.sourceIds[1]==fighter.id && guard.strength[1]==3;
        run(a,46);assert StatusPanel.badges(a,guard).size()==4;
        run(a,25);assert StatusPanel.badges(a,guard).size()==3;
        run(a,10);assert StatusPanel.badges(a,guard).size()==2;
        Mission b=site();b.faction=1;
        var caster=b.add(Warden,24,40);
        var caught=b.add(Grunt,25,40);caught.start(GameEntity.Motion.ATTACK,18);
        var outside=b.add(Grunt,27,42); outside.order=new Mission.Order(Mission.Command.HOLD,27,42,null,0);
        b.world.survey();
        b.battle.prepare(caster,25,40);
        run(b,17);
        assert !b.battle.roots.isEmpty() && caught.rootUntil>b.tick;
        assert outside.rootUntil==0;
        int hp=caster.HitPoints;
        b=resume(b);
        var late=b.add(Grunt,25,43);
        run(b,20);
        assert late.rootUntil>b.tick && find(b.TheHuman,Warden).HitPoints<hp;
        run(b,85);assert b.battle.roots.isEmpty();
        Mission c=site();c.faction=2;
        var storm=c.add(Warden,23,42);
        c.world.survey();c.battle.prepare(storm,25,42);
        run(c,12);storm.inflictDamage(3);
        assert storm.aimX==-1 && storm.cooldown==60;
        run(c,62);c.battle.prepare(storm,25,42);
        c=resume(c);run(c,29);
        var rival=c.add(Grunt,26,42);
        var protectedOne=c.add(Grunt,26,40);
        c.GameMap.floor[25][41]=Map.BEDROCK;
        c.world.survey();run(c,1);
        assert rival.slowUntil>c.tick && protectedOne.slowUntil==0;
        System.out.println("OK • independent sources, stacking and expiry, attacks in roots, late arrivals, storm interruption and cover");
    }

    static void sunlight()
    {
        Mission m=site();
        var t=m.add(Grunt,24,40);
        assert m.battle.accuracy(t)==75;
        var shade=m.add(Pine,23,38);
        assert m.battle.accuracy(t)==90;
        shade.inflictDamage(999);
        assert m.battle.accuracy(t)==75;
        m.tick=3800;m.nextWave=m.tick+800;
        assert m.battle.accuracy(t)==90;
        m.faction=1;
        m.spawn(Lamp,m.GameMap,m.TheHuman,23,40,0);
        assert m.battle.light(t)==Battle.Lighting.LIT && m.battle.accuracy(t)==90;
        var cave=m.world.cave;
        var lamp=m.spawn(Lamp,cave,m.TheHuman,34,37,0);
        m.world.survey();assert !cave.known(0,lamp.x,lamp.y);
        m.world.tunnel(34,35,34,35);
        var u=m.spawn(Guard,cave,m.enemy,34,35,0);
        assert m.battle.light(u)==Battle.Lighting.DARK;
        System.out.println("OK • sun, tree shade, darkness, shared golden light, no cave scout or wall transmission");
    }

    static void ceremonies() throws Exception
    {
        for(int side=0;side<3;side++)
        {
            Mission m=site();m.faction=side;
            var shrine=m.add(Shrine,21,41);
            m.select(shrine);
            assert m.hire(Priest) && !m.hire(Warden);
            run(m,120);
            assert find(m.TheHuman,Priest).alive();
            var w=find(m.TheHuman,Worker);
            w.transport=side+1;
            m.logistics.carrier=w;
            m.select(w);m.rules.set(Scenario.Key.INSTALL,80);
            m.order(shrine.x,shrine.y,shrine);
            for(int j=0;j<180 && w.workTime==0;j++) m.step();
            assert w.workTime==79 : m.hint;
            run(m,78);assert !m.logistics.canRecruit(shrine);
            m=resume(m);run(m,1);
            shrine=find(m.TheHuman,Shrine);
            assert m.logistics.canRecruit(shrine);
            m.select(shrine);assert m.hire(Warden);
            run(m,140);
            assert m.logistics.elite!=null;
            if(m.GameMap.free(shrine.doorX(),shrine.doorY())) m.add(Guard,shrine.doorX(),shrine.doorY());
            shrine.inflictDamage(999);
            var l=m.logistics;
            assert l.freeRelic() && m.GameMap.free(l.relicX,l.relicY) && l.elite.alive();
        }
        System.out.println("OK • ordinary hire, custom 80-tick installation, elite unlock and blocked ruin exits");
    }

    static void check() throws Exception
    {
        rules();knowledge();traffic();construction();ownership();expansion();growth();escort();excavation();integrated();spells();sunlight();ceremonies();
    }
}
