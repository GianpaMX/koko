import struct, zlib, sys
# The Play Store icon (store/play/icon.png): the launcher icon
# (androidApp/src/main/res/drawable/ic_launcher_*.xml) as a launcher shows it, full-bleed,
# as Play asks: 512x512, 32-bit PNG; Play rounds the corners. Run: python3 store/play/icon.py store/play/icon.png
N, SS = 512, 4                       # size, supersampling per axis
bg, navy, lav = (0xF3,0xF0,0xEA), (0x25,0x2B,0x35), (0xA9,0x9B,0xDB)
# The launcher icon's viewport (108 dp) cropped to the 72 dp a launcher shows: x,y in 18..90.
circles = [((42.8, 54), 17.6, navy), ((65.2, 54), 17.6, lav)]  # later ones on top
rows = []
for py in range(N):
    row = bytearray([0])
    for px in range(N):
        r = g = b = 0
        for sy in range(SS):
            y = 18 + (py + (sy + .5) / SS) * 72 / N
            for sx in range(SS):
                x = 18 + (px + (sx + .5) / SS) * 72 / N
                c = bg
                for (cx, cy), rad, col in circles:
                    if (x-cx)**2 + (y-cy)**2 <= rad*rad: c = col
                r += c[0]; g += c[1]; b += c[2]
        n = SS*SS
        row += bytes((round(r/n), round(g/n), round(b/n), 255))
    rows.append(bytes(row))
def chunk(t, d): return struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', N, N, 8, 6, 0, 0, 0)) \
    + chunk(b'IDAT', zlib.compress(b''.join(rows), 9)) + chunk(b'IEND', b'')
open(sys.argv[1], 'wb').write(png)
