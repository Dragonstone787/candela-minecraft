"""Builds the command a launcher would start an installed version with."""
import json
import os
import re
import zipfile
from pathlib import Path

from install import GAME, LIBS, for_linux, java_for, key, maven_path


def merged(version):
    info = json.loads((GAME / "versions" / version / f"{version}.json").read_text())
    if "inheritsFrom" not in info:
        return info, [version]
    parent, chain = merged(info["inheritsFrom"])
    out = {**parent, **info}
    out["libraries"] = info["libraries"] + parent["libraries"]
    if "arguments" in parent and "arguments" in info:
        out["arguments"] = {k: parent["arguments"].get(k, []) + info["arguments"].get(k, []) for k in ("jvm", "game")}
    return out, [version, *chain]


def flat(args):
    for a in args:
        if isinstance(a, str):
            yield a
        elif for_linux(a) and all("features" not in r and "arch" not in r.get("os", {}) for r in a["rules"]):
            yield from [a["value"]] if isinstance(a["value"], str) else a["value"]


def through_menu(name):
    """Told to join a server at the start, the game does so before it has loaded its blocks. With Fabric and Quilt it
    crashes then, 1.14.2 with Forge often misses the ground, and Forge for 1.15 and 1.15.1 joins again and again. From
    1.20 on the game waits."""
    loader, mc = name.split("-", 1)
    return key(mc) < [1, 20] if loader in ("fabric", "quilt") else key(mc) in ([1, 14, 2], [1, 15], [1, 15, 1])


def command(name, version, run, extra_jvm=()):
    mc = name.split("-", 1)[1]
    info, chain = merged(version)
    natives = run / "natives"
    natives.mkdir(parents=True, exist_ok=True)
    paths, seen = [], set()
    for lib in info["libraries"]:
        if not for_linux(lib):
            continue
        group, artifact, _, *cls = lib["name"].split("@")[0].split(":")
        if "natives" in lib:
            c = lib["natives"].get("linux", "").replace("${arch}", "64")
            jar = LIBS / maven_path(f"{lib['name']}:{c}")
            if c and jar.exists():
                with zipfile.ZipFile(jar) as z:
                    z.extractall(natives, [n for n in z.namelist() if n.endswith(".so")])
            if "artifact" not in lib.get("downloads", {"artifact": 1}):
                continue
        if (group, artifact, *cls) in seen:
            continue
        seen.add((group, artifact, *cls))
        if artifact == "patchy" and name.startswith("quilt-") and [1, 17] <= key(mc) < [1, 18, 2]:
            # Mojang's list of blocked servers. Quilt 0.30.2 loads it twice in these versions, and then the game can't
            # join any server, without mods either.
            continue
        path = LIBS / maven_path(lib["name"])
        if path.exists():
            paths.append(path)
    main = GAME / "versions" / version / f"{version}.jar"
    if not main.exists():
        os.link(GAME / "versions" / mc / f"{mc}.jar", main)
    paths.append(main)
    values = {
        "auth_player_name": "Dev", "version_name": version, "game_directory": run / "game", "assets_root": GAME / "assets",
        "game_assets": GAME / "assets/virtual/legacy", "assets_index_name": info.get("assets", "legacy"),
        "auth_uuid": "00000000-0000-3000-8000-000000000001", "auth_access_token": "0", "auth_session": "-", "user_properties": "{}",
        "user_type": "legacy", "version_type": "test", "clientid": "0", "auth_xuid": "0", "natives_directory": natives,
        "launcher_name": "bench", "launcher_version": "1", "classpath": ":".join(map(str, paths)), "classpath_separator": ":",
        "library_directory": LIBS, "primary_jar_name": main.name, "primary_jar": main,
    }
    fill = lambda a: re.sub(r"\$\{(\w+)\}", lambda m: str(values.get(m[1], m[0])), a)
    if "arguments" in info:
        jvm, game = list(flat(info["arguments"].get("jvm", []))), list(flat(info["arguments"]["game"]))
    else:
        jvm, game = [], info["minecraftArguments"].split()
    if "-cp" not in jvm:
        jvm += ["-Djava.library.path=${natives_directory}", "-cp", "${classpath}"]
    v = key(mc)
    if v >= [1, 20]:
        game += ["--quickPlayMultiplayer", "127.0.0.1:25565"]
    elif not through_menu(name):
        game += ["--server", "127.0.0.1", "--port", "25565"]
    java = java_for(mc) / "bin/java"
    # An early Forge for 1.20.3 looks for it beside the game otherwise.
    jvm.append("-DlibraryDirectory=${library_directory}")
    return [str(java), "-Xmx2G", "-XX:ActiveProcessorCount=4", *extra_jvm, *map(fill, jvm), info["mainClass"], *map(fill, game)]
