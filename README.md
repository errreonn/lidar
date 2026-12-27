# LiDAR_x180n4

Автор: errreonn. Проект переносится с Forge 1.20.1 на NeoForge 26.2 и Java 25.

## Состав

- `lidar-neoforge` — мод для сервера и игроков.
- `lidarcore-server` — серверное ядро.
- Ресурсы и код мода находятся в `src/main`; серверное ядро — в `src/core`.
- GitHub Actions собирает оба JAR и ZIP ресурспака.

## Сборка

Нужны JDK 25 и Gradle 9.8.0:

```sh
gradle --no-daemon clean build
```

Артефакты появляются в `build/libs`. Сборка проверяет компиляцию; запуск на Youer 26.2 и проверка игрового поведения выполняются отдельно.
