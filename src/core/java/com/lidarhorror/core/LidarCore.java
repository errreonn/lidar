package com.lidarhorror.core;

import com.lidarhorror.Hooks;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.LoggerFactory;

/** Ставится только на ваш сервер. Игрокам этот jar не раздавать. */
@Mod("lidarcore")
public class LidarCore {
    private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEA2Wf6mKb+SauZhnQTeYFj4rCmyHiHURSlH+DZ8X82HLc=";

    public LidarCore() {
        if (!keyMatches()) {
            LoggerFactory.getLogger("lidarcore").error("LiDAR выключен: нет или неверен config/lidar-server.key");
            return;
        }
        HorrorGame.register();
        Hooks.localDev = false;
        Hooks.modeScanner = (p, mode) -> {
            if (p.level().getServer().isDedicatedServer() && HorrorGame.lidarEnabled()
                    && (p.getMainHandItem().is(com.lidarhorror.item.ModItems.SCANNER.get())
                    || p.getOffhandItem().is(com.lidarhorror.item.ModItems.SCANNER.get()))) {
                Scans.scan(p, mode);
            }
        };
        Hooks.scanner = p -> Hooks.modeScanner.accept(p, 0);
    }

    /** Приватный ключ должен подходить к зашитому публичному. */
    private static boolean keyMatches() {
        try {
            var decoder = Base64.getDecoder();
            var factory = KeyFactory.getInstance("Ed25519");
            String text = Files.readString(FMLPaths.CONFIGDIR.get().resolve("lidar-server.key")).trim();
            var signature = Signature.getInstance("Ed25519");
            byte[] probe = "lidar-core".getBytes(StandardCharsets.UTF_8);
            signature.initSign(factory.generatePrivate(new PKCS8EncodedKeySpec(decoder.decode(text))));
            signature.update(probe);
            byte[] signed = signature.sign();
            signature.initVerify(factory.generatePublic(new X509EncodedKeySpec(decoder.decode(PUBLIC_KEY))));
            signature.update(probe);
            return signature.verify(signed);
        } catch (Exception e) {
            return false;
        }
    }
}
