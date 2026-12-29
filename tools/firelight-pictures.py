#!/usr/bin/env python3
"""
Firelight picture comparison: the same file in all four apps.

  compare <pictures> <references>   compare a run's pictures with the saved references and list every one that
                                    changed, is new or is gone. Prints FIRECHANGE lines and, for each changed picture,
                                    a FIREDIFF line: the new picture dimmed, with the changed pixels in red.
  decode <log> <folder> <app>       get the pictures back out of a build log (its FIREPIC lines). GitHub hides the
                                    app's name in logs as ***, so give the app's name (hearth, cauldron, ember,
                                    wildfire) to put it back.
  update <pictures> <references>    make a run's pictures the new references (after checking them against the boards).

Only the standard library: it runs on the build machine without installing anything.
"""
import base64, os, re, shutil, struct, sys, zlib

NOISE = 1  # pure drawing noise: a colour channel that moves by one step of 255 at most. Any pixel that moves more makes the picture a changed one


def read_png(path):
    data = open(path, 'rb').read()
    assert data[:8] == b'\x89PNG\r\n\x1a\n', path
    pos, idat, w = 8, b'', 0
    while pos < len(data):
        n, kind = struct.unpack('>I4s', data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + n]
        if kind == b'IHDR':
            w, h, depth, ctype, _, _, lace = struct.unpack('>IIBBBBB', body)
            assert depth == 8 and ctype in (2, 6) and lace == 0, f'{path}: only 8-bit RGB or RGBA PNGs'
            bpp = 4 if ctype == 6 else 3
        elif kind == b'IDAT':
            idat += body
        pos += 12 + n
    raw, stride, out, prev = zlib.decompress(idat), w * bpp, bytearray(), bytearray(w * bpp)
    for y in range(h):
        f, line = raw[y * (stride + 1)], bytearray(raw[y * (stride + 1) + 1:(y + 1) * (stride + 1)])
        for i in range(stride):
            a = line[i - bpp] if i >= bpp else 0
            b, c = prev[i], prev[i - bpp] if i >= bpp else 0
            if f == 1: line[i] = (line[i] + a) & 255
            elif f == 2: line[i] = (line[i] + b) & 255
            elif f == 3: line[i] = (line[i] + (a + b) // 2) & 255
            elif f == 4:
                p = a + b - c; pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                line[i] = (line[i] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        out += line if bpp == 3 else bytes(v for k, v in enumerate(line) if k % 4 != 3)
        prev = line
    return w, h, out  # RGB


def write_png(path, w, h, rgb):
    def chunk(kind, body): return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body))
    raw = b''.join(b'\x00' + bytes(rgb[y * w * 3:(y + 1) * w * 3]) for y in range(h))
    open(path, 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 2, 0, 0, 0))
                           + chunk(b'IDAT', zlib.compress(raw, 6)) + chunk(b'IEND', b''))


def compare(pics, refs):
    names = sorted(f for f in os.listdir(pics) if f.endswith('.png'))
    known = set(f for f in os.listdir(refs) if f.endswith('.png')) if os.path.isdir(refs) else set()
    changed, new, same, noise = [], [], 0, []
    for n in names:
        if n not in known:
            new.append(n); continue
        if open(os.path.join(pics, n), 'rb').read() == open(os.path.join(refs, n), 'rb').read():
            same += 1; continue
        w, h, a = read_png(os.path.join(pics, n))
        rw, rh, b = read_png(os.path.join(refs, n))
        if (w, h) != (rw, rh):
            changed.append((n, w * h, 1.0, f'size {rw}x{rh} -> {w}x{h}')); continue
        if a == b:
            same += 1; continue
        diff = bytearray(len(a)); count = 0
        for i in range(0, len(a), 3):
            moved = max(abs(a[i] - b[i]), abs(a[i + 1] - b[i + 1]), abs(a[i + 2] - b[i + 2])) > NOISE
            if moved:
                count += 1; diff[i:i + 3] = b'\xff\x30\x30'
            else:
                diff[i], diff[i + 1], diff[i + 2] = a[i] // 3, a[i + 1] // 3, a[i + 2] // 3
        if count:
            changed.append((n, count, count / (w * h), '')); out = f'/tmp/firediff_{n}'; write_png(out, w, h, diff)
        else:
            noise.append(n)
    gone = sorted(known - set(names))
    print(f'FIRELIGHT PICTURES: {len(changed)} changed, {len(new)} new, {len(gone)} gone, {same} unchanged, {len(noise)} with drawing noise only')
    for n, px, s, note in changed: print(f'FIRECHANGE changed {n} {px} pixels ({s * 100:.3f}%) {note}')
    for n in new: print(f'FIRECHANGE new {n}')
    for n in gone: print(f'FIRECHANGE gone {n}')
    for n, _, _, note in changed:
        if not note: print(f'FIREDIFF {n} ' + base64.b64encode(open(f'/tmp/firediff_{n}', 'rb').read()).decode())
    summary = os.environ.get('GITHUB_STEP_SUMMARY')
    if summary:
        with open(summary, 'a') as s:
            s.write(f'### Firelight pictures\n\n{len(changed)} changed, {len(new)} new, {len(gone)} gone, {same} unchanged, {len(noise)} with drawing noise only.\n\n')
            if changed or new or gone:
                s.write('| Picture | |\n|---|---|\n')
                for n, px, sh, note in changed: s.write(f'| {n} | changed, {px} pixels ({sh * 100:.3f}%) {note} |\n')
                for n in new: s.write(f'| {n} | new |\n')
                for n in gone: s.write(f'| {n} | gone |\n')
                s.write('\nCheck each changed picture against its board. If the change is meant, make it the new reference '
                        '(tools/firelight-pictures.py update); if not, something else moved along.\n')


def decode(log, folder, app):
    os.makedirs(folder, exist_ok=True)
    for line in open(log, errors='ignore'):
        m = re.search(r'FIREPIC (\S+\.png) ([A-Za-z0-9+/=]{100,})', line)
        if m: open(os.path.join(folder, m.group(1).replace('***', app)), 'wb').write(base64.b64decode(m.group(2)))


def update(pics, refs):
    os.makedirs(refs, exist_ok=True)
    for f in os.listdir(pics):
        if f.endswith('.png'): shutil.copy(os.path.join(pics, f), os.path.join(refs, f))


if __name__ == '__main__':
    cmd, *args = sys.argv[1:]
    {'compare': compare, 'decode': decode, 'update': update}[cmd](*args)
