package com.lidarhorror.client.link;

import com.lidarhorror.link.LidarAccess;
import com.lidarhorror.link.LinkNetwork;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ServerLink {
   private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEA2Wf6mKb+SauZhnQTeYFj4rCmyHiHURSlH+DZ8X82HLc=";
   private static long nonce;
   private static int wait;
   private static boolean answered;
   private static boolean enabled;

   /** true только после верной подписи сервера и если админ не выключил лидар. */
   public static boolean unlocked() {
      return answered && enabled;
   }

   public static void reset() {
      nonce = new SecureRandom().nextLong();
      wait = 0;
      answered = false;
      enabled = false;
   }

   public static void tick() {
      if (!answered && Minecraft.getInstance().getConnection() != null && Minecraft.getInstance().player != null && wait-- <= 0) {
         wait = 100;
         LinkNetwork.hello(nonce);
      }
   }

   public static void accept(LinkNetwork.Grant grant) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         return;
      }
      try {
         PublicKey key = KeyFactory.getInstance("Ed25519")
            .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY)));
         Signature check = Signature.getInstance("Ed25519");
         check.initVerify(key);
         check.update(LidarAccess.payload(nonce, player.getUUID(), grant.enabled()));
         if (check.verify(grant.signature())) {
            answered = true;
            enabled = grant.enabled();
         }
      } catch (java.security.GeneralSecurityException e) {
         answered = false;
      }
   }
}
