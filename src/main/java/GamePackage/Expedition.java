package GamePackage;

import java.util.ArrayDeque;
import java.util.Arrays;
import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;

// Strategy for generated skirmishes. Scouts can use their team's remembered
// passages and the general direction of the central ruins, never a hidden item.
class Expedition {
    static void think(Mission m)
    {
        if(m.tick%10!=0) return;
        GameEntity courier=null,shrine=null,guard=null;
        for(GameEntity e:m.enemy.PlayerEntity)
        {
            if(e.origin==Worker && e.transport!=0) courier=e;
            if(e.origin==Shrine) shrine=e;
            if(e.origin==Guard && e.wave==0) guard=e;
        }
        if(m.tick%100==0) economy(m,courier);
        if(guard!=null && guard.order==null && guard.motion==GameEntity.Motion.IDLE && m.tick>=100)
        {
            var gate=gate(m,guard);
            if(gate!=null && guard.distanceFrom(gate.x,gate.y)>3)
                move(guard,gate.x+1,gate.y+1,0,ADVANCE);
        }
        Logistics l=m.logistics;
        if(l.canRecruit(shrine) && m.tick%100==0 && m.GameMap.free(shrine.doorX(),shrine.doorY())
                && m.enemy.Gold>=Warden.GoldCost && m.enemy.Wood>=Warden.WoodCost)
        {
            m.enemy.Gold-=Warden.GoldCost;m.enemy.Wood-=Warden.WoodCost;
            l.elite=m.spawn(Warden,m.GameMap,m.enemy,shrine.doorX(),shrine.doorY(),0);
            move(l.elite,m.layout.east-5,m.layout.row,0,ADVANCE);
        }
        if(courier==null || shrine==null || m.tick<300 || l.altar==shrine) return;
        Map map=courier.location;
        if(l.carrier!=courier && courier.workTime==0)
        {
            GameEntity convoy=l.carrier;
            boolean intercepted=convoy!=null && convoy.owner==m.TheHuman && m.world.seen(1,convoy);
            Map reported=intercepted ? convoy.location:l.depth==0 ? m.GameMap:m.world.cave;
            boolean seenDrop=l.freeRelic() && reported.visible(1,l.relicX,l.relicY);
            if((intercepted || seenDrop) && reported!=map)
            {
                if(courier.order==null || courier.order.layer()!=reported.depth)
                {
                    courier.stop();
                    transit(m,courier);
                }
                return;
            }
            if(seenDrop && courier.order!=null && courier.order.command()==MOVE &&
                    (courier.order.layer()!=map.depth || courier.distanceFrom(l.relicX,l.relicY)<=2))
                courier.stop();
        }
        if(courier.order!=null || courier.cadre>0) return;
        if(l.carrier==courier)
        {
            if(map.depth==0) courier.order=new Mission.Order(INSTALL,shrine.doorX(),shrine.doorY(),shrine,0);
            else transit(m,courier);
            return;
        }
        if(map.depth==1)
            for(int i=0;i<8;i+=2)
            {
                int x=courier.x+Map.dx[i],y=courier.y+Map.dy[i];
                if(map.visible(1,x,y) && map.floor[x][y]==Map.LOOSE)
                {
                    courier.order=new Mission.Order(SHORE,x,y,null,1);
                    return;
                }
            }
        if(map.depth==l.depth && map.visible(1,l.relicX,l.relicY) && l.freeRelic())
        {
            courier.order=new Mission.Order(CARRY,l.relicX,l.relicY,null,map.depth);
            return;
        }
        if(map.depth==0) transit(m,courier);
        else explore(m,courier);
    }

    private static void economy(Mission m,GameEntity courier)
    {
        GameEntity miner=null,shaft=null;
        for(GameEntity e:m.enemy.PlayerEntity)
        {
            if(e.origin==Worker && e.transport==0) miner=e;
            if(e.origin==Shaft) shaft=e;
        }
        Skirmish layout=m.layout;
        if(courier==null && m.enemy.Wood>=25 && m.GameMap.free(layout.east+2,layout.row-1))
        {
            m.enemy.Wood-=25;
            m.spawn(Worker,m.GameMap,m.enemy,layout.east+2,layout.row-1,0).transport=m.rival+1;
        }
        if(miner==null && m.GameMap.free(layout.east+2,layout.row+1))
            miner=m.spawn(Worker,m.GameMap,m.enemy,layout.east+2,layout.row+1,0);
        if(miner==null || miner.order!=null) return;
        int[] p=layout.deposits[1];
        var deposit=m.sites.deposit(p[0],p[1],1);
        if(deposit==null || deposit.gold<=0) return;
        if(shaft==null && m.enemy.Wood>=Shaft.WoodCost)
        {
            for(int i=0;i<2;i++) for(int j=0;j<2;j++)
                if(!m.GameMap.visible(1,p[0]+i,p[1]+j) || !m.GameMap.free(p[0]+i,p[1]+j)) return;
            if(m.GameMap.solid(p[0]+1,p[1]+2) || m.GameMap.solid(p[0]+1,p[1]+3)) return;
            shaft=m.spawn(Shaft,m.GameMap,m.enemy,p[0],p[1],0);
            shaft.building=Sites.TIME;
            m.enemy.Wood-=Shaft.WoodCost;
        }
        if(shaft!=null) m.sites.assign(miner,shaft);
    }

    private static void move(GameEntity e,int x,int y,int layer,Mission.Command command)
    {
        e.tx=x;e.ty=y;
        e.order=new Mission.Order(command,x,y,null,layer);
    }

    private static Frontier.Gate gate(Mission m,GameEntity e)
    {
        Map map=e.location;
        Frontier.Gate best=null;
        int cost=Integer.MAX_VALUE;
        for(var g:m.world.gates)
        {
            if(g.mine!=null || !map.remembersGate(1,g.x,g.y)) continue;
            int steps=0;
            if(e.distanceFrom(g.x,g.y)>1)
            {
                var path=map.setPath(e,g.x,g.y,null,0);
                if(path==null) continue;
                steps=path.size();
            }
            int d=steps+m.camp.distanceFrom(g.x,g.y);
            if(d<cost) { best=g;cost=d; }
        }
        return best;
    }

    private static void transit(Mission m,GameEntity e)
    {
        var g=gate(m,e);
        if(g!=null) move(e,g.x,g.y,1-e.location.depth,MOVE);
    }

    // Score reachable frontiers, including visible soft walls. The unobserved
    // side of a wall is deliberately never inspected during route selection.
    static void explore(Mission m,GameEntity e)
    {
        Map map=e.location;
        int[] distance=new int[map.width*map.height];
        Arrays.fill(distance,-1);
        ArrayDeque<Integer> q=new ArrayDeque<>();
        int start=map.index(e.x,e.y);
        distance[start]=0;q.add(start);
        int score=Integer.MAX_VALUE,u=-1,v=-1;
        boolean dig=false;
        while(!q.isEmpty())
        {
            int k=q.remove(),x=k%map.width,y=k/map.width;
            for(int d=0;d<8;d+=2)
            {
                int a=x+Map.dx[d],b=y+Map.dy[d];
                if(!map.inside(a,b)) continue;
                int next=map.index(a,b);
                int terrain=map.memory[1][next]-1;
                if(terrain<0 || terrain==Map.SOFT)
                {
                    int value=distance[k]+4*Math.abs(m.layout.mid-a)+4*b;
                    if(value>=score || k==start && terrain<0) continue;
                    boolean seen=terrain==Map.SOFT && map.visible(1,a,b);
                    score=value;dig=seen;
                    u=seen ? a:x;v=seen ? b:y;
                }
                else if(distance[next]<0 && terrain<Map.SOFT && terrain!=Map.LOOSE &&
                        (terrain!=Map.NARROW || e.transport==2) &&
                        (!map.visible(1,a,b) || map.GroundLevel[a][b]==null))
                {
                    distance[next]=distance[k]+1;q.add(next);
                }
            }
        }
        if(u<0) return;
        if(dig) e.order=new Mission.Order(DIG,u,v,null,1);
        else move(e,u,v,1,MOVE);
    }
}
