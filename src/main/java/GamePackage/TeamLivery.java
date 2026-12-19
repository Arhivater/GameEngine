package GamePackage;

import java.util.List;

/** Painted accents identify the owner, not the faction or material. */
enum TeamLivery {
    BLUE(0,"Синий"), RED(1,"Красный"), GREEN(2,"Зелёный"),
    VIOLET(3,"Фиолетовый"), GOLD(4,"Золотой"), TEAL(5,"Бирюзовый"),
    NEUTRAL(-1,"Серый");

    static final List<TeamLivery> CHOICES=List.of(BLUE,RED,GREEN,VIOLET,GOLD,TEAL);
    final int saveId;
    final String label;

    TeamLivery(int saveId,String label) {
        this.saveId=saveId;
        this.label=label;
    }

    static TeamLivery fromSave(int id) {
        return CHOICES.stream().filter(color -> color.saveId==id).findFirst().orElseThrow(IllegalArgumentException::new);
    }

    static TeamLivery forOwner(Mission mission, Player owner) {
        if (owner==mission.TheHuman) return mission.playerLivery;
        if (owner==mission.enemy) return opponentOf(mission.playerLivery);
        return NEUTRAL;
    }

    static TeamLivery opponentOf(TeamLivery player) {
        return player==RED ? BLUE:RED;
    }

    /** Re-map only opted-in paint and fabric swatches; keep their shading. */
    int paint(int rgb) {
        int r=rgb>>16&255, g=rgb>>8&255, b=rgb&255;
        int low=(3*r+g)/4, grey=(3*r+6*g+b)/10;
        return switch (this) {
            case BLUE -> rgb;
            case RED -> rgb(b,low,(7*r+g)/8);
            case GREEN -> rgb(low,b,(g+r)/2);
            case VIOLET -> rgb((r+6*b)/7,low,b);
            case GOLD -> rgb(b,(3*b+g)/4,r);
            case TEAL -> rgb(r,b,(g+b)/2);
            case NEUTRAL -> rgb(grey,grey,grey);
        };
    }

    private static int rgb(int r,int g,int b) { return r<<16|g<<8|b; }
    int swatch() { return paint(0x567fc7); }
}
