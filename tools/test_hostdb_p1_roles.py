#!/usr/bin/env python3
"""Validates the P1 anchors already recorded for the bundled host build."""
import json
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from fetch_host import _cgi_response_params

ROOT = pathlib.Path(__file__).resolve().parent.parent
record = json.loads((ROOT / 'hostdb/21.0.6.8.json').read_text())

target = record['hooks'].get('cgi.response')
assert target, 'cgi.response missing from the bundled 21.0.6.8 record'
owner, _, rest = target.partition('#')
method, _, params = rest.partition('(')
assert owner == 'com.tencent.qqmusiccommon.cgi.response.parser.a', owner
assert method == 'd', method
params = params.rstrip(')').split(',') if params else []
descriptors = tuple({
    'java.lang.String': 'Ljava/lang/String;',
    'com.google.gson.JsonObject': 'Lcom/google/gson/JsonObject;',
}.get(value, 'L' + value.replace('.', '/') + ';') for value in params)
assert _cgi_response_params(descriptors), descriptors

# Every recorded P1 role must stay decodable by the module's Target parser:
# owner#method(type,...), with dots rather than slashes.
for role in ('cgi.response', 'push.all_songs', 'push.free_mode', 'push.car_ad',
             'vip.weak_reminder', 'ad.free_listen_dialog', 'ad.free_listen_route',
             'ad.green_trial_dialog', 'ad.green_trial_reset'):
    value = record['hooks'].get(role)
    if value is None:
        continue
    assert '#' in value and '/' not in value, value
    assert value.split('#', 1)[1].endswith(')'), value

print('PASS: P1 host anchors decode and keep the extractor signature')
