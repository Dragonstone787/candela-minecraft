# Candela for Minecraft

This mod for Minecraft: Java Edition tells [Candela](https://candelapc.com) what's going on in your game, and Candela
turns it into light. You get a red flash when you're hurt, a heartbeat while your health is low and a ring when you
reach a new level. The Nether, the End, water, lava and fire have their own colours.

On Windows the mod also makes fullscreen borderless, so that Candela can still see the screen and you can switch to
another window at once.

It only runs on your side. Servers don't need it, and other players don't notice it.

## Which versions it works with

There is one jar for all of them:

- **Forge** for Minecraft 1.7.10 to 26.4.1
- **NeoForge** for Minecraft 1.20.1 to 26.4.1
- **Fabric** for Minecraft 1.14 to 26.4.1. You don't need Fabric API.
- **Quilt** for Minecraft 1.14.4 to 26.3

The mod was played on every release in these ranges that the loaders support, 177 in all, each with the newest version
of the loader. A later version of Minecraft will probably work too. If something in it was renamed, the light for that
is missing, but the game runs.

A few things depend on the version of Minecraft:

- Quilt 0.30.2 can't join a server in 1.17 to 1.18.1, with or without this mod. Fabric can.
- Totems of undying came with 1.11 and freezing in powder snow with 1.17.
- The mod makes fullscreen borderless up to 1.21.11. From 26.1 on Minecraft does that itself, unless you turn on
  **Exclusive Fullscreen** in Video Settings.

## Install it

You need Candela on the same PC and under the same account. Any launcher works, for example the Minecraft Launcher,
CurseForge, Modrinth, Prism, MultiMC or ATLauncher.

1. Download `candela-minecraft-0.2.0.jar` from the
   [releases page](https://github.com/Dragonstone787/candela-minecraft/releases) and put it into the `mods` folder of
   your Minecraft instance. Your launcher can open the folder of the instance. With the Minecraft Launcher it's
   `%APPDATA%\.minecraft\mods`.
2. In Candela, open **Games**, look for **Minecraft** and click **Add**.
3. Start the game. The mod finds Candela by itself.

If you had the older `candela-0.1.0.jar`, delete it first. Your settings stay.

To remove the mod, delete the jar from the `mods` folder. You can also remove Minecraft from Candela's Games page.

You can also build the jar yourself. You need Java 17 or newer, and the jar is in `build/libs` afterwards:

```sh
./gradlew build          # gradlew.bat build on Windows
```

## Settings

The settings are in `config/candela-client.toml` in the folder of the instance. A change counts within a second, even
while you play:

```toml
# Fullscreen as a borderless window over the whole screen (Windows only)
borderless_fullscreen = true
# Send the game's state to Candela on this PC
send_game_state = true
```

With NeoForge for Minecraft 1.21 and later you can also change them in the game. Open the list of mods (**Mods**, or the
button with the fox in newer versions), choose **Candela** and click **Config**.

With `borderless_fullscreen`, fullscreen is a window without a frame that covers the monitor the game is on. In
Minecraft's own fullscreen, Candela can't see the picture, and the screen goes black for a moment when you switch
windows. The screen keeps the resolution set in Windows, so the game's **Fullscreen Resolution** does nothing. When you
leave fullscreen, the window goes back to where it was. The borderless window is one pixel taller than the screen,
because otherwise the graphics driver would turn it into real fullscreen again. On other systems the setting has no
effect.

If you turn off `send_game_state`, the mod sends nothing.

## What it sends

The mod only sends to Candela on your PC. While you're in a world, it does so ten times a second, and at once when
something happens:

- **You:** health and its maximum, golden hearts, low health (30 % or less), death, hunger, saturation, armour, air,
  experience, game mode, and whether you're on fire, in water, under water, in lava or freezing in powder snow
- **Effects and their levels:** poison, wither, regeneration, night vision, fire resistance, water breathing,
  invisibility, blindness, darkness, nausea, hunger, slowness, speed, strength, levitation and slow falling
- **The world:** dimension, biome, time of day, rain, thunder and the light where you stand
- **What happened:** damage, deaths, respawns and totems of undying. These are counters that only go up, so nothing gets
  lost while Candela is busy.
- **Menus:** whether a menu, your inventory or the chat is open, and whether the game is paused

In the main menu it only tells Candela once a second that the game is running. It never sends chat messages, names,
servers or coordinates.

## How it finds Candela

While Minecraft is added on the Games page, Candela keeps a file called `minecraft.json` in its folder
(`%LOCALAPPDATA%\candela` on Windows, `~/.local/share/candela` on Linux). It contains the address and a token, and only
your account can read it. The mod looks there, whichever launcher started the game.

If the file is missing or Candela doesn't answer, the mod drops what it wanted to send and tries again after 1 second,
then less and less often, down to every 10 seconds. It tries at once when the file changes. If Candela refuses the
token, because you removed Minecraft and added it again, the mod reads the file again. Each change is in the game's log
once (`Sending the game's state to Candela at ...`).

Sending has a thread of its own and only the newest message waits, so the game never waits for Candela.

## Work on the mod

[docs/how-it-works.md](docs/how-it-works.md) explains how one jar runs on every version, and
[test/game/README.md](test/game/README.md) how to play all of them automatically.

```sh
./gradlew build       # the jar, after the unit tests
./gradlew test        # only the unit tests
```

## Licence

The mod has the same licence as Candela, the Apache License 2.0 ([LICENSE](LICENSE)). The jar contains the licence and
the notice, and no code from other projects. Minecraft and the mod loaders aren't part of it. The Gradle wrapper in this
repository (`gradlew`, `gradlew.bat` and `gradle/wrapper`) comes from Gradle, also under the Apache License 2.0.

Candela is an independent project. It isn't made or approved by Mojang, Microsoft or the makers of the mod loaders.
