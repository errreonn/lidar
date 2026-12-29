package com.lidarhorror;

/** State supplied only by the optional server-only LiDAR core module. */
public final class LidarServerAuth {
    private static volatile boolean verified;

    private LidarServerAuth() { }

    public static void setVerified(boolean value) {
        verified = value;
    }

    public static boolean isVerified() {
        return verified;
    }
}
