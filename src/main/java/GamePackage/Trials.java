package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Mission.Command.*;

// Authored training grounds. The three openings use the same contested
// bridges and galleries so that match-ups can be swapped without moving them.
class Trials {
    static Mission start(int faction, int rival) {
        return start(faction, rival, null);
    }

    static Mission start(int faction, int rival, TerrainLayout terrain) {
        Mission m=new Mission(false,terrain,faction == 0 ? Keep.width : 3);
        m.trial=true; m.faction=faction; m.rival=rival;
        Crossing.populate(m);
        m.world.survey();
        m.sites.step();
        int front=m.keep.exitX();
        m.TheHuman.Gold=350; m.TheHuman.Wood=420;
        for(GameEntity e:new java.util.ArrayList<>(m.TheHuman.PlayerEntity))
            if(e.origin==Captain || e.origin==Scout) e.inflictDamage(e.HitPoints);
        m.select(m.spawn(Guard,m.GameMap,m.TheHuman,m.hallSize == 3 ? front+1 : front,41,0));
        m.spawn(Archer,m.GameMap,m.TheHuman,m.hallSize == 3 ? front : front+1,m.keep.exitY()-1,0);
        m.spawn(faction==0 ? Sapper:faction==1 ? Flyer:Rider,m.GameMap,m.TheHuman,front+1,m.hallSize == 3 ? 39 : 41,0);
        for(GameEntity e:new java.util.ArrayList<>(m.enemy.PlayerEntity))
            if(e.mobile()) e.inflictDamage(e.HitPoints);
        m.spawn(Guard,m.GameMap,m.enemy,51,35,0);
        m.spawn(Archer,m.GameMap,m.enemy,50,34,0);
        m.spawn(rival==0 ? Sapper:rival==1 ? Flyer:Rider,m.GameMap,m.enemy,54,36,0);
        m.spawn(Shrine,m.GameMap,m.enemy,50,36,0);
        GameEntity seeker=m.spawn(Worker,m.GameMap,m.enemy,49,33,0);
        seeker.transport=rival+1;
        m.enemy.Wood=180; m.enemy.Gold=100;
        if (terrain != null && terrain.initial != null) {
            terrain.initial.populate(m);
        }
        m.world.survey();
        m.say("Испытание • "+FactionLabels.name(faction)+" против "+FactionLabels.name(rival)+". Найдите тесирит в руинах.",6);
        return m;
    }

    // The survey crew follows an expedition route. At each junction it must
    // see the face before digging it and see the actual stone before pickup.
    static void think(Mission m)
    {
        if (m.ruins!=null && m.tick%Mission.SECOND==0) Repair.claim(m);
        if(m.layout!=null) { Expedition.think(m);return; }
        if(m.tick<480 || m.tick%10!=0) return;
        Logistics l=m.logistics;
        GameEntity crew=null,shrine=null;
        for(GameEntity e:m.enemy.PlayerEntity)
        {
            if(e.origin==Worker) crew=e;
            if(e.origin==Shrine) shrine=e;
        }
        if(l.canRecruit(shrine) && m.tick%100==0 && m.GameMap.free(shrine.doorX(),shrine.doorY())
                && m.enemy.Gold>=Warden.GoldCost && m.enemy.Wood>=Warden.WoodCost)
        {
            m.enemy.Gold-=Warden.GoldCost;
            m.enemy.Wood-=Warden.WoodCost;
            l.elite=m.spawn(Warden,m.GameMap,m.enemy,shrine.doorX(),shrine.doorY(),0);
        }
        if(crew==null || crew.order!=null || crew.cadre>0 || shrine==null || l.altar!=null) return;
        Map map=crew.location;
        if(l.carrier!=crew)
        {
            if(l.freeRelic() && l.depth==0 && m.GameMap.visible(1,l.relicX,l.relicY))
            {
                if(l.depth!=map.depth) Expedition.transit(m,crew);
                else crew.order=new Mission.Order(CARRY,l.relicX,l.relicY,null,map.depth);
                return;
            }
            if(l.carrier!=null && m.world.seen(1,l.carrier) && l.carrier.location!=map)
            {
                Expedition.transit(m,crew);
                return;
            }
        }
        if(l.carrier==crew)
        {
            if(map.depth==0) crew.order=new Mission.Order(INSTALL,shrine.doorX(),shrine.doorY(),shrine,0);
            else Expedition.transit(m,crew);
            return;
        }
        if(map.depth==1)
            for(int i=0;i<8;i+=2)
            {
                int x=crew.x+Map.dx[i],y=crew.y+Map.dy[i];
                if(map.visible(1,x,y) && map.floor[x][y]==Map.LOOSE)
                {
                    crew.order=new Mission.Order(SHORE,x,y,null,1);
                    return;
                }
            }
        if(l.freeRelic() && map.depth==l.depth && map.visible(1,l.relicX,l.relicY))
        {
            crew.order=new Mission.Order(CARRY,l.relicX,l.relicY,null,map.depth);
            return;
        }
        if(map.depth==0)
        {
            if(map.remembersGate(1,46,31)) direct(crew,46,31,1);
            return;
        }
        for(int[] waypoint:new int[][]{{46,33},{40,34},{40,32},{40,30}})
        {
            int x=waypoint[0],y=waypoint[1];
            if(!map.known(1,x,y)) break;
            int floor=map.memory[1][map.index(x,y)]-1;
            if(floor==Map.SOFT || floor==Map.LOOSE)
            {
                if(map.visible(1,x,y)) crew.order=new Mission.Order(floor==Map.SOFT ? DIG:SHORE,x,y,null,1);
                return;
            }
        }
        if(crew.x>40) direct(crew,crew.y==34 ? Math.max(40,crew.x-3):46,34,1);
        else if(crew.y>30) direct(crew,40,Math.max(30,crew.y-2),1);
    }

    private static void direct(GameEntity e,int x,int y,int layer)
    {
        e.tx=x;e.ty=y;
        e.order=new Mission.Order(MOVE,x,y,null,layer);
    }

    static String name(GamePrototype t,int side)
    {
        if(t==Field) return new String[]{"Поле","Сад","Свиноферма"}[side];
        if(t==Shrine) return new String[]{"Святилище","Роща","Капище"}[side];
        if(t==Priest) return new String[]{"Жрица Лейф","Хранитель корней","Шаман"}[side];
        if(t==Warden) return new String[]{"Хранитель","Дух чащи","Дух бури"}[side];
        if(t==Guard) return new String[]{"Страж","Защитник","Таранщик"}[side];
        if(t==Archer) return new String[]{"Лучник","Следопыт","Стрелок"}[side];
        if(t==Worker) return new String[]{"Рабочий","Садовник","Землерой"}[side];
        return t.name;
    }

    static GamePrototype specialist(int side) { return new GamePrototype[]{Sapper,Flyer,Rider}[side]; }
}
