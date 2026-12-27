import java.security.KeyPairGenerator;
import java.util.Base64;

/** Только если старый ключ потерян: java KeyGen.java */
public class KeyGen {
    public static void main(String[] args) throws Exception {
        var pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        var base64 = Base64.getEncoder();
        System.out.println("PRIVATE (в config/lidar-server.key): " + base64.encodeToString(pair.getPrivate().getEncoded()));
        System.out.println("PUBLIC (в LidarCore.java): " + base64.encodeToString(pair.getPublic().getEncoded()));
    }
}
