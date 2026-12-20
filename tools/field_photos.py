"""Cache CC0 candidates for review, without publishing or tagging."""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
import requests
import json
from PIL import Image
from io import BytesIO

cache = Path('build/field-review')
cache.mkdir(parents=True, exist_ok=True)


def download(item):
    key, obs = item
    path = cache / (key + '.jpg')
    if path.exists():
        return
    p = obs['photos'][0]
    if (p.get('license_code') != 'cc0' or p.get('flags') or p.get('hidden') or
            p['url'] != f"https://inaturalist-open-data.s3.amazonaws.com/photos/{p['id']}/square.jpg"):
        return
    try:
        r = requests.get(p['url'].replace('square.jpg', 'medium.jpg'), timeout=15)
        r.raise_for_status()
        im = Image.open(BytesIO(r.content))
        if im.format == 'JPEG' and min(im.size) >= 324:
            im.load()
            path.write_bytes(r.content)
    except (requests.RequestException, OSError) as e:
        print(key, e)


if __name__ == '__main__':
    for tag, taxon in [(30,3)]:
        meta = cache / f'{tag}.json'
        if not meta.exists():
            r = requests.get('https://api.inaturalist.org/v1/observations', params=dict(
                photo_license='cc0', taxon_id=taxon, quality_grade='research', per_page=100), timeout=30)
            r.raise_for_status()
            meta.write_text(json.dumps(r.json()['results']))
        rows = json.loads(meta.read_text())
        print(tag, rows[0]['taxon']['name'], flush=True)
        with ThreadPoolExecutor(10) as pool:
            list(pool.map(download, [(f'{tag}_{i:02}', o) for i, o in enumerate(rows) if o['photos']]))
