# One In The Chamber (OITC) Fork

This repository is a fork of [Despical/OITC](https://github.com/Despical/OITC), the One In The Chamber minigame plugin.

## Fork changes

- Adds an achievements feature and a dedicated spectator manager.
- Expands arena lifecycle, player commands, events, and PlaceholderAPI support.
- Updates game bars, arena utilities, setup menus, and player/statistics handling.
- Revises configuration, item and message defaults, permissions, and plugin metadata.
- Removes the Oraxen addon integration.

Build with Maven from the project root. The upstream license and notices remain applicable; consult `LICENSE` for terms.
## Building

JDK 17 and Maven:

```
mvn clean package -DskipTests -Dmaven.javadoc.skip=true
```

The plugin jar is `target/one-in-the-chamber-2.7.9.jar`.
