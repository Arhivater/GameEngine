package GamePackage;

import java.io.*;
import static GamePackage.GamePrototype.*;

// A map owns its tuning. Snapshot it so changing a preset cannot change an existing match.
final class Scenario {
    enum Key {
        DAY(150), DUSK(30), NIGHT(150), DAWN(30), START(0), BASE(16), FOOD(8), LIMIT(48),
        WORKER(1), LIGHT(1), HEAVY(2), AIR(2), ELITE(4), ACCURACY(90), DARK(15), SUN(15),
        FLOOR(35), DIG_LIMIT(32), DIG_COST(5), SHORE_COST(10), LAMP_COST(10), EXIT_COST(20),
        EQUIP(25), RESEARCH(40), INSTALL(60), DIG(36), BURROW(18), SHORE(16), SAPPER(6), WORK(16),
        FOOT_LOAD(20), CART_LOAD(40), LITTER_LOAD(30), SLED_LOAD(45),
        FOOT_TIME(100), CART_TIME(143), LITTER_TIME(115), SLED_TIME(125), MUD(4), GUARD_BONUS(6), BODY(25), BONES(15);
        final int value;
        Key(int value) { this.value=value; }
    }
    private final int[] values=new int[Key.values().length];
    private static final Key[] keys=Key.values();
    Scenario() { for(Key k:keys) values[k.ordinal()]=k.value; }
    static Scenario forMap(int size)
    {
        Scenario s=new Scenario();
        if(size==112) s.set(Key.LIMIT,52).set(Key.DAY,165).set(Key.NIGHT,135);
        if(size==128) s.set(Key.LIMIT,56).set(Key.AIR,3).set(Key.DAY,180).set(Key.NIGHT,120);
        return s;
    }
    int get(Key k) { return values[k.ordinal()]; }
    Scenario set(Key k,int n)
    {
        if(n<0 || n>3600 || k==Key.START && n>3 || k!=Key.START && n==0 ||
                k==Key.LIMIT && n>128 || k.name().endsWith("_LOAD") && n>100 ||
                k.name().endsWith("_TIME") && n>200) throw new IllegalArgumentException(k.name());
        values[k.ordinal()]=n;
        return this;
    }
    int cost(GamePrototype type)
    {
        if(type==Worker || type==Militia) return get(Key.WORKER);
        if(type==Trebuchet) return 4;
        if(type==Crossbow || type==Shield) return 2;
        if(type==Warden) return get(Key.ELITE);
        if(type.air) return get(Key.AIR);
        return get(type==Rider || type==Sapper || type==Priest ? Key.HEAVY:Key.LIGHT);
    }
    int load(int t) { return values[Key.FOOT_LOAD.ordinal()+t]; }
    int delay(int t) { return values[Key.FOOT_TIME.ordinal()+t]; }
    int phase(int i) { return values[i]; }
    int cycle() { return phase(0)+phase(1)+phase(2)+phase(3); }
    int time(int tick)
    {
        int n=tick/Mission.SECOND;
        for(int i=0;i<get(Key.START);i++) n+=phase(i);
        return n%cycle();
    }
    void write(DataOutputStream out) throws IOException
    {
        out.writeInt(keys.length);
        for(Key k:keys) { out.writeUTF(k.name());out.writeInt(get(k)); }
    }
    void read(DataInputStream in) throws IOException
    {
        int count=in.readInt();
        if(count<1 || count>keys.length) throw new IOException("Scenario");
        var seen=java.util.EnumSet.noneOf(Key.class);
        while(count-->0)
        {
            Key key=Key.valueOf(in.readUTF());
            if(!seen.add(key)) throw new IOException("Duplicate "+key);
            set(key,in.readInt());
        }
    }
}
