#!/usr/bin/env python3
"""Powah! (Technici4n/Powah @ cd1a420f7, LGPL-3.0) -> Powah Legacy 1.12.2 asset/data converter.

Writes into src/main/resources/assets/{powah,lollipop}:
  textures/ (copied 1:1; reactor part cube faces cropped to square block textures)
  models/block (copied), models/item (from modern item definitions), blockstates ("" -> "normal")
  lang/*.lang (block.powah.x -> tile.powah.x.name ...)
  recipes/*.json (forge:ore_shaped / ore_shapeless, c: tags -> oredict)
  energizing/*.json (energizing recipes, read at runtime), book/*.md (guidebook pages)
Run: python3 tools/convert.py   (log -> tools/convert.log)
"""
import glob, json, os, re, shutil

HOME = os.path.expanduser('~')
REPO = f'{HOME}/mc-mods/_downloads/powah-src/upstream'
MAIN = f'{REPO}/src/main/resources/assets'
GEN = f'{REPO}/src/generated/resources'
PROJ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = f'{PROJ}/src/main/resources/assets'
P = f'{OUT}/powah'
LOG = []
TIERS = ['starter', 'basic', 'hardened', 'blazing', 'niotic', 'spirited', 'nitro']
SKIP_BLOCKS = {'deepslate_uraninite_ore', 'deepslate_uraninite_ore_poor', 'deepslate_uraninite_ore_dense'}  # no deepslate in 1.12


def log(*a):
    LOG.append(' '.join(str(x) for x in a))


def wjson(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)


def clean():
    for sub in ['powah/textures', 'powah/models', 'powah/blockstates', 'powah/lang', 'powah/recipes', 'powah/energizing',
                'powah/book', 'lollipop']:
        shutil.rmtree(f'{OUT}/{sub}', ignore_errors=True)


def textures():
    for dom in ['powah', 'lollipop']:
        shutil.copytree(f'{MAIN}/{dom}/textures', f'{OUT}/{dom}/textures')
    from PIL import Image
    for t in TIERS:  # reactor part = 16px entity cube on a 64x32 sheet; block/item models need square faces
        im = Image.open(f'{MAIN}/powah/textures/model/tile/reactor_block_{t}.png')
        im.crop((16, 16, 32, 32)).save(f'{P}/textures/block/reactor_{t}_side.png')
        im.crop((16, 0, 32, 16)).save(f'{P}/textures/block/reactor_{t}_top.png')
    for f in glob.glob(f'{P}/textures/block/deepslate_*'):
        os.remove(f)
    # 1.12 rejects animations whose frame list points past the frames in the png (modern ignores them)
    for m in glob.glob(f'{OUT}/*/textures/**/*.png.mcmeta', recursive=True):
        im = Image.open(m[:-7])
        frames = im.height // im.width
        fr = json.load(open(m)).get('animation', {}).get('frames', [])
        idx = [x if isinstance(x, int) else x.get('index', 0) for x in fr]
        if idx and max(idx) >= frames:
            os.remove(m)
            log('removed broken animation', os.path.relpath(m, OUT))


def flatten_aliases(d):
    """1.12 ModelBlock cannot resolve '#a' -> '#b' when both live in the same model ("upward reference"):
    point element faces straight at the last variable of the chain; inline concrete values for particle."""
    tex = d.get('textures', {})
    def final(v, seen=()):
        while isinstance(v, str) and v.startswith('#') and v[1:] in tex and v[1:] not in seen:
            seen = seen + (v[1:],)
            v = tex[v[1:]]
            if not v.startswith('#'):
                return '#' + seen[-1]
        return v
    for el in d.get('elements', []):
        for face in el.get('faces', {}).values():
            if face.get('texture', '').startswith('#'):
                face['texture'] = final(face['texture'])
    for k, v in list(tex.items()):
        if v.startswith('#') and v[1:] in tex:
            f = final(v)
            tex[k] = tex[f[1:]] if f.startswith('#') and f[1:] in tex and not tex[f[1:]].startswith('#') else f
    return d


def fix_model(d):
    flatten_aliases(d)
    if 'parent' in d:
        d['parent'] = d['parent'].replace('minecraft:block/', 'block/').replace('minecraft:item/', 'item/')
    d.pop('render_type', None)
    d.pop('credit', None)
    return d


def models():
    for src in [f'{MAIN}/powah/models/block', f'{GEN}/assets/powah/models/block']:
        for f in glob.glob(f'{src}/*.json'):
            n = os.path.basename(f)[:-5]
            if n in SKIP_BLOCKS:
                continue
            wjson(f'{P}/models/block/{n}.json', fix_model(json.load(open(f))))
    for t in TIERS:  # reactor: unbuilt part = cube, built = invisible (core TESR draws the multiblock)
        wjson(f'{P}/models/block/reactor_{t}.json', {'parent': 'block/cube_bottom_top', 'textures': {
            'side': f'powah:block/reactor_{t}_side', 'top': f'powah:block/reactor_{t}_top', 'bottom': f'powah:block/reactor_{t}_top'}})
    wjson(f'{P}/models/block/reactor_built.json', {'textures': {'particle': 'powah:block/furnator_face'}, 'elements': []})
    # item models
    for src in [f'{MAIN}/powah/models/item', f'{GEN}/assets/powah/models/item']:
        for f in glob.glob(f'{src}/*.json'):
            wjson(f'{P}/models/item/{os.path.basename(f)}', fix_model(json.load(open(f))))
    for f in glob.glob(f'{GEN}/assets/powah/items/*.json'):
        n = os.path.basename(f)[:-5]
        if n in SKIP_BLOCKS:
            continue
        m = json.load(open(f))['model']
        if m['type'] == 'minecraft:model':
            target = m['model']
        elif m['type'] == 'minecraft:special':
            target = m['base']
        else:  # binding card: bound variant via item property override
            bound = m['on_true']['model']
            d = json.load(open(f'{GEN}/assets/powah/models/item/{n}.json'))
            wjson(f'{P}/models/item/{n}.json', {**fix_model(d), 'overrides': [{'predicate': {'powah:bound': 1}, 'model': bound}]})
            continue
        if target == f'powah:item/{n}':
            continue  # same-name item model already copied
        wjson(f'{P}/models/item/{n}.json', {'parent': target})
    # energizing orb item: modern uses block model rotated; give it the block model
    if not os.path.exists(f'{P}/models/item/energizing_orb.json'):
        wjson(f'{P}/models/item/energizing_orb.json', {'parent': 'powah:block/energizing_orb'})


def blockstates():
    for f in glob.glob(f'{GEN}/assets/powah/blockstates/*.json'):
        n = os.path.basename(f)[:-5]
        if n in SKIP_BLOCKS:
            continue
        d = json.load(open(f))
        if n.startswith('reactor_'):
            t = n[len('reactor_'):]
            d = {'variants': {f'built={b},core={c}': {'model': 'powah:reactor_built' if b == 'true' else f'powah:reactor_{t}'}
                              for b in ('false', 'true') for c in ('false', 'true')}}
        elif 'variants' in d:
            nv = {}
            for k, v in d['variants'].items():
                nv[k if k else 'normal'] = v
            d['variants'] = nv
        # 1.12: model paths in blockstates are relative to models/block
        def fix(m):
            if isinstance(m, list):
                return [fix(x) for x in m]
            m = dict(m)
            m['model'] = m['model'].replace('powah:block/', 'powah:')
            return m
        if 'variants' in d:
            d['variants'] = {k: fix(v) for k, v in d['variants'].items()}
        else:
            for part in d['multipart']:
                part['apply'] = fix(part['apply'])
        wjson(f'{P}/blockstates/{n}.json', d)


def lang():
    for dom in ['powah', 'lollipop']:
        for f in glob.glob(f'{MAIN}/{dom}/lang/*.json'):
            d = json.load(open(f))
            lines = []
            for k, v in d.items():
                v = v.replace('\n', ' ')
                if k.startswith('block.powah.'):
                    k = 'tile.powah.' + k[len('block.powah.'):] + '.name'
                elif k.startswith('item.powah.'):
                    k = 'item.powah.' + k[len('item.powah.'):] + '.name'
                lines.append(f'{k}={v}')
            loc = os.path.basename(f)[:-5]
            os.makedirs(f'{OUT}/{dom}/lang', exist_ok=True)
            with open(f'{OUT}/{dom}/lang/{loc}.lang', 'w') as o:
                o.write('\n'.join(lines) + '\n')


# ------------------------------------------------------------------ recipes
ORE = {
    '#c:storage_blocks/quartz': 'blockQuartz', '#c:glass_panes': 'paneGlass', '#c:glass_blocks': 'blockGlass',
    '#c:ingots/iron': 'ingotIron', '#c:ingots/gold': 'ingotGold', '#c:gems/diamond': 'gemDiamond', '#c:gems/emerald': 'gemEmerald',
    '#c:storage_blocks/redstone': 'blockRedstone', '#c:ingots/uranium': 'ingotUranium', '#c:dusts/redstone': 'dustRedstone',
    'minecraft:iron_ingot': 'ingotIron', 'minecraft:redstone_block': 'blockRedstone', 'minecraft:iron_nugget': 'nuggetIron',
    'minecraft:redstone': 'dustRedstone', 'minecraft:obsidian': 'obsidian', 'minecraft:quartz': 'gemQuartz',
    '#c:ores/uraninite_dense': 'oreUraniniteDense', '#c:ores/uraninite_regular': 'oreUraninite', '#c:ores/uraninite_poor': 'oreUraninitePoor',
}
ITEM = {
    '#minecraft:coals': {'item': 'minecraft:coal', 'data': 32767}, 'minecraft:lapis_lazuli': {'item': 'minecraft:dye', 'data': 4},
    '#c:rods/blaze': {'item': 'minecraft:blaze_rod'}, '#c:nether_stars': {'item': 'minecraft:nether_star'},
}


def ing(s):
    if isinstance(s, list):
        return [ing(x) for x in s]
    if s in ORE:
        return {'type': 'forge:ore_dict', 'ore': ORE[s]}
    if s in ITEM:
        return dict(ITEM[s])
    if s.startswith('#'):
        raise KeyError(s)
    return {'item': s}


def result(r):
    o = {'item': r['id']}
    if r.get('count', 1) != 1:
        o['count'] = r['count']
    return o


def recipes():
    out = f'{P}/recipes'
    os.makedirs(out, exist_ok=True)
    n = 0
    for f in sorted(glob.glob(f'{GEN}/data/powah/recipe/crafting/*.json')):
        d = json.load(open(f))
        name = os.path.basename(f)
        try:
            if d['type'] == 'minecraft:crafting_shaped':
                o = {'type': 'forge:ore_shaped', 'pattern': d['pattern'], 'key': {k: ing(v) for k, v in d['key'].items()},
                     'result': result(d['result'])}
            else:
                o = {'type': 'forge:ore_shapeless', 'ingredients': [ing(x) for x in d['ingredients']], 'result': result(d['result'])}
        except KeyError as e:
            log('SKIP crafting', name, 'unmapped', e)
            continue
        if any(x in json.dumps(o) for x in SKIP_BLOCKS):
            log('SKIP crafting', name, 'deepslate')
            continue
        wjson(f'{out}/{name}', o)
        n += 1
    log('crafting recipes', n)
    os.makedirs(f'{P}/energizing', exist_ok=True)
    for f in sorted(glob.glob(f'{GEN}/data/powah/recipe/energizing/*.json')):
        d = json.load(open(f))
        name = os.path.basename(f)
        ings = d['ingredients']
        if ings == ['#c:ices/blue', '#c:ices/blue']:  # no blue ice in 1.12: 2 blue ice = 18 packed; use 4 packed ice
            ings = ['minecraft:packed_ice'] * 4
            log('energizing', name, 'blue ice -> 4 packed ice')
        try:
            o = {'ingredients': [ing(x) for x in ings], 'energy': d['energy'], 'result': result(d['result'])}
        except KeyError as e:
            log('SKIP energizing', name, 'unmapped', e)
            continue
        wjson(f'{P}/energizing/{name}', o)
    with open(f'{P}/energizing/_index.txt', 'w') as fh:
        fh.write('\n'.join(sorted(os.path.basename(x) for x in glob.glob(f'{P}/energizing/*.json'))) + '\n')


def book():
    os.makedirs(f'{P}/book', exist_ok=True)
    root = f'{REPO}/guidebook'
    for f in glob.glob(f'{root}/**/*.md', recursive=True):
        rel = os.path.relpath(f, root)
        if rel.startswith('_'):
            continue
        shutil.copy(f, f'{P}/book/' + rel.replace('/', '__'))
    for f in glob.glob(f'{root}/**/*.png', recursive=True):
        rel = os.path.relpath(f, root)
        if not rel.startswith('_'):
            os.makedirs(f'{P}/textures/gui/book', exist_ok=True)
            shutil.copy(f, f'{P}/textures/gui/book/' + os.path.basename(f))


if __name__ == '__main__':
    clean()
    textures()
    models()
    blockstates()
    lang()
    recipes()
    book()
    with open(f'{PROJ}/tools/convert.log', 'w') as fh:
        fh.write('\n'.join(LOG) + '\n')
    print('\n'.join(LOG[-20:]))
