package GamePackage;

/** Architectural plan in the hall's existing local coordinates; not pathfinding geometry. */
final class HallRooms {
    record Room(String name, int minU, int minV, int maxU, int maxV) {
        int u() { return (minU+maxU)/2; }
        int v() { return (minV+maxV)/2; }
        int halfU() { return (maxU-minU)/2; }
        int halfV() { return (maxV-minV)/2; }
    }

    // Projection.next() walks FRONT -> EAST -> REAR -> WEST, never the reverse.
    enum Facade {
        FRONT(0,1), EAST(1,0), REAR(0,-1), WEST(-1,0);
        final int du, dv;
        Facade(int du,int dv) { this.du=du; this.dv=dv; }
        static Facade at(int index) { return values()[index % 4]; }
    }

    static int[] windows(Room room, Facade wall) {
        if (room==HALL && wall==Facade.REAR) return new int[]{-16};
        if (room==COUNCIL && (wall==Facade.REAR || wall==Facade.EAST)) return new int[]{0};
        if (room==PANTRY && wall==Facade.EAST) return new int[]{0};
        return new int[0];
    }

    static final int PALISADE=104, GATE_HALF=34;
    static final Room HALL=new Room("Длинная часть общего зала",-35,-56,31,28);
    static final Room COUNCIL=new Room("Открытая ниша совета",25,-66,72,-31);
    static final Room VESTIBULE=new Room("Сени",-23,28,23,46);
    static final Room TOOL_BAY=new Room("Каморка инструментов",-56,23,-22,43);
    static final int TOOL_THRESHOLD=31;
    static final Room TOOL_STEPS=new Room("Ступени каморки",TOOL_BAY.u()-11,TOOL_BAY.maxV(),
            TOOL_BAY.u()+11,TOOL_BAY.maxV()+12);
    static final Room PANTRY=new Room("Кладовая",29,-25,85,35);
    static final Room STAIRS=new Room("Лестница в звонницу",-64,-55,-32,-23);
    static final Room WORK=new Room("Рабочий навес",-97,-20,-54,24);
    static final Room RECEIVING=new Room("Настил разгрузки",48,41,98,91);
    static final Room WATER=new Room("Водосборный угол",49,-98,97,-68);
    static final Room GRAIN=new Room("Крытый запас дров и зерна",-92,-101,-6,-64);
    static final int GRAIN_SILL=35;
    static final Room GRAIN_APRON=new Room("Пандус заднего склада",GRAIN.maxU(),GRAIN.v()-13,
            GRAIN.maxU()+13,GRAIN.v()+13);
    static final Room TIMBER=new Room("Площадка для леса",-98,56,-61,94);
    static final Room TURN=new Room("Разворот телеги",-60,65,58,102);

    static final Room PREP=new Room("Площадка подготовки леса",-98,-55,-70,-27);

    private HallRooms() {}
}
