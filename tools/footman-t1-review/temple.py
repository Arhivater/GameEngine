"""Remove the stray temple contrast without changing eye indices or alpha."""
import sys
import zipfile

def soften(data):
    for old, changes in [
        ('.#qpuqpupupq#.', {9:'b', 10:'b', 11:'b'}),
        ('..#puqpupupb#.', {9:'b', 10:'b'}),
    ]:
        row = list(old)
        for x, value in changes.items():
            row[x] = value
        assert data.count(old.encode()) == 1, old
        data = data.replace(old.encode(), ''.join(row).encode())
    return data

with zipfile.ZipFile(sys.argv[1]) as old, zipfile.ZipFile(sys.argv[2], 'w') as new:
    for info in old.infolist():
        data = old.read(info)
        if info.filename == 'GamePackage/FootmanParts.class':
            data = soften(data)
        new.writestr(info, data)
