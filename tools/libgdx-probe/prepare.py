"""Prepare pinned libGDX probe dependencies without changing the game build."""
import argparse
import hashlib
import json
from pathlib import Path
import platform
import subprocess
import tempfile
from urllib.request import urlopen

HERE = Path(__file__).resolve().parent
CENTRAL = "https://repo.maven.apache.org/maven2/"
TARGETS = ("windows-x64", "linux-x64")


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def host():
    cpu = platform.machine().lower()
    if cpu not in ("amd64", "x86_64"):
        return None
    return {"Windows": "windows-x64", "Linux": "linux-x64"}.get(platform.system())


def prepare(target, offline):
    lock = json.loads((HERE / "dependencies.json").read_text(encoding="utf-8"))
    folder = HERE / "build" / target / "lib"
    folder.mkdir(parents=True, exist_ok=True)
    records = [r for r in lock if r["target"] in ("common", target)]
    for record in records:
        jar = folder / record["path"].rsplit("/", 1)[-1]
        if jar.is_file() and sha256(jar.read_bytes()) == record["sha256"]:
            continue
        if offline:
            raise SystemExit(f"Missing or invalid JAR in offline cache: {jar.name}")
        print(f"Downloading {jar.name}", flush=True)
        with urlopen(CENTRAL + record["path"], timeout=45) as response:
            data = response.read(record["bytes"] + 1)
        if len(data) != record["bytes"] or sha256(data) != record["sha256"]:
            raise SystemExit(f"Invalid size or SHA-256: {jar.name}")
        with tempfile.NamedTemporaryFile(dir=folder, delete=False) as out:
            staged = Path(out.name)
            out.write(data)
        try:
            staged.replace(jar)
        finally:
            staged.unlink(missing_ok=True)
    expected = {r["path"].rsplit("/", 1)[-1] for r in records}
    extra = {p.name for p in folder.iterdir() if p.suffix.lower() == ".jar"} - expected
    if extra:
        raise SystemExit("Unexpected JARs in class path: " + ", ".join(sorted(extra)))
    print(f"OK: {len(records)} verified JARs ({target}): {folder}", flush=True)
    return folder


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target", choices=TARGETS, default=host())
    parser.add_argument("--offline", action="store_true", help="Only check the existing cache")
    smoke = parser.add_mutually_exclusive_group()
    smoke.add_argument("--smoke", action="store_true", help="Start a window and draw one frame")
    smoke.add_argument("--smoke-headless", action="store_true", help="Load gdx natives without OpenGL")
    args = parser.parse_args()
    if not args.target:
        parser.error("Pass --target windows-x64 or --target linux-x64")
    if (args.smoke or args.smoke_headless) and args.target != host():
        parser.error("Smoke test requires the native libraries for this host")
    folder = prepare(args.target, args.offline)
    if args.smoke or args.smoke_headless:
        command = ["java", "-cp", str(folder / "*"), str(HERE / "LibGdxProbe.java")]
        if args.smoke_headless:
            command.append("--headless")
        subprocess.run(command, check=True, timeout=30)


if __name__ == "__main__":
    main()
