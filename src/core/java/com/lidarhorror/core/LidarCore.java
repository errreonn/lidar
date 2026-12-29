package com.lidarhorror.core;

import com.lidarhorror.LidarServerAuth;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.LoggerFactory;

/** Server-only module that verifies the LiDAR server key before enabling production use. */
@Mod("lidarcore")
public final class LidarCore {
    private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEA2Wf6mKb+SauZhnQTeYFj4rCmyHiHURSlH+DZ8X82HLc=";

    public LidarCore() {
        boolean valid = FMLEnvironment.dist == Dist.DEDICATED_SERVER && keyMatches();
        LidarServerAuth.setVerified(valid);
        if (!valid) {
            LoggerFactory.getLogger("lidarcore").error(
                "LiDAR production integration disabled: missing or invalid config/lidar-server.key");
        }
    }

    private static boolean keyMatches() {
        try {
            Base64.Decoder decoder = Base64.getDecoder();
            KeyFactory factory = KeyFactory.getInstance("Ed25519");
            String encodedPrivateKey = Files.readString(FMLPaths.CONFIGDIR.get().resolve("lidar-server.key")).trim();
            Signature signature = Signature.getInstance("Ed25519");
            byte[] probe = "lidar-core".getBytes(StandardCharsets.UTF_8);
            signature.initSign(factory.generatePrivate(new PKCS8EncodedKeySpec(decoder.decode(encodedPrivateKey))));
            signature.update(probe);
            byte[] signedProbe = signature.sign();
            signature.initVerify(factory.generatePublic(new X509EncodedKeySpec(decoder.decode(PUBLIC_KEY))));
            signature.update(probe);
            return signature.verify(signedProbe);
        } catch (Exception exception) {
            return false;
        }
    }
}
