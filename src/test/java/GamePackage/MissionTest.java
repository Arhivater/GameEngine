package GamePackage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

public class MissionTest {
    static void run(Mission m, int ticks)
    {
        for(int i=0;i<ticks;i++) m.step();
    }

    private static void path()
    {
        Mission m=new Mission(false);
        m.keep=m.add(Keep,4,11); m.camp=m.add(Camp,19,4);
        GameEntity e=m.add(Guard,0,0);
        m.add(Rock,1,0);
        Queue<Integer> path=m.GameMap.setPath(e,2,0,null,0);
        assert path!=null && path.size()==4 && path.peek()==6;
        assert m.GameMap.pathLength[2][0]==40;
        m.add(Rock,0,1);
        assert m.GameMap.setPath(e,2,0,null,0)==null;
        m.selected.add(e);
        m.order(2,0,null);
        run(m,50);
        assert e.tx==-1 && e.x==0 && e.motion==IDLE;
        for(int i=0;i<16;i++)
            assert GameEntity.direction(Math.cos(i*Math.PI/8),Math.sin(i*Math.PI/8))==i;
    }

    private static void action()
    {
        Mission m=new Mission();
        GameEntity e=m.add(Guard,4,1);
        GameEntity other=m.add(Grunt,5,1);
        m.chooseAction(e);
        assert e.motion==ATTACK && e.facing==0;
        for(int i=0;i<9;i++) e.action(m);
        assert other.HitPoints==100;
        e.action(m);
        assert other.HitPoints==84;
        for(int i=0;i<9;i++) e.action(m);
        assert other.HitPoints==84;
        e.target=other;
        other.inflictDamage(84);
        e.action(m);
        assert e.target==null && e.motion==IDLE && e.facing==0;
        m.selected.clear(); m.selected.add(e);
        e.inflictDamage(100);
        m.heal();
        assert e.motion==HEAL;
        for(int i=0;i<7;i++) e.action(m);
        assert e.HitPoints==45;
        e.action(m);
        assert e.HitPoints==110;
        for(int i=0;i<10;i++) e.action(m);
        m.heal();
        assert e.HitPoints==110 && e.motion==IDLE && e.cooldown==382;
    }

    static void gather(Mission m)
    {
        for(GameEntity e:m.TheHuman.PlayerEntity) if(e.worker())
        {
            m.selected.clear();
            m.selected.add(e);
            int y=e.y==40 ? 38:43;
            m.order(25,y,m.GameMap.GroundLevel[25][y]);
        }
    }

    private static void production() throws IOException
    {
        Mission m=new Mission();
        assert !m.hire(Archer) && !m.hire(Worker) && m.queue.isEmpty();
        gather(m);
        GameEntity worker=m.selected.get(0);
        while(worker.motion!=WORK && m.tick<100) m.step();
        assert worker.motion==WORK;
        run(m,17);
        assert worker.cargo()==null;
        m.step();
        assert worker.cargo().amount==15 && m.TheHuman.Wood==0;
        run(m,15);
        assert worker.cargo().amount==15;
        while(m.TheHuman.Wood==0 && m.tick<110) m.step();
        assert m.TheHuman.Wood==15 && worker.cargo()==null;
        run(m,5);
        assert m.TheHuman.Wood==15;
        run(m,130);
        int gold=m.TheHuman.Gold,wood=m.TheHuman.Wood;
        assert gold>=40 && wood>=30 && m.delivered==3;
        assert m.hire(Guard);
        assert m.TheHuman.Gold==gold-40 && m.TheHuman.Wood==wood-15;
        run(m,99);
        assert m.recruited==0;
        m.step();
        assert m.recruited==1;
        worker.inflictDamage(90);
        m.step();
        assert m.hire(Worker);
        run(m,101);
        assert m.workers()==2;
        m.select(m.TheHuman.PlayerEntity.get(m.TheHuman.PlayerEntity.size()-1));
        m.order(25,43,m.GameMap.GroundLevel[25][43]);
        assert m.hire(Archer);
        run(m,Mission.FIRST-m.tick+138);
        assert m.wave==1 && m.stage==0;
        m.selectArmy(false);
        m.heal();
        assert m.hire(Archer);
        run(m,5);
        verifySlot(m);
        run(m,350);
        assert m.stage==3 && !m.lost;
        m.selectArmy(false);
        m.order(m.camp.x,m.camp.y,m.camp);
        run(m,1100);
        assert m.won && !m.lost;
    }

    private static void verifySlot(Mission m) throws IOException
    {
        Path dir=Files.createTempDirectory(Path.of("build"),"Проверка слота ");
        SaveGame saves=new SaveGame(dir);
        try {
            saves.save(m);
            Mission copy=saves.load();
            for(int i=0;i<400;i++)
            {
                assert Arrays.equals(SaveGame.encode(m),SaveGame.encode(copy)) : "diverged at "+i;
                m.step();
                copy.step();
            }
            saves.save(copy);
            assert saves.load().tick==copy.tick;
            byte[] data=Files.readAllBytes(saves.slot);
            data[51]^=1;
            for(byte[] bad:List.of(data,Arrays.copyOf(data,100),new byte[0]))
            {
                Files.write(saves.slot,bad);
                try { saves.load(); throw new AssertionError("Corruption accepted"); }
                catch(IOException expected) { }
            }
        } finally {
            Files.deleteIfExists(saves.slot);
            Files.deleteIfExists(dir);
        }
    }

    private static void objectives()
    {
        Mission m=new Mission();
        run(m,Mission.FIRST+500);
        assert m.stage==1 && m.wave==1;
        gather(m);
        run(m,200);
        assert m.stage==2;
        assert m.hire(Archer);
        run(m,100);
        assert m.stage==3;
        Mission defeat=new Mission();
        defeat.selectArmy(false);
        defeat.order(20,32,null);
        run(defeat,Mission.FIRST+650);
        assert defeat.lost && !defeat.won;
    }

    public static void main(String[] args) throws Exception
    {
        path();
        action();
        production();
        objectives();
        System.out.println("OK: path, effects, delivery, hiring, campaign, outcomes, save and replay");
    }
}
