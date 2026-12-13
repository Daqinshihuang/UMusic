#!/usr/bin/env python3
"""Records the QQ Music symbols the native settings entry depends on.

The entry is built through the host's own classes, so a host build that renames one of the
members below silently removes the entry. The committed snapshots under
``tools/host-contract/`` pin the shape of every build that was verified on a device, and
``tools/test_host_symbols.py`` fails when the module starts depending on a symbol no
snapshot contains. Only dex files are pulled, by byte range, so a refresh moves ~87 MB.

Usage:
    python3 tools/host_symbols.py --store                    # newest store build
    python3 tools/host_symbols.py --store --out tools/host-contract/21.0.6.8.json
    python3 tools/host_symbols.py --url URL --size BYTES --version 21.0.5.8 --code 7758 \
        --referer https://www.wandoujia.com/ --out tools/host-contract/21.0.5.8.json
"""
import argparse
import concurrent.futures
import json
import os
import pathlib
import struct
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import fetch_host as f

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / 'tools/host-contract'
CACHE = pathlib.Path(os.environ.get('UMUSIC_SYMBOL_CACHE', '/tmp/umusic-host-symbols'))
BASE = 'com/tencent/qqmusic/fragment/morefeatures/settings/base/'
ROOTPKG = 'com/tencent/qqmusic/fragment/morefeatures/'
ACTIVITY = 'com/tencent/qqmusic/activity/base/'

# Every entry is a symbol the module actually resolves. ``optional`` mirrors the guarded
# lookups in HostSettings: absence is noted at runtime but must not hide the entry.
CONTRACT = {
    'classes': {
        BASE + 'BaseSettingPackage': {
            'fields': ['bundle', 'context', 'settings'],
            'methods': ['rebuildSetting()V'],
            'ctors': ['(Landroid/content/Context;L' + BASE + 'SettingEvent;Landroid/os/Bundle;)V'],
        },
        BASE + 'Setting': {
            'fields': ['TYPE_GRUOP_BLANK_HEADER', 'TYPE_GROUP_BLANK_FOOTER', 'TYPE_BLANK'],
            'methods': [
                'builder(Landroid/content/Context;)L' + BASE + 'Setting$Builder;',
                'getTag()Ljava/lang/Object;',
                'getTitleText()Ljava/lang/String;',
                'getType()I',
                'setSwitchOn(Z)V',
                'setSubTitleBelowText(Ljava/lang/String;)V',
            ],
        },
        BASE + 'Setting$Builder': {
            'methods': [
                'title(Ljava/lang/String;)L' + BASE + 'Setting$Builder;',
                'type(I)L' + BASE + 'Setting$Builder;',
                'tag(Ljava/lang/Object;)L' + BASE + 'Setting$Builder;',
                'click(Landroid/view/View$OnClickListener;)L' + BASE + 'Setting$Builder;',
                'switcher(L' + ROOTPKG + 'settings/view/SettingView$d;)L' + BASE + 'Setting$Builder;',
                'build()L' + BASE + 'Setting;',
            ],
        },
        BASE + 'SettingEvent': {},
        ROOTPKG + 'SettingFeaturesFragment': {
            'methods': [
                'initTitleBar(Landroid/view/View;)V',
                'initSuperVipBtnConfig()V',
                'showSimpleModeTip()V',
            ],
        },
        ROOTPKG + 'MoreFeaturesFragment': {},
        ACTIVITY + 'BaseFragmentActivity': {
            'methods': ['addSecondFragment(Ljava/lang/Class;Landroid/os/Bundle;)V'],
        },
        ACTIVITY + 'BaseFragmentActivityWithMinibar': {'optional': True},
        ROOTPKG + 'settings/view/SettingView$d': {
            'methods': ['isSwitchOn()Z', 'onSwitchStatusChange(Z)V'],
        },
    },
    'drawer': {
        'fragment': ROOTPKG + 'MoreFeaturesFragment',
        'ctor': '(Landroid/content/Context;L' + BASE + 'SettingEvent;Landroid/os/Bundle;)V',
    },
}


def uleb(data, p):
    return f.uleb(data, p)


def descriptor(sig_return, params):
    return '(%s)%s' % (''.join(params), sig_return)


def parse_classes(data):
    """{name: {...}} for the packages the contract can reach."""
    dex = f.Dex(data)
    field_off = struct.unpack_from('<I', data, 84)[0]
    out = {}
    for i in range(dex.class_defs_size):
        off = dex.class_defs_off + i * 32
        class_idx, access, super_idx, _if, _src, _ann, data_off, _sv = struct.unpack_from('<8I', data, off)
        name = dex.descriptor(class_idx)[1:-1]
        if not (name.startswith(BASE) or name.startswith(ROOTPKG) or name.startswith(ACTIVITY)):
            continue
        info = {'super': dex.descriptor(super_idx)[1:-1] if super_idx != 0xffffffff else None,
                'access': access, 'fields': {}, 'methods': [], 'ctors': []}
        if data_off:
            p = data_off
            counts = []
            for _ in range(4):
                value, p = uleb(data, p)
                counts.append(value)
            for count in counts[:2]:
                idx = 0
                for _ in range(count):
                    diff, p = uleb(data, p)
                    _a, p = uleb(data, p)
                    idx += diff
                    _c, t, n = struct.unpack_from('<HHI', data, field_off + idx * 8)
                    info['fields'][dex.string(n)] = dex.descriptor(t)
            for count in counts[2:]:
                idx = 0
                for _ in range(count):
                    diff, p = uleb(data, p)
                    _a, p = uleb(data, p)
                    _code, p = uleb(data, p)
                    idx += diff
                    ret, params = dex.signature(idx)
                    owner, mname = dex.owner_of(idx)
                    sig = descriptor(ret, params)
                    if mname == '<init>':
                        info['ctors'].append(sig)
                    elif owner == name:
                        info['methods'].append([mname, sig])
        out[name] = info
    return out


def build_snapshot(classes, version_name, version_code, source):
    kept = {}
    for name in CONTRACT['classes']:
        if name in classes:
            info = classes[name]
            kept[name] = {'super': info['super'], 'access': info['access'],
                          'fields': info['fields'], 'methods': info['methods'], 'ctors': info['ctors']}
    fragment = CONTRACT['drawer']['fragment']
    drawer = None
    chain_names = []
    if fragment in classes:
        base = BASE + 'BaseSettingPackage'
        chain = []
        cur = fragment
        while cur and len(chain) < 8:
            chain.append(cur)
            cur = classes.get(cur, {}).get('super')
        for owner in chain:
            for ftype in classes.get(owner, {}).get('fields', {}).values():
                if not ftype.startswith('L'):
                    continue
                target = ftype[1:-1]
                info = classes.get(target)
                if not info or info['access'] & 0x200 or info['access'] & 0x400:
                    continue
                if CONTRACT['drawer']['ctor'] in info['ctors'] and target != base:
                    drawer = target
                    break
            if drawer:
                break
        if drawer:
            # Keep the drawer's own super chain so the test can prove it is the host's
            # settings package rather than an unrelated class that happens to match.
            cur = drawer
            while cur and len(chain_names) < 8:
                chain_names.append(cur)
                cur = classes.get(cur, {}).get('super')
            for name in chain_names:
                if name in classes:
                    info = classes[name]
                    kept[name] = {'super': info['super'], 'access': info['access'],
                                  'fields': info['fields'], 'methods': info['methods'],
                                  'ctors': info['ctors']}
    return {'version_name': version_name, 'version_code': version_code, 'source': source,
            'classes': kept, 'drawer': drawer, 'drawer_chain': chain_names}


def fetch_snapshot(url, size, referer, version_name, version_code, source):
    # fetch_host caches dex files by entry name only, so every build gets its own directory;
    # sharing one would silently mix two host versions in the same snapshot.
    f.CACHE = CACHE / version_name
    f.CACHE.mkdir(parents=True, exist_ok=True)
    cd = f.central_directory(url, size, referer)
    entries = f.dex_entries(cd)
    print('dex entries:', len(entries), flush=True)
    classes = {}

    def worker(entry):
        _n, data = f.read_dex(url, entry, referer)
        return data

    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool:
        for data in pool.map(worker, entries):
            classes.update(parse_classes(data))
    print('indexed classes:', len(classes), flush=True)
    return build_snapshot(classes, version_name, version_code, source)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--store', action='store_true', help='resolve the newest build from the store')
    ap.add_argument('--url')
    ap.add_argument('--size', type=int)
    ap.add_argument('--version')
    ap.add_argument('--code', type=int, default=0)
    ap.add_argument('--referer')
    ap.add_argument('--out')
    args = ap.parse_args()
    referer = args.referer
    if args.store:
        info = f.detect()
        url, size = info['url'], info['size']
        version = info['version_name']
        code = args.code
        source = 'store'
        referer = referer or f.STORE_URL
    else:
        if not (args.url and args.size and args.version):
            ap.error('--url, --size and --version are required without --store')
        url, size, version, code, source = args.url, args.size, args.version, args.code, 'wandoujia'
        referer = referer or 'https://www.wandoujia.com/'
    snapshot = fetch_snapshot(url, size, referer, version, code, source)
    text = json.dumps(snapshot, ensure_ascii=False, indent=1, sort_keys=True)
    if args.out:
        path = pathlib.Path(args.out)
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text + '\n')
        print('wrote', path)
    else:
        print(text)


if __name__ == '__main__':
    main()
