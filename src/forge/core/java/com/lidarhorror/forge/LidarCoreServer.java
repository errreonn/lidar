package com.lidarhorror.core;

import com.lidarhorror.forge.CoreHooks;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.LoggerFactory;

@Mod("lidarcore")
public final class LidarCoreServer {
    private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEA2Wf6mKb+SauZhnQTeYFj4rCmyHiHURSlH+DZ8X82HLc=";

    public LidarCoreServer() {
        if (FMLEnvironment.dist != Dist.DEDICATED_SERVER) return;
        if (keyMatches()) {
            CoreHooks.enabled = true;
            CoreHooks.localDev = false;
        } else {
            LoggerFactory.getLogger("lidarcore")
                    .error("LiDAR server core disabled: config/lidar-server.key is missing or invalid");
        }
    }

    private static boolean keyMatches() {
        try {
            Path keyPath = FMLPaths.CONFIGDIR.get().resolve("lidar-server.key");
            String text = Files.readString(keyPath).trim();
            var factory = KeyFactory.getInstance("Ed25519");
            var decoder = Base64.getDecoder();
            byte[] probe = "lidar-core".getBytes(StandardCharsets.UTF_8);
            var signature = Signature.getInstance("Ed25519");
            signature.initSign(factory.generatePrivate(new PKCS8EncodedKeySpec(decoder.decode(text))));
            signature.update(probe);
            byte[] signed = signature.sign();
            signature.initVerify(factory.generatePublic(new X509EncodedKeySpec(decoder.decode(PUBLIC_KEY))));
            signature.update(probe);
            return signature.verify(signed);
        } catch (Exception exception) {
            return false;
        }
    }
}
