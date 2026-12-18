package GamePackage;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import static GamePackage.GamePrototype.*;
import static GamePackage.GameEntity.Motion.*;

public final class GaitTest {
    public static void main(String[] args) throws Exception {
        contact();
        kneeProjection();
        guardPoses();
        idlePoses();
        check(new Mission());
        check(Skirmish.start(128,1627,0,2));
        System.out.println("Gait OK: planted feet on flats and slopes; all directions, interpolated travel, idle variety, and save/load");
    }

    private static void contact() {
        for(int heading = 0; heading < 16; heading += 2)
            for(int grade : new int[]{-24,0,24})
                for(double shift : new double[]{0,.5}) {
                    double distance = Gait.distance(heading);
                    double a = heading * Math.PI / 8;
                    double dx = Math.cos(a),dy = Game.PITCH * (Math.sin(a)-grade/distance);
                    double previousPhase = 0,lastX = 0,lastY = 0;
                    boolean wasPlanted = false;
                    for(int i = 0; i <= 192; i++) {
                        double u = i/192.;
                        double phase=u+.25+shift;
                        var foot=Gait.foot(phase,distance,6);
                        double x=(distance*u+foot.along())*dx,y=(distance*u+foot.along())*dy-foot.lift();
                        if(foot.planted()) {
                            assert foot.lift()==0;
                            if(wasPlanted && Math.floor(previousPhase)==Math.floor(phase))
                                assert Math.hypot(x-lastX,y-lastY)<.00001 : "stance slides";
                        } else assert foot.lift()>=0 && foot.lift()<=6;
                        previousPhase=phase;
                        wasPlanted=foot.planted();
                        lastX=x;
                        lastY=y;
                        var raster=Gait.foot(Gait.phase(Gait.frame(u))+shift,distance,6);
                        if(foot.planted() && raster.planted()) assert Math.abs(raster.along()-foot.along())<1.0;
                    }
                }
    }

    private static void kneeProjection() {
        var front = Gait.knee(0,-20,0,-4,0,0);
        var quarter = Gait.knee(0,-20,0,-4,.35,0);
        var right = Gait.knee(0,-20,0,-4,1,0);
        var left = Gait.knee(0,-20,0,-4,-1,0);
        assert front.x()==0 : "front knee bends sideways";
        assert quarter.x()>0 && quarter.x()<right.x() : "quarter knee should be foreshortened";
        assert left.x()==-right.x() : "knee projection is not symmetric";
    }

    private static int hash(BufferedImage image) {
        return Arrays.hashCode(image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth()));
    }

    private static void guardPoses() {
        var art=new Sprites();
        for(int direction=0;direction<Animation.DIRECTIONS;direction++) {
            Set<Integer> steps=new HashSet<>(), strikes=new HashSet<>();
            for(int frame=0;frame<Animation.POSES;frame++) {
                steps.add(hash(art.sprite(Guard,direction,WALK,frame)));
                strikes.add(hash(art.sprite(Guard,direction,ATTACK,frame)));
            }
            assert steps.size()==Animation.POSES : "Guard repeats walking poses at " + direction;
            assert strikes.size()==Animation.POSES : "Guard repeats attack poses at " + direction;
        }
    }

    private static void idlePoses() {
        Mission mission = new Mission();
        for(GamePrototype type : Types) {
            if(type.ticksToMove<=0) continue;
            Player owner = type.Alignment==Race.Tagr ? mission.enemy:mission.TheHuman;
            GameEntity unit = new GameEntity(type,mission.GameMap,owner,8,8,0,true);
            unit.id=42;
            for(int direction=0;direction<Animation.DIRECTIONS;direction++) {
                var art=new Sprites();
                unit.shownFacing=direction;
                unit.start(IDLE,0);
                unit.quietSince=-1;
                Set<Integer> images=new HashSet<>();
                for(int phase=0;phase<Animation.POSES;phase++) {
                    mission.tick=phase*(type.air ? 4:5);
                    images.add(hash(art.sprite(unit,0,(Camera)null)));
                }
                assert images.size()==Animation.POSES : type.name+" repeats idle at "+direction;
                if(type.air) {
                    mission.tick=0;
                    int hover=hash(art.sprite(unit,0,(Camera)null));
                    unit.start(WALK,Animation.POSES);
                    unit.walkFrame=Math.floorMod(unit.id,Animation.POSES);
                    assert hash(art.sprite(unit,0,(Camera)null))!=hover : "flight is identical to hovering";
                }
            }
        }
        assert IdleAct.envelope(0)==0 && IdleAct.envelope(IdleAct.STEPS-1)==0;
    }

    private static void check(Mission m) throws Exception {
        var actor=MissionTest.find(m.TheHuman,Worker);
        Sprites art=new Sprites();
        for(GamePrototype type:new GamePrototype[]{Worker,Guard,Archer,Scout,Grunt,Warden,Rider,Flyer})
            for(int d=0;d<16;d++) {
                Set<Integer> images=new HashSet<>();
                for(int phase=0;phase<Animation.POSES;phase++) images.add(hash(art.sprite(type,d,WALK,phase)));
                assert images.size()>=4:type.name+" static gait "+d;
            }

        m.tick=0;
        actor.stop();
        actor.start(IDLE,0);
        actor.quietSince=0;
        Set<Integer> variants=new HashSet<>(),idle=new HashSet<>();
        for(int t=0;t<100*Mission.SECOND;t++) {
            var pose=IdleAct.pose(actor,t);
            if(t<12*Mission.SECOND) assert pose.gesture()==0;
            if(pose.gesture()!=0) variants.add(pose.gesture());
            if(pose.gesture()==0) idle.add(pose.breath());
        }
        assert idle.size()==16 && variants.size()==2;
        for(var unit:m.TheHuman.PlayerEntity) if(unit.mobile()) {
            unit.quietSince=0;
            unit.order=null;
            unit.start(IDLE,0);
        }
        Set<Integer> naturalStarts=new HashSet<>();
        for(var unit:m.TheHuman.PlayerEntity) if(unit.mobile()) {
            int t=0;
            while(IdleAct.pose(unit,t).gesture()==0) t++;
            naturalStarts.add(t);
        }
        assert naturalStarts.size()>=2;
        Set<Integer> idleFrames=new HashSet<>();
        for(int t=0;t<100*Mission.SECOND;t+=4) {
            m.tick=t;
            if(IdleAct.pose(actor,t).gesture()!=0) idleFrames.add(hash(art.sprite(actor)));
        }
        assert idleFrames.size()>=10;

        actor.quietSince=0;
        actor.workTime=1;
        assert IdleAct.pose(actor,25*Mission.SECOND).gesture()==0;
        actor.workTime=0;
        actor.hurtUntil=m.tick+50;
        assert IdleAct.pose(actor,m.tick).gesture()==0;
        actor.hurtUntil=0;
        actor.start(ATTACK,20);
        assert actor.quietSince==-1 && IdleAct.pose(actor,m.tick).gesture()==0;
        actor.start(IDLE,0);

        int dir=0;
        while(dir<8 && !m.GameMap.canStep(actor,actor.x,actor.y,dir)) dir++;
        assert dir<8;
        int fromX=actor.x*60+30,fromY=actor.y*60+30;
        actor.step(dir);
        Camera still=new Camera(m),between=new Camera(m,.5);
        assert still.unitX(actor)==fromX && still.unitY(actor)==fromY;
        assert between.unitX(actor)!=fromX || between.unitY(actor)!=fromY;
        assert IdleAct.pose(actor,m.tick).gesture()==0;
        int worldFacing=GameEntity.direction(Map.dx[dir],Map.dy[dir]);
        for(int turn=0;turn<Camera.STEPS;turn++) {
            m.cameraTurn=turn;
            Camera rotated=new Camera(m,.5);
            assert rotated.unitFacing(actor)==((worldFacing+turn)&15);
            assert rotated.unitX(actor)==between.unitX(actor) && rotated.unitY(actor)==between.unitY(actor);
        }
        m.tick=0;
        Mission loaded=SaveGame.decode(SaveGame.encode(m));
        GameEntity same=loaded.TheHuman.PlayerEntity.stream().filter(e->e.id==actor.id).findFirst().orElseThrow();
        assert same.motion==WALK && same.duration==actor.duration && same.cadre==actor.cadre;
        assert Gait.frame(Gait.progress(same,.5))==Gait.frame(Gait.progress(actor,.5));
        assert same.quietSince==-1;
    }
}
