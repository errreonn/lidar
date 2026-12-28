# LiDAR_x180n4

Автор: errreonn. Minecraft Forge 26.4, Java 25.

## Сборка

Нужны JDK 25 и Gradle 9.7.1. Запуск сборки: gradle --no-daemon clean build.

GitHub Actions собирает основной Forge-мод, серверное ядро, отдельный devkit и ресурспак.

## Запуск в одиночном мире

1. Создай профиль Minecraft 26.4 с Forge 67.0.7.
2. Установи основной LiDAR-мод и отдельный `lidar-devkit-forge` в папку mods.
3. Создай мир. Оператором выполни `/lidar setlobby`, затем `/lidar start`.

## Сервер

Поставь Forge 67.0.7 на сервер и клиент. На сервер добавь основной LiDAR-мод и `lidarcore-server-forge`. Для серверного ядра положи приватный Ed25519-ключ в `config/lidar-server.key`. Devkit на сервер не ставь.

## Производительность

Forge 26.4 выбран как стабильная серверная база. Клиентские оптимизаторы Sodium/Embeddium и Lithium для этой версии Forge пока не доступны; оптимизацию самого мода нужно проверять замерами на сервере.

## Состояние переноса

Проект переводится с Fabric на Forge 26.4. Сборку и запуск проверяем через GitHub Actions. Youer и плагины Bukkit/Spigot напрямую не поддерживаются.
