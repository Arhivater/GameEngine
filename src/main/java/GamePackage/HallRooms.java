package GamePackage;

/** Architectural plan in the hall's existing local coordinates; not pathfinding geometry. */
final class HallRooms {
    record Room(String name, int minU, int minV, int maxU, int maxV) {
        int u() { return (minU+maxU)/2; }
        int v() { return (minV+maxV)/2; }
        int halfU() { return (maxU-minU)/2; }
        int halfV() { return (maxV-minV)/2; }
    }

    static final Room HALL=new Room("Общий зал",-41,-46,41,28);
    static final Room VESTIBULE=new Room("Сени",-23,28,23,46);
    static final Room PANTRY=new Room("Кладовая",40,-20,68,36);
    static final Room STAIRS=new Room("Лестница в звонницу",-64,-55,-32,-23);
    static final Room WORK=new Room("Рабочий навес",-98,-18,-54,18);
    static final Room RECEIVING=new Room("Разгрузка",37,44,82,66);
    static final Room WATER=new Room("Водосборный угол",36,-71,80,-46);

    private HallRooms() {}
}
