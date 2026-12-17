package GamePackage;

import static GamePackage.GamePrototype.*;
import static GamePackage.Scenario.Key.*;
import static GamePackage.MissionTest.*;

class AcceptanceTest {
    static void rules() throws Exception
    {
        Mission a=new Mission(),b=new Mission();
        b.rules.set(DAY,35).set(DUSK,15).set(NIGHT,30).set(DAWN,20).set(START,2)
                .set(LIMIT,15).set(LIGHT,3).set(DIG_COST,7).set(DIG,42).set(ACCURACY,87);
        assert a.battle.phase()==0 && b.battle.phase()==2 && b.battle.left()==30;
        assert b.sites.cap()==15 && a.sites.cap()==16;
        assert a.hire(Archer) && b.hire(Archer);
        assert a.sites.reserved()==1 && b.sites.reserved()==3;
        b=resume(b);
        assert b.sites.cap()==15 && b.sites.reserved()==3 && b.rules.get(DIG_COST)==7 && b.rules.get(DIG)==42;
        assert b.battle.accuracy(find(b.TheHuman,Guard))==87;
        run(b,800);
        assert b.battle.phase()==3 && b.battle.left()==10 && b.battle.daylight()==.5;
        run(b,200);assert b.battle.phase()==0 && b.battle.left()==35;
        assert a.battle.left()==150;
        System.out.println("OK • independent map presets, time, prices, capacity, queue, v5 snapshot");
    }

    static void check() throws Exception
    {
        rules();
    }
}
