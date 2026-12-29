#!/usr/bin/env python3
"""Starts dedicated servers with the mod in their mods folder, where it has nothing to do and must not disturb.

    server.py forge-1.12.2 fabric-1.21.1 ...

Forge's and NeoForge's servers are installed with their own installers (that needs the internet). Each is started in a
container without a network.
"""
import concurrent.futures as cf
import json
import os
import re
import shutil
import subprocess
import sys

from install import BENCH, GAME, LIBS, META, PROFILES, java_for, maven_path
from play import BUILT


def install(name, home):
    if (home / "installed").exists():
        return
    loader, mc = name.split("-", 1)
    home.mkdir(parents=True, exist_ok=True)
    (home / "eula.txt").write_text("eula=true\n")
    (home / "server.properties").write_text("online-mode=false\nlevel-type=flat\nview-distance=3\n")
    if loader in PROFILES:
        shutil.copy(GAME / "versions" / mc / "server.jar", home)
        (home / "installed").write_text("")
        return
    # Old installers fetch the game's server from an address that is gone, unless it's there already.
    shutil.copy(GAME / "versions" / mc / "server.jar", home / f"minecraft_server.{mc}.jar")
    log = home / "install.log"
    with log.open("wb") as f:
        subprocess.run([java_for(mc) / "bin/java", "-Djava.awt.headless=true", "-jar", META / "installers" / f"{name}.jar", "--installServer"],
                       cwd=home, stdout=f, stderr=subprocess.STDOUT, timeout=600)
    (home / "installed").write_text("")


def start(name):
    home, (loader, mc) = BENCH / "servers" / name, name.split("-", 1)
    install(name, home)
    shutil.rmtree(home / "mods", ignore_errors=True)
    (home / "mods").mkdir()
    shutil.copy(BUILT, home / "mods")
    args = next(iter(sorted(home.glob("libraries/net/*forge*/**/unix_args.txt"))), None)
    if loader in PROFILES:
        version = (BENCH / "installed" / name).read_text()
        profile = json.loads((GAME / "versions" / version / f"{version}.json").read_text())
        libs = [str(LIBS / maven_path(lib["name"])) for lib in profile["libraries"]]
        run = [f"-D{key}.gameJarPath=server.jar" for key in ("fabric", "loader")]
        run += ["-cp", ":".join([*libs, "server.jar"]), profile["mainClass"].replace("KnotClient", "KnotServer")]
    elif args:
        run = [f"@{args.relative_to(home)}"]
    else:
        run = ["-jar", next(p.name for p in sorted(home.glob("*forge*.jar")) if "installer" not in p.name)]
    java = java_for(mc) / "bin/java"
    inside = f"cd {home} && (for i in $(seq 600); do grep -q 'Done (' server.log && break; sleep 0.2; done; echo stop) | timeout 150 {java} -Xmx1500M {' '.join(run)} nogui > server.log 2>&1"
    (home / "server.log").write_text("")
    subprocess.run(["docker", "run", "--rm", "--network", "none", "--cpus", "3", "--memory", "4g", "--user", f"{os.getuid()}:{os.getgid()}",
                    "-e", "HOME=/tmp/home", "-v", f"{BENCH}:{BENCH}", "candela-minecraft-test", "sh", "-c", inside])
    log = (home / "server.log").read_text(errors="replace").replace(str(BENCH), "")
    done = re.search(r"Done \([^)]*\)", log)
    bad = [x for x in log.splitlines() if "candela" in x.lower() and re.search(r"ERROR|WARN|SEVERE|Exception|FATAL", x)]
    return name, done and done[0], bad


if __name__ == "__main__":
    failed = False
    with cf.ThreadPoolExecutor(int(os.environ.get("JOBS", 3))) as ex:
        for name, done, bad in ex.map(start, sys.argv[1:]):
            failed |= not done or bool(bad)
            print(f"{name}: {done or 'DID NOT START'}{', quiet' if not bad else ''}", *(f"\n    {x[:240]}" for x in bad[:6]), flush=True)
    sys.exit(failed)
