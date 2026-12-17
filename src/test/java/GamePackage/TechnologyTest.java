package GamePackage;

import java.nio.file.Files;
import java.nio.file.Path;
import static GamePackage.GamePrototype.Keep;
import static GamePackage.GamePrototype.Worker;
import static GamePackage.Mission.Command.SEARCH;
import static GamePackage.Technology.Tech.PROSPECTING;

class TechnologyTest {
    public static void main(String[] args) throws Exception {
        Mission a = Trials.start(0, 2);
        int cost = a.technology.goldCost(PROSPECTING);
        a.TheHuman.Gold = cost - 1;
        assert !a.technology.start(a.TheHuman, a.keep, PROSPECTING);
        assert a.TheHuman.Gold == cost - 1;
        a.TheHuman.Gold = cost;
        assert !a.technology.start(a.TheHuman, a.camp, PROSPECTING);
        var worker = a.TheHuman.PlayerEntity.stream().filter(e -> e.origin == Worker).findFirst().orElseThrow();
        assert !a.technology.start(a.TheHuman, worker, PROSPECTING);
        assert a.technology.start(a.TheHuman, a.keep, PROSPECTING);
        assert a.TheHuman.Gold == 0;
        assert !a.technology.start(a.TheHuman, a.keep, PROSPECTING);
        a.enemy.Gold = cost;
        int half = PROSPECTING.duration / 2;
        MissionTest.run(a, half);
        assert a.technology.remaining(a.TheHuman, PROSPECTING) == PROSPECTING.duration - half;
        assert !a.technology.allows(a.TheHuman, SEARCH);
        assert a.technology.start(a.enemy, a.camp, PROSPECTING);
        assert a.enemy.Gold == 0;
        a = SaveGame.decode(SaveGame.encode(a));
        assert a.technology.remaining(a.TheHuman, PROSPECTING) == PROSPECTING.duration - half;
        assert a.technology.remaining(a.enemy, PROSPECTING) == PROSPECTING.duration;
        MissionTest.run(a, PROSPECTING.duration - half);
        assert a.technology.allows(a.TheHuman, SEARCH);
        assert !a.technology.allows(a.enemy, SEARCH);
        a = SaveGame.decode(SaveGame.encode(a));
        assert a.technology.allows(a.TheHuman, SEARCH);
        assert !a.technology.start(a.TheHuman, a.keep, PROSPECTING);
        MissionTest.run(a, half);
        assert a.technology.allows(a.enemy, SEARCH);

        Mission b = Trials.start(0, 2);
        GameEntity spare = b.spawn(Keep, b.GameMap, b.TheHuman, 5, 5, 0);
        spare.building = 1;
        assert !b.technology.start(b.TheHuman, spare, PROSPECTING);
        spare.building = 0;
        assert b.technology.start(b.TheHuman, spare, PROSPECTING);
        spare.inflictDamage(spare.HitPoints);
        MissionTest.run(b, 1);
        assert b.technology.remaining(b.TheHuman, PROSPECTING) == 0;
        assert !b.technology.allows(b.TheHuman, SEARCH);

        if (args.length == 2) {
            Mission v6Locked = SaveGame.decode(Files.readAllBytes(Path.of(args[0])));
            Mission v6Learned = SaveGame.decode(Files.readAllBytes(Path.of(args[1])));
            assert !v6Locked.technology.allows(v6Locked.TheHuman, SEARCH);
            assert v6Learned.technology.allows(v6Learned.TheHuman, SEARCH);
            assert !v6Learned.technology.allows(v6Learned.enemy, SEARCH);
            Path dir = Files.createTempDirectory("tesil-v6-load");
            try {
                SaveGame saves = new SaveGame(dir);
                Files.copy(Path.of(args[1]), saves.v6);
                Mission migrated = saves.load();
                saves.save(migrated);
                assert Files.mismatch(Path.of(args[1]), saves.v6) == -1;
                assert Files.isRegularFile(saves.slot);
                Mission reloaded = saves.load();
                assert reloaded.technology.allows(reloaded.TheHuman, SEARCH);
            } finally {
                Files.deleteIfExists(dir.resolve("crossing-v10.sav"));
                Files.deleteIfExists(dir.resolve("crossing-v6.sav"));
                Files.delete(dir);
            }
            System.out.println("OK • v6 unlearned and learned saves, v10 migration without overwriting v6");
        }
        System.out.println("OK • prospecting payment, eligibility, independent sides, timing, cancellation and save/load");
    }
}
