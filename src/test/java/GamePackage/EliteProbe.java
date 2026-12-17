package GamePackage;
import static GamePackage.GamePrototype.*;
import static GamePackage.MissionTest.*;
class EliteProbe {
    public static void main(String[] args) throws Exception
    {
        for(int side=0;side<3;side++)
        {
            Mission m=Skirmish.start(128,1627,(side+1)%3,side);
            run(m,1400);
            GameEntity elite=m.logistics.elite;
            assert elite!=null && elite.owner==m.enemy : side+" not hired";
            // Force the next funded attack without playing the full match.
            m.enemy.Gold=350;m.enemy.Wood=420;
            m.nextWave=m.tick+1;
            m.step();
            assert elite.wave==m.wave && elite.order!=null;
            int x=elite.x,y=elite.y;
            var pos=m.freeSpace(x-3,y,null,false);
            m.spawn(Guard,m.GameMap,m.TheHuman,pos[0],pos[1],0);
            m.world.survey();
            for(int i=0;i<30 && elite.aimX<0;i++) m.step();
            assert elite.aimX>=0 : "not casting "+side;
            Mission loaded=resume(m);
            run(m,32);run(loaded,32);
            assert java.util.Arrays.equals(SaveGame.encode(m),SaveGame.encode(loaded));
            System.out.println("OK • deployed and cast "+side+" after hire, deterministic replay, cooldown "+elite.cooldown);
        }
    }
}
