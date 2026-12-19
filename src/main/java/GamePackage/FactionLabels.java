package GamePackage;

/** UI labels only: a faction name and the tag of an individual are not interchangeable. */
final class FactionLabels {
    private static final String[] FACTION_NAMES = {"Люди", "Лесные велиры", "Тагры"};
    private static final String HUMAN_TAG = "Человек";

    private FactionLabels() {}

    static String name(int faction) {
        return FACTION_NAMES[faction];
    }

    static String unitTag(GamePrototype unit, int faction) {
        if (unit == GamePrototype.Scout) {
            return "Дивные";
        }
        if (unit == GamePrototype.Trebuchet) {
            return "Осадная машина";
        }
        // Workers, guards and archers are shared prototypes; the active side supplies their people.
        if (faction == 0 && unit.Alignment == GamePrototype.Race.Human) {
            return HUMAN_TAG;
        }
        return name(faction);
    }

    static String actorTag(Mission mission, GameEntity actor) {
        if (actor.owner == mission.nature) {
            return "Местность";
        }
        int faction = mission.battle.side(actor);
        return actor.mobile() ? unitTag(actor.origin, faction) : name(faction);
    }
}
