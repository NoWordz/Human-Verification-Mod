"""Validate the distribution target, notes and installable JAR."""
import json
from pathlib import Path
import re
import shutil
import sys
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
TARGET = '26.3-fabric'
PROPS = dict(line.split('=', 1) for line in (ROOT / 'gradle.properties').read_text('utf8').splitlines()
             if '=' in line and not line.startswith('#'))
VERSION = PROPS['mod_version']
TAG = 'v' + VERSION
NAME = f"{PROPS['mod_name']}-Fabric-26.3-{TAG}.jar"


def check_tag(tag):
    if not re.fullmatch(r'v\d+\.\d+\.\d+(?:-[a-zA-Z0-9][\w.-]*)?', tag, re.ASCII) or tag != TAG:
        raise ValueError(f'Expected tag {TAG}, got {tag!r}')
    targets = json.loads((ROOT / 'versions/targets.json').read_text('utf8'))
    row = targets[TARGET]
    if ([key for key, t in targets.items() if t['buildable']] != [TARGET] or
            (row['project'], row['loader'], row['minecraft'], row['java']) != ('platforms/' + TARGET, 'Fabric', '26.3', 25)):
        raise ValueError('Release workflow requires exactly Fabric 26.3 / Java 25')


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


def verify(path, version):
    with ZipFile(path) as jar:
        if bad := jar.testzip():
            raise ValueError(f'Corrupt entry: {bad}')
        meta = json.loads(jar.read('fabric.mod.json'))
        if meta['id'] != 'humanverification' or meta['version'] != version or meta['depends']['minecraft'] != '=26.3':
            raise ValueError(f'Wrong mod, version or Minecraft target in {path}')
        if set(meta['depends']) != {'fabricloader', 'java', 'minecraft', 'atomlib', 'fabric-api'}:
            raise ValueError('Review required CurseForge dependencies')
        for name in ['LICENSE', 'THIRD_PARTY_NOTICES.md', meta['icon'], 'humanverification.mixins.json',
                     *(entry.replace('.', '/') + '.class' for group in meta['entrypoints'].values() for entry in group)]:
            jar.getinfo(name)


if __name__ == '__main__':
    check_tag(sys.argv[1] if len(sys.argv) > 1 else TAG)
    path = ROOT / 'platforms' / TARGET / 'build/atomlib-consumer/libs' / NAME
    verify(path, VERSION)
    out = ROOT / 'build/dist'
    out.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(path, out / NAME.replace(' ', '-'))
    (out / 'notes.md').write_text(notes() + '\n', encoding='utf8')
