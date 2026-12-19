"""Build and check the Swing game. Pass --windows for the portable x64 bundle."""
import argparse
import hashlib
import os
from pathlib import Path
import struct
import subprocess
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parent
BUILD = ROOT / "build"
JRE = "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jre_x64_windows_hotspot_21.0.13.1_2.zip"
SHA256 = "e15ee1e54a5a3b38027a09cedfa87bc3348d7dd3ce50866dd3d9671d7fffc6c1"


def run(*args):
    subprocess.run(args, check=True)


def add(archive, name, data):
    entry = zipfile.ZipInfo(name, (2025, 1, 1, 0, 0, 0))
    entry.create_system = 3
    entry.external_attr = 0o100644 << 16
    archive.writestr(entry, data, compress_type=zipfile.ZIP_DEFLATED, compresslevel=7)


def compile_java(classes, source, classpath):
    files = sorted(Path(source).rglob("*.java"))
    run("javac", "--release", "21",
        "-encoding", "UTF-8", "-classpath", classpath, "-d", classes, *files)


def build(tmp):
    classes = tmp / "classes"
    compile_java(classes, "src/main/java", classes)
    with zipfile.ZipFile(BUILD / "game.jar", "w") as jar:
        add(jar, "META-INF/MANIFEST.MF", b"Manifest-Version: 1.0\r\nMain-Class: GamePackage.Game\r\n\r\n")
        for path in sorted(classes.rglob("*.class")):
            add(jar, path.relative_to(classes).as_posix(), path.read_bytes())
        resources = ROOT / "src/main/resources"
        for path in sorted(resources.rglob("*")):
            if path.is_file():
                add(jar, path.relative_to(resources).as_posix(), path.read_bytes())
    tests = tmp / "tests"
    compile_java(tests, "src/test/java", BUILD / "game.jar")
    cp = os.pathsep.join(map(str, (tests, BUILD / "game.jar")))
    for name in ("MissionTest", "TechnologyTest", "HumanTierTest", "FactionLabelsTest", "TownHallTest", "TownHallEntranceTest", "SideColorsTest", "RuinsTest", "BuildingDamageTest", "RepairTest", "WorkerModelTest", "WorkerVisualTest", "WorkerStrikeTest", "WorkerFaceTest", "WorkerRemainsTest", "ApprovedGuardModelTest", "ArcherLiveTest", "BowArtTest", "CurrentHumanModelsTest", "GuardRemainsTest", "ArcherRemainsTest", "RemainsArtTest", "HumanAnimationTest", "ElevationTest", "TerrainCoreTest", "SurfaceProbe", "MapEditorTest", "GeneratedTerracesTest", "CompactHudTest", "CameraTest", "GaitTest",
                 "MobilizationTest", "HealingTest", "LeifPortraitTest", "ContactSheet"):
        run("java", "-Xmx512m", "-ea", "-Djava.awt.headless=true", "-cp", cp, "GamePackage." + name)
    if args.hall_yard_checks:
        headless = ("java", "-Xmx512m", "-ea", "-Djava.awt.headless=true",
                    "-Dtesil.experimentalHallYard=true", "-cp", cp)
        for probe in ("YardDepthTest", "YardBellTest"):
            run(*headless, "GamePackage." + probe)
        run(*headless, "GamePackage.HallLifecycleProbe", str(BUILD / "hall-lifecycle-qa"))
    if args.ui:
        for probe in ("MinimapProbe","SideColorsProbe","InputProbe","EditorProbe","MapEditorProbe","CameraInputProbe"):
            run(os.getenv("DESKTOP_JAVA", "java"), "-ea", "-Dtesil.testProfile=true", "-Duser.home=" + str(tmp / probe),
                "-cp", cp, "GamePackage." + probe)
        for phase in ("write", "read"):
            run(os.getenv("DESKTOP_JAVA", "java"), "-ea", "-Duser.home=" + str(tmp),
                "-cp", cp, "GamePackage.WindowTest", phase)


def package(tmp):
    runtime = BUILD / "runtime.zip"
    if not runtime.exists():
        urllib.request.urlretrieve(JRE, tmp / "download.zip")
        (tmp / "download.zip").replace(runtime)
    if hashlib.sha256(runtime.read_bytes()).hexdigest() != SHA256:
        raise ValueError("Invalid runtime.zip checksum. Remove build/runtime.zip and rebuild.")
    icon = (BUILD / "icon.png").read_bytes()
    (tmp / "icon.ico").write_bytes(struct.pack("<HHHBBBBHHII", 0, 1, 1, 144, 144, 0, 0, 1, 32, len(icon), 22) + icon)
    (tmp / "icon.rc").write_text('1 ICON "icon.ico"\n1 24 "Tesiliset.manifest"\n', encoding="ascii")
    run("x86_64-w64-mingw32-windres", "-I", tmp, "-I", "packaging", tmp / "icon.rc", tmp / "icon.o")
    run("x86_64-w64-mingw32-gcc", "-Os", "-municode", "-mwindows", "-s",
        "-Wl,--no-insert-timestamp", "packaging/launcher.c", tmp / "icon.o", "-o", tmp / "Tesiliset.exe")
    dest = BUILD / "Tesiliset-Windows-x64.zip"
    with zipfile.ZipFile(dest, "w") as out, zipfile.ZipFile(runtime) as jre:
        add(out, "Tesiliset.exe", (tmp / "Tesiliset.exe").read_bytes())
        add(out, "game.jar", (BUILD / "game.jar").read_bytes())
        guide = "Начните здесь.txt"
        add(out, guide, (ROOT / "packaging" / guide).read_text(encoding="utf-8").replace("\n", "\r\n").encode("utf-8-sig"))
        for path in sorted(jre.namelist()):
            if not path.endswith("/"):
                add(out, "runtime/" + path.split("/", 1)[1], jre.read(path))
    with zipfile.ZipFile(dest) as out:
        if out.testzip() or "runtime/bin/javaw.exe" not in out.namelist():
            raise ValueError("Incomplete bundle")
    print(dest, hashlib.sha256(dest.read_bytes()).hexdigest())


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--windows", action="store_true")
    parser.add_argument("--ui", action="store_true")
    parser.add_argument("--hall-yard-checks", action="store_true",
                        help="also check the experimental T1 bell, damage, and ruin lifecycle")
    args = parser.parse_args()
    os.chdir(ROOT)
    BUILD.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=BUILD) as directory:
        build(Path(directory))
        if args.windows:
            package(Path(directory))
