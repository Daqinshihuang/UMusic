#!/usr/bin/env python3
"""Publishes the built APK to this repository's GitHub Release.

The source repository is the only distribution point, mirroring the Sesame-F
model: pushing a ``v<version>`` tag builds the APK and writes the release in the
same repository. There is no second module repository and no versionCode-based
module tag.

Every step reconciles instead of creating: a missing release is created, an
existing release gets its title and body updated, an asset is replaced only when
its content differs, and assets from an older naming scheme are removed. Running
the job again after a partial failure repairs the state.
"""
import hashlib
import json
import os
import pathlib
import urllib.error
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parents[1]
CONFIG = json.loads((ROOT / 'release.json').read_text())
API = 'https://api.github.com'
UPLOADS = 'https://uploads.github.com'


def require(name):
    value = os.environ.get(name)
    if not value:
        raise SystemExit('%s is required before a public release' % name)
    return value


class Repo:
    def __init__(self, slug, token):
        self.slug = slug
        self.token = token

    def call(self, path, data=None, method='GET', absolute=None, raw=False):
        url = (absolute or API) + '/repos/' + self.slug + path
        if isinstance(data, bytes):
            body = data
        elif data is None:
            body = None
        else:
            body = json.dumps(data).encode()
        headers = {'Authorization': 'Bearer ' + self.token,
                   'Accept': 'application/vnd.github+json'}
        if body is not None:
            headers['Content-Type'] = 'application/octet-stream' if raw else 'application/json'
        request = urllib.request.Request(url, data=body, method=method, headers=headers)
        try:
            with urllib.request.urlopen(request) as response:
                payload = response.read()
                return json.loads(payload) if payload else {}
        except urllib.error.HTTPError as error:
            detail = error.read().decode('utf-8', 'replace')[:300]
            raise SystemExit('%s %s -> %s %s' % (method, url, error.code, detail))

    def release(self, tag):
        try:
            return self.call('/releases/tags/' + tag)
        except SystemExit:
            return None

    def create_release(self, tag, title, notes):
        return self.call('/releases', {
            'tag_name': tag,
            'name': title,
            'body': notes,
            'draft': False,
            'prerelease': False,
            'make_latest': 'true',
        }, 'POST')

    def update_release(self, release, title, notes):
        if release.get('name') == title and release.get('body') == notes:
            return release
        return self.call('/releases/%d' % release['id'], {'name': title, 'body': notes}, 'PATCH')

    def upload(self, release, path):
        name = path.name
        data = path.read_bytes()
        digest = 'sha256:' + hashlib.sha256(data).hexdigest()
        for asset in release.get('assets', []):
            if asset['name'] != name:
                continue
            if asset['size'] == len(data) and asset.get('digest') in (None, digest):
                return 'present'
            self.call('/releases/assets/%d' % asset['id'], method='DELETE')
        self.call('/releases/%d/assets?name=%s' % (release['id'], name),
                  data, 'POST', absolute=UPLOADS, raw=True)
        return 'uploaded'

    def remove_same_tag_drafts(self, tag, keep_id):
        """Drop stale drafts left by an interrupted ``gh release create``."""
        for item in self.call('/releases?per_page=100'):
            if item.get('draft') and item.get('tag_name') == tag and item['id'] != keep_id:
                self.call('/releases/%d' % item['id'], method='DELETE')
                print('  %s: removed duplicate draft %s (%d)' % (self.slug, tag, item['id']))


def publish(repo, tag, title, notes, assets):
    release = repo.release(tag)
    if release is None:
        release = repo.create_release(tag, title, notes)
        print('  %s: release %s created' % (repo.slug, tag))
    else:
        release = repo.update_release(release, title, notes)
        print('  %s: release %s reconciled' % (repo.slug, tag))
    for path in assets:
        print('  %s: %s %s' % (repo.slug, path.name, repo.upload(release, path)))
    keep = {path.name for path in assets}
    current = repo.release(tag) or release
    for asset in current.get('assets', []):
        if asset['name'] not in keep:
            repo.call('/releases/assets/%d' % asset['id'], method='DELETE')
            print('  %s: removed stale asset %s' % (repo.slug, asset['name']))
    repo.remove_same_tag_drafts(tag, release['id'])


def main():
    repo = Repo(require('GITHUB_REPOSITORY'), require('GITHUB_TOKEN'))
    expected = 'v' + CONFIG['version_name']
    tag = os.environ.get('GITHUB_REF_NAME', '')
    if not tag.startswith('v'):
        tag = expected
    if tag != expected:
        raise SystemExit('tag %s does not match release.json (%s)' % (tag, expected))
    assets = sorted(p for p in (ROOT / 'dist').iterdir() if p.is_file())
    if not assets:
        raise SystemExit('dist/ is empty: nothing to publish')
    publish(repo, tag, CONFIG['title'] + ' ' + tag,
            (ROOT / 'RELEASE_NOTES.md').read_text(), assets)
    print('%s is published to %s' % (CONFIG['version_name'], repo.slug))


if __name__ == '__main__':
    main()
