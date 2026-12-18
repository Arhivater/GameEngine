package GamePackage;

import java.io.IOException;
import java.nio.file.*;
import java.util.Arrays;
import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.MissionTest.*;

class ExpeditionTest {
    static Mission relic(int side) throws IOException
    {
        return relic(side,(side+1)%3);
    }

    static Mission relic(int side,int rival) throws IOException
    {
        Mission m=Trials.start(side,rival);
        if(m.technology.humans(m.TheHuman)) {
            assert !m.technology.buildingLock(m.TheHuman,Shrine).isEmpty();
            // Start the relic scenario with its original expedition budget after the T2 prerequisite.
            m.TheHuman.Gold+=Technology.Tech.VOIVODESHIP.gold;
            m.TheHuman.Wood+=Technology.Tech.VOIVODESHIP.wood;
            HumanTierTest.place(m,Field);
            HumanTierTest.place(m,Barracks);
            HumanTierTest.research(m,m.keep,Technology.Tech.VOIVODESHIP);
        }
        GameEntity w=find(m.TheHuman,Worker);
        m.select(m.GameMap.GroundLevel[m.keep.x-1][42]);
        assert m.sites.build(Shrine,28,43,0);
        m.select(w);
        m.logistics.equip(w);
        assert w.transport==side+1;
        m.order(33,38,null);
        run(m,120);
        for (int i=0; i<60 && w.location.depth==0; i++) m.step();
        assert w.location.depth==1 && m.GameMap.GroundLevel[w.x][w.y]!=w : side+" "+w.x+","+w.y+" "+w.order+" "+m.hint;
        m.world.switchTo(1);
        m.order(40,38,null);run(m,90);m.order(40,33,null);run(m,70);
        assert w.x==40 && w.y==33;
        m.issue(DIG,40,32,null,false);run(m,9);
        assert w.workTime>0;
        m=resume(m);run(m,33);
        assert m.map().floor[40][32]==Map.LOOSE && !m.map().passable(m.active(),40,32);
        m.issue(SHORE,40,32,null,false);run(m,20);
        m.order(40,30,null);run(m,70);
        assert m.active()==m.logistics.carrier : side+" "+m.hint;
        m=resume(m);
        assert m.active().transport==side+1;
        return m;
    }

    private static void recapture(int side) throws IOException
    {
        Mission m=relic(side);
        var original=m.logistics.carrier;
        int x=original.x,y=original.y;
        original.inflictDamage(999);run(m,1);
        assert m.logistics.freeRelic() && m.logistics.relicX==x;
        var thief=m.spawn(Worker,m.map(),m.enemy,x,y,0);
        thief.transport=m.rival+1;
        thief.order=new Mission.Order(CARRY,x,y,null,1);
        run(m,18);assert thief==m.logistics.carrier;
        thief.inflictDamage(999);run(m,1);
        var replacement=m.spawn(Worker,m.map(),m.TheHuman,x,y,0);
        m.select(replacement);run(m,1);m.order(x,y,null);
        assert replacement.order==null && m.logistics.freeRelic();
        replacement.transport=side+1;
        m.order(x,y,null);run(m,17);
        assert replacement==m.logistics.carrier;
        m.order(33,38,null);run(m,190);
        assert replacement.location==m.GameMap : replacement.x+" "+replacement.y;
        m.world.switchTo(0);
        GameEntity shrine=find(m.TheHuman,Shrine);
        assert shrine.building==0;
        m.order(shrine.x,shrine.y,shrine);
        for(int i=0;i<240 && replacement.workTime==0;i++) m.step();
        assert replacement.workTime>0 : m.hint+" "+replacement.x+","+replacement.y;
        run(m,16);
        m=resume(m);run(m,55);
        shrine=find(m.TheHuman,Shrine);
        assert m.logistics.altar==shrine && m.logistics.carrier==null;
        m.select(shrine);
        assert m.hire(Warden) && !m.hire(Warden);
        m=resume(m);run(m,130);
        assert m.logistics.elite!=null : "blocked spawn "+side+" "+m.hint+" "+m.sites.used()+" "+m.queue+" "+m.training+" "+m.GameMap.GroundLevel[30][46]+" "+m.tick;
        GameEntity elite=m.logistics.elite;
        shrine=m.logistics.altar;
        shrine.inflictDamage(1000);run(m,1);
        assert m.logistics.freeRelic() && elite.alive();
        // Isolate the transfer from the garrison now standing beside the larger hall.
        if (m.keep.width() == Keep.width) {
            m.selectArmy(false);
            m.issue(MOVE,22,42,null,false);
        }
        GameEntity rival=find(m.enemy,Shrine);
        GameEntity other=find(m.enemy,Worker);
        other.stop();
        Map map=m.GameMap;
        other.location.GroundLevel[other.x][other.y]=null;
        other.location=map;other.x=m.logistics.relicX;other.y=m.logistics.relicY;
        if(!map.free(other.x,other.y)) other.x++;
        assert map.free(other.x,other.y);
        map.GroundLevel[other.x][other.y]=other;
        other.order=new Mission.Order(CARRY,m.logistics.relicX,m.logistics.relicY,null,0);
        run(m,16);assert other==m.logistics.carrier;
        other.order=new Mission.Order(INSTALL,rival.doorX(),rival.doorY(),rival,0);
        for(int i=0;i<550 && m.logistics.altar==null;i++) m.step();
        assert m.logistics.altar==rival : "rival at "+other.x+","+other.y+" hp "+other.HitPoints+" "+other.order+" "+m.hint;
        assert elite==m.logistics.elite && !m.logistics.canRecruit(rival);
        elite.inflictDamage(999);assert m.logistics.canRecruit(rival);
        System.out.println("OK • "+Rules.transport[side+1]+" • loss, recovery, delivery, installation and unique elite after capture");
    }

    static Mission bypass() throws IOException
    {
        Mission m=new Mission();
        m.select(find(m.TheHuman,Worker));m.order(33,38,null);
        run(m,100);m.world.switchTo(1);
        for(int[] p:new int[][]{{40,38},{40,34},{46,34}})
        {
            m.order(p[0],p[1],null);run(m,90);
            assert m.active().x==p[0] && m.active().y==p[1];
        }
        m.issue(DIG,45,33,null,false);assert m.active().order==null;
        m.issue(DIG,46,33,null,false);run(m,42);
        assert m.map().floor[46][33]==Map.LOOSE;
        m.order(46,32,null);run(m,28);
        m.issue(DIG,47,32,null,false);run(m,43);
        m.issue(EXIT,48,32,null,false);run(m,32);
        assert m.world.gateAt(48,32)!=null && m.logistics.dug==2 : m.hint;
        m=resume(m);m.order(48,32,null);run(m,30);
        assert m.active().location==m.GameMap && m.active().x>=47;
        return m;
    }

    static void underground() throws IOException
    {
        Mission m=bypass();
        m.world.switchTo(0);m.order(45,28,null);
        m.select(m.GameMap.GroundLevel[m.keep.x-1][42]);m.order(25,39,null);
        assert m.hire(Guard);run(m,200);
        assert m.hire(Guard);run(m,220);
        assert m.hire(Archer);run(m,390);
        m.selectArmy(false);m.order(33,38,null);m.world.switchTo(1);
        for(int[] p:new int[][]{{40,38},{40,34},{46,34},{46,32}})
            m.issue(MOVE,p[0],p[1],null,true);
        m.issue(null,46,31,null,true);
        run(m,60);
        for (int i=0; i<60 && m.selected.stream().anyMatch(e->e.location.depth==0); i++) m.step();
        assert m.selected.stream().allMatch(e->e.location.depth==1);
        m=resume(m);
        run(m,540);m.world.switchTo(0);
        assert m.selected.stream().allMatch(e->e.location.depth==0 && e.x>42);
        m.issue(ADVANCE,50,33,null,false);
        for(int i=0;i<12 && !m.won;i++)
        {
            run(m,65);
            if(!m.won && m.world.visible(m.camp)) m.order(51,32,m.camp);
        }
        assert m.won;
        System.out.println("Underground victory at "+m.tick+" ticks, keep "+m.keep.HitPoints);
    }

    static void clockAndCombat() throws IOException
    {
        Mission m=new Mission();
        m.nextWave=Mission.FIRST;
        m.selectArmy(false);
        m.hire(Guard);run(m,500);
        m.hire(Archer);run(m,2600);
        assert m.battle.phase()==1;
        m.battle.speed=2;
        m=resume(m);
        assert m.battle.speed==2;
        // Hold both flags while advancing the same clock through all phases.
        for(int i=0;i<4300;i++)
        {
            if(m.tick%20==0) m.keep.HitPoints=Keep.HitPointsMax;
            m.step();
            if(m.tick==3700) assert m.battle.phase()==2;
            if(m.tick==6800) assert m.battle.phase()==3;
        }
        assert m.battle.phase()==0 && m.tick==7400;
        Mission a=new Mission();a.tick=3700;a.nextWave=a.tick+1000;
        Map cave=a.world.cave;
        var g=a.spawn(Guard,cave,a.TheHuman,35,38,0);
        var orc=a.spawn(Grunt,cave,a.enemy,37,38,0);
        assert a.battle.accuracy(g)==75 && a.battle.accuracy(orc)==90;
        var lamp=a.spawn(Lamp,cave,a.TheHuman,36,38,0);
        assert a.battle.accuracy(g)==90;
        a.world.survey();run(a,135);
        assert !lamp.alive() && a.battle.accuracy(g)==75;
        var light=a.spawn(Guard,cave,a.TheHuman,34,38,0);
        light.torch=true;assert a.battle.accuracy(g)==90;
        a.tick=10;a.nextWave=800;
        assert a.battle.light(g)!=Battle.Lighting.SUN;
        var sun=a.add(Grunt,36,41);
        assert a.battle.accuracy(sun)==75;
        var spell=a.add(Warden,35,41);
        a.battle.applyPower(spell);assert a.active().protectedUntil>0;
        a.world.survey();a=resume(a);run(a,120);assert a.active().protectedUntil<=a.tick;
        Mission b=new Mission();
        var archer=b.add(Archer,36,41);
        var enemy=b.add(Grunt,37,41);
        int hit=0;
        for(int i=0;i<10000;i++)
        {
            enemy.HitPoints=100;
            int rolls=b.battle.rolls;
            int damage=b.battle.strike(archer,enemy);
            assert b.battle.rolls-rolls==(damage==0 ? 1:2);
            if(damage!=0) {hit++;assert damage>=Archer.minDamage() && damage<=Archer.maxDamage();}
        }
        assert hit>8800 && hit<9200;
        System.out.println("OK • 360s clock, lamp destroyed, torch, armour, status expiry, "+hit+"/10000 hits");
    }

    static void profiles() throws Exception
    {
        Path dir=Files.createTempDirectory(Path.of("build"),"Профиль ");
        SaveGame saves=new SaveGame(dir);
        Controls c=new Controls(saves);
        assert c.validate().isEmpty() && c.is("ADVANCE",'J') && c.is("DIG",'J');
        c.keys.get("MOVE")[0]='J';assert !c.validate().isEmpty();
        c.reset(true);assert c.validate().isEmpty() && c.is("MOVE",'Q');
        c.keys.get("MOVE")[1]='M';
        Path file=dir.resolve("экспорт.txt");c.write(file);
        c.reset(false);c.load(file);c.write(c.profile());
        assert new Controls(saves).is("MOVE",'M') && c.grid;
        Files.writeString(saves.legacy,"unchanged");
        Files.writeString(dir.resolve("crossing-v2.sav"),"v2");
        saves.save(new Mission());
        assert Files.readString(saves.legacy).equals("unchanged") && Files.readString(dir.resolve("crossing-v2.sav")).equals("v2");
        byte[] data=Files.readAllBytes(saves.slot);data[51]^=1;
        for(byte[] bad:new byte[][]{data,Arrays.copyOf(data,100),new byte[0]})
            try {SaveGame.decode(bad);throw new AssertionError();}catch(IOException expected) { }
        try(var files=Files.list(dir)) { for(Path p:files.toList()) Files.delete(p); }
        Files.delete(dir);
    }

    static void check() throws Exception
    {
        profiles();underground();
        for(int i=0;i<3;i++) recapture(i);
        for(int i=0;i<3;i++) for(int j=0;j<3;j++) if(i!=j)
        {
            Mission t=Trials.start(i,j);
            run(t,1150);
            assert t.logistics.altar!=null && t.logistics.altar.owner==t.enemy : i+" "+j;
        }
        clockAndCombat();
    }
}
