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
   var bytes=new ByteArrayOutputStream();m.aftermath.write(new DataOutputStream(bytes));
   var restored=new Aftermath();restored.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),m);
   assert restored.items.getLast().equals(t);
   int body=m.rules.get(Scenario.Key.BODY)*Mission.SECOND, bones=m.rules.get(Scenario.Key.BONES)*Mission.SECOND;
   int[] ticks=new int[25];for(int j=0;j<20;j++)ticks[j]=j;
   ticks[20]=body-1;ticks[21]=body;ticks[22]=body+bones-2;ticks[23]=body+bones-1;ticks[24]=body+bones;
   BufferedImage finalBody=null, finalBones=null;
   for(int age:ticks){
    m.tick=t.born()+age;
    m.aftermath.step(m);
    var img=new BufferedImage(232,176,BufferedImage.TYPE_INT_ARGB);
    var g=img.createGraphics();g.translate(X-(t.x()*60+30),Y-(t.y()*60+46));
    m.aftermath.draw(g,m,0);g.dispose();
    int visible=0;for(int u=0;u<img.getWidth();u++)for(int v=0;v<img.getHeight();v++)if((img.getRGB(u,v)>>>24)>0)visible++;
    assert age<body+bones?visible>90:visible==0 : d+" "+age+" "+visible;
    if(age==19)finalBody=img;
    if(age==body-1)assert same(finalBody,img);
    if(age==body)finalBones=img;
    if(age==body+bones-1)assert same(finalBones,img);
    save(out,d,age,img);
   }
   assert !m.aftermath.items.contains(t);
   System.out.printf("%02d: body %d ticks, bones %d ticks; save/load marker and removal OK%n",d,body,bones);
  }
 }
 static boolean same(BufferedImage a,BufferedImage b){
  return java.util.Arrays.equals(a.getRGB(0,0,a.getWidth(),a.getHeight(),null,0,a.getWidth()),b.getRGB(0,0,b.getWidth(),b.getHeight(),null,0,b.getWidth()));
 }
 static void save(Path dir,int d,int n,BufferedImage i)throws Exception{
  ImageIO.write(i,"png",dir.resolve(d+"-"+n+".png").toFile());
 }
}
