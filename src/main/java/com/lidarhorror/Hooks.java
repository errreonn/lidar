package com.lidarhorror;

import net.minecraft.server.level.ServerPlayer;

/** Сюда подключается серверное ядро. Без него сканер ничего не делает. */
public final class Hooks {
    public static volatile java.util.function.Consumer<ServerPlayer> scanner;
}
