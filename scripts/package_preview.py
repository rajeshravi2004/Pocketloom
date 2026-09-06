"""Package checked builds for local evaluation. Never uses a debug key as a production upload key."""
from pathlib import Path
import hashlib
import os
import shutil
import subprocess
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
os.chdir(ROOT)
DEST = ROOT / 'dist'
DEST.mkdir(exist_ok=True)
sdk_line = next(line for line in (ROOT / 'local.properties').read_text().splitlines() if line.startswith('sdk.dir='))
sdk = Path(sdk_line.split('=',1)[1].replace('\\:', ':').replace('\\\\', '\\'))
signer = sdk / 'build-tools/35.0.0/apksigner.bat'
keystore = Path.home() / '.android/debug.keystore'
preview = DEST / 'Pocketloom-0.1.0-preview.apk'
env = os.environ.copy()
env['DEBUG'] = ''
subprocess.run([str(signer), 'sign', '--ks', str(keystore), '--ks-key-alias', 'androiddebugkey', '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--out', str(preview), 'app/build/outputs/apk/release/app-release-unsigned.apk'], env=env, check=True)
subprocess.run([str(signer), 'verify', str(preview)], env=env, check=True)
shutil.copy2('app/build/outputs/bundle/release/app-release.aab', DEST / 'Pocketloom-0.1.0-unsigned.aab')
subprocess.run([str(sdk / 'build-tools/35.0.0/zipalign.exe'), '-c', '-P', '16', '4', str(preview)], check=True)
subprocess.run(['python', 'scripts/check_native_alignment.py', str(preview)], check=True)
reports = list(Path('core/domain/build/test-results/test').glob('TEST*.xml')) + list(Path('app/build/outputs/androidTest-results/connected/debug').glob('TEST*.xml'))
assert len(reports) >= 2, 'Run unit and connected Android tests first'
counts = []
for path in reports:
    result = ET.parse(path).getroot()
    assert int(result.attrib.get('failures',0)) == 0 and int(result.attrib.get('errors',0)) == 0, 'Failing tests'
    counts.append(f"{result.attrib['name']}: {result.attrib['tests']} passed, 0 failed")
(DEST / 'BUILD-INFO.txt').write_text('\n'.join([
    'Pocketloom 0.1.0 — local evaluation build',
    'Application ID: app.pocketloom; min API 26; target API 36',
    'Preview APK: optimized release code, signed with LOCAL DEBUG CERTIFICATE.',
    'Do not use the preview certificate for Google Play. AAB is unsigned.',
    'No remote repository, policy site or Google Play listing has been published.',
    '', *counts, '',
    'ELF64 16 KB alignment and APK zip alignment: passed',
    'Physical-device GenAI, translation download/resume, OEM camera and Play Console validation: pending.',
    '', 'SHA-256:',
    *[f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}' for p in (preview, DEST / 'Pocketloom-0.1.0-unsigned.aab')],
]) + '\n', encoding='utf-8')
print('Preview APK and unsigned AAB packaged in dist/')
