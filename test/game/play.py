#!/usr/bin/env python3
"""Plays installed versions with the mod, each in a container of its own.

    play.py forge-1.20.1 neoforge-1.21.1 ...     or: play.py all | forge | neoforge

$CANDELA_JAR is the jar (build/libs' newest without it), $JOBS how many run at once.
"""
import concurrent.futures as cf
import os
import shutil
import subprocess
import sys
from pathlib import Path

from install import BENCH, key

HERE = Path(__file__).resolve().parent
BUILT = Path(os.environ.get("CANDELA_JAR") or max((HERE / "../../build/libs").glob("*.jar"), key=lambda p: p.stat().st_mtime)).resolve()
# A copy, so a build in the meantime doesn't change what is being tested.
JAR = BENCH / "jar" / str(os.getpid()) / BUILT.name


def play(name):
    # The container's name is the lock: Docker refuses a second one, and two games would share one folder.
    out = BENCH / "runs" / f"{name}.txt"
    out.parent.mkdir(exist_ok=True)
    with out.open("wb") as f:
        code = subprocess.run(["docker", "run", "--rm", "--network", "none", "--cpus", "5", "--memory", "6g", "--name", f"candela-play-{name}",
                               "--user", f"{os.getuid()}:{os.getgid()}", "-e", "HOME=/tmp/home", "-e", f"CANDELA_BENCH={BENCH}", "-e", f"CANDELA_JAR={JAR}", "-e", "HOLD", "-e", "FULLSCREEN",
                               "-v", f"{BENCH}:{BENCH}", "-v", f"{HERE}:{HERE}:ro", "-v", f"{JAR}:{JAR}:ro",
                               "candela-minecraft-test", "timeout", "420", "python3", f"{HERE}/inside.py", name], stdout=f, stderr=subprocess.STDOUT).returncode
    return name, code, out.read_text(errors="replace").splitlines()


if __name__ == "__main__":
    known = sorted((p.name for p in (BENCH / "installed").iterdir()), key=lambda n: (n.split("-")[0], key(n)))
    names = [n for a in sys.argv[1:] for n in ([k for k in known if a == "all" or k.startswith(a + "-")] if a in ("all", "forge", "neoforge") else [a])]
    JAR.parent.mkdir(parents=True)
    shutil.copy(BUILT, JAR)
    bad = 0
    with cf.ThreadPoolExecutor(int(os.environ.get("JOBS", 3))) as ex:
        for name, code, lines in ex.map(play, names):
            bad += code != 0
            print("\n".join(lines) if len(names) == 1 else lines[-1] if lines else f"{name}: no output ({code})", flush=True)
    shutil.rmtree(JAR.parent)
    sys.exit(bool(bad))
