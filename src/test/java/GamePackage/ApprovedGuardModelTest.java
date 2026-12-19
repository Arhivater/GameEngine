package GamePackage;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Optional headless golden renderer test. No resource or binary dependency. */
final class ApprovedGuardModelTest {
    private static final String[] EXPECTED = {
        "89fa9e7f1c24bd4a5d449b12b430b3f9ad2c7e8c7c1ddeafe1753d5bd46ac930",
        "65148f39f711ef00afcb9dfa3bdab831cecc7174a249b119d2064b55f3d22f14",
        "c2870a4de9779a68ea32211ce2d1afa72306fe69a612a1641e5d6f547dd7ab8c",
        "edc5c385293735996c6e9710cc9c358be7d3dd8e87b5f019c581a0635745023e",
        "4ed80aeb744753203b1202105604b28640233445cb05650c37ac811729c65559"
    };
    static void append(MessageDigest hash, BufferedImage image) {
        var b = ByteBuffer.allocate(image.getWidth()*image.getHeight()*4);
        for (int p : image.getRGB(0,0,image.getWidth(),image.getHeight(),null,0,image.getWidth())) b.putInt(p);
        hash.update(b.array());
    }

    public static void main(String[] args) throws Exception {
        var hash = MessageDigest.getInstance("SHA-256");
        for (var clip : FootmanPose.Clip.values()) {
            int length = clip == FootmanPose.Clip.RUN ? 48 : 16;
            int samples = 0;
            for (int wounds=0; wounds<=3; wounds++) {
                for (int travel : clip==FootmanPose.Clip.RUN ? new int[]{0,2}:new int[]{0}) {
                    for (int facing=0; facing<16; facing++) {
                        for (int frame=0; frame<length; frame++) {
                            var pose = new FootmanPose(clip,frame,wounds,Gait.distance(travel)/1.5);
                            append(hash, new FootmanPrototype(pose,facing,Game.PITCH*1.2).draw(FootmanPrototype.Kit.FULL));
                            samples++;
                        }
                    }
                }
            }
            String actual = HexFormat.of().formatHex(hash.digest());
            if (!EXPECTED[clip.ordinal()].equals(actual)) {
                throw new AssertionError(clip + ": approved pixels no longer match; got " + actual);
            }
            System.out.printf("%s: %d frames match the approved Guard%n", clip, samples);
        }
    }
}
