#!/usr/bin/env python3
"""Checks every command the rules can produce against a vanilla Minecraft server.

Horizon reimplements vanilla Minecraft 26.3, so the vanilla 26.3 server is the reference for the
command syntax the Horizon mod sends. This script:

1. takes the commands from tools/gen_gametest_data.py (the rules' golden output),
2. writes each one as a function of a data pack, with the mod's #tobeherox:hostile entity tag,
3. starts the vanilla server (downloaded from Mojang and checked against the manifest's SHA-1),
4. stops it once it is up, and fails if the server refused any function.

A function that doesn't parse is not loaded, and the server logs why; nothing is run.
Commands that give the mod's own items are left out: vanilla doesn't have those items.

Usage: tools/check_commands_vanilla.py [version] [workdir]   (default 26.3; Java 25 for 26.x)
"""
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.request
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, "tools"))
from gen_gametest_data import commands  # noqa: E402

MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
NS = "herox_check"


def fetch_json(url):
    with urllib.request.urlopen(url) as r:
        return json.load(r)


def server_jar(version, workdir):
    meta_url = next(v["url"] for v in fetch_json(MANIFEST)["versions"] if v["id"] == version)
    meta = fetch_json(meta_url)
    server = meta["downloads"]["server"]
    jar = os.path.join(workdir, f"server-{version}.jar")
    if not (os.path.exists(jar) and hashlib.sha1(open(jar, "rb").read()).hexdigest() == server["sha1"]):
        with urllib.request.urlopen(server["url"]) as r, open(jar, "wb") as f:
            shutil.copyfileobj(r, f)
    if hashlib.sha1(open(jar, "rb").read()).hexdigest() != server["sha1"]:
        sys.exit(f"{jar}: SHA-1 doesn't match Mojang's manifest")
    return jar


def data_pack_format(jar):
    with zipfile.ZipFile(jar) as z:  # no `unzip` needed (works on Windows too)
        out = z.read("version.json").decode("utf-8")
    return json.loads(out)["pack_version"]["data_major"]


def write_pack(world, fmt, cmds):
    pack = os.path.join(world, "datapacks", NS)
    shutil.rmtree(pack, ignore_errors=True)
    os.makedirs(os.path.join(pack, "data", NS, "function"))
    with open(os.path.join(pack, "pack.mcmeta"), "w") as f:
        json.dump({"pack": {"description": "To Be Hero X command check", "min_format": fmt, "max_format": fmt}}, f)
    tag_dir = os.path.join(pack, "data", "tobeherox", "tags", "entity_type")
    os.makedirs(tag_dir)
    horizon_data = os.path.join(ROOT, "horizon", "data", "tobeherox")
    for name in sorted(os.listdir(os.path.join(horizon_data, "tags", "entity_type"))):
        shutil.copy(os.path.join(horizon_data, "tags", "entity_type", name), tag_dir)
    # X's predicate and dimensions: a file 26.3 can't read makes the whole pack fail to load, which
    # the control function below catches, so this also checks their format.
    for folder in ("predicate", "dimension"):
        shutil.copytree(os.path.join(horizon_data, folder), os.path.join(pack, "data", "tobeherox", folder))
    # A control: this one must be refused, which proves the pack loaded and refusals are seen.
    with open(os.path.join(pack, "data", NS, "function", "control.mcfunction"), "w") as f:
        f.write("this_is_not_a_command\n")
    index = {}
    for i, c in enumerate(cmds):
        name = f"c{i:03d}"
        index[f"{NS}:{name}"] = c
        with open(os.path.join(pack, "data", NS, "function", name + ".mcfunction"), "w", encoding="utf-8") as f:
            f.write(c + "\n")
    return index


def run_server(jar, workdir):
    with open(os.path.join(workdir, "eula.txt"), "w") as f:
        f.write("eula=true\n")
    with open(os.path.join(workdir, "server.properties"), "w") as f:
        f.write("level-type=minecraft\\:flat\nonline-mode=false\nspawn-protection=0\ngenerate-structures=false\n")
    proc = subprocess.Popen(
        ["java", "-Xmx2G", "-jar", jar, "--nogui"], cwd=workdir,
        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8",
    )
    log = []
    for line in proc.stdout:
        log.append(line.rstrip("\n"))
        if re.search(r"\]: Done \(", line):
            proc.stdin.write("stop\n")
            proc.stdin.flush()
    proc.wait()
    return log


def main():
    version = sys.argv[1] if len(sys.argv) > 1 else "26.3"
    workdir = sys.argv[2] if len(sys.argv) > 2 else tempfile.mkdtemp(prefix="herox-vanilla-")
    os.makedirs(workdir, exist_ok=True)
    cmds = [c for c in commands() if not c.startswith("give @s tobeherox:")]
    jar = server_jar(version, workdir)
    index = write_pack(os.path.join(workdir, "world"), data_pack_format(jar), cmds)
    log = run_server(jar, workdir)
    if not any("Done (" in line for line in log):
        print("\n".join(log[-40:]))
        sys.exit("the server didn't start")
    text = "\n".join(log)
    if f"{NS}:control" not in text:
        print("\n".join(log[-40:]))
        sys.exit("the control function wasn't refused: the data pack didn't load, so nothing was checked")
    failed = sorted(set(re.findall(rf"({NS}:c\d{{3}})", text)))
    for name in failed:
        print(f"REFUSED {name}: {index[name]}")
        for i, line in enumerate(log):
            if name in line:
                print("   " + "\n   ".join(log[i:i + 3]))
                break
    print(f"{len(cmds) - len(failed)} of {len(cmds)} commands load on vanilla {version}")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
