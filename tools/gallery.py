from pathlib import Path
from zipfile import ZipFile
from hashlib import sha256
from html import escape
from collections import Counter
root=Path(__file__).resolve().parents[1]
jar,=(root/'platforms/26.3-fabric/build/atomlib-consumer/libs').glob('*.jar')
base='assets/humanverification/photos/'
labels=dict(zip([3,*range(11,24)],'牛 村庄 林地 沼泽 沙漠 樱花树 远古城市 诡异森林 冰湖 下界要塞 草原 恶地 水域 绯红森林'.split()))
with ZipFile(jar) as z:
    rows=[line.split('\t') for line in z.read(base+'scenes.tsv').decode().splitlines()[1:]]
    hashes=set()
    sites=set()
    cards=[]
    for f,site,tag,camera,vision in sorted(rows,key=lambda r:int(r[2].split(",")[0])):
        data=z.read(base+f)
        assert data==(root/'shared/src/main/resources'/base/f).read_bytes()
        hashes.add(sha256(data).digest());sites.add(site)
        url='../shared/src/main/resources/'+base+f
        name="、".join(labels[int(t)] for t in tag.split(","))
        mode='夜视' if vision=='night_vision' else '默认光照'
        cards.append(f'<figure><a href="{url}"><img width="106" height="106" src="{url}" alt="{name}"></a><figcaption><b>{name}</b> · {mode}<br>{escape(site)}<details><summary>{f}</summary>{escape(camera)}</details></figcaption></figure>')
    assert len(hashes)==len(rows)==len([f for f in z.namelist() if f.startswith(base+'wild')])
    print(len(rows),len(sites),Counter(r[4] for r in rows))
    page=f'''<!doctype html><html lang="zh-CN"><meta charset="utf-8"><title>人机验证 · 自然取景册</title><style>body{{margin:4vw;background:#faf9f3;color:#193e35;font:16px/1.6 system-ui}}main{{display:grid;grid-template-columns:repeat(auto-fill,minmax(168px,1fr));gap:12px}}figure{{margin:0;padding:16px;background:white;border-radius:8px;font-size:13px;overflow-wrap:anywhere}}summary{{cursor:pointer;color:#546969}}</style><h1>人机验证 · 自然取景册</h1><p>原版 26.3 · {len(rows)} 张 · {len(sites)} 个定位点。点击 106 像素缩略图查看原图。种子:X:Z 为定位点，展开文件名查看相机坐标和朝向。</p><p>静态目标：牛、村庄、樱花树、沼泽、沙漠、远古城市、诡异森林、下界要塞。动态目标：牛、村庄、樱花树。</p><main>{''.join(cards)}</main></html>'''
    (root/'docs/scenes.html').write_text(page,encoding='utf8')
