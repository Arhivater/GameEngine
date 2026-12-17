"""Check a Tesiliset Windows x64 ZIP without extracting or launching it."""
import argparse
import hashlib
import io
from pathlib import Path
import struct
from zipfile import BadZipFile, ZipFile

EXE = "Tesiliset.exe"
GAME = "game.jar"
JAVA = "runtime/bin/javaw.exe"
VM = "runtime/bin/server/jvm.dll"
MANIFEST = "META-INF/MANIFEST.MF"


def sha256(path):
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def validate_zip(archive, required):
    names = archive.namelist()
    if len(set(names)) != len(names):
        raise ValueError("Duplicate archive entry")
    missing = set(required) - set(names)
    if missing:
        raise ValueError("Missing: " + ", ".join(sorted(missing)))
    corrupt = archive.testzip()
    if corrupt:
        raise ValueError("Bad CRC: " + corrupt)


def check_x64(archive, member):
    with archive.open(member) as stream:
        header = stream.read(64)
        if len(header) != 64 or header[:2] != b"MZ":
            raise ValueError(f"{member}: missing DOS header")
        offset = struct.unpack_from("<I", header, 60)[0]
        if not 64 <= offset <= min(1024 * 1024, archive.getinfo(member).file_size - 6):
            raise ValueError(f"{member}: invalid PE header offset")
        stream.seek(offset)
        pe = stream.read(6)
    if pe[:4] != b"PE\0\0" or pe[4:6] != b"\x64\x86":
        raise ValueError(f"{member}: expected Windows x64 PE (AMD64)")


def check(path, classes):
    with ZipFile(path) as archive:
        validate_zip(archive, (EXE, GAME, JAVA, VM))
        for member in (EXE, JAVA, VM):
            check_x64(archive, member)
        with ZipFile(io.BytesIO(archive.read(GAME))) as jar:
            validate_zip(jar, [MANIFEST, "GamePackage/Game.class",
                               *(name.replace(".", "/") + ".class" for name in classes)])
            manifest = jar.read(MANIFEST).decode("utf-8").replace("\r\n", "\n")
            main = manifest.split("\n\n", 1)[0].splitlines()
            if "Main-Class: GamePackage.Game" not in main:
                raise ValueError("Unexpected game.jar Main-Class")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    parser.add_argument("--require-class", action="append", default=[], metavar="CLASS",
                        help="Also require a fully qualified class name in game.jar")
    parser.add_argument("--sha256", metavar="HASH", help="Compare against a published SHA-256")
    args = parser.parse_args()
    try:
        digest = sha256(args.archive)
        if args.sha256 and digest != args.sha256.lower():
            raise ValueError("SHA-256 differs from the expected hash")
        check(args.archive, args.require_class)
    except (OSError, ValueError, BadZipFile, RuntimeError, NotImplementedError) as error:
        parser.exit(1, f"FAIL: {error}\n")
    print(f"SHA-256: {digest}")
    print("OK: ZIP/JAR CRC, Windows x64 binaries, bundled Java and entry point.")
    if args.require_class:
        print("OK: the requested class entries are present.")
    print("Archive check only: does not prove that the game starts or a match is playable.")


if __name__ == "__main__":
    main()
