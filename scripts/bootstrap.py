"""Download a private build toolchain. No machine-wide environment changes."""
from pathlib import Path
import concurrent.futures, hashlib, urllib.request, zipfile, shutil

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / '.tools'
DEST.mkdir(exist_ok=True)

def fetch(url, path):
    if not path.exists():
        print('Downloading', path.name, flush=True)
        urllib.request.urlretrieve(url, path)
    return path

def gradle():
    url = 'https://services.gradle.org/distributions/gradle-8.13-bin.zip'
    archive = fetch(url, DEST / 'gradle.zip')
    expected = urllib.request.urlopen(url + '.sha256').read().decode().strip()
    assert hashlib.sha256(archive.read_bytes()).hexdigest() == expected, 'Gradle checksum mismatch'
    if not (DEST / 'gradle-8.13').exists():
        with zipfile.ZipFile(archive) as z: z.extractall(DEST)
    print('Gradle ready', flush=True)

def android():
    import xml.etree.ElementTree as ET
    data = urllib.request.urlopen('https://dl.google.com/android/repository/repository2-3.xml').read()
    root = ET.fromstring(data)
    package = next(p for p in root.findall('remotePackage') if p.attrib['path'] == 'cmdline-tools;latest')
    item = next(a for a in package.findall('archives/archive') if a.findtext('host-os') == 'windows')
    entry = item.find('complete')
    archive = fetch('https://dl.google.com/android/repository/' + entry.findtext('url'), DEST / 'android-tools.zip')
    assert hashlib.sha1(archive.read_bytes()).hexdigest() == entry.findtext('checksum'), 'SDK checksum mismatch'
    sdk = DEST / 'android-sdk'
    target = sdk / 'cmdline-tools' / 'latest'
    if not target.exists():
        stage = DEST / 'sdk-unpack'
        with zipfile.ZipFile(archive) as z: z.extractall(stage)
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.move(str(stage / 'cmdline-tools'), str(target))
    (ROOT / 'local.properties').write_text('sdk.dir=' + sdk.as_posix().replace(':', '\\:') + '\n')
    print('Android command-line tools ready', flush=True)

with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
    for result in pool.map(lambda f: f(), [gradle, android]): pass
