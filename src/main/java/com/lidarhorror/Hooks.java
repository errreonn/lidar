package com.lidarhorror;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;

/** Сюда подключается серверное ядро или локальный devkit. */
public final class Hooks {
    public static volatile Consumer<ServerPlayer> scanner;
    public static volatile BiConsumer<ServerPlayer, Integer> modeScanner;
    /** Разрешает запуск режима только в отдельно собранном локальном devkit. */
    public static volatile boolean localDev;
}
