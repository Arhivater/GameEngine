package GamePackage;

/** The painted heraldic accents identify the owner, not the faction or material. */
enum TeamLivery {
    BLUE, RED, NEUTRAL;

    static TeamLivery forOwner(Mission mission, Player owner) {
        if (owner==mission.TheHuman) return BLUE;
        if (owner==mission.enemy) return RED;
        return NEUTRAL;
    }

    /** Re-map only opted-in blue paint and fabric swatches; keep their shading. */
    int paint(int rgb) {
        if (this==BLUE) return rgb;
        int r=rgb>>16&255, g=rgb>>8&255, b=rgb&255;
        if (this==RED) return b<<16 | ((3*r+g)/4)<<8 | ((7*r+g)/8);
        int grey=(3*r+6*g+b)/10;
        return grey<<16 | grey<<8 | grey;
    }
}
