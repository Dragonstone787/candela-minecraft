#!/usr/bin/env python3
"""Installs Minecraft with Forge, NeoForge, Fabric or Quilt the way a launcher does, for the test bench.

    install.py forge-1.20.1 fabric-1.21.1 ...     or: install.py all | forge | neoforge | fabric | quilt

Everything goes into $CANDELA_BENCH: Java, the lists of versions, and Minecraft's folder (game). Sounds are left out.
"""
import concurrent.futures as cf
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

BENCH = Path(os.environ.get("CANDELA_BENCH", Path.home() / ".cache/candela-minecraft-bench"))
GAME, META, LIBS = BENCH / "game", BENCH / "meta", BENCH / "game/libraries"
MOJANG = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
FORGE = "https://maven.minecraftforge.net/net/minecraftforge/forge"
NEOFORGE = "https://maven.neoforged.net/releases/net/neoforged"
# These two have no installer worth the name: the version's profile comes ready from a server.
PROFILES = {"fabric": "https://meta.fabricmc.net/v2/versions", "quilt": "https://meta.quiltmc.org/v3/versions"}
MAVENS = ["https://libraries.minecraft.net/", "https://maven.minecraftforge.net/",
          "https://maven.neoforged.net/releases/", "https://repo1.maven.org/maven2/"]


def key(version):
    return [int(n) for n in re.findall(r"\d+", version)]


def curl(url, *args):
    # Old profiles still have http addresses. All of these servers have https.
    url = re.sub(r"^http://", "https://", url)
    return subprocess.run(["curl", "-sfL", "--proto", "=https", "--proto-redir", "=https", "--retry", "2", "--max-time", "120", *args, url],
                          stdout=subprocess.PIPE)


def fetch(url, path, checksums=()):
    """Downloads url to path unless it's there already. False when the server doesn't have it.

    checksums is what the file may have, SHA-1 or SHA-256. A file with another one isn't kept."""
    path = Path(path)
    checksums = [checksums] if isinstance(checksums, str) else checksums
    if path.exists() and path.stat().st_size and (not checksums or digest(path, checksums[0]) in checksums):
        return True
    path.parent.mkdir(parents=True, exist_ok=True)
    part = path.with_name(f"{path.name}.{os.getpid()}.{id(url)}.part")
    if curl(url, "-o", part).returncode:
        part.unlink(missing_ok=True)
        return False
    if checksums and digest(part, checksums[0]) not in checksums:
        part.unlink()
        raise ValueError(f"{url} has another checksum than it should")
    part.replace(path)
    return True


def digest(path, like):
    """The file's checksum, of the same kind as the one given."""
    return hashlib.new("sha256" if len(like) == 64 else "sha1", Path(path).read_bytes()).hexdigest()


def fetch_maven(url, path, checksums=()):
    """Downloads a file from a Maven server, which has the checksum beside it if it isn't known already."""
    path = Path(path)
    if path.exists() and path.stat().st_size:
        return True
    if not checksums:
        checksums = re.findall(r"^[0-9a-f]{40}\b", curl(f"{url}.sha1").stdout.decode(errors="replace").strip().lower())
    return bool(checksums) and fetch(url, path, checksums)


def versions():
    """{"forge-1.20.1": installer address, ...}: the newest build for each Minecraft version that has an installer.

    For Fabric and Quilt it's the address of the profile."""
    META.mkdir(parents=True, exist_ok=True)
    fetch(MOJANG, META / "mojang.json")
    fetch(f"{FORGE}/maven-metadata.xml", META / "forge.xml")
    fetch(f"{NEOFORGE}/neoforge/maven-metadata.xml", META / "neo.xml")
    fetch(f"{NEOFORGE}/forge/maven-metadata.xml", META / "neo1201.xml")
    for loader, url in PROFILES.items():
        fetch(f"{url}/game", META / f"{loader}-games.json")
        fetch(f"{url}/loader", META / f"{loader}-loaders.json")
        fetch(f"{url}/intermediary", META / f"{loader}-names.json")
    known = {v["id"] for v in json.loads((META / "mojang.json").read_text())["versions"]}
    read = lambda name: re.findall(r"<version>([^<]+)", (META / name).read_text())
    newest = {}
    for v in read("forge.xml"):
        mc = v.split("-")[0]
        if mc in known and key(mc) >= [1, 7, 10]:
            newest.setdefault(f"forge-{mc}", []).append((key(v.split("-")[1]), f"{FORGE}/{v}/forge-{v}-installer.jar"))
    for v in read("neo1201.xml"):
        if v.startswith("1.20.1-"):
            newest.setdefault("neoforge-1.20.1", []).append(
                (key(v.split("-")[1]), f"{NEOFORGE}/forge/{v}/forge-{v}-installer.jar"))
    for v in read("neo.xml"):
        n = key(v.split("-")[0])
        if n[0] < 20 or "+" in v:
            continue  # April's joke versions and snapshots
        mc = f"1.{n[0]}.{n[1]}" if n[0] < 26 else f"{n[0]}.{n[1]}.{n[2]}"
        newest.setdefault(f"neoforge-{mc.removesuffix('.0')}", []).append(
            (key(v), f"{NEOFORGE}/neoforge/{v}/neoforge-{v}-installer.jar"))
    for loader, url in PROFILES.items():
        builds = [b["version"] for b in json.loads((META / f"{loader}-loaders.json").read_text())]
        build = max((b for b in builds if "-" not in b), key=key)
        # Quilt lists new versions of the game before it can start them. Then it has neither names nor a profile.
        ready = {n["version"] for n in json.loads((META / f"{loader}-names.json").read_text())}
        for g in json.loads((META / f"{loader}-games.json").read_text()):
            profile = f"{url}/loader/{g['version']}/{build}/profile/json"
            if g["stable"] and g["version"] in known and (g["version"] in ready or curl(profile).returncode == 0):
                newest[f"{loader}-{g['version']}"] = [(key(build), profile)]
    return {k: max(v)[1] for k, v in sorted(newest.items(), key=lambda kv: (kv[0].split("-")[0], key(kv[0])))}


def maven_path(name):
    name, _, ext = name.partition("@")
    group, artifact, version, *cls = name.split(":")
    return f"{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}{'-' + cls[0] if cls else ''}.{ext or 'jar'}"


def for_linux(lib):
    allowed = "rules" not in lib
    for rule in lib.get("rules", []):
        if "os" not in rule or rule["os"].get("name") == "linux":
            allowed = rule["action"] == "allow"
    return allowed


def library(lib):
    """Downloads one library; gives its path (None for one another system uses) and whether it's an archive of natives."""
    if not for_linux(lib):
        return []
    out, downloads = [], lib.get("downloads", {})
    natives = lib.get("natives", {}).get("linux")
    if natives:
        natives = natives.replace("${arch}", "64")
        d = downloads.get("classifiers", {}).get(natives)
        path = d["path"] if d and "path" in d else maven_path(f"{lib['name']}:{natives}")
        if (d and fetch(d["url"], LIBS / path, d["sha1"])) or any(fetch_maven(m + path, LIBS / path) for m in MAVENS):
            out.append((LIBS / path, True))
    if "artifact" in downloads or not natives:
        d = downloads.get("artifact")
        path = d["path"] if d else maven_path(lib["name"])
        if d and d["url"]:
            assert fetch(d["url"], LIBS / path, d["sha1"]), d["url"]
        else:
            # Old Forge has a list of checksums, Fabric one of each kind, and for the rest the server is asked.
            checksums = lib.get("checksums") or [lib[k] for k in ("sha1",) if k in lib]
            servers = [lib.get("url", MAVENS[0]).rstrip("/") + "/", *MAVENS]
            if not any(fetch_maven(m + path, LIBS / path, checksums) for m in servers):
                raise FileNotFoundError(f"no server has {lib['name']} with a checksum")
        out.append((LIBS / path, False))
    return out


def libraries(libs):
    with cf.ThreadPoolExecutor(8) as ex:
        return [x for r in ex.map(library, libs) for x in r]


def vanilla(mc):
    entry = next(v for v in json.loads((META / "mojang.json").read_text())["versions"] if v["id"] == mc)
    folder = GAME / "versions" / mc
    fetch(entry["url"], folder / f"{mc}.json", entry["sha1"])
    info = json.loads((folder / f"{mc}.json").read_text())
    for side, name in (("client", f"{mc}.jar"), ("server", "server.jar")):
        if side in info["downloads"]:
            d = info["downloads"][side]
            assert fetch(d["url"], folder / name, d["sha1"]), (mc, side)
    libraries(info["libraries"])
    index = info["assetIndex"]
    path = GAME / "assets/indexes" / f"{index['id']}.json"
    fetch(index["url"], path, index["sha1"])
    objects = json.loads(path.read_text())["objects"]
    want = {o["hash"] for n, o in objects.items() if not n.endswith((".ogg", ".mus", ".wav")) and not re.search(r"lang/(?!en_us)", n, re.I)}
    with cf.ThreadPoolExecutor(8) as ex:
        list(ex.map(lambda h: fetch(f"https://resources.download.minecraft.net/{h[:2]}/{h}", GAME / "assets/objects" / h[:2] / h), want))
    return info


def install(name, url):
    loader, mc = name.split("-", 1)
    done = BENCH / "installed" / name
    if done.exists():
        return done.read_text()
    vanilla(mc)
    if loader in PROFILES:
        info = json.loads(curl(url).stdout)
        folder = GAME / "versions" / info["id"]
        folder.mkdir(parents=True, exist_ok=True)
        (folder / f"{info['id']}.json").write_text(json.dumps(info))
        libraries(info["libraries"])
        done.parent.mkdir(exist_ok=True)
        done.write_text(info["id"])
        return info["id"]
    jar = META / "installers" / f"{name}.jar"
    assert fetch_maven(url, jar), url
    z = zipfile.ZipFile(jar)
    profile = json.loads(z.read("install_profile.json"))
    if "versionInfo" in profile:  # up to 1.12.2: a list of libraries, and Forge itself in the installer
        info, target = profile["versionInfo"], profile["install"]
        version = info["id"]
        path = LIBS / maven_path(target["path"])
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(z.read(target["filePath"]))
        folder = GAME / "versions" / version
        folder.mkdir(parents=True, exist_ok=True)
        (folder / f"{version}.json").write_text(json.dumps(info))
        libraries([lib for lib in info["libraries"] if lib["name"] != target["path"]])
    else:
        info = json.loads(z.read(profile["json"].lstrip("/")))
        version = info["id"]
        named = [lib for lib in info["libraries"] + profile["libraries"] if lib.get("downloads", {}).get("artifact", {}).get("url")]
        libraries(named)
        runs = java_for(mc) if key(mc) >= [1, 17] else BENCH / "jdk/jre8"
        r = subprocess.run([runs / "bin/java", "-jar", jar, "--installClient", GAME], cwd=META / "installers",
                           stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, timeout=600)
        (META / "installers" / f"{name}.log").write_text(r.stdout)
        assert r.returncode == 0, f"{name}: the installer failed, see {name}.log"
    done.parent.mkdir(exist_ok=True)
    done.write_text(version)
    return version


ADOPTIUM = "https://api.adoptium.net/v3/assets"
WHICH = "architecture=x64&os=linux&image_type=jre&vendor=eclipse"
JAVAS = {f"jre{n}": f"{ADOPTIUM}/latest/{n}/hotspot?{WHICH}" for n in (8, 17, 21, 25)}
# Forge for 1.16.3 and 1.16.4 only starts with a Java 8 from before 2022, like the one in the Minecraft Launcher.
JAVAS["jre8-old"] = f"{ADOPTIUM}/version/jdk8u312-b07?{WHICH}&jvm_impl=hotspot"


def java(name):
    """Fetches the Java that some of the versions need."""
    home = BENCH / "jdk" / name
    if home.exists():
        return
    archive = META / f"{name}.tar.gz"
    build = json.loads(curl(JAVAS[name]).stdout)[0]
    package = (build.get("binary") or build["binaries"][0])["package"]
    assert fetch(package["link"], archive, package["checksum"]), package["link"]
    part = home.with_name(f"{name}.part")
    shutil.rmtree(part, ignore_errors=True)
    part.mkdir(parents=True)
    subprocess.run(["tar", "-xzf", archive, "-C", part, "--strip-components=1"], check=True)
    part.rename(home)
    archive.unlink()


def java_for(mc):
    v = key(mc)
    return BENCH / "jdk" / ("jre8-old" if v in ([1, 16, 3], [1, 16, 4]) else "jre8" if v < [1, 17] else "jre17" if v < [1, 20, 5]
                            else "jre21" if v < [26] else "jre25")


if __name__ == "__main__":
    with cf.ThreadPoolExecutor(6) as ex:
        list(ex.map(java, JAVAS))
    known = versions()
    names = [n for a in sys.argv[1:] for n in ([a] if "-" in a else [k for k in known if a in ("all", k.split("-")[0])])]
    GAME.mkdir(parents=True, exist_ok=True)
    (GAME / "launcher_profiles.json").exists() or (GAME / "launcher_profiles.json").write_text('{"profiles":{}}')
    bad = 0
    with cf.ThreadPoolExecutor(int(os.environ.get("JOBS", 6))) as ex:
        jobs = {ex.submit(install, n, known[n]): n for n in names}
        for j in cf.as_completed(jobs):
            try:
                print(jobs[j], j.result(), flush=True)
            except Exception as e:  # noqa: BLE001 - the others go on
                bad += 1
                print(f"{jobs[j]}: {type(e).__name__}: {e}", flush=True)
    sys.exit(bool(bad))
