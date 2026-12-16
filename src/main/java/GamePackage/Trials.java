package GamePackage;

import static GamePackage.GamePrototype.*;

// Authored training grounds. The three openings use the same contested
// bridges and galleries so that match-ups can be swapped without moving them.
class Trials {
    static Mission start(int faction,int rival)
    {
        Mission m=new Mission();
        m.trial=true; m.faction=faction; m.rival=rival;
        m.TheHuman.Gold=350; m.TheHuman.Wood=420;
        for(GameEntity e:new java.util.ArrayList<>(m.TheHuman.PlayerEntity))
            if(e.origin==Captain || e.origin==Scout) e.inflictDamage(e.HitPoints);
        m.select(m.spawn(Guard,m.GameMap,m.TheHuman,32,41,0));
        m.spawn(Archer,m.GameMap,m.TheHuman,31,40,0);
        m.spawn(faction==0 ? Sapper:faction==1 ? Flyer:Rider,m.GameMap,m.TheHuman,32,39,0);
        for(GameEntity e:new java.util.ArrayList<>(m.enemy.PlayerEntity))
            if(e.mobile()) e.inflictDamage(e.HitPoints);
        m.spawn(Guard,m.GameMap,m.enemy,51,35,0);
        m.spawn(Archer,m.GameMap,m.enemy,50,34,0);
        m.spawn(rival==0 ? Sapper:rival==1 ? Flyer:Rider,m.GameMap,m.enemy,54,36,0);
        m.world.survey();
        m.say("Испытание • "+Rules.factions[faction]+" против "+Rules.factions[rival]+". Найдите тесирит в руинах.",6);
        return m;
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
