# LiDAR_x180n4

Автор: errreonn. Текущая ветка проекта нацелена на NeoForge 26.2.0.75 и Java 25.

## Структура

- `src/main` — мод LiDAR для сервера и игроков.
- `src/core` — серверное ядро `lidarcore-server`.
- `src/main/resources/assets/lidar` — игровые ресурсы; звуки и текстуры входят в отдельный ZIP ресурспака.

## Сборка

Нужны JDK 25 и Gradle 9.8.0:

```sh
gradle --no-daemon clean build
```

GitHub Actions собирает два JAR и `LiDAR-resourcepack-26.2.zip`. Файлы доступны в артефактах успешного запуска workflow.

Последняя автоматическая сборка прошла. Проверка загрузки на Youer 26.2 и тестирование в игре ещё не выполнялись.
