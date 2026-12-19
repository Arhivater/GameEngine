package GamePackage;

final class BowArtTest {
    public static void main(String[] args) {
        for (boolean stock : new boolean[]{true, false}) {
            for (int d = 0; d < Animation.DIRECTIONS; d++) {
                double angle = d * Math.PI / 8;
                for (int frame = 0; frame < Animation.POSES; frame++) {
                    var shot = new BowArt(Math.cos(angle), Math.sin(angle), frame, stock, Art.BLUE);
                    assert shot.loaded == (frame < 8);
                    if (shot.loaded && !stock) {
                        assert shot.fingers.equals(shot.nock);
                    }
                    if (stock) {
                        assert shot.grip.forward() - shot.fingers.forward() == 10;
                    }
                    for (int sign : new int[]{-1, 1}) {
                        var shoulder = new BowArt.Point(0, sign * 9, 30);
                        var hand = sign < 0 ? shot.grip : shot.fingers;
                        var elbow = BowArt.elbow(shoulder, hand, sign);
                        assert Math.abs(shoulder.distance(elbow) - 11) < 1e-8;
                        assert Math.abs(hand.distance(elbow) - 11) < 1e-8;
                    }
                }
            }
        }
        System.out.println("OK • grips, nock, release and both arm lengths");
    }
}
