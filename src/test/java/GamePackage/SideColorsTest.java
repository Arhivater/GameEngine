package GamePackage;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.util.Arrays;

import static GamePackage.GamePrototype.*;

class SideColorsTest {
    private static int[] hall(Mission mission, double heading, SideColors colors) {
        var image = new BufferedImage(440,440,BufferedImage.TYPE_INT_ARGB);
        var g = Art.brush(image);
        g.translate(220,310);
        TownHall.draw(g,mission.keep,heading,-1,12,colors);
        g.dispose();
        return image.getRGB(0,0,440,440,null,0,440);
    }

    private static void match(Mission m) throws Exception {
        m.playerLivery = TeamLivery.RED;
        final var baseline = SaveGame.encode(m);
        for (var mode : SideColors.values()) {
            assert TeamLivery.forOwner(m,m.TheHuman)==TeamLivery.RED;
            assert TeamLivery.forOwner(m,m.enemy)==TeamLivery.BLUE;
            assert SideColors.side(m,m.nature)==SideColors.Side.NEUTRAL;
            assert mode.inWorld(m,m.nature)==TeamLivery.NEUTRAL;
        }
        assert SideColors.PLAYERS.onMap(m,m.TheHuman)==TeamLivery.RED.swatch();
        assert SideColors.PLAYERS.onMap(m,m.enemy)==TeamLivery.BLUE.swatch();
        assert SideColors.WORLD.onMap(m,m.TheHuman)==SideColors.MINIMAP.onMap(m,m.TheHuman);
        assert SideColors.WORLD.onMap(m,m.enemy)==SideColors.MINIMAP.onMap(m,m.enemy);
        assert SideColors.WORLD.inWorld(m,m.enemy)==TeamLivery.RED;
        assert SideColors.WORLD.inWorld(m,m.TheHuman)==TeamLivery.BLUE;
        int tier = m.keep.capturedTier;
        m.keep.capturedTier = 1;
        for (double heading=0;heading<16;heading+=.5) {
            var chosen=hall(m,heading,SideColors.PLAYERS);
            assert Arrays.equals(chosen,hall(m,heading,SideColors.MINIMAP));
            assert !Arrays.equals(chosen,hall(m,heading,SideColors.WORLD));
            m.keep.owner=m.enemy;
            assert Arrays.equals(chosen,hall(m,heading,SideColors.WORLD));
            assert !Arrays.equals(chosen,hall(m,heading,SideColors.PLAYERS));
            m.keep.owner=m.nature;
            var neutral=hall(m,heading,SideColors.WORLD);
            assert !Arrays.equals(chosen,neutral);
            assert Arrays.equals(neutral,hall(m,heading,SideColors.PLAYERS));
            m.keep.owner=m.TheHuman;
            assert Arrays.equals(chosen,hall(m,heading,SideColors.PLAYERS));
        }
        m.keep.capturedTier=tier;
        assert Arrays.equals(baseline,SaveGame.encode(m)) : "display mode changed the mission";
        assert MissionTest.resume(m).playerLivery==TeamLivery.RED;
        assert m.restart().playerLivery==TeamLivery.RED;
    }

    private static void visibility() {
        var m=new Mission();
        for (int layer=0;layer<=1;layer++) {
            m.world.switchTo(layer);
            var map=m.map();
            int x=layer==0 ? 59:40,y=layer==0 ? 61:38;
            var site=m.spawn(Lamp,map,m.nature,x,y,0);
            m.world.survey();
            assert !Hud.mapMarker(m,site) : "undiscovered neutral";
            var scout=m.spawn(Guard,map,m.TheHuman,x-1,y,0);
            m.world.survey();
            assert Hud.mapMarker(m,site) : "visible neutral missing";
            scout.inflictDamage(1000);
            m.world.survey();
            assert !Hud.mapMarker(m,site) : "remembered terrain leaked a live marker";
            site.owner=m.enemy;
            assert (map.silhouettes[map.index(x,y)]&Map.SEEN_NEUTRAL)!=0 : "last observed owner was not retained";
            assert !Hud.mapMarker(m,site) : "hidden ownership change leaked";
        }
    }

    public static void main(String[] args) throws Exception {
        match(new Mission());
        match(Skirmish.start(112,1627,0,0));
        visibility();
        var directory=Files.createTempDirectory("side-colors");
        var saves=new SaveGame(directory);
        var settings=directory.resolve("side-colors.dat");
        try {
            var controls=new Controls(saves);
            var action=controls.actions.get("sideColors");
            assert action.key()==(Controls.ALT|java.awt.event.KeyEvent.VK_A);
            assert controls.conflict(action,action.key())==null;
            assert SideColors.read(saves)==SideColors.PLAYERS;
            var mode=SideColors.PLAYERS;
            for (int i=0;i<3;i++) {
                mode=mode.next();
                mode.write(saves);
                assert SideColors.read(new SaveGame(directory))==mode;
            }
            assert mode==SideColors.PLAYERS;
            Files.write(settings,new byte[]{2,1});
            assert SideColors.read(saves)==SideColors.PLAYERS;
        } finally {
            Files.deleteIfExists(settings);
            Files.deleteIfExists(directory);
        }
        System.out.println("OK side colors: slot, local modes, 16+16 hall angles, neutral and underground fog");
    }
}
