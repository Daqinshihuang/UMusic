#!/usr/bin/env python3
"""Static invariants that keep the settings page and diagnostics honest.

These are source-level checks: they catch a switch whose preference key no feature reads,
two copies of the default-off list drifting apart, and diagnostics that report notes as
errors. They run in milliseconds and need no Android jar.
"""
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / 'app/src/main/java/io/github/daqinshihuang/umusic'
SETTINGS = (SRC / 'HostSettings.java').read_text()
ENTRY = (SRC / 'Entry.java').read_text()


def check(ok, message):
    if not ok:
        raise AssertionError(message)


def main():
    keys = re.findall(r'new Row\("([a-z0-9_]+)"', SETTINGS)
    check(len(keys) == len(set(keys)), 'duplicate switch keys: %s' % sorted({k for k in keys if keys.count(k) > 1}))
    check(len(keys) >= 25, 'switch list unexpectedly short: %d' % len(keys))

    others = '\n'.join(p.read_text() for p in SRC.glob('*.java') if p.name != 'HostSettings.java')
    dead = [key for key in keys if '"%s"' % key not in others]
    check(not dead, 'switches no feature reads: %s' % dead)

    # One default-off list: the native page and the runtime gate must agree.
    check('Entry.defaultOn(key)' in SETTINGS, 'settings page must delegate defaultOn to Entry')
    check('"copy_enhance".equals' not in SETTINGS, 'default-off list duplicated in HostSettings')

    # Notes are remarks, not failures; the console must not show them as errors.
    note_body = ENTRY.split('void note(String feature,String detail)', 1)[1].split('}', 1)[0]
    check('note=' in note_body, 'note() must store its own field')
    check('error+=' not in note_body, 'note() must not append to the error field')
    check('j.put("note",s.note)' in ENTRY, 'diagnostics must expose the note field')
    warning_body = ENTRY.split('void warning(String feature,String target,Throwable error)', 1)[1].split('}', 1)[0]
    check('s.error.length()<' in warning_body, 'repeated warnings must be bounded')

    # A failed settings install must stay retryable on later lifecycles.
    check('boolean install(' in SETTINGS, 'HostSettings.install must report success')
    check('if(HostSettings.install(this,loader))settingsInstalled.set(true)' in ENTRY,
          'Entry must only mark settings installed on success')
    check('ensureSettingsHooks();' in ENTRY.split('onActivityResumed', 1)[1].split('}', 1)[0],
          'activity resume must retry a failed settings install')

    print('PASS: %d switches all consumed, single default-off list, notes separated from errors, retryable install' % len(keys))


if __name__ == '__main__':
    main()
