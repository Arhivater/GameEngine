package GamePackage;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
final class GuardDeathMatrix {
 static final int X=116, Y=126;
 public static void main(String[] args)throws Exception{
  Path out=Path.of(args[0]);Files.createDirectories(out);
  for(boolean left:new boolean[]{true,false}){
   var pose=GuardAftermath.deathPose(8);
   var neutral=GuardFallArms.at(pose,8,left);
   assert neutral==(left?pose.left:pose.right);
   var last=neutral;
   for(int frame=9;frame<=15;frame++){
    var arm=GuardFallArms.at(GuardAftermath.deathPose(frame),frame,left);
    assert Math.abs(arm.shoulder().to(arm.elbow()).length()-neutral.shoulder().to(neutral.elbow()).length())<1e-8;
    assert Math.abs(arm.elbow().to(arm.hand()).length()-neutral.elbow().to(neutral.hand()).length())<1e-8;
    assert arm.elbow().z()>=1 && arm.hand().z()>=1 : "arm penetrates ground "+frame;
    assert last.hand().to(arm.hand()).length()<6.2 && last.elbow().to(arm.elbow()).length()<6.2 : "arm snap "+frame;
    last=arm;
   }
   assert last.elbow().y()<last.shoulder().y() && last.hand().y()<last.elbow().y();
  }
  for(boolean left:new boolean[]{true,false}){
   FootmanPose.Point last=null;
   for(int frame=0;frame<=15;frame++){
    var pose=GuardAftermath.deathPose(frame);
    var leg=left?pose.leftLeg:pose.rightLeg;
    var boot=GuardAftermath.fallBoot(leg,frame);
    assert boot.origin().equals(leg.boot().origin());
    assert boot.front().y()>.90 && boot.at(0,4.6,0).z()>=0 : "reversed or buried boot "+frame;
    assert last==null || boot.front().to(last).length()<.09 : "foot rotation snap "+frame;
    last=boot.front();
   }
   var livePose=GuardAftermath.deathPose(10);
   var unchanged=left?livePose.leftLeg:livePose.rightLeg;
   assert GuardAftermath.bodyBoot(unchanged)==unchanged.boot();
  }
  var trial=new FootmanTrial();
  for(int d=0;d<16;d++){
   var m=FootmanTrial.sample();
   var e=m.TheHuman.PlayerEntity.stream().filter(v->v.origin==GamePrototype.Guard&&v.HitPoints==v.maxHealth()&&m.world.seen(0,v)).findFirst().orElseThrow();
   e.shownFacing=d;
   var c=new Camera(m);
   int f=c.unitFacing(e);
   var a=trial.anchor(e);var live=new BufferedImage(232,176,BufferedImage.TYPE_INT_ARGB);
   var gg=live.createGraphics();gg.translate(X,Y+3);gg.scale(1,1/Game.PITCH);
   gg.drawImage(trial.sprite(e,0,c),-a.x(),-a.y(),null);gg.dispose();save(out,d,-1,live);
   assert !e.inflictDamage(e.HitPoints);
   var t=m.aftermath.items.stream().filter(v->!v.strike()&&v.seed()==e.id).findFirst().orElseThrow();
   assert t.type()==GamePrototype.Guard && t.dx()==d && t.dy()==0x4754 && c.facing(t.dx())==f;
   int contact=GuardAftermath.SHIELD_CONTACT_FRAME;
   assert GuardAftermath.deathPose(contact-1).release<1 && GuardAftermath.deathPose(contact).release==1;
   assert GuardAftermath.groundShield(f,contact-1)==null;
   var restingShield=GuardAftermath.groundShield(f,contact);
   int shieldPixels=0;
   for(int u=0;u<restingShield.getWidth();u++)for(int v=0;v<restingShield.getHeight();v++)
    if((restingShield.getRGB(u,v)>>>24)>0)shieldPixels++;
   assert shieldPixels>30;
   for(int k=contact;k<=15;k++)assert GuardAftermath.groundShield(f,k)==restingShield;
   var bytes=new ByteArrayOutputStream();m.aftermath.write(new DataOutputStream(bytes));
   var restored=new Aftermath();restored.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),m);
   assert restored.items.getLast().equals(t);
   int body=m.rules.get(Scenario.Key.BODY)*Mission.SECOND, bones=m.rules.get(Scenario.Key.BONES)*Mission.SECOND;
   int[] ticks=new int[25];for(int j=0;j<20;j++)ticks[j]=j;
   ticks[20]=body-1;ticks[21]=body;ticks[22]=body+bones-2;ticks[23]=body+bones-1;ticks[24]=body+bones;
   var planted = new BufferedImage(232,176,BufferedImage.TYPE_INT_ARGB);
   if(f>=12 && f<=14){
    var swordGraphics=planted.createGraphics();
    swordGraphics.translate(X,Y);
    swordGraphics.scale(1,1/Game.PITCH);
    GuardAftermath.drawPlantedSword(swordGraphics,f);
    swordGraphics.dispose();
   }
   BufferedImage finalBody=null, finalBones=null;
   for(int age:ticks){
    m.tick=t.born()+age;
    m.aftermath.step(m);
    var img=new BufferedImage(232,176,BufferedImage.TYPE_INT_ARGB);
    var g=img.createGraphics();g.translate(X-(t.x()*60+30),Y-(t.y()*60+46));
    m.aftermath.draw(g,m,0);g.dispose();
    int visible=0;for(int u=0;u<img.getWidth();u++)for(int v=0;v<img.getHeight();v++)if((img.getRGB(u,v)>>>24)>0)visible++;
    assert age<body+bones?visible>90:visible==0 : d+" "+age+" "+visible;
    // From the visible contact frame onward, all opaque pixels of the
    // planted sword must stay visible (no hand-dependent shortening).
    if(f>=12 && f<=14 && age>=9 && age<body+bones){
     int covered=0, expected=0;
     for(int u=0;u<img.getWidth();u++)for(int v=0;v<img.getHeight();v++){
      int pixel=planted.getRGB(u,v);
      if((pixel>>>24)==255){
       expected++;
       if(img.getRGB(u,v)!=pixel)covered++;
      }
     }
     assert expected>30 && covered==0 : "planted sword occluded "+d+"/"+age+" ("+covered+")";
    }
    if(age==19)finalBody=img;
    if(age==body-1)assert same(finalBody,img);
    if(age==body)finalBones=img;
    if(age==body+bones-1)assert same(finalBones,img);
    save(out,d,age,img);
   }
   assert !m.aftermath.items.contains(t);
   System.out.printf("%02d: body %d ticks, bones %d ticks; shield contact stamp, save/load marker and removal OK%n",d,body,bones);
  }
 }
 static boolean same(BufferedImage a,BufferedImage b){
  return java.util.Arrays.equals(a.getRGB(0,0,a.getWidth(),a.getHeight(),null,0,a.getWidth()),b.getRGB(0,0,b.getWidth(),b.getHeight(),null,0,b.getWidth()));
 }
 static void save(Path dir,int d,int n,BufferedImage i)throws Exception{
  ImageIO.write(i,"png",dir.resolve(d+"-"+n+".png").toFile());
 }
}
