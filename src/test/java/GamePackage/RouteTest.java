package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;
import static GamePackage.MissionTest.*;

// Replay the same critical routes against alternate forest placements.
// Only the authored layout is selectable in the game.
class RouteTest {
    static void check() throws Exception
    {
        for(int seed=639;seed<655;seed++)
        {
            Mission m=new Mission(false);Crossing.populate(m,seed);
            Map s=m.GameMap,c=m.world.cave;
            var w=find(m.TheHuman,Worker);
            for(int x=0;x<s.width;x++) for(int y=0;y<s.height;y++)
            {
                s.observe(0,x,y);c.observe(0,x,y);
            }
            // Explicitly model the two reinforced passages on this route.
            for(int[] p:new int[][]{{40,32},{46,33}})
            {
                assert c.floor[p[0]][p[1]]==Map.SOFT;
                c.floor[p[0]][p[1]]=Map.FLOOR;
            }
            GameEntity courier=m.spawn(Worker,c,m.TheHuman,40,30,0);
            for(int type=0;type<=3;type++)
            {
                courier.transport=w.transport=type;
                for(int[] p:new int[][]{{25,40},{26,43},{33,38},{46,31},{45,51},{50,33}})
                    assert s.setPath(w,p[0],p[1],null,0)!=null : "seed "+seed+", "+p[0]+","+p[1]+" t="+type;
                for(var gate:m.world.gates)
                    assert c.setPath(courier,gate.x,gate.y,null,0)!=null : "seed "+seed+" cave "+type;
            }
        }
        System.out.println("OK • 16 forest seeds, four movement profiles, three reinforced routes from ruins");
        Mission m=new Mission();
        GameEntity guard=find(m.TheHuman,Guard);
        int startX=guard.x;
        m.select(guard);m.issue(PATROL,37,42,null,false);
        GameEntity air=m.spawn(Flyer,m.GameMap,m.enemy,33,42,0);
        m.world.survey();m.order(33,42,air);
        assert guard.order.command()==PATROL;
        air.inflictDamage(999);
        GameEntity rival=m.add(Grunt,35,42);
        rival.HitPoints=5;
        run(m,12);m=resume(m);guard=m.active();
        for(int i=0;i<130 && guard.tx!=startX;i++) m.step();
        assert guard.tx==startX && guard.order.command()==PATROL;
        m.issue(MOVE,39,41,null,false);run(m,65);
        assert guard.x==39 && guard.y==41;
        m.issue(HOLD,0,0,null,false);
        m.add(Grunt,41,41);run(m,6);
        assert guard.x==39 && guard.y==41;
        m.selectArmy(false);
        int n=m.selected.size();guard.inflictDamage(1000);run(m,1);
        assert m.selected.size()==n-1;
        Mission z=new Mission();
        z.select(find(z.TheHuman,Worker));z.order(33,38,null);run(z,100);
        z.world.switchTo(1);z.order(40,38,null);run(z,80);
        z.order(40,33,null);run(z,70);
        z.issue(DIG,40,32,null,false);run(z,10);
        assert z.active().workTime==26;
        z.world.switchTo(0);z.select(z.GameMap.GroundLevel[z.keep.x-1][42]);
        assert z.sites.build(Field,28,43,3) : z.hint;
        assert z.hire(Archer);
        z.add(Grunt,33,42);
        z.spawn(Guard,z.world.cave,z.TheHuman,38,34,0);
        z.spawn(Grunt,z.world.cave,z.enemy,39,34,0);
        run(z,4);
        Mission restored=resume(z);
        run(z,160);run(restored,160);
        assert java.util.Arrays.equals(SaveGame.encode(z),SaveGame.encode(restored));
        assert z.world.cave.floor[40][32]==Map.LOOSE && z.sites.reserved()==0;
        System.out.println("OK • patrol, air target, bridge, simultaneous combat and construction across layers");
    }
}
