"""Validate ELF PT_LOAD alignment in arm64/x86_64 APK libraries for 16 KB Android pages."""
import struct
import sys
import zipfile

def check(path):
    failed = []
    count = 0
    with zipfile.ZipFile(path) as apk:
        for name in apk.namelist():
            if not name.endswith('.so') or not name.startswith(('lib/arm64-v8a/', 'lib/x86_64/')):
                continue
            data = apk.read(name)
            if data[:5] != b'\x7fELF\x02':
                failed.append((name, 'not ELF64'))
                continue
            endian = '<' if data[5] == 1 else '>'
            phoff = struct.unpack_from(endian + 'Q', data, 32)[0]
            size, num = struct.unpack_from(endian + 'HH', data, 54)
            for i in range(num):
                offset = phoff + i * size
                kind = struct.unpack_from(endian + 'I', data, offset)[0]
                alignment = struct.unpack_from(endian + 'Q', data, offset + 48)[0]
                if kind == 1 and alignment < 16_384:
                    failed.append((name, alignment))
            count += 1
    for error in failed:
        print('FAIL', *error)
    print(f'{count} ELF64 libraries checked; {len(failed)} alignment failures')
    return 1 if failed else 0

if __name__ == '__main__':
    sys.exit(check(sys.argv[1]))
