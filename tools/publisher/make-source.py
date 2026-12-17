"""Create an explicit source snapshot. Never traverse config, .work, phone upstream or publisher keys."""
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

root = Path(__file__).resolve().parents[2]
version = json.loads((root / 'src/base/resources/fabric.mod.json').read_bytes())['version']
excluded = {'CasesApp.java', 'HiLoApp.java', 'HiLoState.java', 'BlockCases.java',
            'PokerClient.java', 'PokerHand.java', 'PokerCards.java', 'WalletTransfers.java', 'PhoneGameChecks.java'}
entries = {}
for folder in ('src/base', 'src/main', 'src/test', 'companion/src', 'tools/phone-web', 'tools/phone-video', 'tools/relay', 'relay/src', 'relay/test'):
    for file in sorted((root / folder).rglob('*')):
        if file.is_file() and not file.is_symlink() and file.name not in excluded and file.suffix not in ('.class', '.exe', '.jar'):
            entries[file.relative_to(root).as_posix()] = file.read_bytes()
for name in ('build.ps1', 'package_mod.py', 'tools/publisher/PublisherTool.java',
             'tools/publisher/build.ps1', 'tools/publisher/make-source.py',
             'tools/publisher/upload_release.py', 'tools/publisher/test_upload_release.py',
             '.github/workflows/publish-release.yml', '.github/workflows/refresh-mojang-keys.yml',
             'relay/mojang-player-keys.json',
             'vendor/security-dependencies.json', 'vendor/Gson-LICENSE.txt',
             'vendor/BreakInfinity-LICENSE.txt', 'vendor/BreakInfinity-0.2.0.pom',
             'vendor/Atkinson-Hyperlegible-OFL.txt', 'Pulse-UPDATES.md', 'Pulse-5.31-RELEASE.md',
             'vendor/phone-web-lock.json', 'vendor/phone-video-lock.json', 'relay/package.json', 'relay/wrangler.toml', 'relay/README.md', 'relay/PROTOCOL.md',
             'Pulse-5.32-RELEASE.md', 'Pulse-5.32-GAMES.md', 'Pulse-5.32-SECURITY.md',
             'Pulse-5.33-RELEASE.md', 'Pulse-5.33-GAMES.md', 'Pulse-5.33-SECURITY.md',
             'Pulse-5.33.2-RELEASE.md', 'Pulse-5.33.2-GAMES.md', 'Pulse-5.33.2-SECURITY.md',
             'Pulse-5.33.3-RELEASE.md', 'Pulse-5.33.4-RELEASE.md', 'Pulse-5.33.5-RELEASE.md', 'Pulse-5.33.6-RELEASE.md', 'Pulse-5.33.7-RELEASE.md', 'Pulse-5.33.8-RELEASE.md', 'Pulse-5.33.9-RELEASE.md', 'Pulse-5.31-Dungeon-CHECKPOINT.md'):
    entries[name] = (root / name).read_bytes()
for name in ('WebPolicy.cs', 'WebWire.cs', 'WebInput.cs', 'WebUpload.cs', 'PhotoSelection.cs', 'PhoneWebHost.cs'):
    if 'tools/phone-web/' + name not in entries:
        raise FileNotFoundError('Missing production web helper source: ' + name)
entries['SOURCE-BUILD.txt'] = b'''Pulse source snapshot; no personal configs, accounts, chats, keys or upstream phone source.
Build on Windows with Java 25, Minecraft 26.3 and its Fabric libraries, ECJ, MixinExtras,
and the dependencies listed in build.ps1. Python 3 is required; -Python can select it.
Vendor JARs are omitted and must match vendor/security-dependencies.json.
The Stockfish executable is omitted: extract assets/pulse/engine/stockfish-windows-x86-64.exe
from the verified release JAR into the same src/main/resources path. Its pinned SHA-256
is enforced by package_mod.py. The exact corresponding Stockfish 18 source is a separate
release asset and is included in the complete local pack's LICENSES folder.
Pulse is rebuilt from source; no old Pulse bytecode is used by compilation or packaging.
Third-party binaries retain their original licenses and are not independently rewritten.
For phone web apps, obtain official Microsoft.Web.WebView2 SDK1.0.4402.50 from its
NuGet package and extract it to vendor/webview2/sdk. tools/phone-web/build.ps1 checks
the three required Microsoft DLL hashes and compiles only the six listed production
C# source files with Windows' .NET Framework compiler. Run its policy/input/protocol
checks separately. Helper output belongs in .work/phone542/web-build-final (never a profile).
The legacy C# compiler may produce a different MVID/timestamp on another machine:
after reviewing that rebuild, update vendor/phone-web-lock.json to its manifest hash,
per-file hashes and the six source hashes. package_mod.py rejects an unreviewed change.
Build tools/phone-video/build-helper.ps1 with -OutputDirectory .work/phone540/video-build
for the separate inbox-Media-Foundation clip encoder. Review its five C# sources and
update vendor/phone-video-lock.json to the resulting source, binary and manifest pins.
The video manifest has exactly schema, protocol, file, sha256 and size. No downloaded
encoder, microphone capture, desktop capture, publisher key or browser profile is used.
The client verifies every embedded file when extracting it and never downloads a helper.
Only source, pins and license notices belong in this source ZIP: browser profiles,
cookies, compiled test fixtures, cache and private publisher keys are excluded.
The private Ed25519 publisher key is intentionally absent. PublisherTool keygen is only
for a separate project/test key; replacing the production public key breaks update trust.
'''
entries['SOURCE-INVENTORY.json'] = json.dumps({'version': version, 'files': {
    name: hashlib.sha256(data).hexdigest() for name, data in sorted(entries.items())}}, indent=2).encode()
out = root / 'dist' / f'Pulse-{version}-source.zip'
if out.exists():
    raise FileExistsError(f'Refusing to replace existing source snapshot: {out.name}')
with ZipFile(out, 'x', ZIP_DEFLATED, compresslevel=9) as archive:
    for name, data in sorted(entries.items()):
        assert not name.startswith('/') and '..' not in Path(name).parts and '\\' not in name
        assert not any(s in name.lower() for s in ('private.pk8', 'release-public.der', 'phone.json', '.codex/', '.work/'))
        info = ZipInfo(name, (2026, 12, 15, 0, 0, 0))
        info.compress_type, info.external_attr = ZIP_DEFLATED, 0o644 << 16
        archive.writestr(info, data, compresslevel=9)
with ZipFile(out) as archive:
    assert archive.testzip() is None
print(f'Source snapshot: {len(entries)} explicit files, {out.stat().st_size:,} bytes')
print('Source SHA256=' + hashlib.sha256(out.read_bytes()).hexdigest())
