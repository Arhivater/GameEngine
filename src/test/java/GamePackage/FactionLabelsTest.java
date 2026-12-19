package GamePackage;

import static GamePackage.GamePrototype.*;

final class FactionLabelsTest {
    private static void characterTags() {
        for (GamePrototype human : new GamePrototype[]{Worker, Guard, Archer, Captain, Priest, Warden, Sapper, Militia, Crossbow, Shield}) {
            assert FactionLabels.unitTag(human, 0).equals("Человек") : human.name;
        }
        assert FactionLabels.unitTag(Worker, 1).equals("Лесные велиры");
        assert FactionLabels.unitTag(Guard, 2).equals("Тагры");
        assert FactionLabels.unitTag(Scout, 0).equals("Дивные");
        assert FactionLabels.unitTag(Trebuchet, 0).equals("Осадная машина");
    }

    private static void cardTags() {
        var m = new Mission();
        var worker = MissionTest.find(m.TheHuman, Worker);
        var scout = MissionTest.find(m.TheHuman, Scout);
        assert FactionLabels.actorTag(m, worker).equals("Человек");
        assert FactionLabels.actorTag(m, scout).equals("Дивные");
        assert FactionLabels.actorTag(m, m.keep).equals("Люди");
        var tree = MissionTest.find(m.nature, Pine);
        assert FactionLabels.actorTag(m, tree).equals("Местность");

        var mirror = Trials.start(0, 0);
        var enemy = MissionTest.find(mirror.enemy, Worker);
        assert FactionLabels.actorTag(mirror, enemy).equals("Человек");
        mirror.rival = 2;
        assert FactionLabels.actorTag(mirror, enemy).equals("Тагры");
        assert FactionLabels.name(0).equals("Люди");
    }

    public static void main(String[] args) {
        characterTags();
        cardTags();
        System.out.println("OK • human actor tags, shared templates and unchanged faction names");
    }
}
