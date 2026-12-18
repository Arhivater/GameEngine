package GamePackage;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;
import static GamePackage.Mission.Command.*;

public class MissionTest {
    static void run(Mission m,int n) { for(int i=0;i<n;i++) m.step(); }

    static Mission resume(Mission m) throws IOException
    {
        byte[] data=SaveGame.encode(m);
        Mission copy=SaveGame.decode(data);
        byte[] replay=SaveGame.encode(copy);
        assert Arrays.equals(data,replay) : "reload at "+m.tick+" byte "+Arrays.mismatch(data,replay);
        return copy;
    }

    static GameEntity find(Player p,GamePrototype t)
    {
        return p.PlayerEntity.stream().filter(e->e.origin==t).findFirst().orElseThrow();
    }

    static void gather(Mission m)
    {
        m.select(m.GameMap.GroundLevel[m.keep.x-1][40]); m.order(25,39,null);
        m.select(m.GameMap.GroundLevel[m.keep.x-1][42]); m.order(25,43,m.GameMap.GroundLevel[25][43]);
    }

    private static void paths()
    {
        Mission m=new Mission(20,20);
        GameEntity e=m.add(Guard,0,0);
        m.add(Rock,1,0);
        Queue<Integer> path=m.GameMap.setPath(e,2,0,null,0);
        assert path.size()==4 && path.peek()==6 && m.GameMap.pathLength[2][0]==40;
        m.add(Rock,0,1);
        assert m.GameMap.setPath(e,2,0,null,0)==null;
        GameEntity air=m.add(Flyer,0,0);
        assert m.GameMap.setPath(air,2,0,null,0).size()==2;
        assert !Guard.canHit(Flyer) && Archer.canHit(Flyer);
        for(int i=0;i<16;i++)
            assert GameEntity.direction(Math.cos(i*Math.PI/8),Math.sin(i*Math.PI/8))==i;
        for(int size:new int[]{80,112})
        {
            Mission s=new Mission(size,size);Crossing.river(s.GameMap);Crossing.populate(s);s.world.survey();
            e=find(s.TheHuman,Worker);
            for(int x=0;x<size;x++) for(int y=0;y<size;y++) s.GameMap.observe(0,x,y);
            for(int i=0;i<=3;i++)
            {
                e.transport=i;
                for(int[] p:new int[][]{{25,40},{33,38},{37,29},{42,52},{45,41}})
                    assert s.GameMap.setPath(e,p[0],p[1],null,0)!=null;
                assert s.GameMap.passable(e,39,36)==(i==0);
                assert s.world.cave.passable(e,37,31)==(i==0 || i==2);
            }
            long start=System.nanoTime();
            run(s,100);
            System.out.printf("%dx%d • 100 ticks %.1f ms%n",size,size,(System.nanoTime()-start)/1e6);
        }
    }

    static void economy() throws IOException
    {
        Mission m=new Mission();
        assert m.sites.deposit(25,39,0)!=null && m.sites.deposit(25,39,1)==null;
        assert m.sites.deposit(32,28,0)==null;
        m.add(Guard,32,27);m.add(Flyer,32,27);m.spawn(Tower,m.GameMap,m.TheHuman,30,27,0);
        run(m,5);
        assert m.sites.deposit(32,28,0)==null && m.TheHuman.Gold==60;
        var scout=m.add(Worker,33,27);run(m,2);
        scout.inflictDamage(1000);
        run(m,1);
        m=resume(m);
        assert m.sites.deposit(32,28,0)!=null && m.sites.deposit(32,28,1)==null;
        m.select(find(m.TheHuman,Worker));
        assert m.sites.build(Shaft,25,39,0);
        m.select(m.GameMap.GroundLevel[m.keep.x-1][42]);
        assert !m.sites.build(Shaft,25,39,0) && m.TheHuman.Wood==90;
        run(m,40);assert find(m.TheHuman,Shaft).building>0;
        m=resume(m);
        run(m,66);
        assert m.TheHuman.Gold==60 && find(m.TheHuman,Worker).cargo()!=null;
        m=resume(m);run(m,52);
        assert m.TheHuman.Gold==80;
        var site=find(m.TheHuman,Shaft);site.inflictDamage(1000);
        run(m,2);
        m.select(m.GameMap.GroundLevel[m.keep.x-1][42]);
        assert m.sites.build(Shaft,24,38,0) : m.hint;
        Mission test=new Mission();test.select(find(test.TheHuman,Worker));test.order(25,39,null);
        run(test,87);
        test.world.switchTo(1);
        var w=test.active();assert w.location==test.map();w.stop();
        test.issue(SEARCH,25,37,null,false);
        assert w.order==null;
        assert test.technology.start(test.TheHuman,test.keep,Technology.Tech.PROSPECTING) : test.hint;
        test.issue(SEARCH,25,37,null,false);
        assert w.order==null;
        run(test,Technology.Tech.PROSPECTING.duration);
        test.issue(SEARCH,25,37,null,false);
        run(test,10);test=resume(test);run(test,30);
        assert test.logistics.tested[test.map().index(25,37)]==3;
        assert test.sites.deposits.get(0).gold==3000;
        test.order(24,38,null);run(test,12);test.active().auto=true;run(test,65);
        assert test.logistics.tested[test.map().index(24,37)]!=0;
        assert test.sites.deposits.get(0).gold==3000;
    }

    static void building() throws IOException
    {
        for(int r=0;r<4;r++)
        {
            Mission m=new Mission();
            GameEntity w=find(m.TheHuman,Worker);m.select(w);
            Sites.Plan p=null;
            for(int x=19;x<36 && p==null;x++) for(int y=37;y<=47;y++)
            {
                var t=m.sites.plan(w,Field,x,y,r);
                if(t.error().isEmpty() && m.sites.build(Field,x,y,r)) { p=t;break; }
            }
            assert p!=null;
            run(m,23);m=resume(m);run(m,220);
            GameEntity field=find(m.TheHuman,Field);
            assert field.rotation==r && m.active().x==p.u() && m.active().y==p.v() && field.building==0;
            assert m.sites.cap()==24;
            int dx=Map.dx[6-r*2],dy=Map.dy[6-r*2];
            assert field.distanceFrom(p.u(),p.v())==1 && field.distanceFrom(p.u()+dx,p.v()+dy)==2;
            assert m.hire(Archer);
            assert m.sites.reserved()==1;
            m.sites.cancel(0);
            assert m.sites.reserved()==0 && m.TheHuman.Gold==30;
            field.inflictDamage(999);
            assert m.sites.cap()==16;
        }
        Mission m=new Mission();var w=find(m.TheHuman,Worker);m.select(w);
        assert !m.sites.plan(w,Field,33,38,0).error().isEmpty();
        assert m.sites.plan(w,Field,28,43,0).slope();
        m.GameMap.altitude[28][44]=3;
        assert m.sites.plan(w,Field,28,43,0).error().equals("Обрыв");
        m.GameMap.altitude[28][44]=1;
        assert m.sites.build(Field,28,43,0);run(m,300);
        assert find(m.TheHuman,Field).plinth && m.sites.cap()==24 : m.hint+" "+find(m.TheHuman,Field).building;
        for(int i=0;i<11;i++) m.spawn(Guard,m.GameMap,m.TheHuman,11+i,41,0);
        assert m.hire(Archer);
        find(m.TheHuman,Field).inflictDamage(999);
        run(m,110);assert m.sites.used()==16 && m.sites.reserved()==1 && m.queue.size()==1;
        m.sites.cancel(0);assert m.sites.reserved()==0;
    }

    static void fog() throws IOException
    {
        Mission m=new Mission();
        assert !m.world.cave.known(0,33,38) && m.GameMap.remembersGate(0,33,38);
        GameEntity eye=m.add(Flyer,60,62);
        GameEntity t=m.spawn(Tower,m.GameMap,m.enemy,60,62,0);
        GameEntity worker=m.spawn(Worker,m.GameMap,m.enemy,59,61,0);
        worker.transport=3;
        m.world.survey();
        assert m.world.visible(worker) && m.world.visible(t);
        eye.inflictDamage(1000);m.world.survey();t.inflictDamage(1000);m.world.survey();
        assert !m.world.visible(worker);
        m=resume(m);
        int i=m.GameMap.index(60,62);
        assert m.GameMap.remembered(i)==Tower && !m.GameMap.visible(0,60,62);
        assert m.GameMap.remembered(m.GameMap.index(59,61))==null;
        m.add(Flyer,60,62);m.world.survey();assert m.GameMap.remembered(i)==null;
    }

    static void campaign() throws IOException
    {
        Mission m=new Mission();gather(m);
        run(m,300);assert m.hire(Guard);
        run(m,200);assert m.hire(Guard);
        run(m,200);assert m.hire(Guard);
        run(m,254);
        Mission copy=resume(m);
        run(m,246);run(copy,246);
        assert Arrays.equals(SaveGame.encode(m),SaveGame.encode(copy));
        assert m.delivered==3 && m.stage==3 && m.wave==1 && m.recruited==3;
        m.selectArmy(false);
        m.issue(ADVANCE,50,33,null,false);
        for(int i=0;i<12 && !m.won;i++)
        {
            run(m,100);
            if(!m.won && m.world.visible(m.camp)) m.order(51,32,m.camp);
        }
        assert m.won && !m.lost;
        System.out.println("Surface victory at "+m.tick+" ticks, keep "+m.keep.HitPoints);
        Mission defeat=new Mission();
        defeat.selectArmy(false);defeat.order(20,32,null);run(defeat,1700);
        assert defeat.lost && !defeat.won;
    }

    public static void main(String[] args) throws Exception
    {
        paths();building();economy();fog();campaign();
        RouteTest.check();ExpeditionTest.check();SkirmishTest.check();KingdomTest.check();AcceptanceTest.check();RouteMetricsTest.check();
        System.out.println("OK • paths, construction, vision, logistics, phase cycle, campaign, profiles and replay");
    }
}
