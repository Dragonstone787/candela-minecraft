#!/usr/bin/env python3
"""Starts Forge and NeoForge servers with the mod in their mods folder, where it has nothing to do and must not disturb.

    server.py forge-1.12.2 neoforge-1.21.1 ...

Each server is installed with its own installer (that needs the internet) and started in a container without a network.
"""
import concurrent.futures as cf
import os
import re
import shutil
import subprocess
import sys

from install import BENCH, GAME, META, java_for
from play import BUILT


def install(name, home):
    if (home / "installed").exists():
        return
    mc = name.split("-", 1)[1]
    home.mkdir(parents=True, exist_ok=True)
    # Old installers fetch the game's server from an address that is gone, unless it's there already.
    shutil.copy(GAME / "versions" / mc / "server.jar", home / f"minecraft_server.{mc}.jar")
    if mc == "1.5.2":
        # This Forge looks for the game under a plain name, and for its libraries under their old ones.
        shutil.copy(GAME / "versions" / mc / "server.jar", home / "minecraft_server.jar")
        (home / "lib").mkdir(exist_ok=True)
        shutil.copy(GAME / "fmllibs/deobfuscation_data_1.5.2.zip", home / "lib")
    java = java_for(mc) if java_for(mc).name not in ("jre7",) else BENCH / "jdk/jre8"
    log = home / "install.log"
    with log.open("wb") as f:
        subprocess.run([java / "bin/java", "-Djava.awt.headless=true", "-jar", META / "installers" / f"{name}.jar", "--installServer"],
                       cwd=home, stdout=f, stderr=subprocess.STDOUT, timeout=600)
    for lib in home.glob("libraries/**/*.jar") if mc == "1.5.2" else ():
        old = {"argo-3.2-small": "argo-small-3.2", "scala-library-2.10.0-custom": "scala-library"}.get(lib.stem, lib.stem)
        shutil.copy(lib, home / "lib" / f"{old}.jar")
    (home / "eula.txt").write_text("eula=true\n")
    (home / "server.properties").write_text("online-mode=false\nlevel-type=flat\nview-distance=3\n")
    (home / "installed").write_text("")


def start(name):
    home, mc = BENCH / "servers" / name, name.split("-", 1)[1]
    install(name, home)
    shutil.rmtree(home / "mods", ignore_errors=True)
    (home / "mods").mkdir()
    shutil.copy(BUILT, home / "mods")
    args = next(iter(sorted(home.glob("libraries/net/*forge*/**/unix_args.txt"))), None)
    if args:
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
