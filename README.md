# OTCHIM Science (NeoForge 1.21.1)

Порт мода OTCHIM Science с Cleanroom 1.12.2 на NeoForge 1.21.1.

- Minecraft: 1.21.1
- NeoForge: 21.1.268
- Java: 21
- Gradle: 9.2.1, плагин `net.neoforged.moddev` 2.0.150
- Зависимости: Curios (замена Baubles), JEI

## Сборка и запуск

```
gradlew build
gradlew runClient
gradlew runServer
```

## Структура

- `src/main/java/com/OTCHIM/otchim_science` — код мода (пакет сохранён с 1.12.2 для минимизации правок при порте)
- `src/main/templates/META-INF/neoforge.mods.toml` — метаданные мода (разворачиваются в `META-INF/neoforge.mods.toml` при сборке)
- `src/main/resources` — ассеты и датапак
- `src/generated/resources` — выход датагена

План порта и журнал прогресса: `C:\Users\gmod\.opencode\plan\otchim-science-port-1.12.2-to-neoforge-1.21.1.md`
