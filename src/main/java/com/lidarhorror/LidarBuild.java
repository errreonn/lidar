package com.lidarhorror;

import java.io.InputStream;
import java.util.Properties;

public final class LidarBuild {
    public static final boolean DEVKIT = loadDevkit();

    private LidarBuild() { }

    private static boolean loadDevkit() {
        Properties properties = new Properties();
        try (InputStream input = LidarBuild.class.getResourceAsStream("/META-INF/lidar-build.properties")) {
            if (input == null) return false;
            properties.load(input);
            return Boolean.parseBoolean(properties.getProperty("devkit", "false"));
        } catch (Exception ignored) {
            return false;
        }
    }
}
