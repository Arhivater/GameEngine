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
        if(index==0) m.training=m.queue.isEmpty() ? 0:Mission.TRAIN;
    }

    void cancel(GameEntity e)
    {
        if(e.building<=0 || e.owner!=m.TheHuman) return;
        int fraction=e.building==TIME ? 1:2;
        e.owner.Gold+=e.origin.GoldCost/fraction;
        e.owner.Wood+=e.origin.WoodCost/fraction;
        e.inflictDamage(e.HitPoints);
        m.inspected=null;
    }

    static int doorX(int x,int w,int r) { return x+switch(r) { case 1 -> -1; case 3 -> w; default -> w/2; }; }
    static int doorY(int y,int h,int r) { return y+switch(r) { case 0 -> h; case 2 -> -1; default -> h/2; }; }

    record Plan(int x,int y,int w,int h,int u,int v,int angle,boolean slope,String error) {}
    Plan plan(GameEntity worker,GamePrototype t,int x,int y,int r)
    {
        Map map=m.GameMap;
        Deposit d=deposit(x,y,0);
        if(t==Shaft && d!=null) { x=d.x; y=d.y; }
        int w=r%2==0 ? t.width:t.height,h=r%2==0 ? t.height:t.width;
        int u=doorX(x,w,r),v=doorY(y,h,r);
        int a=u+Map.dx[(6-r*2)&7],b=v+Map.dy[(6-r*2)&7];
        int low=10,high=0;
        String error="";
        if(worker==null || worker==m.logistics.carrier || !worker.worker() || worker.location!=map || m.map()!=map) error="Нужен рабочий на поверхности";
        else if(t==Shaft && (d==null || d.gold==0)) error="Нужна разведанная залежь";
        else if(m.TheHuman.Gold<t.GoldCost || m.TheHuman.Wood<t.WoodCost) error="Недостаточно припасов";
        else if(!map.visible(0,u,v) || !map.visible(0,a,b)) error="Нужен обзор подъезда";
        for(int i=x;i<x+w && error.isEmpty();i++)
            for(int j=y;j<y+h && error.isEmpty();j++)
            {
                if(!map.visible(0,i,j)) { error="Нужен обзор площадки"; break; }
                if(!map.free(i,j) || m.world.gateAt(i,j)!=null || map.floor[i][j]==Map.FORD ||
                        map.floor[i][j]==Map.STEEP || t!=Shaft && deposit(i,j,0)!=null) error="Площадка занята или непригодна";
                for(GameEntity e:m.TheHuman.PlayerEntity)
                    if(!e.mobile() && e.origin!=Lamp)
                    {
                        int dx=e==m.keep ? 1:Map.dx[6-e.rotation*2],dy=e==m.keep ? 0:Map.dy[6-e.rotation*2];
                        int ex=e==m.keep ? e.x+e.width():e.doorX(),ey=e==m.keep ? e.y+1:e.doorY();
                        if(i==ex && j==ey || i==ex+dx && j==ey+dy) error="Здесь подъезд к зданию";
                    }
                low=Math.min(low,map.altitude[i][j]);
                high=Math.max(high,map.altitude[i][j]);
            }
        if(error.isEmpty() && high-low>1) error="Обрыв";
        if(error.isEmpty() && (map.solid(u,v) || map.solid(a,b) || m.world.gateAt(u,v)!=null ||
                Math.abs(map.altitude[u][v]-high)>1 || Math.abs(map.altitude[u][v]-map.altitude[a][b])>1))
            error="Нужен свободный подъезд";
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
        GameEntity w=worker();
        Plan p=plan(w,t,x,y,rotation);
        if(!p.error.isEmpty()) { m.say(p.error,3); return false; }
        GameEntity site=m.spawn(t,m.GameMap,m.TheHuman,p.x,p.y,rotation);
        if(m.GameMap.setPath(w,p.u,p.v,null,0)==null)
        {
            site.inflictDamage(site.HitPoints);
            m.say("Строитель не может подойти ко входу.",3);
            return false;
        }
        site.plinth=p.slope;
        site.building=TIME;
        m.TheHuman.Gold-=t.GoldCost;
        m.TheHuman.Wood-=t.WoodCost;
        assign(w,site);
        return true;
    }

    void assign(GameEntity w,GameEntity site)
    {
        w.stop();
        w.order=new Mission.Order(site.building>0 ? BUILD:GATHER,site.doorX(),site.doorY(),site);
        w.target=site;
    }

    boolean context(int x,int y,GameEntity at)
    {
        GameEntity w=worker();
        if(w==null || w==m.logistics.carrier) return false;
        if(at!=null && at.owner==m.TheHuman && (at.origin==Shaft || at.building>0))
        {
            assign(w,at);
            return true;
        }
        return m.map()==m.GameMap && at==null && deposit(x,y,0)!=null && build(Shaft,x,y,0);
    }

    void complete(GameEntity e)
    {
        if(e.origin!=Shaft) return;
        int x=e.doorX(),y=e.doorY();
        m.world.gate(x,y,e);
        m.world.tunnel(x,y-3,x,y);
        m.world.tunnel(x-1,y-2,x+1,y-2);
        for(int i=x-1;i<=x+1;i++) m.world.cave.floor[i][y-3]=Map.SOFT;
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
                    complete(t);
                    e.stop();
                    if(t.origin==Shaft) assign(e,t);
                    if(t.origin==Shrine) clearDoor(e,t);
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
            if(e.distanceTo(home)>1) m.advance(e,0,0,home,1);
            else { e.opponent=home; e.face(home); e.start(GameEntity.Motion.WORK,12); }
        }
        else if(e.distanceFrom(x,y-2)>0) m.advance(e,x,y-2,null,0);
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
            if(cargo.amount==0) { if(e.owner==m.TheHuman) m.say("Жила иссякла",4); e.stop(); }
        }
        return true;
    }
}
