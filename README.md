# Easy Disenchanting

Allows transferring enchantments from items onto books using an anvil

Built with [RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle). This branch has its own source;
newer Minecraft versions live on the main branch.

| Minecraft | Loader |
|---|---|
| 1.12.2 | Forge |
| 1.7.10 | Forge |

## Building

Needs JDK 25 for Gradle (other JDKs are downloaded as needed).

```
./gradlew build                          # jars into <version>/build/libs/
./gradlew :1.12.2:runClient
./gradlew :1.12.2:runClient -Pplaytest   # the automated in-game checks, results in <version>/run/playtest-client/
```
