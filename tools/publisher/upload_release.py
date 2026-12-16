"""GitHub-runner upload only. No private keys, game files, executable assets or user data are run."""
import base64
import hashlib
import json
import os
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

REPO = 'ryrythebest27/pulse-updates'
API = 'https://api.github.com/repos/' + REPO
TOKEN = os.environ.get('GH_TOKEN', '')


def request(suffix, method='GET', data=None, absent=False):
    if not suffix.startswith('/') or '..' in suffix:
        raise ValueError('Unexpected repository API path')
    payload = None if data is None else json.dumps(data).encode()
    req = urllib.request.Request(API + suffix, data=payload, method=method, headers={
        'Authorization': 'Bearer ' + TOKEN, 'Accept': 'application/vnd.github+json',
        'X-GitHub-Api-Version': '2022-11-28', 'User-Agent': 'Pulse-Verified-Publisher',
        'Content-Type': 'application/json'})
    for attempt in range(4):
        try:
            with urllib.request.urlopen(req, timeout=60) as response:
                return json.loads(response.read(12 * 1024 * 1024))
        except urllib.error.HTTPError as e:
            if absent and e.code == 404:
                return None
            if e.code not in (429, 500, 502, 503, 504) or attempt == 3:
                raise RuntimeError(f'GitHub repository API returned HTTP {e.code}') from None
        except (TimeoutError, urllib.error.URLError):
            if attempt == 3:
                raise RuntimeError('GitHub repository API timed out') from None
        time.sleep(2 ** attempt)


def digest(file):
    with file.open('rb') as data:
        return hashlib.file_digest(data, 'sha256').hexdigest()


def main():
    if os.environ.get('GITHUB_REPOSITORY') != REPO or not TOKEN:
        raise RuntimeError('Run only in the authorized repository release job')
    plan_path = Path(sys.argv[1])
    if plan_path.as_posix() != 'release-uploads/v5.33.3.json' or plan_path.stat().st_size > 96 * 1024:
        raise ValueError('Unexpected release plan')
    plan = json.loads(plan_path.read_text(encoding='utf-8'))
    if plan['schema'] != 1 or plan['version'] != '5.33.3' or plan['tag'] != 'v5.33.3':
        raise ValueError('Wrong release version')
    expected = {'pulse-5.33.3+26.3.jar', 'Pulse-5.33.3-source.zip',
                'stockfish-18-corresponding-source.zip', 'pulse-5.33.3-update.json'}
    assets = plan['assets']
    if len(assets) != 4 or {a['name'] for a in assets} != expected:
        raise ValueError('Unexpected asset names')
    output = Path('release-output')
    output.mkdir(exist_ok=False)
    for asset in assets:
        if not re.fullmatch(r'[0-9a-f]{64}', asset['sha256']) or not 1 <= asset['size'] <= 192 * 1024 * 1024:
            raise ValueError('Invalid signed-size inventory')
        file = output / asset['name']
        chunks = asset['chunks']
        if not 1 <= len(chunks) <= 100:
            raise ValueError('Unexpected chunk count')
        total = 0
        with file.open('xb') as target:
            for sha in chunks:
                if not re.fullmatch(r'[0-9a-f]{40}', sha):
                    raise ValueError('Invalid Git object ID')
                blob = request('/git/blobs/' + sha)
                if blob['encoding'] != 'base64' or blob['size'] > 2 * 1024 * 1024:
                    raise ValueError('Oversized Git blob')
                data = base64.b64decode(blob['content'])
                if len(data) != blob['size'] or hashlib.sha1(b'blob ' + str(len(data)).encode() + b'\0' + data).hexdigest() != sha:
                    raise ValueError('Git blob integrity mismatch')
                total += len(data)
                if total > asset['size']:
                    raise ValueError('Asset exceeds expected size')
                target.write(data)
        if total != asset['size'] or digest(file) != asset['sha256']:
            raise ValueError('Reassembled asset hash mismatch')
        print('Verified', asset['name'], asset['sha256'], flush=True)
    manifest_file = output / 'pulse-5.33.3-update.json'
    envelope = json.loads(manifest_file.read_text(encoding='utf-8'))
    payload = json.loads(base64.b64decode(envelope['signed']))
    jar = next(a for a in assets if a['name'].endswith('.jar'))
    if (payload['version'] != plan['version'] or payload['sha256'] != jar['sha256'] or
            payload['fileName'] != jar['name'] or payload['size'] != jar['size'] or
            payload['url'] != f'https://github.com/{REPO}/releases/download/{plan["tag"]}/{jar["name"]}'):
        raise ValueError('Signed client manifest does not match the verified assets')
    # The envelope was signed locally. This job has no publisher key and cannot sign a different JAR.
    if type(plan.get('releaseId')) is not int or plan['releaseId'] < 0:
        raise ValueError('Invalid reviewed release draft ID')
    if plan['releaseId']:
        release = request('/releases/' + str(plan['releaseId']))
    else:
        release = request('/releases/tags/' + plan['tag'], absent=True)
        if release is None:
            notes = plan.get('notes', '')
            source = plan.get('sourceCommit', '')
            if not isinstance(notes, str) or not 1 <= len(notes) <= 16000 or not re.fullmatch(r'[0-9a-f]{40}', source):
                raise ValueError('Missing reviewed source commit or release notes')
            release = request('/releases', 'POST', {'tag_name': plan['tag'],
                'target_commitish': source, 'name': 'Pulse ' + plan['version'],
                'body': notes, 'draft': True, 'prerelease': False})
    if release['tag_name'] != plan['tag']:
        raise RuntimeError('Reviewed release draft tag changed')
    existing = {a['name']: a for a in release['assets']}
    for asset in assets:
        old = existing.get(asset['name'])
        if old:
            if old['size'] != asset['size'] or old.get('digest') != 'sha256:' + asset['sha256']:
                raise RuntimeError('Existing release asset differs; it was preserved')
            continue
        subprocess.run(['gh', 'release', 'upload', plan['tag'], str(output / asset['name']), '--repo', REPO], check=True, timeout=300)
    confirmed = request('/releases/' + str(release['id']))
    uploaded = {a['name']: a for a in confirmed['assets']}
    for asset in assets:
        actual = uploaded.get(asset['name'])
        if not actual or actual['size'] != asset['size'] or actual.get('digest') != 'sha256:' + asset['sha256']:
            raise RuntimeError('Server asset digest was not confirmed; draft kept')
    if confirmed['draft']:
        request('/releases/' + str(release['id']), 'PATCH', {'draft': False, 'make_latest': 'true'})
    # Publish the exact already-signed envelope only after all public release assets are confirmed.
    old = request('/contents/pulse-update.json', absent=True)
    body = {'message': 'Publish verified signed Pulse 5.33.3 update manifest',
            'content': base64.b64encode(manifest_file.read_bytes()).decode(), 'branch': 'main'}
    if old:
        prior = base64.b64decode(old['content'])
        if prior == manifest_file.read_bytes():
            print('Signed update manifest is already current')
            return
        body['sha'] = old['sha']
    request('/contents/pulse-update.json', 'PUT', body)
    print('Published release and its exact signed update manifest')


if __name__ == '__main__':
    main()
