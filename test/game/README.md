# Playing every version

These scripts install Minecraft with Forge, NeoForge, Fabric and Quilt, start the real game with the mod and check what
the mod tells Candela. Each version plays in a container of its own, with a virtual screen, a stand-in for Candela and a
vanilla server on the same machine. The server's console brings the player into about twenty situations: night, a
thunderstorm, poison, lava, powder snow, the Nether, a totem, death and so on. Fullscreen is tried too, and that another
window can be active meanwhile.

A version takes 20 to 60 seconds, and all 177 about 50 minutes with three at once. You need Linux, Docker, Python 3,
curl and about 20 GB. The tests start a Minecraft server and accept [Minecraft's EULA](https://aka.ms/MinecraftEULA) for
it, so only run them if you agree to it.

```sh
export CANDELA_BENCH=~/candela-bench                # where everything is kept
docker build -t candela-minecraft-test test/game
python3 test/game/install.py all                    # or: forge, neoforge, fabric, quilt, forge-1.20.1 ...
./gradlew jar
python3 test/game/play.py all                       # or some of them, as above; JOBS=5 plays five at once
```

Each version prints one line. `$CANDELA_BENCH/runs/<name>` has the rest: pictures, the game's log and every document
the mod sent, and `runs/<name>.txt` lists the checks. `HOLD=60` keeps the game open for a minute, to look at something
by hand, and `FULLSCREEN=1` starts it in fullscreen and only tries that.

`server.py forge-1.20.1 ...` starts dedicated servers with the mod in their `mods` folder and checks that it doesn't
disturb them.

The virtual screen is Linux, where the mod normally leaves fullscreen alone. The tests turn it on there with
`-Dcandela.borderless.everywhere=true`.
