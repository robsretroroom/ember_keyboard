#!/usr/bin/env python3
"""
Firelight picture comparison: the same file in every app. It comes from tools/ of the kit's repo; change it only there.

  compare <pictures> <references>   compare a run's pictures with the saved references and list every one that
                                    changed, is new or is gone. Prints FIRECHANGE lines and, for each changed picture,
                                    a FIREDIFF line: the new picture dimmed, with the changed pixels in red.
      --show                        also every changed and new picture itself, a FIREPIC line each. The unchanged ones
                                    only make the log so long that GitHub cuts it.
      --part                        only some of the tests ran: a picture that is missing is not gone.
      --noise 2                     a pixel counts as changed when a colour channel moved by more than this (of 255).
      --spot 40 12                  leave out a picture where at most 40 pixels in one spot smaller than 12 x 12 changed.
  decode <log> <folder> <app>       get the pictures back out of a build log (its FIREPIC lines). GitHub hides the
                                    app's name in logs as ***, so give the app's name (hearth, cauldron, ember,
                                    wildfire, woodpile, roost) to put it back.
  update <pictures> <references>    make a run's pictures the new references (after checking them against the boards).

With Pillow it takes a hundredth of a second for a picture, without it two seconds, and the result is the same. So on the
build machine, before it:  python3 -m pip install --break-system-packages --only-binary :all: pillow || true
"""
import argparse, base64, os, re, shutil, struct, sys, zlib
try:
    from PIL import Image, ImageChops
except ImportError:
    Image = None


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


def slow(new, ref, noise, out):
    """Two pictures without Pillow: (size, size of the reference, changed pixels, the box they lie in)."""
    w, h, a = read_png(new)
    rw, rh, b = read_png(ref)
    if (w, h) != (rw, rh): return (w, h), (rw, rh), 0, None
    diff = bytearray(len(a)); count = 0; xs, ys = [w, -1], [h, -1]
    for i in range(0, len(a), 3):
        if max(abs(a[i] - b[i]), abs(a[i + 1] - b[i + 1]), abs(a[i + 2] - b[i + 2])) > noise:
            count += 1; diff[i:i + 3] = b'\xff\x30\x30'
            y, x = divmod(i // 3, w); xs = [min(xs[0], x), max(xs[1], x)]; ys = [min(ys[0], y), max(ys[1], y)]
        else:
            diff[i], diff[i + 1], diff[i + 2] = a[i] // 3, a[i + 1] // 3, a[i + 2] // 3
    if count: write_png(out, w, h, diff)
    return (w, h), (w, h), count, (xs[0], ys[0], xs[1] + 1, ys[1] + 1) if count else None


def quick(new, ref, noise, out):
    """The same with Pillow."""
    a, b = Image.open(new).convert('RGB'), Image.open(ref).convert('RGB')
    if a.size != b.size: return a.size, b.size, 0, None
    red, green, blue = ImageChops.difference(a, b).split()
    moved = ImageChops.lighter(ImageChops.lighter(red, green), blue).point([255 if v > noise else 0 for v in range(256)])
    count = moved.histogram()[255]
    if count:
        diff = a.point([v // 3 for v in range(256)] * 3)
        diff.paste((255, 48, 48), mask=moved)
        diff.save(out)
    return a.size, a.size, count, moved.getbbox()


def compare(*args):
    p = argparse.ArgumentParser()
    p.add_argument('pics'); p.add_argument('refs')
    p.add_argument('--show', action='store_true'); p.add_argument('--part', action='store_true')
    p.add_argument('--noise', type=int, default=2); p.add_argument('--spot', type=int, nargs=2, default=(0, 0))
    o = p.parse_args(args)
    pics, refs = o.pics, o.refs
    names = sorted(f for f in os.listdir(pics) if f.endswith('.png'))
    known = set(f for f in os.listdir(refs) if f.endswith('.png')) if os.path.isdir(refs) else set()
    changed, new, noise, same = [], [], [], 0
    if Image is None: print('Pillow is not there: comparing without it, which is slow')
    for n in names:
        if n not in known:
            new.append(n); continue
        here, there = os.path.join(pics, n), os.path.join(refs, n)
        if open(here, 'rb').read() == open(there, 'rb').read():
            same += 1; continue
        (w, h), (rw, rh), count, box = (slow if Image is None else quick)(here, there, o.noise, f'/tmp/firediff_{n}')
        if (w, h) != (rw, rh):
            changed.append((n, w * h, w * h, f'size {rw}x{rh} -> {w}x{h}'))
        elif count == 0:
            same += 1
        elif count <= o.spot[0] and box[2] - box[0] <= o.spot[1] and box[3] - box[1] <= o.spot[1]:
            same += 1; noise.append((n, count))
        else:
            changed.append((n, count, w * h, ''))
    gone = [] if o.part else sorted(known - set(names))
    print(f'FIRELIGHT PICTURES: {len(changed)} changed, {len(new)} new, {len(gone)} gone, {same} unchanged')
    for n, c, of, note in changed: print(f'FIRECHANGE changed {n} {c} pixels ({c / of * 100:.3f}%) {note}'.rstrip())
    for n in new: print(f'FIRECHANGE new {n}')
    for n in gone: print(f'FIRECHANGE gone {n}')
    if noise: print('FIRELIGHT NOISE: ' + ', '.join(f'{n} {c}' for n, c in noise))
    def line(kind, n, path): print(f'{kind} {n} ' + base64.b64encode(open(path, 'rb').read()).decode())
    if o.show:
        for n in [c[0] for c in changed] + new: line('FIREPIC', n, os.path.join(pics, n))
    for n, _, _, note in changed:
        if not note: line('FIREDIFF', n, f'/tmp/firediff_{n}')
    summary = os.environ.get('GITHUB_STEP_SUMMARY')
    if summary:
        with open(summary, 'a') as s:
            s.write(f'### Firelight pictures\n\n{len(changed)} changed, {len(new)} new, {len(gone)} gone, {same} unchanged.\n\n')
            if changed or new or gone:
                s.write('| Picture | |\n|---|---|\n')
                for n, c, of, note in changed: s.write(f'| {n} | changed, {c} pixels, {c / of * 100:.3f}% {note} |\n')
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
