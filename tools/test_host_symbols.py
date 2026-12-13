#!/usr/bin/env python3
"""Verifies the committed host snapshots still satisfy the settings-entry contract.

Hangs on committed data only, so CI catches a host renames the day a snapshot is refreshed,
without downloading an APK. It also cross-checks HostSettings.java against the contract in
both directions: a removed symbol turns into a dead requirement, and a new reflected lookup
without a contract entry fails here instead of on a user's phone.
"""
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / 'tools'))
from host_symbols import CONTRACT  # noqa: E402


def check(ok, message):
    if not ok:
        raise AssertionError(message)


def fail(message):
    raise AssertionError(message)


def load_snapshots():
    folder = ROOT / 'tools/host-contract'
    shots = {}
    for path in sorted(folder.glob('*.json')):
        data = json.loads(path.read_text())
        shots[data['version_name']] = data
    return shots


def verify_snapshot(shot):
    version = shot['version_name']
    classes = shot['classes']
    for name, spec in CONTRACT['classes'].items():
        if name not in classes:
            if spec.get('optional'):
                continue
            fail('%s: missing class %s' % (version, name))
        info = classes[name]
        for field in spec.get('fields', []):
            check(field in info['fields'], '%s: %s lacks field %s' % (version, name, field))
        for method in spec.get('methods', []):
            check(any(m[0] + m[1] == method for m in info['methods']),
                  '%s: %s lacks method %s' % (version, name, method))
        for ctor in spec.get('ctors', []):
            check(ctor in info['ctors'], '%s: %s lacks constructor %s' % (version, name, ctor))
    drawer = shot.get('drawer')
    check(drawer, '%s: no drawer package discovered' % version)
    chain = shot.get('drawer_chain') or []
    check(chain and chain[0] == drawer, '%s: drawer chain starts elsewhere' % version)
    base = 'com/tencent/qqmusic/fragment/morefeatures/settings/base/BaseSettingPackage'
    check(base in chain, '%s: drawer is not a BaseSettingPackage subclass' % version)
    check(CONTRACT['drawer']['ctor'] in shot['classes'][drawer]['ctors'],
          '%s: drawer has no (Context, SettingEvent, Bundle) constructor' % version)
    check(not shot['classes'][drawer]['access'] & 0x200, '%s: drawer is an interface' % version)
    check(not shot['classes'][drawer]['access'] & 0x400, '%s: drawer is abstract' % version)


def verify_source():
    text = (ROOT / 'app/src/main/java/io/github/daqinshihuang/umusic/HostSettings.java').read_text()
    for name in CONTRACT['classes']:
        simple = name.rsplit('/', 1)[-1]
        check(simple in text, 'HostSettings no longer references %s; drop it from the contract' % name)
    declared = set()
    for name, spec in CONTRACT['classes'].items():
        for method in spec.get('methods', []):
            declared.add(method.split('(', 1)[0])
    for field in CONTRACT['classes']['com/tencent/qqmusic/fragment/morefeatures/settings/base/Setting']['fields']:
        declared.add(field)
    looked_up = set(re.findall(r'get(?:Declared)?Method\("([^"]+)"', text))
    looked_up |= set(re.findall(r'getField\("([^"]+)"', text))
    # Helpers resolved through the contract table rather than getMethod literals.
    looked_up -= {'getArguments', 'toString'}
    missing = sorted(looked_up - declared)
    check(not missing, 'HostSettings resolves symbols absent from the contract: %s' % missing)


def main():
    shots = load_snapshots()
    required = {'21.0.5.8', '21.0.6.8'}
    check(required <= set(shots), 'snapshots missing: %s' % sorted(required - set(shots)))
    for version in sorted(shots):
        verify_snapshot(shots[version])
        print('%s: %d classes, drawer %s' % (version, len(shots[version]['classes']), shots[version]['drawer']))
    verify_source()
    print('PASS: committed host snapshots satisfy the settings contract; source and contract agree')


if __name__ == '__main__':
    main()
