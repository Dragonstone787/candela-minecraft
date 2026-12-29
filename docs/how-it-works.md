# How one jar runs on every version

A mod is normally built for one version of Minecraft. Between versions the classes move, the loader changes how a mod
starts, and until 1.20.5 Forge didn't even use Minecraft's own names. This mod needs so little from the game that it
can look those few things up while the game runs. It isn't built against Minecraft at all, so a build takes seconds and
downloads nothing but the test library.

## Names

The same method has had up to four names:

| Minecraft | Example |
| --- | --- |
| up to 1.16.5 with Forge | `func_110143_aJ` |
| 1.17 to 1.20.4 with Forge, and NeoForge 1.20.1 | `m_21223_` |
| from 1.20.6 with Forge, from 1.20.2 with NeoForge | `getHealth` |
| up to 1.21.11 with Fabric and Quilt | `method_6032` |
| from 26.1 with Fabric and Quilt | `getHealth` |

`game/Read.java` takes all of them and uses the first one the object has:

```java
private static final Read HEALTH = Read.of("getHealth", "m_21223_", "func_110143_aJ", "method_6032");
```

It asks the object and never names a class, because classes moved as well. Only `net.minecraft.client.Minecraft` is
looked up by name (Fabric calls it `net.minecraft.class_310` up to 1.21.11), and everything else is reached from there.
If a version doesn't have something, it reads as nothing, 0 or false. `Read` never throws.

## Class files

Minecraft up to 1.16.5 runs on Java 8, so the whole mod is compiled for it. That's also the newest Java whose classes
Forge for 1.7.10 can read, and it looks through every class in the jar. Gradle fetches the JDK for the build if it isn't
there.

`src/stubs` has the signatures of the few classes the mod calls directly, from the loaders, LWJGL, Log4j and Mixin. They
are only there for the compiler and don't go into the jar.

## Starting

Each loader finds its own entry:

| Loader | Entry | Listed in |
| --- | --- | --- |
| Forge for 1.7.10 | `loader/OldForgeMod` | `mcmod.info` |
| Forge from 1.8, NeoForge 1.20.1 | `loader/ForgeMod` | `mcmod.info`, `mods.toml` |
| NeoForge from 1.20.2 | `loader/NeoForgeMod` | `mods.toml`, `neoforge.mods.toml` |
| Fabric, Quilt | `loader/FabricMod` | `fabric.mod.json` |

All of them end in `Candela.tick()`, twenty times a second. Forge and NeoForge have an event for it. Fabric leaves that
to Fabric API, so the mod uses a mixin there (`mixin/FabricTickMixin`) and works without it. An error in there is logged
and never reaches the game, and after 20 of them the mod gives up.

`mods.toml` has no version ranges on purpose. They would stop the mod on a new version that it can probably handle.

## Fullscreen

`window/Borderless` decides, `GlfwWindow` does it from 1.13 to 1.21.11 and `OldWindow` before that. With Fabric, and
with Forge from 1.15.2 on, a mixin steps in before Minecraft switches. On older versions nothing lets the mod in, so the
game goes into its own fullscreen first and becomes borderless within a tick.

1.7.10 leaves fullscreen as soon as another window is active. To keep Alt+Tab working, the mod lets it believe it's in a
window while the borderless one is up.

## When a new version comes out

1. Install and play it with [the tests](../test/game/README.md).
2. If something is missing, find its new name and add it to the `Read` in question. Leave the old names there.

## The documents

`core/StateJson` writes what goes to Candela, and
[Candela's documentation](https://candelapc.com/dev/api/games/#minecraft-through-candelas-mod) describes every value.
`src/test/resources/session.jsonl` is a whole session. Candela's own tests put the same file through its rules for
Minecraft, so copy it over there after a change (`crates/candela-games/tests/fixtures/minecraft/session.jsonl`).
