"""Validate the distribution target, notes and installable JAR."""
import json
from pathlib import Path
import re
import shutil
import sys
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
MINECRAFT = ('26.3', '26.2', '26.1.2')
PROPS = dict(line.split('=', 1) for line in (ROOT / 'gradle.properties').read_text('utf8').splitlines()
             if '=' in line and not line.startswith('#'))
VERSION = PROPS['mod_version']
TAG = 'v' + VERSION


def check_tag(tag):
    if not re.fullmatch(r'v\d+\.\d+\.\d+(?:-[a-zA-Z0-9][\w.-]*)?', tag, re.ASCII) or tag != TAG:
        raise ValueError(f'Expected tag {TAG}, got {tag!r}')
    targets = json.loads((ROOT / 'versions/targets.json').read_text('utf8'))
    if {k for k, t in targets.items() if t['buildable']} != {mc + '-fabric' for mc in MINECRAFT}:
        raise ValueError('Unexpected release targets')
    for mc in MINECRAFT:
        key = mc + '-fabric'
        row = targets[key]
        if (row['project'], row['loader'], row['minecraft'], row['java']) != ('platforms/' + key, 'Fabric', mc, 25):
            raise ValueError(f'Invalid distribution target: {key}')


def english(body):
    parts = re.split(r'(?m)^----$', body.replace('\r\n', '\n'))
    if len(parts) != 2 or not all(p.strip() for p in parts):
        raise ValueError('Expected bilingual release notes separated by ----')
    return parts[1].strip()


def notes():
    sections = re.split(r'(?m)^## (.+)$', (ROOT / 'CHANGELOG.md').read_text('utf8'))
    bodies = [body.strip() for title, body in zip(sections[1::2], sections[2::2]) if title == TAG.split('-')[0]]
    if len(bodies) != 1:
        raise ValueError(f'Missing or duplicate CHANGELOG section for {TAG}')
    english(bodies[0])
    return bodies[0]


def verify(path, version, minecraft):
    with ZipFile(path) as jar:
        if bad := jar.testzip():
            raise ValueError(f'Corrupt entry: {bad}')
        meta = json.loads(jar.read('fabric.mod.json'))
        if meta['id'] != 'humanverification' or meta['version'] != version or meta['depends']['minecraft'] != '=' + minecraft:
            raise ValueError(f'Wrong mod, version or Minecraft target in {path}')
        if set(meta['depends']) != {'fabricloader', 'java', 'minecraft', 'atomlib', 'fabric-api'}:
            raise ValueError('Review required CurseForge dependencies')
        for name in ['LICENSE', 'THIRD_PARTY_NOTICES.md', meta['icon'], 'humanverification.mixins.json',
                     *(entry.replace('.', '/') + '.class' for group in meta['entrypoints'].values() for entry in group)]:
            jar.getinfo(name)


if __name__ == '__main__':
    check_tag(sys.argv[1] if len(sys.argv) > 1 else TAG)
    out = ROOT / 'build/dist'
    out.mkdir(parents=True, exist_ok=True)
    for mc in MINECRAFT:
        name = f"{PROPS['mod_name']}-Fabric-{mc}-{TAG}.jar"
        path = ROOT / 'platforms' / (mc + '-fabric') / 'build/atomlib-consumer/libs' / name
        verify(path, VERSION, mc)
        shutil.copyfile(path, out / name.replace(' ', '-'))
    (out / 'notes.md').write_text(notes() + '\n', encoding='utf8')
