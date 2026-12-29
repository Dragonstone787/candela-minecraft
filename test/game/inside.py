#!/usr/bin/env python3
"""Runs in the container: plays one version with the mod, and checks what the mod tells Candela.

A vanilla server puts the player into known situations; a stand-in for Candela takes the mod's documents.
"""
import json
import os
import re
import shutil
import signal
import subprocess
import sys
import threading
import time
import zipfile
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from install import BENCH, GAME, java_for, key  # noqa: E402
from launch import command, through_menu  # noqa: E402

name = sys.argv[1]
loader, mc = name.split("-", 1)
v = key(mc)
run = BENCH / "runs" / name
docs, results = [], {"played to the end": False}
started = time.time()
# Starts in fullscreen, as the game does when it was left that way, and only tries that.
FULLSCREEN = bool(os.environ.get("FULLSCREEN"))


class Candela(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def do_POST(self):
        body = self.rfile.read(int(self.headers["Content-Length"]))
        ok = self.path == "/api/adapters/minecraft/push?token=bench" and self.headers["Content-Type"] == "application/json"
        if ok:
            docs.append(json.loads(body))
            with (run / "documents.jsonl").open("ab") as f:
                f.write(body + b"\n")
        self.send_response(204 if ok else 403)
        self.send_header("Content-Length", "0")
        self.end_headers()

    def log_message(self, *a):
        pass


def until(what, test, seconds):
    end = time.time() + seconds
    while time.time() < end:
        try:
            if test():
                return True
        except (KeyError, IndexError):
            pass
        if client.poll() is not None:
            print(f"  the game ended ({client.returncode}) while waiting: {what}", flush=True)
            return False
        if not docs and "broken mod state" in (run / "client.log").read_text(errors="replace"):
            print("  the loader refuses the mod", flush=True)
            return False
        time.sleep(0.1)
    return False


def check(what, test, seconds=10):
    ok = until(what, test, seconds)
    results[what] = ok
    if not ok:
        shot("bad " + re.sub(r"\W+", " ", what))
    last = "" if ok else f"   last: {json.dumps(docs[-1]) if docs else 'nothing'}"
    print(f"{'ok ' if ok else 'BAD'} {time.time() - started:5.1f} s  {what}{last}", flush=True)
    return ok


def shot(label):
    subprocess.run(["import", "-window", "root", str(run / f"{label}.png")], stderr=subprocess.DEVNULL)


def window():
    """The game's window: x, y, width and height of its picture, and whether it has a frame."""
    # From 26.3 on, the title is one xdotool can't read.
    by = ("--class", "com.mojang.minecraft") if v >= [26, 3] else ("--name", "Minecraft")
    ids = subprocess.run(["xdotool", "search", "--onlyvisible", *by], capture_output=True, text=True).stdout.split()
    for w in ids:
        out = subprocess.run(["xwininfo", "-id", w], capture_output=True, text=True).stdout
        n = [int(re.search(rf"{k}:\s+(-?\d+)", out)[1]) for k in ("Absolute upper-left X", "Absolute upper-left Y", "Width", "Height")]
        if n[2] > 300:
            hints = subprocess.run(["xprop", "-id", w, "_MOTIF_WM_HINTS"], capture_output=True, text=True).stdout
            m = re.search(r"= \w+, \w+, (\w+)", hints)
            return n, not (m and int(m[1], 0) & 1 == 0 and int(re.search(r"= (\w+)", hints)[1], 0) & 2)
    return None, None


def covers(w):
    return w[0] is not None and w[0][2] == 1280 and w[0][3] >= 720


def framed_as(before):
    place, frame = window()
    return bool(frame) and place[2:] == before[0][2:]


def press_fullscreen():
    # From 1.13 to 1.16 the window library doesn't get this screen's F11, so it's G there. The first Forge for 1.15
    # ignores other keys in the options, and gets F11 by the key's number.
    k = "95" if v == [1, 15] else "F11" if v < [1, 13] else "g"
    subprocess.run(["xdotool", "keydown", k, "sleep", "0.15", "keyup", k])


def fullscreen(already=False):
    """The fullscreen key twice: borderless over the whole screen, and back to the window as it was.

    already: the game has started in fullscreen."""
    before = ([213, 120, 854, 480], True) if already else window()
    if not already:
        press_fullscreen()
    if v >= [26]:
        # The game does it itself.
        check("fullscreen", lambda: covers(window()), 6)
        press_fullscreen()
        check("back to a window", lambda: framed_as(before), 6)
        return
    over = [0, 0, 1280, 721]
    # From 1.13 to 1.15.1 the frame stays here (on Linux), out of sight around the screen.
    framed = [1, 13] <= v < [1, 15, 2]
    check("borderless fullscreen", lambda: window() == (over, framed), 6)
    shot("fullscreen")
    print("    ", before, "->", window(), flush=True)
    # Another window comes up, as with Alt+Tab: fullscreen stays.
    other = subprocess.Popen(["xev"], stdout=subprocess.DEVNULL)
    time.sleep(1.5)
    focused = subprocess.run(["xdotool", "getwindowfocus", "getwindowname"], capture_output=True, text=True).stdout.strip()
    check("stays while another window is active", lambda: focused == "Event Tester" and window() == (over, framed), 1)
    other.kill()
    time.sleep(0.5)
    press_fullscreen()
    check("back to a window", lambda: framed_as(before), 6)
    print("    ", "->", window(), flush=True)


def tell(line):
    server.stdin.write((line + "\n").encode())
    server.stdin.flush()


def player(k):
    return docs[-1]["player"][k]


def world(k):
    return docs[-1]["world"][k]


def data_version():
    with zipfile.ZipFile(GAME / "versions" / mc / f"{mc}.jar") as z:
        return json.loads(z.read("version.json"))["world_version"] if v >= [1, 14] else 1631


def effect(what, seconds, level):
    tell(f"effect give Dev minecraft:{what} {seconds} {level}" if v >= [1, 13] else
         f"effect Dev {what if v >= [1, 8] else NUMBERS[what]} {seconds} {level}")


NUMBERS = {"poison": 19, "strength": 5, "night_vision": 16, "instant_damage": 7, "absorption": 22, "speed": 1}

# --- the folder of the instance
shutil.rmtree(run, ignore_errors=True)
(run / "game/mods").mkdir(parents=True)
shutil.copy(os.environ["CANDELA_JAR"], run / "game/mods")
(run / "game/options.txt").write_text("\n".join([
    # Without its number, the game takes the settings for ancient ones and resets the keys.
    *([f"version:{data_version()}"] if v >= [1, 13] else []),
    "onboardAccessibility:false", "skipMultiplayerWarning:true", "joinedFirstServer:true", "tutorialStep:none", "narrator:0", "lastServer:127.0.0.1",
    "pauseOnLostFocus:false", "renderDistance:2" if v >= [1, 7] else "viewDistance:3", "maxFps:30", "soundCategory_master:0.0",
    "snooperEnabled:false", *(["fullscreen:true", "guiScale:2"] if FULLSCREEN else []), *(["key_key.fullscreen:key.keyboard.g"] if v >= [1, 13] else []),
    "lang:en_us" if v >= [1, 11] else "lang:en_US", ""]))
os.environ["XDG_DATA_HOME"] = str(run / "data")
link = run / "data/candela/minecraft.json"
link.parent.mkdir(parents=True, exist_ok=True)
http = ThreadingHTTPServer(("127.0.0.1", 7733), Candela)
threading.Thread(target=http.serve_forever, daemon=True).start()
link.write_text(json.dumps({"format": "candela.minecraft/1", "url": "http://127.0.0.1:7733/api/adapters/minecraft/push", "token": "bench"}))

# --- screen and server
subprocess.Popen(["Xvfb", ":9", "-screen", "0", "1280x720x24", "+extension", "GLX", "+extension", "RANDR"], stderr=subprocess.DEVNULL)
os.environ.update(DISPLAY=":9", LIBGL_ALWAYS_SOFTWARE="1", SDL_VIDEO_FORCE_EGL="1")
time.sleep(1)
subprocess.Popen(["openbox"], stderr=subprocess.DEVNULL)
home = run / "server"
home.mkdir()
(home / "eula.txt").write_text("eula=true\n")
(home / "server.properties").write_text("\n".join([
    "online-mode=false", "level-type=" + ("flat" if v >= [1, 16] else "FLAT"), "spawn-protection=0", "spawn-monsters=false", "spawn-animals=false",
    "spawn-npcs=false", "gamemode=" + ("survival" if v >= [1, 14] else "0"), "difficulty=" + ("easy" if v >= [1, 14] else "1"),
    "view-distance=4", "server-port=25565", "generate-structures=false", "allow-flight=true", "enforce-secure-profile=false", "white-list=false", ""]))
server = subprocess.Popen([str(java_for(mc) / "bin/java"), "-Xmx1G", "-XX:ActiveProcessorCount=3", "-jar", str(GAME / "versions" / mc / "server.jar"), "nogui"],
                          cwd=home, stdin=subprocess.PIPE, stdout=(run / "server.log").open("wb"), stderr=subprocess.STDOUT)
log = lambda: (run / "server.log").read_text(errors="replace")
while "Done (" not in log() and server.poll() is None and time.time() - started < 120:
    time.sleep(0.3)
print(f"    {time.time() - started:5.1f} s  the server is {'up' if server.poll() is None else 'DOWN'}", flush=True)

# --- the game
version = (BENCH / "installed" / name).read_text()
jvm = ["-Dcandela.borderless.everywhere=true"]
if v < [1, 6]:
    # It always plays in ~/.minecraft.
    (run / "home").mkdir()
    (run / "home/.minecraft").symlink_to(run / "game")
    shutil.copytree(GAME / "fmllibs", run / "game/lib")
    jvm.append(f"-Duser.home={run}/home")
cmd = command(version, mc, run, jvm)
(run / "command.txt").write_text("\n".join(cmd))
client = subprocess.Popen(cmd, cwd=run / "game", stdout=(run / "client.log").open("wb"), stderr=subprocess.STDOUT)
try:
    if not check("starts, and Candela hears of it", lambda: docs, 100) and client.poll() is None:
        # What each thread is waiting for goes into the game's log.
        client.send_signal(signal.SIGQUIT)
    # (Old versions can be in the world before the first document.)
    if docs and not docs[0]["in_world"]:
        check("in the menu", lambda: any(d["in_menu"] and not d["in_world"] for d in docs), 5)
    if through_menu(mc):
        import menu
        menu.join(window())
    if check("joins a world", lambda: docs[-1]["in_world"], 40) and FULLSCREEN:
        time.sleep(3)
        fullscreen(already=True)
        fullscreen()
    elif docs and docs[-1]["in_world"]:
        day = "minecraft:advance_time" if v >= [1, 21, 11] else "doDaylightCycle"
        tell(f"gamerule {day} false")
        tell("time set 6000")
        check("health, food and air", lambda: player("health") == 20 and player("max_health") == 20 and player("food") == 20 and player("air") == 300)
        check("survival", lambda: player("game_mode") == "survival")
        check("overworld and plains", lambda: world("dimension") == "minecraft:overworld" and world("overworld") and world("biome") == "minecraft:plains"
              and docs[-1]["detail"] == "Overworld, Plains")
        check("noon, and light 15", lambda: 6000 <= world("time") <= 6600 and not world("night") and world("light") == 15, 60)
        if v >= [1, 8]:
            # Players sink into soul sand a little, so the feet are inside a dark block.
            at = "execute at Dev run " if v >= [1, 13] else "execute Dev ~ ~ ~ "
            tell(at + "setblock ~ ~-1 ~ minecraft:soul_sand")
            time.sleep(1.5)
            check("light 15 on soul sand", lambda: world("light") == 15, 1)
            tell(at + "setblock ~ ~ ~ minecraft:dirt")
            tell(at + "tp Dev ~ ~1 ~")
        check("nothing covers the game", lambda: not docs[-1]["in_menu"] and not docs[-1]["paused"], 20)
        shot("world")
        # For looking at something by hand: docker exec into the container meanwhile.
        time.sleep(float(os.environ.get("HOLD", 0)))
        if [1, 6] <= v < [26]:
            fullscreen()
        tell("time set 18000")
        check("night", lambda: world("night") and 18000 <= world("time") <= 18600)
        if v >= [1, 4]:
            tell("weather thunder")
            # (Servers up to 1.6.4 only tell the game about the rain.)
            check("thunderstorm" if v >= [1, 7] else "rain", lambda: world("raining") and world("rain") > 0.9
                  and (v < [1, 7] or world("thundering") and world("thunder") > 0.5), 20)
            tell("weather clear")
        if v >= [1, 6]:
            tell("experience add Dev 7 levels" if v >= [1, 13] else "xp 7L Dev")
            check("7 levels", lambda: player("xp_level") == 7)
            effect("night_vision", 60, 0)
            effect("strength", 60, 2)
            check("night vision I and strength III", lambda: docs[-1]["effects"]["night_vision"] == 1 and docs[-1]["effects"]["strength"] == 3
                  and sum(docs[-1]["effects"].values()) == 4)
            effect("absorption", 60, 0)
            check("golden hearts", lambda: player("absorption") == 4)
            tell("effect clear Dev" if v >= [1, 13] else "effect Dev clear" if v >= [1, 8] else "effect Dev 5 0")
            effect("poison", 4, 1)
            check("poison II, which hurts", lambda: docs[-1]["effects"]["poison"] == 2 and docs[-1]["counters"]["damage"] > 0 and player("health") < 20)
        if v >= [1, 8]:
            tell(at + "fill ~ ~ ~ ~ ~1 ~ minecraft:water")
            check("under water", lambda: player("in_water") and player("underwater"))
            tell(at + "fill ~-3 ~ ~-3 ~3 ~2 ~3 minecraft:air")
            until("dry", lambda: not player("in_water"), 5)
            time.sleep(0.5)
            tell(at + "fill ~ ~ ~ ~ ~1 ~ minecraft:lava")
            check("in lava, and burning", lambda: player("in_lava") and player("on_fire"), 15)
            tell(at + "fill ~-3 ~ ~-3 ~3 ~2 ~3 minecraft:air")
            tell("gamemode creative Dev" if v >= [1, 13] else "gamemode 1 Dev")
            check("creative", lambda: player("game_mode") == "creative")
        if v >= [1, 17]:
            tell("gamemode survival Dev")
            tell("execute at Dev run fill ~ ~ ~ ~ ~1 ~ minecraft:powder_snow")
            check("freezing", lambda: player("freezing") > 0.2, 15)
            tell("execute at Dev run fill ~-2 ~ ~-2 ~2 ~2 ~2 minecraft:air")
            tell("gamemode creative Dev")
        if v >= [1, 14]:
            for where, short in (("the_nether", "nether"), ("the_end", "end")):
                tell(f"execute in minecraft:{where} run tp Dev 0 100 0")
                check(short, lambda: world(short) and world("dimension") == f"minecraft:{where}" and not world("overworld") and not world("night")
                      and not world("raining") and world("biome").startswith("minecraft:") and docs[-1]["player"]["health"] > 0, 25)
            tell("execute in minecraft:overworld run tp Dev 0 -58 0" if v >= [1, 18] else "execute in minecraft:overworld run tp Dev 0 6 0")
            check("back in the overworld", lambda: world("overworld"), 25)
        elif v >= [1, 8]:
            tell("execute at Dev run setblock ~ ~ ~ minecraft:nether_portal" if v >= [1, 13] else "execute Dev ~ ~ ~ setblock ~ ~ ~ minecraft:portal")
            check("nether", lambda: world("nether") and world("dimension") == "minecraft:the_nether" and not world("raining") and docs[-1]["detail"] in ("The Nether, Hell", "The Nether"), 30)
        tell("gamemode survival Dev" if v >= [1, 13] else "gamemode 0 Dev")
        until("survival again", lambda: player("game_mode") == "survival", 5)
        if v >= [1, 11]:
            tell("item replace entity Dev weapon.offhand with minecraft:totem_of_undying" if v >= [1, 17] else
                 "replaceitem entity Dev weapon.offhand minecraft:totem_of_undying" if v >= [1, 14] else
                 "replaceitem entity Dev weapon.offhand minecraft:totem_of_undying" if v >= [1, 13] else
                 "replaceitem entity Dev slot.weapon.offhand minecraft:totem_of_undying")
            if v < [1, 12]:
                # Its first name.
                tell("replaceitem entity Dev slot.weapon.offhand minecraft:totem")
            time.sleep(1)
            effect("instant_damage", 1, 6)
            check("a totem saves the player", lambda: docs[-1]["counters"]["totems"] == 1 and docs[-1]["counters"]["deaths"] == 0 and player("health") > 0)
            shot("totem")
            tell("effect clear Dev" if v >= [1, 13] else "effect Dev clear")
        if v >= [1, 8]:
            tell("kill Dev")
        elif v >= [1, 6]:
            effect("instant_damage", 1, 6)
        if v >= [1, 6]:
            check("dead", lambda: player("dead") and docs[-1]["counters"]["deaths"] == 1 and player("health") == 0 and docs[-1]["in_menu"])
            shot("dead")
        lines = (run / "documents.jsonl").read_text().splitlines()
        world_docs = [json.loads(x) for x in lines if '"in_world":true' in x]
        results["documents"] = len(world_docs)
    text = (run / "client.log").read_text(errors="replace")
    for f in (run / "game").rglob("*.log"):
        if f.name != "debug.log":
            text += f.read_text(errors="replace")
    text = text.replace(str(BENCH), "")
    mine = [x for x in text.splitlines() if "candela" in x.lower() and "narrator" not in x.lower() and any(w in x for w in ("ERROR", "WARN", "SEVERE", "Exception"))]
    results["quiet log"] = not mine
    for x in mine[:12]:
        print("    log:", x[:260], flush=True)
    results["played to the end"] = True
    results["settings file"] = (run / "game/config/candela-client.toml").exists()
finally:
    if client.poll() is None:
        shot("end")
    (run / "result.json").write_text(json.dumps({"name": name, "version": version, "seconds": round(time.time() - started), **results}, indent=1))
    client.kill()
    server.kill()
    bad = [k for k, ok in results.items() if ok is False]
    print(f"{name}: {'all good' if not bad and results else 'BAD: ' + ', '.join(bad)} ({time.time() - started:.0f} s)", flush=True)
os._exit(bool(bad))
