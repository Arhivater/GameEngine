package GamePackage;

import java.io.*;
import java.util.List;
import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;

class Logistics {
    final Mission m;
    int relicX=40,relicY=30,depth=1,dug;
    GameEntity carrier,altar,elite;
    boolean research;
    final byte[] tested;
    Logistics(Mission m)
    {
        this.m=m;
        relicX=m.galleryX();relicY=m.vaultY();
        tested=new byte[m.GameMap.width*m.GameMap.height];
    }

    boolean freeRelic() { return altar==null && carrier==null; }

    boolean canRecruit(GameEntity shrine)
    {
        return shrine!=null && shrine==altar && shrine.alive() && elite==null && !m.queue.contains(Warden);
    }

    void drop(GameEntity e)
    {
        if(e==elite) elite=null;
        if(e!=carrier && e!=altar) return;
        Map map=e.location;
        int x=e.mobile() ? e.x:e.doorX(),y=e.mobile() ? e.y:e.doorY();
        // Preserve the actual drop cell when possible. A blocked door may
        // only spill into an adjacent, connected square on the same layer.
        if(!map.free(x,y))
            for(int i=0;i<8;i++)
            {
                int a=x+Map.dx[i],b=y+Map.dy[i];
                if(map.free(a,b) && map.line(x,y,a,b) && Math.abs(map.altitude[x][y]-map.altitude[a][b])<=1)
                { x=a;y=b;break; }
            }
        depth=map.depth;
        relicX=x;relicY=y;
        carrier=altar=null;
    }

    void equip(GameEntity e)
    {
        if(e==null || !e.worker() || e.cargo()!=null || carrier==e) { m.say("Нужен рабочий без груза.",3);return; }
        if(e.transport!=0) { e.transport=0; return; }
        boolean near=false;
        for(GameEntity t:e.owner.PlayerEntity)
            if(t.building==0 && (t.origin==Keep || t.origin==Shop) && e.distanceTo(t)<=3) near=true;
        if(!near || e.owner.Wood<m.rules.get(Scenario.Key.EQUIP)) { m.say("Нужно "+m.rules.get(Scenario.Key.EQUIP)+" дерева и рабочий у заставы или мастерской.",4);return; }
        e.owner.Wood-=m.rules.get(Scenario.Key.EQUIP);
        e.transport=m.battle.side(e)+1;
    }

    void learn()
    {
        if(!research && m.TheHuman.Gold>=m.rules.get(Scenario.Key.RESEARCH))
        {
            m.TheHuman.Gold-=m.rules.get(Scenario.Key.RESEARCH);
            research=true;
            m.say("Методика золотоискателя изучена.",3);
        }
        else m.say(research ? "Уже изучено":"Требуется "+m.rules.get(Scenario.Key.RESEARCH)+" золота.",2);
    }

    boolean task(Mission.Command cmd,int x,int y,GameEntity at,boolean append)
    {
        GameEntity w=m.sites.worker();
        Map map=m.map();
        if(cmd==null && freeRelic() && map.depth==depth && x==relicX && y==relicY && map.visible(0,x,y)) cmd=CARRY;
        if(cmd==null && w!=null && w==carrier && at!=null && at.origin==Shrine) cmd=INSTALL;
        if(cmd!=DIG && cmd!=SEARCH && cmd!=SHORE && cmd!=EXIT && cmd!=CARRY && cmd!=INSTALL && cmd!=LAMP)
            return false;
        String reason=null;
        if(w==null) reason="Выберите рабочего.";
        else if(!map.visible(0,x,y)) reason="Нужен текущий обзор.";
        else if(cmd==CARRY)
        {
            if(w.transport==0 || w.cargo()!=null) reason="Нужен свободный транспорт.";
            else if(!freeRelic() || x!=relicX || y!=relicY || map.depth!=depth) reason="Здесь нет тесирита.";
        }
        else if(cmd==INSTALL)
        {
            if(w!=carrier || at==null || at.origin!=Shrine || at.owner!=w.owner || at.building!=0)
                reason="Подведите груз к готовому святилищу.";
            else { x=at.doorX();y=at.doorY(); }
        }
        else if(cmd==LAMP)
        {
            if(m.faction==2 || map.depth==0 && m.faction==0 || !map.lampSite(x,y))
                reason="Нужна стена или свободное место у стены.";
            else if(map.depth==1 && !map.wall(x,y) && !map.wall(x-1,y) && !map.wall(x+1,y) && !map.wall(x,y-1) && !map.wall(x,y+1))
                reason="Ставьте рядом со стеной.";
        }
        else if(map.depth!=1) reason="Спуститесь в шахту.";
        else if(cmd==DIG && (map.floor[x][y]!=Map.SOFT || dug>=m.rules.get(Scenario.Key.DIG_LIMIT) || foundation(x,y)))
            reason="Здесь нельзя рыть. Выберите мягкую породу вне фундамента.";
        else if(cmd==SHORE && map.floor[x][y]!=Map.LOOSE) reason="Выберите неукреплённый проход.";
        else if(cmd==EXIT && !exit(x,y)) reason="Выход возможен на площадке к востоку от завала.";
        else if(cmd==SEARCH && (!research || !map.wall(x,y) || tested[map.index(x,y)]!=0))
            reason="Нужны методика и необследованная стена.";
        if(reason!=null) { m.say(reason,3);return true; }
        Mission.Order order=new Mission.Order(cmd,x,y,cmd==INSTALL ? at:null,map.depth);
        if(append && w.order!=null && w.orders.size()<64) w.orders.add(order);
        else { w.stop(); w.order=order; }
        m.say(cmd.name+"  •  "+cost(cmd)+" дер.",2);
        return true;
    }

    private boolean foundation(int x,int y)
    {
        GameEntity e=m.GameMap.GroundLevel[x][y];
        return e!=null && !e.mobile() && e.owner!=m.nature;
    }

    private boolean exit(int x,int y)
    {
        boolean site=m.layout==null ? x==48 && y==32:x==m.layout.right+4 && y==m.layout.hall;
        if(!site || m.GameMap.solid(x,y) || m.world.gateAt(x,y)!=null) return false;
        int river=m.layout==null ? Crossing.RIVER:m.layout.mid-1;
        if(Math.abs(x-river)<=2)
            for(int bridge:m.layout==null ? Crossing.bridges:m.layout.bridges) if(Math.abs(y-bridge)<=2) return false;
        for(Player pl:new Player[]{m.TheHuman,m.enemy})
            for(GameEntity b:pl.PlayerEntity)
                if(!b.mobile() && b.location.depth==0 && b.distanceFrom(x,y)<=1) return false;
        return true;
    }

    private int cost(Mission.Command cmd)
    {
        return switch(cmd) { case DIG -> m.rules.get(Scenario.Key.DIG_COST);
            case LAMP -> m.rules.get(Scenario.Key.LAMP_COST);
            case SHORE -> m.rules.get(Scenario.Key.SHORE_COST);
            case EXIT -> m.rules.get(Scenario.Key.EXIT_COST); default -> 0; };
    }

    private boolean busy(GameEntity w,int x,int y)
    {
        for(GameEntity t:w.owner.PlayerEntity)
            if(t!=w && t.workTime>0 && t.order!=null && t.order.x()==x && t.order.y()==y) return true;
        return false;
    }

    private void automatic(GameEntity e)
    {
        if(e.owner!=m.TheHuman || !research || !e.auto || e.location.depth!=1 || !e.orders.isEmpty()) return;
        GameEntity mine=null;
        for(var gate:m.world.gates)
            if(gate.mine!=null && gate.mine.owner==e.owner && gate.mine.id==e.mineId) mine=gate.mine;
        if(mine==null || mine.distanceFrom(e.x,e.y)>3 || e.cargo()!=null || carrier==e) return;
        Map map=e.location;
        int best=Integer.MAX_VALUE;
        for(int x=mine.x-2;x<=mine.x+3;x++) for(int y=mine.y-2;y<=mine.y+3;y++)
        {
            if(!map.visible(0,x,y) || !map.wall(x,y) || tested[map.index(x,y)]!=0 || busy(e,x,y)) continue;
            for(int i=0;i<8;i+=2)
            {
                int a=x+Map.dx[i],b=y+Map.dy[i];
                if(!map.visible(0,a,b) || map.wall(a,b)) continue;
                int distance=Math.abs(a-e.x)+Math.abs(b-e.y);
                if(distance>=best || distance>0 && !map.passable(e,a,b)) continue;
                best=distance;
                e.order=new Mission.Order(SEARCH,x,y,null,1);
            }
        }
    }

    boolean act(GameEntity e)
    {
        if(!e.worker()) return false;
        if(e.order==null && e.orders.isEmpty()) automatic(e);
        Mission.Order order=e.order;
        if(order==null) return false;
        Mission.Command cmd=order.command();
        if(cmd!=DIG && cmd!=SEARCH && cmd!=CARRY && cmd!=INSTALL && cmd!=EXIT && cmd!=LAMP && cmd!=SHORE) return false;
        int x=order.x(),y=order.y();
        if(m.world.travel(e,order.layer(),x,y,null)) return true;
        Map map=e.location;
        if((cmd==CARRY && (!freeRelic() || x!=relicX || y!=relicY || map.depth!=depth)) ||
                (cmd==INSTALL && (carrier!=e || order.target()==null || !order.target().alive())))
        {
            e.clearAction(); return true;
        }
        if(e.distanceFrom(x,y)>1 || !map.line(e.x,e.y,x,y))
        {
            int best=Integer.MAX_VALUE,u=-1,v=-1;
            for(int i=0;i<8;i+=2)
            {
                int a=x+Map.dx[i],b=y+Map.dy[i];
                if(map.passable(e,a,b) && map.known(e.owner==m.TheHuman ? 0:1,a,b) && e.distanceFrom(a,b)<best)
                {
                    best=e.distanceFrom(a,b);u=a;v=b;
                }
            }
            if(u<0) e.clearAction(); else m.advance(e,u,v,null,0);
            return true;
        }
        if(e.workTime==0)
        {
            if(busy(e,x,y) || cmd==EXIT && !exit(x,y) || e.owner.Wood<cost(cmd) || cmd==DIG && (map.floor[x][y]!=Map.SOFT || foundation(x,y) || dug>=m.rules.get(Scenario.Key.DIG_LIMIT)) ||
                    cmd==SEARCH && tested[map.index(x,y)]!=0 || cmd==LAMP && !map.lampSite(x,y))
            {
                e.clearAction();
                if(e.owner==m.TheHuman) m.say("Работа недоступна. Проверьте место и запас дерева.",3);
                return true;
            }
            e.owner.Wood-=cost(cmd);
            e.workTime=switch(cmd) { case INSTALL -> m.rules.get(Scenario.Key.INSTALL);
                case DIG -> m.rules.get(m.battle.side(e)==2 ? Scenario.Key.BURROW:Scenario.Key.DIG);
                case SHORE -> m.rules.get(e.origin==Sapper ? Scenario.Key.SAPPER:Scenario.Key.SHORE);
                default -> m.rules.get(Scenario.Key.WORK); };
            e.facing=GameEntity.direction(x-e.x,y-e.y);
        }
        if(--e.workTime>0) return true;
        if(cmd==DIG || cmd==SHORE || cmd==EXIT || cmd==SEARCH) map.markWork(x,y);
        switch(cmd) {
            case DIG -> {
                if(map.floor[x][y]==Map.SOFT && !foundation(x,y) && dug<m.rules.get(Scenario.Key.DIG_LIMIT))
                {
                    map.floor[x][y]=Map.LOOSE;
                    ++dug;
                }
            }
            case SHORE -> { if(map.floor[x][y]==Map.LOOSE) map.floor[x][y]=Map.FLOOR; }
            case EXIT -> { if(exit(x,y)) m.world.gate(x,y,null); }
            case SEARCH -> {
                int i=map.index(x,y);
                boolean vein=false;
                for(Frontier.Gate gate:m.world.gates)
                    if(gate.mine!=null && y==gate.mine.y-1 && x==gate.mine.x+
                            (map.wall(gate.mine.x+1,y) ? 1:0))
                    {
                        Sites.Deposit d=m.sites.deposit(gate.mine.x,gate.mine.y,0);
                        int seam=map.index(gate.mine.x+1,y);
                        if(tested[i]==0 && tested[seam]!=3 && d!=null) d.gold+=600;
                        tested[seam]=3;
                        vein=true;
                    }
                tested[i]=(byte)(vein ? 3:map.floor[x][y]==Map.SOFT ? 2:1);
                m.say(vein ? "Обнаружена жила • +600 запаса":tested[i]==2 ? "Есть признаки":"Нет признаков",3);
            }
            case LAMP -> { if(map.lampSite(x,y)) m.spawn(Lamp,map,e.owner,x,y,0); }
            case CARRY -> {
                if(freeRelic() && e.transport!=0 && e.cargo()==null && x==relicX && y==relicY && map.depth==depth)
                {
                    carrier=e;
                    if(e.owner==m.TheHuman) m.say("Тесирит погружен. ПКМ по своему святилищу для установки.",5);
                }
            }
            case INSTALL -> {
                if(e==carrier && order.target()!=null && order.target().alive() && order.target().owner==e.owner)
                {
                    altar=order.target();carrier=null;
                    if(e.owner==m.TheHuman) m.say("Тесирит установлен. Открыт элитный найм.",5);
                }
            }
            default -> {}
        }
        e.clearAction();
        if(cmd==INSTALL && altar!=null) m.sites.clearDoor(e,altar);
        return true;
    }

    void write(DataOutputStream out,List<GameEntity> all) throws IOException
    {
        for(int n:new int[]{m.faction,relicX,relicY,depth,dug,all.indexOf(carrier),all.indexOf(altar),all.indexOf(elite)}) out.writeInt(n);
        out.writeBoolean(m.trial);out.writeInt(m.rival);
        out.writeBoolean(research);
        out.write(tested);
    }

    void read(DataInputStream in,List<GameEntity> all) throws IOException
    {
        m.faction=in.readInt();relicX=in.readInt();relicY=in.readInt();depth=in.readInt();dug=in.readInt();
        int a=in.readInt(),b=in.readInt(),c=in.readInt();
        if(a>=0) carrier=all.get(a);
        if(b>=0) altar=all.get(b);
        if(c>=0) elite=all.get(c);
        m.trial=in.readBoolean();m.rival=in.readInt();
        research=in.readBoolean();
        in.readFully(tested);
    }
}
