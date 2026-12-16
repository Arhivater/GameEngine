package GamePackage;

/**
 * @author prilepko_d
 */
public class Ability {
    final String name;

    public Ability(String x)
    {
        name=x;
    }

    public static final Ability WoodStorage=new Ability("WoodStorage");
    public static final Ability GoldStorage=new Ability("GoldStorage");
}

// These two deposits last for the whole mission. Each worker owns its cargo.
class GoldReserve extends Ability {
    GoldReserve() { super("GoldReserve"); }
}

class WoodReserve extends Ability {
    WoodReserve() { super("WoodReserve"); }
}

abstract class Picker extends Ability implements Interaction {
    final int maxamount;
    int amount;

    Picker(String name, int capacity)
    {
        super(name);
        maxamount=capacity;
    }

    public int getDistance() { return 1; }

    public void perform(GameEntity who)
    {
        if(amount==0)
            amount=maxamount;
        else {
            if(this instanceof GoldPicker) who.owner.Gold+=amount;
            else who.owner.Wood+=amount;
            amount=0;
        }
    }
}

class GoldPicker extends Picker {
    GoldPicker() { super("GoldPicker",20); }
}

class WoodPicker extends Picker {
    WoodPicker() { super("WoodPicker",15); }
}
