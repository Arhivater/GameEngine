package GamePackage;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import javax.imageio.ImageIO;

import static GamePackage.WorkerPose.*;

final class WorkerModelTest {
    private static void length(Point a,Point b,double expected) {
        assert Math.abs(a.sub(b).length()-expected)<1e-8 : a+" "+b+" "+expected;
    }

    private static void rig(WorkerPose p) {
        length(p.waist,p.chest,14.55);
        for(Leg l:new Leg[]{p.leftLeg,p.rightLeg}) {
            length(l.hip(),l.knee(),THIGH);
            length(l.knee(),l.ankle(),SHIN);
        }
        for(Arm a:new Arm[]{p.left,p.right}) {
            length(a.shoulder(),a.elbow(),UPPER);
            length(a.elbow(),a.hand(),FORE);
        }
        assert Math.abs(p.across.dot(p.forward))<1e-8;
        assert Math.abs(p.across.dot(p.spine))<1e-8;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth());
    }

    private static void closedEdge(BufferedImage image) {
        int opaque=0;
        int w=image.getWidth(), h=image.getHeight();
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            if((image.getRGB(x,y)>>>24)==0) continue;
            assert x>=2 && x<w-2 && y>=2 && y<h-2 : x+" "+y;
            opaque++;
        }
        assert opaque>450 : opaque;
    }

    static Prop item(Action a) {
        return switch(a) {
            case CHOP -> Prop.AXE;
            case MINE, DIG, SEARCH -> Prop.PICK;
            case BUILD, REPAIR, RESTORE, SHORE -> Prop.HAMMER;
            case CARRY, UNLOAD -> Prop.WOOD;
            case CART -> Prop.CART;
            case LAMP -> Prop.LANTERN;
            case TORCH -> Prop.TORCH;
            case LOAD, INSTALL -> Prop.CRYSTAL;
            case ATTACK, HOLD -> Prop.SPEAR;
            default -> Prop.NONE;
        };
    }

    private static void feet() {
        for(double dist:new double[]{60,60*Math.sqrt(2)}) {
            for(int side:new int[]{0,1}) {
                Double initial=null;
                for(int s=0;s<48;s++) {
                    double t=s/48.;
                    var p=new WorkerPose(Action.WALK,t,dist,false);
                    Leg leg=side==0 ? p.leftLeg:p.rightLeg;
                    if(!leg.planted()) continue;
                    double contact=leg.ankle().forward()*WORLD_PIXELS+dist*t;
                    if(initial==null) initial=contact;
                    assert Math.abs(contact-initial)<1e-7 : dist+" "+t+" "+contact+" "+initial;
                }
            }
        }
        var rest=new WorkerPose(Action.IDLE,0,0,false);
        for(int i=1;i<16;i++) {
            var next=new WorkerPose(Action.IDLE,i/16.,0,false);
            assert rest.leftLeg.ankle().equals(next.leftLeg.ankle());
            assert rest.rightLeg.ankle().equals(next.rightLeg.ankle());
        }
    }

    private static void colors() {
        for (int angle = 0; angle < 16; angle++) {
            int exposed = 0;
            for (double phase : new double[]{0, .31, .50, .72}) {
                var pose = new WorkerPose(Action.REPAIR, phase, 0, false);
                var body = WorkerArt.render(pose, angle, WorkerArt.Layer.BODY, Prop.NONE, TeamLivery.BLUE, 0, 0, false);
                var uncolored = WorkerArt.render(pose, angle, WorkerArt.Layer.BODY, Prop.NONE, TeamLivery.RED, 0, 0, false);
                assert Arrays.equals(pixels(body), pixels(uncolored));
                var before = pixels(WorkerArt.render(pose, angle, WorkerArt.Layer.EQUIPPED, Prop.HAMMER, TeamLivery.BLUE, 0, 0, false));
                var after = pixels(WorkerArt.render(pose, angle, WorkerArt.Layer.EQUIPPED, Prop.HAMMER, TeamLivery.RED, 0, 0, false));
                int changed = 0;
                for (int i = 0; i < before.length; i++) {
                    if (before[i] != after[i]) {
                        assert (before[i] >>> 24) == (after[i] >>> 24) && (before[i] & 255) > (before[i] >> 16 & 255);
                        changed++;
                    }
                }
                // The raised arm can occlude the workwear at the top of the swing.
                assert changed > 0 : angle + " " + phase;
                exposed = Math.max(exposed, changed);
            }
            assert exposed > 30 : angle + " " + exposed;
        }
    }

    private static void facePresets() {
        var styles=new HashSet<Integer>();
        for(int i=0;i<13;i++) {
            // Keep the material tone fixed while cycling the established beard styles.
            int preset=(i*40)%65;
            assert preset%13==i && preset%5==0;
            var portrait=WorkerArt.portrait(preset,0,false,TeamLivery.BLUE,0);
            assert styles.add(Arrays.hashCode(portrait.getRGB(56,74,63,61,null,0,63))) : i;
            var militia=WorkerArt.portrait(preset,0,true,TeamLivery.BLUE,0);
            // Stop at the collar: the civilian front apron is allowed to change on mobilization.
            assert Arrays.equals(portrait.getRGB(56,74,63,41,null,0,63),militia.getRGB(56,74,63,41,null,0,63));
        }
        var normal=WorkerArt.portrait(0,0,false,TeamLivery.BLUE,0);
        var bald=WorkerArt.portrait(7020,0,false,TeamLivery.BLUE,0);
        assert !Arrays.equals(normal.getRGB(54,24,52,43,null,0,52),bald.getRGB(54,24,52,43,null,0,52));
    }

    private static void previews(Path dir) throws Exception {
        Files.createDirectories(dir);
        var sheet=new BufferedImage(8*100,6*100,BufferedImage.TYPE_INT_RGB);
        var g=sheet.createGraphics();
        g.setColor(new Color(0x293641));
        g.fillRect(0,0,sheet.getWidth(),sheet.getHeight());
        var idle=new WorkerPose(Action.IDLE,.13,0,false);
        for(int angle=0;angle<16;angle++) for(int i=0;i<3;i++) {
            var stage=WorkerArt.Layer.values()[i];
            var frame=WorkerArt.render(idle,angle,stage,Prop.HAMMER,TeamLivery.BLUE,1,0,false);
            g.drawImage(frame,angle%8*100+50-WorkerArt.FOOT_X,(angle/8+i*2)*100+87-WorkerArt.FOOT_Y,null);
        }
        g.dispose();
        ImageIO.write(sheet,"png",dir.resolve("layers-16.png").toFile());
        for(int i=0;i<5;i++) {
            var portrait=WorkerArt.portrait(i,0,false,TeamLivery.BLUE,0);
            ImageIO.write(portrait,"png",dir.resolve("portrait-"+i+".png").toFile());
            ImageIO.write(WorkerArt.portrait(i,0,true,TeamLivery.BLUE,0),"png",dir.resolve("militia-"+i+".png").toFile());
        }
    }

    public static void main(String[] args) throws Exception {
        var dir=Path.of("build/worker-model");
        previews(dir);
        facePresets();
        feet();
        colors();
        for(var action:Action.values()) {
            int n=WorkerPose.travels(action) ? Animation.WALK_SAMPLES:Animation.POSES;
            int[] unique=new int[16];
            for(int a=0;a<16;a++) {
                var frames=new HashSet<Integer>();
                for(int i=0;i<n;i++) {
                    double phase=action==Action.DEATH ? i/(n-1.):i/(double)n;
                    var pose=new WorkerPose(action,phase,60,action==Action.CARRY || action==Action.CART);
                    rig(pose);
                    var frame=WorkerArt.render(pose,a,WorkerArt.Layer.EQUIPPED,item(action),TeamLivery.BLUE,
                            2,action==Action.HEAL ? 2:0,action==Action.ATTACK || action==Action.HOLD);
                    closedEdge(frame);
                    frames.add(Arrays.hashCode(pixels(frame)));
                }
                unique[a]=frames.size();
            }
            int min=Arrays.stream(unique).min().orElseThrow();
            assert min>=16 : action+" "+Arrays.toString(unique);
            System.out.printf("%s: 16 directions, %d–%d distinct samples%n",action,min,Arrays.stream(unique).max().orElseThrow());
        }
    }
}
