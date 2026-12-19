package GamePackage;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Pixel detail stamps used by the approved T1 Guard. */
final class FootmanParts {
    static final int INK = 1445664;
    static final int SHADE = 2629689;
    static final int DARK = 3552332;
    static final int GREY = 5527410;
    static final int STEEL = 8489633;
    static final int LIGHT = 12175062;
    static final int WHITE = 16184801;
    static final int UMBER = 3678506;
    static final int BROWN = 6701359;
    static final int OCHRE = 9986875;
    static final int GOLD = 15837239;
    static final int SUN = 16771216;
    static final int NAVY = 1580347;
    static final int BLUE = 1718379;
    static final int AZURE = 2317482;
    static final int SKY = 5280975;
    private static final String CODES = "#123456ubogwpqk";
    private static final int[] COLORS = new int[]{
        1445664, 2629689, 3552332, 5527410, 8489633, 12175062, 16184801, 3678506, 6701359, 9986875, 15837239, 16771216, 13330769, 15965024, 16764548
    };
    static final BufferedImage FACE = pixels(
        "....######....",
        "..##booobb#...",
        ".#bboobubbu##.",
        ".#bobbuububu#.",
        ".#buqkqqpbu#..",
        ".#ubpqqpbpuu#.",
        ".#ppuqqupupp#.",
        ".#qpuqpuqppu#.",
        "..#pqqpqppu#..",
        "..#bqkqppub#..",
        "..#ubuububu#..",
        "...#bpqubu#...",
        "....#ubuu#....",
        ".....####....."
    );
    static final BufferedImage TURN = pixels(
        "....#######...",
        "..##boobubb#..",
        ".#obogobubub#.",
        ".#bbooubbubu#.",
        "..#qqkqpubbu#.",
        ".#qbpqppbbu#..",
        ".#qpuqpupbbb#.",
        "..#puqpupbbb#.",
        ".#qkqqppbuu#..",
        ".#ppqqpubbu#..",
        "..#uuububu#...",
        "..#pqpubu#....",
        "...#ubbu#.....",
        "....####......"
    );
    static final BufferedImage SIDE = pixels(
        "....######....",
        "..##boobbb#...",
        ".#bogobubbbu#.",
        ".#boubbuubuu#.",
        "..#qqkqbbubu#.",
        ".#qqbupuubu#..",
        ".#qqpupbpqu#..",
        "..##ppubppu#..",
        ".#kqqpbuub#...",
        ".#pqppubuu#...",
        "..##pubu##....",
        "..#ppbu#......",
        "..#ubu#.......",
        "...###........"
    );
    static final BufferedImage HAIR = pixels(
        "....######....",
        "..##boobbb##..",
        ".#bbobbububb#.",
        ".#oobbububub#.",
        ".#bbuubbuubu#.",
        ".#ububububuu#.",
        ".#pubuuubuup#.",
        ".#pbuubuubub#.",
        "..#ubububuu#..",
        "...#uuuuub#...",
        "...#u#uu###...",
        "......##......"
    );
    static final BufferedImage HELMET = pixels(
        "........###........",
        "......##542##......",
        ".....#4654321#.....",
        "....#465543321#....",
        "....#554333221#....",
        "...#34222111112#...",
        "..#5433333332221#..",
        "##655544433332211##",
        "#33111111111111111#",
        ".##.............##."
    );
    static final BufferedImage HELMET_SIDE = pixels(
        ".........###.......",
        ".......##442##.....",
        "......#4654321#....",
        ".....#465433221#...",
        ".....#543332221#...",
        "....#43222111121#..",
        "...#5443333333221#.",
        ".##65555443333221##",
        "#33211111111111111#",
        "###...........####."
    );
    static final BufferedImage GLOVE = pixels("..#####.", ".#oobbbu#", "#bobbuub#", "#bubbuu#", "#obubuu#", ".#buuu#.", "..####..");

    private static BufferedImage pixels(String... var0) {
        int var1 = 0;

        for (String var5 : var0) {
            var1 = Math.max(var1, var5.length());
        }

        BufferedImage var7 = new BufferedImage(var1, var0.length, 2);

        for (int var8 = 0; var8 < var0.length; var8++) {
            String var9 = var0[var8];

            for (int var10 = 0; var10 < var9.length(); var10++) {
                char var6 = var9.charAt(var10);
                if (var6 != '.') {
                    var7.setRGB(var10, var8, 0xFF000000 | COLORS["#123456ubogwpqk".indexOf(var6)]);
                }
            }
        }

        return var7;
    }

    static void stamp(Graphics2D var0, BufferedImage var1, double var2, double var4, boolean var6) {
        int var7 = var1.getWidth();
        int var8 = (int)Math.round(var2 - (double)var7 * 0.5);
        var0.drawImage(var1, var6 ? var8 + var7 : var8, (int)Math.round(var4), var6 ? -var7 : var7, var1.getHeight(), null);
    }
}
