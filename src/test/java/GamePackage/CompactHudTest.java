package GamePackage;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import static GamePackage.GamePrototype.*;

class CompactHudTest {
    private static void layout(int width,int height) {
        double scale=Math.min(width/(double)Game.WIDTH,height/(double)Game.HEIGHT);
        Rectangle minimap=scaled(Hud.mini,scale);
        Rectangle[] commands=new Rectangle[12];
        for(int i=0;i<commands.length;i++)
        {
            commands[i]=scaled(Hud.commandCell(i),scale);
            Rectangle r=commands[i];
            assert r.width>=46 && r.height>=46;
            assert r.y>=(int)(Game.BOTTOM*scale) && r.y+r.height<=height;
            assert r.x+r.width<minimap.x;
            for(int j=0;j<i;j++) assert !r.intersects(commands[j]);
        }
        Rectangle[] cards=new Rectangle[26];
        for(int i=0;i<cards.length;i++)
        {
            cards[i]=scaled(Hud.cardCell(i),scale);
            Rectangle r=cards[i];
            assert r.width>=38 && r.height>=40 && r.y+r.height<=height;
            assert r.x+r.width<commands[0].x;
            for(int j=0;j<i;j++) assert !r.intersects(cards[j]);
        }
    }

    private static Rectangle scaled(Rectangle r,double scale) {
        int x=(int)Math.round(r.x*scale),y=(int)Math.round(r.y*scale);
        return new Rectangle(x,y,(int)Math.round((r.x+r.width)*scale)-x,
                (int)Math.round((r.y+r.height)*scale)-y);
    }

    private static void symbols() {
        var unique=new HashSet<Integer>();
        for(String id:new String[]{"MOVE","STOP","ATTACK","PATROL","HOLD","GATHER","HEAL","RALLY","LEARN","EQUIP"})
        {
            var image=new BufferedImage(66,66,BufferedImage.TYPE_INT_ARGB);
            var g=image.createGraphics();
            HudGlyph.draw(g,id,33,30,true);
            g.dispose();
            var rgba=image.getRGB(0,0,66,66,null,0,66);
            assert Arrays.stream(rgba).filter(p -> p!=0).count()>70;
            assert unique.add(Arrays.hashCode(rgba)) : id;
        }
    }

    private static void group(Mission m) {
        var worker=m.TheHuman.PlayerEntity.stream().filter(GameEntity::worker).findFirst().orElseThrow();
        m.select(worker);
        for(int i=0;i<6;i++)
        {
            var tile=m.freeSpace(worker.x+i,worker.y+2,null,false);
            m.selected.add(m.spawn(i<4 ? Guard:Archer,m.GameMap,m.TheHuman,tile[0],tile[1],0));
        }
        var archer=m.selected.stream().filter(e -> e.origin==Archer).findFirst().orElseThrow();
        var guard=m.selected.stream().filter(e -> e.origin==Guard).findFirst().orElseThrow();
        m.groups.put(1,new ArrayList<>(m.selected));
        m.cycleType();
        assert m.selected.size()==7 && m.active().origin==Archer;
        m.cycleType(true);
        assert m.selected.size()==7 && m.active()==worker;
        m.issue(Mission.Command.MOVE,worker.x,worker.y+12,null,false);
        assert m.selected.stream().allMatch(e -> e.order!=null && e.order.command()==Mission.Command.MOVE);
        m.leader=archer;
        m.remove(archer);
        assert m.selected.size()==6 && m.active().origin==Archer;
        m.focusType(m.active(),true);
        assert m.selected.size()==5 && m.active()!=null;
        m.focusType(guard,false);
        assert m.selected.size()==4 && m.selected.stream().allMatch(e -> e.origin==Guard);
        assert m.groups.get(1).size()==7;
    }

    public static void main(String[] args) {
        layout(1366,768);
        layout(1920,1080);
        symbols();
        group(Trials.start(0,2));
        group(Skirmish.start(128,1627,0,2));
        System.out.println("OK • compact HUD geometry at 1366 and 1920, original glyphs, ordered subgroups and selection on two maps");
    }
}
