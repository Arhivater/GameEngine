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
        if(m.tick%20==0) defend(m,guard,courier);
        if(guard!=null && guard.motion==GameEntity.Motion.IDLE && m.tick>=100 &&
                (guard.order==null || m.tick%100==0 && guard.order.command()==ADVANCE))
        {
            var gate=gate(m,guard);
            if(gate!=null && guard.distanceFrom(gate.x,gate.y)>3 &&
                    (guard.tx!=gate.x+1 || guard.ty!=gate.y+1))
            {
                guard.stop();
                move(guard,gate.x+1,gate.y+1,0,ADVANCE);
            }
        }
        Logistics l=m.logistics;
        if(l.canRecruit(shrine) && m.tick%100==0 && m.GameMap.free(shrine.doorX(),shrine.doorY())
                && m.enemy.Gold>=Warden.GoldCost && m.enemy.Wood>=Warden.WoodCost)
        {
            m.enemy.Gold-=Warden.GoldCost;m.enemy.Wood-=Warden.WoodCost;
            l.elite=m.spawn(Warden,m.GameMap,m.enemy,shrine.doorX(),shrine.doorY(),0);
            move(l.elite,m.layout.east-5,m.layout.row,0,ADVANCE);
        }
        if(courier==null || shrine==null || shrine.building>0 || m.tick<300 || l.altar==shrine) return;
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

    // A report lasts ten seconds. Never use an unseen garrison to choose a route.
    static void defend(Mission m,GameEntity guard,GameEntity courier)
    {
        for(var stair:m.world.gates)
        {
            if(stair.mine!=null || !m.GameMap.remembersGate(1,stair.x,stair.y)) continue;
            int force=0;
            for(var e:m.TheHuman.PlayerEntity)
                if(e.location==m.GameMap && m.world.seen(1,e) && e.distanceFrom(stair.x,stair.y)<=3)
                    force+=e.origin==Tower && e.building==0 ? 3:e.mobile() && !e.worker() ? 1:0;
            if(force<3) continue;
            stair.retry[1]=m.tick+200;
            if(courier!=null && courier.order!=null && courier.order.command()==MOVE &&
                    courier.tx==stair.x && courier.ty==stair.y) courier.stop();
            if(guard==null || guard.order!=null && guard.tx!=stair.x+1 || guard.location!=m.GameMap || guard.distanceFrom(stair.x,stair.y)>6) continue;
            var alternate=gate(m,guard);
            if(alternate!=null)
            {
                guard.stop();
                move(guard,alternate.x+1,alternate.y+1,0,ADVANCE);
            }
            else if(guard.order==null) move(guard,m.layout.east-4,m.layout.row,0,ADVANCE);
        }
    }

    // Choose only targets the caster can see. Casting uses the same wind-up
    // and interruption rules as the player's command.
    static boolean cast(Mission m,GameEntity caster)
    {
        if(caster.cooldown>0 || caster.origin!=Warden || caster.owner!=m.enemy) return false;
        int side=m.battle.side(caster),best=0;
        GameEntity target=null;
        for(var e:m.TheHuman.PlayerEntity)
        {
            if(!e.mobile() || caster.distanceTo(e)>4 || !m.world.seen(1,e) ||
                    !caster.location.line(caster.x,caster.y,e.x,e.y)) continue;
            if(side==0) { target=caster;break; }
            if(side==1 && (e.origin.air || e.rootUntil>m.tick)) continue;
            int value=e==m.logistics.carrier ? 5:1;
            if(side==2)
                for(var t:m.TheHuman.PlayerEntity)
                    if(t!=e && t.mobile() && e.distanceTo(t)<=3 && m.world.seen(1,t) &&
                            e.location.line(e.x,e.y,t.x,t.y)) value++;
            if(value>best) { best=value;target=e; }
        }
        if(target==null) return false;
        m.battle.prepare(caster,target.x,target.y);
        return caster.aimX>=0;
    }

    private static int used(Mission m)
    {
        int n=0;
        for(var e:m.enemy.PlayerEntity) if(e.mobile()) n+=m.rules.cost(e.origin);
        return n;
    }

    private static GameEntity recruit(Mission m,GamePrototype type,int x,int y,int kit)
    {
        int wood=type.WoodCost+(kit==0 ? 0:m.rules.get(Scenario.Key.EQUIP));
        if(!m.camp.alive() || !m.GameMap.free(x,y) || m.enemy.Wood<wood || m.enemy.Gold<type.GoldCost ||
                used(m)+m.rules.cost(type)>m.rules.get(Scenario.Key.BASE)) return null;
        m.enemy.Gold-=type.GoldCost;
        m.enemy.Wood-=wood;
        var unit=m.spawn(type,m.GameMap,m.enemy,x,y,0);
        unit.transport=kit;
        return unit;
    }

    static void attack(Mission m)
    {
        int n=0;
        boolean ranged=false;
        for(var e:m.TheHuman.PlayerEntity)
            if(m.world.seen(1,e) && (e.origin==Tower || e.origin.air)) ranged=true;
        for(int i=0;i<Math.min(2+m.wave,7);i++)
        {
            var type=i==0 || ranged && i%2==0 ? Archer:
                    i==2 && m.rival==2 ? Rider:Guard;
            var a=m.layout;
            var p=m.freeSpace(a.east-5-i/3,a.row-1+i%3,null,false);
            if(p==null) break;
            var unit=recruit(m,type,p[0],p[1],0);
            if(unit==null) continue;
            unit.wave=m.wave;
            // Use the known starting district. Acquire targets in sight during the march.
            move(unit,a.west,a.row,0,ADVANCE);
            n++;
        }
        var elite=m.logistics.elite;
        if(n>0 && elite!=null && elite.owner==m.enemy && elite.location==m.GameMap &&
                elite.wave==0 && elite.motion!=GameEntity.Motion.HEAL)
        {
            elite.stop();
            elite.wave=m.wave;
            move(elite,m.layout.west,m.layout.row,0,ADVANCE);
        }
        if(n==0) m.nextWave=m.tick+400;
        else m.say("Дозор  •  С востока выступил отряд.",4);
    }

    private static void economy(Mission m,GameEntity courier)
    {
        GameEntity miner=null,shaft=null,lumber=null,shrine=null,guard=null;
        for(GameEntity e:m.enemy.PlayerEntity)
        {
            if(e.origin==Worker && e.transport==0)
            {
                if(e.source!=null && e.source.origin==Pine || e.cargo() instanceof WoodPicker) lumber=e;
                else miner=e;
            }
            if(e.origin==Shaft)
            {
                var known=m.sites.deposit(e.x,e.y,1);
                if(known!=null && known.gold>0) shaft=e;
            }
            if(e.origin==Shrine) shrine=e;
            if(e.origin==Guard && e.wave==0) guard=e;
        }
        var a=m.layout;
        int x=a.east,y=a.row;
        if(miner==null) miner=recruit(m,Worker,x+2,y+1,0);
        if(courier==null && m.logistics.altar==null) recruit(m,Worker,x+2,y-1,m.rival+1);
        if(lumber==null && m.enemy.Wood<300)
            for(var tree:m.nature.PlayerEntity)
                if(tree.origin==Pine && tree.distanceFrom(x,y)<=7 && m.world.seen(1,tree))
                {
                    var w=recruit(m,Worker,x+2,y+2,0);
                    if(w!=null) m.begin(w,new Mission.Order(GATHER,tree.x,tree.y,tree));
                    break;
                }
        if(guard==null && m.enemy.Wood>=Guard.WoodCost+Shaft.WoodCost)
            recruit(m,Guard,x-3,y,0);
        if(shrine==null && courier!=null && courier.location==m.GameMap && courier.order==null &&
                courier!=m.logistics.carrier && courier.distanceFrom(x,y+6)<=4 &&
                m.sites.build(courier,Shrine,x-2,y+3,0,false)) return;
        if(shrine==null && miner!=null && miner.location==m.GameMap && miner.cargo()==null &&
                miner.workTime==0 && (miner.order==null || miner.order.command()==GATHER) &&
                m.sites.build(miner,Shrine,x-2,y+3,0,false)) return;
        if(miner==null || miner.order!=null || miner.cadre>0) return;
        var p = m.sites.deposits.get(1);
        var deposit=m.sites.deposit(p.x,p.y,1);
        if(deposit==null)
        {
            move(miner,x+3,y-2,0,MOVE);
            return;
        }
        if(deposit.gold<=0)
        {
            if(miner.location.depth==1)
            {
                int mineId=miner.mineId;
                var entrance=m.world.gates.stream().filter(g->g.mine!=null && g.mine.id==mineId).findFirst().orElse(null);
                if(entrance!=null) move(miner,entrance.x,entrance.y,0,MOVE);
                else transit(m,miner);
                return;
            }
            if(shaft!=null) { m.sites.assign(miner,shaft);return; }
            expand(m,miner);
            return;
        }
        if(shaft==null && deposit.gold>0)
        {
            for(int r=0;r<4;r++) if(m.sites.build(miner,Shaft,p.x,p.y,r,false)) return;
        }

        if(shaft!=null && deposit.gold>0) m.sites.assign(miner,shaft);
    }

    // Prospect along the eastern road. The worker must discover the exact site.
    private static void expand(Mission m,GameEntity miner)
    {
        var a=m.layout;
        for(var d:m.sites.deposits)
        {
            if((d.known&2)==0 || d.gold==0 || d.x<=a.mid) continue;
            if(!m.GameMap.visible(1,d.x,d.y) || miner.distanceFrom(d.x,d.y)>4)
            {
                move(miner,d.x+1,d.y+2,0,MOVE);
                return;
            }
            if(miner.x>=d.x && miner.x<d.x+2 && miner.y>=d.y && miner.y<d.y+2)
            { move(miner,d.x+1,d.y+2,0,MOVE);return; }
            for(int r=0;r<4;r++) if(m.sites.build(miner,Shaft,d.x,d.y,r,false)) return;
        }
        // Continue a physical sweep even where another unit has already revealed terrain.
        int last=miner.patrolX;
        int offset=last==a.size-12 ? 10:last==a.size-10 ? 8:12;
        int row=miner.patrolY==a.size-9 ? a.size-9:8;
        if(last==a.size-8) row=row==8 ? a.size-9:8;
        miner.patrolX=a.size-offset;
        miner.patrolY=row;
        move(miner,miner.patrolX,row,0,MOVE);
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
            if(g.mine!=null || !map.remembersGate(1,g.x,g.y) || g.retry[1]>m.tick) continue;
            int steps=0;
            if(e.distanceFrom(g.x,g.y)>1)
            {
                var path=map.setPath(e,g.x,g.y,null,0);
                if(path==null) continue;
                steps=path.size();
            }
            // Patrol the nearest known crossing to the camp again once the report expires.
            int d=(e.origin==Guard ? 4:1)*m.camp.distanceFrom(g.x,g.y)+steps;
            if(d<cost) { best=g;cost=d; }
        }
        return best;
    }

    static void transit(Mission m,GameEntity e)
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
