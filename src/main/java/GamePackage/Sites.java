package GamePackage;

import java.util.ArrayList;
import java.util.List;
import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;

class Sites {
    static final int TIME=60;
    static final int[][] positions={{24,38},{32,28},{35,54},{13,13},{64,15},{60,62},{17,65},{67,37}};
    final Mission m;
    final List<Deposit> deposits=new ArrayList<>();
    static class Deposit {
        final int x,y;
        int gold,known;
        Deposit(int x,int y,int gold) { this.x=x;this.y=y;this.gold=gold; }
    }

    Sites(Mission m)
    {
        this.m=m;
        if(m.layout!=null)
        {
            for(int i=0;i<m.layout.deposits.length;i++)
            {
                int[] p=m.layout.deposits[i];
                deposits.add(new Deposit(p[0],p[1],i<2 ? 2400:i==6 ? 7200:4800));
            }
            return;
        }
        if(m.GameMap.width<70) return;
        for(int i=0;i<positions.length;i++)
        {
            int[] p=positions[i];
            if(i==6) continue;
            Deposit d=new Deposit(p[0],p[1],i==0 ? 2400:4800);

            deposits.add(d);
            for(int x=d.x-1;x<=d.x+2;x++)
                for(int y=d.y-1;y<=d.y+2;y++) m.GameMap.altitude[x][y]=0;
        }
    }

    Deposit deposit(int x,int y,int side)
    {
        for(Deposit d:deposits)
            if(x>=d.x && x<d.x+2 && y>=d.y && y<d.y+2 && (d.known&(1<<side))!=0) return d;
        return null;
    }

    void step()
    {
        for(Player player:new Player[]{m.TheHuman,m.enemy})
            for(GameEntity e:player.PlayerEntity)
                if(e.origin==Worker && e.location==m.GameMap)
                    for(Deposit d:deposits)
                    {
                        int mask=player==m.TheHuman ? 1:2;
                        if((d.known&mask)==0 && Math.hypot(e.x-d.x-.5,e.y-d.y-.5)<=3 &&
                                e.location.visible(mask-1,d.x,d.y))
                        {
                            d.known|=mask;
                            if(mask==1 && m.tick>0) m.say("Чутьё на золото  •  Обнаружена залежь. ПКМ для стройки.",4);
                        }
                    }
        m.world.gates.removeIf(g -> g.mine!=null && !g.mine.alive());
    }

    int used()
    {
        int n=0;
        for(GameEntity e:m.TheHuman.PlayerEntity) if(e.mobile()) n+=m.rules.cost(e.origin);
        return n;
    }

    int reserved() { return m.queue.stream().mapToInt(m.rules::cost).sum(); }

    int cap()
    {
        int cap=m.rules.get(Scenario.Key.BASE);
        for(GameEntity e:m.TheHuman.PlayerEntity)
            if(e.origin.building==Building.FOOD && e.building==0) cap+=m.rules.get(Scenario.Key.FOOD);
        return Math.min(cap,m.rules.get(Scenario.Key.LIMIT));
    }

    void cancel(int index)
    {
        if(index<0 || index>=m.queue.size()) return;
        GamePrototype t=m.queue.remove(index);
        m.producers.remove(index);
        m.TheHuman.Wood+=t.WoodCost;
        m.TheHuman.Gold+=t.GoldCost;
        if(index==0) m.training=m.trainingTime();
    }

    void cancel(GameEntity e)
    {
        if(e.building<=0 || e.owner!=m.TheHuman) return;
        int fraction=e.building==e.origin.buildTime() ? 1:2;
        e.owner.Gold+=e.origin.GoldCost/fraction;
        e.owner.Wood+=e.origin.WoodCost/fraction;
        e.inflictDamage(e.HitPoints);
        m.inspected=null;
    }

    boolean foundation(int x, int y, int i, int j) {
        Map map = m.GameMap;
        return map.elevation == null || !map.elevation.slope(i, j)
                && (!map.elevation.levelGround(i, j) || map.altitude[i][j] == map.altitude[x][y]);
    }

    static int doorX(int x,int w,int r) { return x+switch(r) { case 1 -> -1; case 3 -> w; default -> w/2; }; }
    static int doorY(int y,int h,int r) { return y+switch(r) { case 0 -> h; case 2 -> -1; default -> h/2; }; }

    record Plan(int x,int y,int w,int h,int u,int v,int angle,boolean slope,String error) {}
    Plan plan(GameEntity worker,GamePrototype t,int x,int y,int r)
    {
        Map map=m.GameMap;
        int side=worker!=null && worker.owner==m.enemy ? 1:0;
        Player owner=side==1 ? m.enemy:m.TheHuman;
        Deposit d=deposit(x,y,side);
        if(t==Shaft && d!=null) { x=d.x; y=d.y; }
        int w=r%2==0 ? t.width:t.height,h=r%2==0 ? t.height:t.width;
        int u=doorX(x,w,r),v=doorY(y,h,r);
        int a=u+Map.dx[(6-r*2)&7],b=v+Map.dy[(6-r*2)&7];
        int low=10,high=0;
        String error="";
        if(worker==null || worker==m.logistics.carrier || !worker.worker() || worker.location!=map || side==0 && m.map()!=map) error="Нужен рабочий на поверхности";
        else if(!m.technology.buildingLock(owner,t).isEmpty()) error=m.technology.buildingLock(owner,t);
        else if(t==Shaft && (d==null || d.gold==0)) error="Нужна разведанная залежь";
        else if(owner.Gold<t.GoldCost || owner.Wood<t.WoodCost) error="Недостаточно припасов";
        else if(!map.visible(side,u,v) || !map.visible(side,a,b)) error="Нужен обзор подъезда";
        for(int i=x;i<x+w && error.isEmpty();i++)
            for(int j=y;j<y+h && error.isEmpty();j++)
            {
                if(!map.visible(side,i,j)) { error="Нужен обзор площадки"; break; }
                if(!foundation(x,y,i,j)) { error="Склон или край уступа"; break; }
                if(!map.free(i,j) || m.world.gateAt(i,j)!=null || map.floor[i][j]==Map.FORD ||
                        map.floor[i][j]==Map.STEEP || map.floor[i][j]==Map.NARROW || t!=Shaft && deposit(i,j,side)!=null) error="Площадка занята или непригодна";
                for(GameEntity e:owner.PlayerEntity)
                    if(!e.mobile() && e.origin!=Lamp)
                    {
                        int dx=e==m.keep ? 1:e==m.camp ? -1:Map.dx[6-e.rotation*2],dy=e==m.keep ? 0:Map.dy[6-e.rotation*2];
                        int ex=e==m.camp ? e.x-1:e.exitX(),ey=e==m.camp ? e.y+1:e.exitY();
                        if(i==ex && j==ey || i==ex+dx && j==ey+dy) error="Здесь подъезд к зданию";
                    }
                low=Math.min(low,map.altitude[i][j]);
                high=Math.max(high,map.altitude[i][j]);
            }
        if(error.isEmpty() && high-low>1) error="Обрыв";
        if(error.isEmpty() && (map.solid(u,v) || map.solid(a,b) || m.world.gateAt(u,v)!=null ||
                Math.abs(map.altitude[u][v]-high)>1 || !map.climb(worker==null ? 0:worker.transport,u,v,a,b) ||
                map.elevation!=null && (map.elevation.slope(u,v) || map.elevation.slope(a,b))))
            error="Нужен свободный подъезд";
        if(error.isEmpty() && t==Shaft && (!map.allowsCargo(owner==m.TheHuman ? m.faction+1:m.rival+1,u,v) ||
                !map.allowsCargo(owner==m.TheHuman ? m.faction+1:m.rival+1,a,b))) error="Груз не сможет проехать";
        if(error.isEmpty())
        {
            // Reserve the footprint only for this A* query. The preview has no ID,
            // economy or player-list side effects, even on an unreachable site.
            var shape=new GameEntity(t,map,owner,x,y,r,true);
            try {
                for(int i=x;i<x+w;i++) for(int j=y;j<y+h;j++) map.GroundLevel[i][j]=shape;
                if(map.setPath(worker,u,v,null,0)==null || map.pathLength[u][v]<0)
                    error="Строитель не может подойти ко входу";
            } finally {
                for(int i=x;i<x+w;i++) for(int j=y;j<y+h;j++) map.GroundLevel[i][j]=null;
            }
        }
        return new Plan(x,y,w,h,u,v,r,high>low,error);
    }

    GameEntity worker()
    {
        if(m.active()!=null && m.active().worker() && m.selected.contains(m.active())) return m.active();
        for(GameEntity e:m.selected) if(e.worker()) return e;
        return null;
    }

    boolean build(GamePrototype t,int x,int y,int rotation)
    {
        return build(worker(),t,x,y,rotation,false);
    }

    boolean build(GameEntity w,GamePrototype t,int x,int y,int rotation,boolean append)
    {
        if(w==null || !w.alive() || append && w.orders.size()>=64) return false;
        Plan p=plan(w,t,x,y,rotation);
        if(!p.error.isEmpty()) { if(w.owner==m.TheHuman) m.say(p.error,3); return false; }
        GameEntity site=m.spawn(t,m.GameMap,w.owner,p.x,p.y,rotation);
        site.plinth=p.slope;
        site.building=site.origin.buildTime();
        m.GameMap.markWork(p.u,p.v);
        w.owner.Gold-=t.GoldCost;
        w.owner.Wood-=t.WoodCost;
        if(append && (w.order!=null || !w.orders.isEmpty()))
            w.orders.add(new Mission.Order(BUILD,p.u,p.v,site));
        else assign(w,site);
        return true;
    }

    void assign(GameEntity w,GameEntity site)
    {
        w.stop();
        w.order=new Mission.Order(site.building>0 ? BUILD:GATHER,site.doorX(),site.doorY(),site);
        w.target=site;
    }

    boolean context(int x,int y,GameEntity at,boolean append)
    {
        GameEntity w=worker();
        if(w==null || w==m.logistics.carrier) return false;
        if(at!=null && at.owner==m.TheHuman && (at.origin==Shaft || at.building>0))
        {
            if(append && (w.order!=null || !w.orders.isEmpty()))
            {
                if(w.orders.size()<64) w.orders.add(new Mission.Order(at.building>0 ? BUILD:GATHER,at.doorX(),at.doorY(),at));
                else m.say("Очередь заполнена",2);
            }
            else assign(w,at);
            return true;
        }
        if(m.map()!=m.GameMap || at!=null || deposit(x,y,0)==null) return false;
        for(int angle=0;angle<4;angle++)
            if(plan(w,Shaft,x,y,angle).error.isEmpty())
            {
                build(w,Shaft,x,y,angle,append);
                return true;
            }
        m.say(plan(w,Shaft,x,y,0).error,3);
        return true;
    }

    void complete(GameEntity e)
    {
        if(e.origin!=Shaft) return;
        int x=e.doorX(),y=e.doorY();
        m.world.gate(x,y,e);
        // The surface door may move, but the underground seam belongs to the deposit.
        int u=e.x+1,v=e.y;
        m.world.tunnel(x,y,x,v);
        m.world.tunnel(x,v,u,v);
        m.world.tunnel(u-1,v,u+1,v);
        for(int i=u-1;i<=u+1;i++)
            if(m.world.cave.floor[i][v-1]==Map.BEDROCK) m.world.cave.floor[i][v-1]=Map.SOFT;
    }

    void clearDoor(GameEntity w,GameEntity shrine)
    {
        if(w.x!=shrine.doorX() || w.y!=shrine.doorY() || !w.orders.isEmpty()) return;
        int direction=6-2*shrine.rotation;
        for(int d:new int[]{2,6,0})
        {
            int dir=(direction+d)%8;
            if(!w.location.canStep(w,w.x,w.y,dir)) continue;
            w.tx=w.x+Map.dx[dir];
            w.ty=w.y+Map.dy[dir];
            w.order=new Mission.Order(MOVE,w.tx,w.ty,null);
            break;
        }
    }

    boolean act(GameEntity e)
    {
        if(e.order==null) return false;
        GameEntity t=e.order.target();
        if(t==null || e.order.command()!=BUILD && !(e.order.command()==GATHER && t.origin==Shaft)) return false;
        if(!t.alive()) { e.stop(); return true; }
        int x=t.doorX(),y=t.doorY();
        if(t.building>0)
        {
            if(m.world.travel(e,0,x,y,null)) return true;
            if(e.x!=x || e.y!=y) m.advance(e,x,y,null,0);
            else {
                if(--t.building==0)
                {
                    m.GameMap.markWork(x,y);
                    complete(t);
                    e.clearAction();
                    if(t.origin==Shaft && e.orders.isEmpty()) assign(e,t);
                    if(t.origin==Shrine || t.origin==Yard || t.origin==Barracks) clearDoor(e,t);
                    if(e.owner==m.TheHuman) m.say(m.name(t.origin)+" • Строительство завершено",3);
                }
            }
            return true;
        }
        if(t.origin!=Shaft) { e.stop(); return true; }
        boolean full=e.cargo()!=null;
        if(full && !(e.cargo() instanceof GoldPicker)) { e.stop();return true; }
        Frontier.Gate gate=m.world.gateAt(x,y);
        if(m.world.travel(e,full ? 0:1,x,y,gate)) return true;
        if(full)
        {
            GameEntity home=e.owner==m.TheHuman ? m.keep:m.camp;
            if (!home.alive() || home.owner!=e.owner) {
                e.stop();
                return true;
            }
            if(e.distanceTo(home)>1) m.advance(e,0,0,home,1);
            else { e.opponent=home; e.face(home); e.start(GameEntity.Motion.WORK,12); }
        }
        else if(e.distanceFrom(t.x+1,t.y)>0) m.advance(e,t.x+1,t.y,null,0);
        else { e.opponent=t; e.facing=12; e.start(GameEntity.Motion.WORK,30); }
        return true;
    }

    boolean impact(GameEntity e)
    {
        if(e.order==null || e.order.command()!=GATHER || e.order.target().origin!=Shaft) return false;
        GameEntity t=e.order.target();
        Picker cargo=(Picker)e.getAbility("GoldPicker");
        if(cargo.amount>0)
        {
            if (e.owner == m.TheHuman && !m.hasKeep()) {
                e.stop();
                return true;
            }
            m.effect(e,"+"+cargo.amount+" зол.",Art.GOLD);
            e.owner.Gold+=cargo.amount;
            cargo.amount=0;
            if(e.owner==m.TheHuman) m.delivered|=1;
            if(!e.orders.isEmpty()) e.clearAction();
        }
        else {
            Deposit d=deposit(t.x,t.y,e.owner==m.TheHuman ? 0:1);
            if(d==null) { e.stop();return true; }
            cargo.amount=Math.min(d.gold,m.rules.load(e.transport));
            d.gold-=cargo.amount;
            e.location.markWork(e.x,e.y);
            if(cargo.amount==0) { if(e.owner==m.TheHuman) m.say("Жила иссякла",4); e.stop(); }
        }
        return true;
    }
}
