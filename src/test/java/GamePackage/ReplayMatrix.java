package GamePackage;
import java.nio.file.*;
import java.util.Arrays;
class ReplayMatrix {
 public static void main(String[] args)throws Exception{
    for(int size:new int[]{112,128}) for(int code=1627;code<=1642;code++){
       Mission m=Skirmish.start(size,code,0,2);
       assert m.layout.size==size && m.layout.seed==code;
       Path file=Path.of(args[1],size+"-"+code);
       byte[] snapshot=SaveGame.encode(m);
       if(args[0].equals("write")) Files.write(file,snapshot);
       else {
          var loaded=SaveGame.decode(Files.readAllBytes(file));
          assert Arrays.equals(snapshot, SaveGame.encode(loaded));
          assert Arrays.equals(snapshot, SaveGame.encode(loaded.restart()));
          MissionTest.run(m,110);MissionTest.run(loaded,110);
          assert Arrays.equals(SaveGame.encode(m), SaveGame.encode(loaded));
       }
    }
    System.out.println("OK • matrix 32 "+args[0]);
 }
}
