package GamePackage;

import java.awt.Graphics2D;
import static GamePackage.Art.*;

final class HudGlyph {
    private HudGlyph() {}

    static void draw(Graphics2D graphics,String id,int x,int y,boolean enabled) {
        Graphics2D g=(Graphics2D)graphics.create();
        g.translate(x,y);
        int metal=enabled ? 0xb9d7db:0x9a8b81;
        int brass=enabled ? 0xe9aa5c:0x9a8b81;
        int blue=enabled ? 0x5ca7be:0x736866;
        switch(id) {
            case "MOVE" -> {
                arrow(g,-12,10,9,-10,metal);
                box(g,brass,-15,-9,4,5);
                box(g,brass,-9,-14,4,5);
            }
            case "ATTACK","ADVANCE" -> {
                if(id.equals("ADVANCE")) arrow(g,-13,11,11,11,blue);
                line(g,INK,7,-10,9,10,-10);
                line(g,metal,4,-10,9,10,-10);
                poly(g,metal,7,-13,14,-14,12,-7,7,-7);
                line(g,brass,3,-12,2,-3,11);
                diamond(g,brass,-11,11,3);
            }
            case "PATROL" -> {
                arrow(g,-13,-6,12,-6,metal);
                arrow(g,13,7,-12,7,brass);
            }
            case "STOP","cancel" -> {
                poly(g,INK,-14,-7,-7,-14,7,-14,14,-7,14,7,7,14,-7,14,-14,7);
                poly(g,enabled ? 0xb83735:0x74605f,-12,-6,-6,-12,6,-12,12,-6,12,6,6,12,-6,12,-12,6);
                if(id.equals("STOP")) line(g,PAPER,4,-7,0,7,0);
                else {
                    line(g,PAPER,3,-5,-5,5,5);
                    line(g,PAPER,3,-5,5,5,-5);
                }
            }
            case "HOLD","POWER" -> {
                poly(g,INK,-14,-12,14,-12,13,5,0,15,-13,5);
                poly(g,blue,-12,-10,12,-10,11,4,0,12,-11,4);
                poly(g,metal,-9,-8,0,-8,0,10,-8,3);
                diamond(g,brass,0,0,4);
            }
            case "GATHER","DIG","SEARCH","AUTO" -> {
                line(g,INK,6,-12,12,5,-10);
                line(g,brass,3,-12,12,5,-10);
                poly(g,metal,-6,-11,0,-14,9,-11,14,-4,4,-8,-1,-8);
                if(id.equals("SEARCH") || id.equals("AUTO")) diamond(g,blue,8,7,5);
                if(id.equals("AUTO")) arrow(g,-1,12,13,12,metal);
            }
            case "REPAIR" -> {
                box(g,INK,-19,5,39,16);
                for (int i=0; i<3; i++) {
                    box(g,blue,-17+i*12,7,10,5);
                    box(g,metal,-17+i*12,7,10,1);
                }
                box(g,blue,-17,14,16,5);
                box(g,blue,1,14,17,5);
                line(g,INK,2,7,6,3,13);
                line(g,INK,2,3,13,9,17);
                line(g,INK,8,-15,6,4,-13);
                line(g,brass,4,-15,6,4,-13);
                poly(g,INK,-7,-15,0,-22,17,-6,9,2);
                poly(g,metal,-4,-15,0,-19,14,-6,9,-2);
                line(g,brass,4,0,-9,6,-15);
                diamond(g,enabled ? GOLD : metal,15,2,3);
            }
            case "RETURN","CARRY","EQUIP" -> {
                poly(g,brass,-13,-8,13,-8,10,4,-9,4);
                line(g,INK,2,-10,-2,11,-2);
                oval(g,metal,-8,8,4,4);
                oval(g,metal,8,8,4,4);
                if(!id.equals("EQUIP")) arrow(g,-11,-13,11,-13,blue);
            }
            case "HEAL" -> {
                oval(g,enabled ? 0x287a68:0x5f615a,0,0,14,14);
                box(g,PAPER,-3,-9,6,18);
                box(g,PAPER,-9,-3,18,6);
            }
            case "TORCH","LAMP","surfaceLamp" -> {
                line(g,brass,5,-8,12,2,-3);
                poly(g,enabled ? 0xd36736:metal,-3,-2,-5,-10,1,-7,7,-15,11,-7,7,1);
                diamond(g,brass,3,-5,4);
            }
            case "RALLY" -> {
                line(g,metal,3,-9,-13,-9,13);
                poly(g,enabled ? 0x77bb85:metal,-7,-11,12,-9,6,-5,12,0,-7,-3);
                line(g,brass,2,-13,13,0,13);
            }
            case "LEARN" -> {
                poly(g,brass,-14,-10,-5,-12,0,-8,6,-12,14,-10,14,10,6,8,0,12,-6,8,-14,10);
                line(g,INK,2,0,-8,0,11);
                line(g,INK,1,-11,-5,-4,-4);
                line(g,INK,1,4,0,11,-1);
            }
            case "MUSTER" -> {
                poly(g,metal,-11,3,-7,-9,0,-13,7,-9,11,3,5,8,5,12,-5,12,-5,8);
                line(g,blue,3,-7,3,7,3);
                line(g,brass,2,0,-9,0,-2);
                line(g,INK,2,-5,6,5,6);
            }
            case "BACK_TO_WORK" -> {
                line(g,brass,4,-10,12,8,-9);
                poly(g,metal,-10,-8,-3,-12,6,-13,12,-8,3,-9,-3,-5);
                arrow(g,-5,2,-16,3,blue);
            }
            case "EXIT" -> {
                poly(g,blue,-13,12,-13,-6,-7,-13,3,-13,8,-6,8,12);
                arrow(g,-4,4,13,4,metal);
            }
            default -> {
                line(g,brass,5,-12,11,8,-9);
                poly(g,metal,-7,-14,5,-15,14,-6,10,0,2,-5);
                if(id.equals("SHORE")) line(g,blue,4,-12,13,12,13);
            }
        }
        g.dispose();
    }

    private static void arrow(Graphics2D g,int x,int y,int u,int v,int color) {
        double angle=Math.atan2(v-y,u-x);
        line(g,INK,6,x,y,u,v);
        line(g,color,3,x,y,u,v);
        poly(g,color,u,v,u-9*Math.cos(angle-.57),v-9*Math.sin(angle-.57),
                u-9*Math.cos(angle+.57),v-9*Math.sin(angle+.57));
    }
}
