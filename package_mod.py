"""Build Pulse from source; never inherit executable code from an old Pulse JAR."""
import hashlib
import io
import json
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

root = Path(__file__).resolve().parent
dependency_lock = json.loads((root / 'vendor/security-dependencies.json').read_bytes())
for filename, expected in dependency_lock.items():
    path = root / 'vendor' / filename
    if path.parent != root / 'vendor' or hashlib.sha256(path.read_bytes()).hexdigest() != expected:
        raise RuntimeError(f'Pinned build dependency changed: {filename}')
version = json.loads((root / 'src/base/resources/fabric.mod.json').read_bytes())['version']
output = root / f'dist/pulse-{version}+26.3.jar'
output.parent.mkdir(exist_ok=True)
if output.exists():
    raise FileExistsError(f"Refusing to replace an existing Pulse artifact: {output.name}")
entries, origins = {}, {}

def add(name, data, origin):
    if name.startswith('/') or '..' in Path(name).parts or chr(92) in name:
        raise RuntimeError(f'Invalid archive path: {name}')
    if name in entries:
        raise RuntimeError(f'Duplicate archive entry: {name}')
    entries[name], origins[name] = data, origin

for directory in (root / '.work/classes', root / 'src/base/resources', root / 'src/main/resources'):
    for path in sorted(directory.rglob('*')):
        if path.is_file():
            add(path.relative_to(directory).as_posix(), path.read_bytes(), str(directory.relative_to(root)).replace(chr(92), '/'))

# This separate JVM has no Minecraft/Fabric classes, network downloader or publisher.
# It can only verify a signed release and replace Pulse after the runtime lock releases.
helper_entries = {
    'META-INF/MANIFEST.MF': b'Manifest-Version: 1.0\r\nMain-Class: ultrafps.pulse.update.core.UpdateHelper\r\n\r\n',
    'META-INF/LICENSE-Gson.txt': (root / 'vendor/Gson-LICENSE.txt').read_bytes(),
    'META-INF/NOTICE': b'Gson, Copyright 2008 Google Inc., Apache License 2.0.\nPulse update helper: source in ultrafps/pulse/update/core.\n',
}
helper_prefix = 'ultrafps/pulse/update/core/'
for name, data in entries.items():
    if name.startswith(helper_prefix) and name.endswith('.class') and not name.startswith(helper_prefix + 'ReleaseDownload'):
        helper_entries[name] = data
with ZipFile(root / 'vendor/gson-2.14.0.jar') as gson:
    for name in gson.namelist():
        if name.startswith('com/google/gson/') and name.endswith('.class'):
            helper_entries[name] = gson.read(name)
helper_buffer = io.BytesIO()
with ZipFile(helper_buffer, 'w', ZIP_DEFLATED, compresslevel=9) as helper:
    for name in sorted(helper_entries):
        info = ZipInfo(name, (2026, 12, 14, 0, 0, 0))
        info.compress_type, info.external_attr = ZIP_DEFLATED, 0o644 << 16
        helper.writestr(info, helper_entries[name], compresslevel=9)
helper_bytes = helper_buffer.getvalue()
add('assets/pulse/update/helper.jar', helper_bytes, 'isolated helper from reviewed source + pinned Gson')
add('assets/pulse/update/helper.sha256', hashlib.sha256(helper_bytes).hexdigest().encode('ascii'), 'generated helper hash')

# Only the reviewed browser helper and exact Microsoft SDK dependencies may be embedded.
web_lock = json.loads((root / 'vendor/phone-web-lock.json').read_bytes())
web_dir = root / '.work/phone541/web-build-final-photo'
web_manifest = (web_dir / 'manifest.json').read_bytes()
if hashlib.sha256(web_manifest).hexdigest() != web_lock['manifestSha256']:
    raise RuntimeError('Web helper manifest changed; review its source/build before updating the lock')
web_sources = {'WebPolicy.cs', 'WebWire.cs', 'WebInput.cs', 'PhoneWebHost.cs', 'WebUpload.cs', 'PhotoSelection.cs'}
if set(web_lock['sourceSha256']) != web_sources:
    raise RuntimeError('Unexpected reviewed web source inventory')
for name, expected in web_lock['sourceSha256'].items():
    if hashlib.sha256((root / 'tools/phone-web' / name).read_bytes()).hexdigest() != expected:
        raise RuntimeError('Reviewed web helper source changed: ' + name)
web_names = {'PulsePhoneWeb.exe', 'Microsoft.Web.WebView2.Core.dll', 'Microsoft.Web.WebView2.WinForms.dll',
             'WebView2Loader.dll', 'WebView2-LICENSE.txt', 'WebView2-NOTICE.txt'}
if set(web_lock['files']) != web_names:
    raise RuntimeError('Unexpected web helper bundle inventory')
add('assets/pulse/web/manifest.json', web_manifest, 'reviewed web helper manifest')
for name, detail in sorted(web_lock['files'].items()):
    data = (web_dir / name).read_bytes()
    if len(data) != detail['size'] or hashlib.sha256(data).hexdigest() != detail['sha256']:
        raise RuntimeError('Reviewed web helper dependency changed: ' + name)
    add('assets/pulse/web/' + name, data, 'reviewed source-built web helper + pinned official WebView2 SDK')

# The local clip encoder uses only Windows' inbox Media Foundation APIs.
video_lock = json.loads((root / 'vendor/phone-video-lock.json').read_bytes())
video_dir = root / '.work/phone540/video-build'
video_manifest = (video_dir / 'manifest.json').read_bytes()
if hashlib.sha256(video_manifest).hexdigest() != video_lock['manifestSha256']:
    raise RuntimeError('Reviewed video helper manifest changed')
video_sources = {'MfNative.cs', 'VideoMedia.cs', 'VideoHost.cs', 'GameAudio.cs', 'AudioMux.cs'}
if set(video_lock['sourceSha256']) != video_sources:
    raise RuntimeError('Unexpected video source inventory')
for name, expected in video_lock['sourceSha256'].items():
    if hashlib.sha256((root / 'tools/phone-video' / name).read_bytes()).hexdigest() != expected:
        raise RuntimeError('Reviewed video source changed: ' + name)
video_exe = (video_dir / 'PulsePhoneVideo.exe').read_bytes()
if len(video_exe) != video_lock['file']['size'] or hashlib.sha256(video_exe).hexdigest() != video_lock['file']['sha256']:
    raise RuntimeError('Reviewed video encoder changed')
if json.loads(video_manifest) != dict(schema=1, protocol=1, file='PulsePhoneVideo.exe', **video_lock['file']):
    raise RuntimeError('Video manifest and source lock disagree')
add('assets/pulse/video/manifest.json', video_manifest, 'reviewed first-party video helper manifest')
add('assets/pulse/video/PulsePhoneVideo.exe', video_exe, 'reviewed first-party source-built Media Foundation encoder')

# Only the pinned third-party world-generation dependency is embedded.
# Its menus, entrypoints, executors and renderer are not loaded.
seedray = root / 'vendor/seedray-1-26.3.jar'
with ZipFile(seedray) as engine:
    for name in sorted(engine.namelist()):
        if (name.startswith(('com/epicskydex/seedray/seed/',
                             'com/epicskydex/seedray/config/',
                             'com/epicskydex/seedray/platform/'))
                or name == 'com/epicskydex/seedray/Seedray.class'):
            if name.endswith('.class'):
                add(name, engine.read(name), seedray.name)
        elif 'license' in name.lower() and not name.endswith('/'):
            add('META-INF/seedray/' + name, engine.read(name), seedray.name)
numbers = root / 'vendor/BreakInfinity-0.2.0.jar'
with ZipFile(numbers) as source:
    for name in sorted(source.namelist()):
        if name.endswith('.class') and name.startswith('io/github/ad417/'):
            add(name, source.read(name), numbers.name)
for name in ('BreakInfinity-LICENSE.txt', 'BreakInfinity-0.2.0.pom'):
    add('META-INF/' + name, (root / 'vendor' / name).read_bytes(), 'vendor/' + name)

# Require a fresh compiled equivalent for every original top-level class.
base_sources = list((root / 'src/base/java').rglob('*.java'))
for source in base_sources:
    name = source.relative_to(root / 'src/base/java').with_suffix('.class').as_posix()
    if name not in entries or origins[name] != '.work/classes':
        raise RuntimeError(f'Missing rebuilt original class: {name}')
for name in entries:
    if name.startswith('ultrafps/') and name.endswith('.class') and origins[name] != '.work/classes':
        raise RuntimeError(f'Unexplained executable Pulse code: {name}')
native = 'assets/pulse/engine/stockfish-windows-x86-64.exe'
assert hashlib.sha256(entries[native]).hexdigest() == '9bde420202717ce083412027fbfb8c5c935b537591d712be8a8a8bae92f6e8d6'
inventory = {'version': version, 'baseSourceFiles': len(base_sources),
             'entries': [{'path': n, 'origin': origins[n], 'sha256': hashlib.sha256(entries[n]).hexdigest()}
                         for n in sorted(entries)]}
add('META-INF/pulse-build-inventory.json', json.dumps(inventory, indent=2).encode(), 'generated inventory')

# Fixed ordering/timestamps make identical inputs reproducible.
with ZipFile(output, 'x', ZIP_DEFLATED, compresslevel=9) as target:
    for name in sorted(entries):
        info = ZipInfo(name, (2026, 12, 14, 0, 0, 0))
        info.compress_type, info.external_attr = ZIP_DEFLATED, 0o644 << 16
        target.writestr(info, entries[name], compresslevel=9)
with ZipFile(output) as target:
    assert target.testzip() is None
    assert len(target.namelist()) == len(set(target.namelist()))
count = sum(n.startswith('ultrafps/') and n.endswith('.class') for n in entries)
print(f'Rebuilt {len(base_sources)} original source files; {count} Pulse classes from source; no original Pulse bytecode copied')
print(f'SHA-256 {hashlib.sha256(output.read_bytes()).hexdigest()}')
