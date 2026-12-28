# LiDAR_x180n4

Автор: errreonn. NeoForge 26.2.0.75, Java 25.

## Структура

- `src/main` — мод LiDAR для сервера и игроков.
- `src/core` — серверное ядро `lidarcore-server`.
- GitHub Actions собирает два JAR и ZIP ресурспака.

## Сборка

Нужны JDK 25 и Gradle 9.8.0:

```sh
gradle --no-daemon clean build
```

Артефакты сборки находятся в `build/libs`. Ресурспак собирается в `build/LiDAR-resourcepack-26.2.zip`.

## Запуск на сервере

1. Установите NeoForge 26.2 или совместимую сборку Youer 26.2.
2. Установите `lidar-neoforge-2.0.0.jar` на сервер и клиентам. Установите `lidarcore-server-2.0.0.jar` только на сервер.
3. Поместите соответствующий приватный ключ в `config/lidar-server.key`. Серверное ядро не включится без ключа, который подходит к открытому ключу в `LidarCore.java`.
4. Включите ресурспак `LiDAR-resourcepack-26.2.zip`.
5. Оператором встаньте в лобби и выполните `/lidar setlobby`, затем `/lidar start`. Для остановки — `/lidar stop`.

Доступны также `/lidar minplayers N`, `/lidar buildmap`, `/lidar scare [1-10]`, `/lidar on` и `/lidar off`. `/lidar on` работает после запуска матча.

Последняя автоматическая сборка прошла. Проверка загрузки на Youer 26.2 и тестирование в игре ещё не выполнялись.
