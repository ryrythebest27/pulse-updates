import base64
import contextlib
import hashlib
import importlib.util
import io
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location('publisher', Path(__file__).with_name('upload_release.py'))
publisher = importlib.util.module_from_spec(spec)
spec.loader.exec_module(publisher)


class PublisherChecks(unittest.TestCase):
    def fixture(self, directory):
        names = ['pulse-5.33.6+26.3.jar', 'Pulse-5.33.6-source.zip',
                 'stockfish-18-corresponding-source.zip', 'pulse-5.33.6-update.json']
        contents = [b'example client bytes', b'example Pulse source', b'example corresponding source']
        payload = {'version': '5.33.6', 'fileName': names[0], 'sha256': hashlib.sha256(contents[0]).hexdigest(),
                   'size': len(contents[0]), 'url': f'https://github.com/{publisher.REPO}/releases/download/v5.33.6/{names[0]}'}
        contents.append(json.dumps({'signed': base64.b64encode(json.dumps(payload).encode()).decode(),
                                    'signature': 'locally-verified-before-transport'}).encode())
        plan = {'schema': 1, 'version': '5.33.6', 'tag': 'v5.33.6', 'releaseId': 42, 'assets': []}
        blobs = {}
        for name, data in zip(names, contents):
            sha = hashlib.sha1(b'blob ' + str(len(data)).encode() + b'\0' + data).hexdigest()
            blobs[sha] = {'encoding': 'base64', 'size': len(data), 'content': base64.b64encode(data).decode()}
            plan['assets'].append({'name': name, 'size': len(data), 'sha256': hashlib.sha256(data).hexdigest(), 'chunks': [sha]})
        folder = directory / 'release-uploads'
        folder.mkdir()
        file = folder / 'v5.33.6.json'
        file.write_text(json.dumps(plan))
        return plan, blobs

    def run_fixture(self, mode):
        with tempfile.TemporaryDirectory() as temporary:
            directory = Path(temporary)
            plan, blobs = self.fixture(directory)
            calls, uploads = [], []
            if mode == 'create':
                plan['releaseId'] = 0
                plan['sourceCommit'] = '1' * 40
                plan['notes'] = 'Reviewed release notes.'
                (directory / 'release-uploads/v5.33.6.json').write_text(json.dumps(plan))
            if mode == 'tampered':
                blobs[plan['assets'][0]['chunks'][0]]['content'] = base64.b64encode(b'changed').decode()
                blobs[plan['assets'][0]['chunks'][0]]['size'] = 7
            release = {'id': 42, 'tag_name': 'v5.33.6', 'draft': True, 'assets': []}
            if mode == 'occupied':
                release['assets'] = [{'name': plan['assets'][0]['name'], 'size': 1, 'digest': 'sha256:' + '0' * 64}]

            def api(path, method='GET', data=None, absent=False):
                calls.append((path, method))
                if path.startswith('/git/blobs/'):
                    return blobs[path.rsplit('/', 1)[1]]
                if path == '/releases/tags/v5.33.6':
                    self.assertTrue(absent)
                    return None
                if path == '/releases' and method == 'POST':
                    self.assertTrue(data['draft'])
                    self.assertEqual(data['target_commitish'], '1' * 40)
                    self.assertFalse(uploads)
                    return release
                if path == '/releases/42' and method == 'GET':
                    return release
                if path == '/releases/42' and method == 'PATCH':
                    self.assertEqual(len(uploads), 4)
                    release['draft'] = False
                    return release
                if path == '/contents/pulse-update.json' and method == 'GET':
                    return None
                if path == '/contents/pulse-update.json' and method == 'PUT':
                    self.assertFalse(release['draft'])
                    envelope = base64.b64decode(data['content'])
                    self.assertEqual(envelope, (directory / 'release-output/pulse-5.33.6-update.json').read_bytes())
                    return {}
                raise AssertionError('Unexpected API call ' + path)

            def gh(args, **kwargs):
                self.assertEqual(args[:4], ['gh', 'release', 'upload', 'v5.33.6'])
                file = directory / args[4]
                asset = next(a for a in plan['assets'] if a['name'] == file.name)
                self.assertEqual(publisher.digest(file), asset['sha256'])
                release['assets'].append({'name': file.name, 'size': file.stat().st_size,
                                          'digest': 'sha256:' + asset['sha256']})
                uploads.append(file.name)

            previous = Path.cwd()
            try:
                os.chdir(directory)
                with patch.dict(os.environ, {'GITHUB_REPOSITORY': publisher.REPO}), patch.object(publisher, 'TOKEN', 'test-only'), patch.object(publisher, 'request', api), patch.object(publisher.subprocess, 'run', gh), patch('sys.argv', ['upload_release.py', 'release-uploads/v5.33.6.json']), contextlib.redirect_stdout(io.StringIO()):
                    if mode in ('valid', 'create'):
                        publisher.main()
                    else:
                        with self.assertRaises((ValueError, RuntimeError)):
                            publisher.main()
            finally:
                os.chdir(previous)
            if mode in ('valid', 'create'):
                self.assertEqual(len(uploads), 4)
                self.assertEqual(calls[-1], ('/contents/pulse-update.json', 'PUT'))
            else:
                self.assertFalse(any(method in ('PUT', 'PATCH') for _, method in calls))
                self.assertTrue(release['draft'])

    def test_valid_uploads_then_publishes_then_manifest(self):
        self.run_fixture('valid')

    def test_creates_only_reviewed_draft_then_uploads(self):
        self.run_fixture('create')

    def test_tampered_blob_never_publishes(self):
        self.run_fixture('tampered')

    def test_occupied_asset_is_preserved(self):
        self.run_fixture('occupied')


if __name__ == '__main__':
    unittest.main()
