package GamePackage;

import static GamePackage.GamePrototype.*;

// Scenario tuning, in cells, seconds and units of cargo.
class Rules {
    static final int GEOMETRY=4, BASE=16, FOOD=8, MAX=48, DIG_LIMIT=32;
    static final int[] phases={150,30,150,30};
    static final String[] phaseName={"День","Сумерки","Ночь","Рассвет"};
    static final int[] cargo={20,40,30,45},delay={100,143,115,125};
    static final String[] transport={"Пешком","Тележка","Носилки","Волокуша"};
    static final String[] factions={"Люди","Лесные велиры","Тагры"};
    static int cost(GamePrototype type)
    {
        if(type==Rider || type==Sapper || type==Priest) return 2;
        if(type==Warden) return 4;
        return type==Worker || type==Guard || type==Archer ? 1:type.air ? 2:1;
    }
}
