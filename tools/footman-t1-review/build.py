"""Build the approved T1 playtest patch from the exact published Windows ZIP."""
import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import zipfile

HERE = Path(__file__).resolve().parent
ORIGINAL = '30a31d5e6f3cfb1edb338cb93afd420ad59ea27ccfa45186977027a47b8a8b56'
EXPORTS = [
    '--add-exports=java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED',
    '--add-exports=java.base/jdk.internal.org.objectweb.asm.tree=ALL-UNNAMED',
]
POSE = 'GamePackage/FootmanPose.class'
PROTOTYPE = 'GamePackage/FootmanPrototype.class'
AFTERMATH = 'GamePackage/Aftermath.class'

def command(*args):
    exe, *rest = args
    if os.name == 'nt' and isinstance(exe, Path) and exe.name in ('java', 'javac'):
        exe = exe.with_suffix('.exe')
    subprocess.run([exe, *rest], check=True)

def rewrite(src, dst, replacements):
    with zipfile.ZipFile(src) as old, zipfile.ZipFile(dst, 'w', compression=zipfile.ZIP_DEFLATED) as new:
        for i in old.infolist():
            new.writestr(i, replacements.pop(i.filename) if i.filename in replacements else old.read(i))
        for name, data in replacements.items():
            new.writestr(name, data)

def compile_sources(jdk, jar, directory, java_names):
    command(jdk/'javac', *EXPORTS, '-encoding', 'UTF-8', '-cp', jar, '-d', directory,
            *(HERE/'src'/f'{name}.java' for name in java_names))

def apply_java(jdk, src, dst, directory, hook, targets, helpers=()):
    compile_sources(jdk, src, directory, (hook, *helpers))
    with zipfile.ZipFile(src) as jar:
        for name in targets:
            f = directory/name
            f.parent.mkdir(parents=True, exist_ok=True)
            f.write_bytes(jar.read(name))
    parameter = directory if hook in ('AttachBoot','AttachCarry') else directory/targets[0]
    command(jdk/'java', *EXPORTS, '-cp', os.pathsep.join(map(str, (directory, src))), hook, parameter)
    additions = {
        str(path.relative_to(directory).as_posix()): path.read_bytes()
        for name in helpers for path in (directory/'GamePackage').glob(name+'*.class')
    }
    additions.update({name:(directory/name).read_bytes() for name in targets})
    rewrite(src, dst, additions)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('base_zip', type=Path)
    parser.add_argument('output_zip', type=Path)
    parser.add_argument('--jdk', type=Path, default=Path(os.environ.get('JAVA_HOME', '')))
    parser.add_argument('--verify', action='store_true', help='Run the all-facing death and gear continuity checks.')
    args = parser.parse_args()
    base, output = args.base_zip.resolve(), args.output_zip.resolve()
    if base == output:
        parser.error('Output must not overwrite the original ZIP.')
    if hashlib.sha256(base.read_bytes()).hexdigest() != ORIGINAL:
        parser.error('Unexpected release ZIP; use the exact release linked in the README.')
    jdk = args.jdk.resolve()/'bin'
    if not ((jdk/'javac').is_file() or (jdk/'javac.exe').is_file()):
        parser.error('Set JAVA_HOME or pass --jdk with a JDK 21 directory.')
    with tempfile.TemporaryDirectory(prefix='tesil-t1-') as name:
        work = Path(name)
        initial = work/'initial.jar'
        with zipfile.ZipFile(base) as archive:
            initial.write_bytes(archive.read('game.jar'))
        current = initial
        steps = [
            ('py','base_jar'),
            ('java','AttachBoot',(POSE,PROTOTYPE),('HeelEdge',)),
            ('java','AttachCarry',(POSE,PROTOTYPE),('RunCarry',)),
            ('py','eyes'),
            ('java','WristLayer',(PROTOTYPE,),()),
            ('py','brows'),
            ('java','ShieldRimPatch',(PROTOTYPE,),('ShieldRim',)),
            ('java','RimOrder',(PROTOTYPE,),()),
            ('java','BladeLength',(PROTOTYPE,),()),
            ('java','RearDetailsPatch',(PROTOTYPE,),('RearDetails',)),
            ('py','temple'),
            ('java','BodyBladeGate',(PROTOTYPE,),()),
            ('java','GuardAftermathPatch',(AFTERMATH,),('GuardAftermath','GuardFallArms')),
        ]
        for number, (kind, script, *extra) in enumerate(steps, 1):
            next_jar = work/f'step{number}.jar'
            if kind == 'py':
                command(sys.executable, HERE/f'{script}.py', current, next_jar)
            else:
                classes = work/f'classes{number}'
                classes.mkdir()
                apply_java(jdk, current, next_jar, classes, script, *extra)
            current = next_jar
        if args.verify:
            test = work/'verify'
            test.mkdir()
            compile_sources(jdk, current, test, ('BladeContinuity','GuardDeathMatrix'))
            cp = os.pathsep.join(map(str,(current,test)))
            command(jdk/'java','-ea','-Xverify:all','-Djava.awt.headless=true','-cp',cp,'GamePackage.BladeContinuity')
            command(jdk/'java','-ea','-Xverify:all','-Djava.awt.headless=true','-cp',cp,'GamePackage.GuardDeathMatrix',test/'frames')
        output.parent.mkdir(parents=True, exist_ok=True)
        rewrite(base, output, {'game.jar':current.read_bytes()})
        with zipfile.ZipFile(output) as archive:
            assert archive.testzip() is None
        print(output)

if __name__ == '__main__':
    main()
