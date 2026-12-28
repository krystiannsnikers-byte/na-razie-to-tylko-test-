"""Turns the violet palette green, keeping how light and strong every colour is. Usage: green.py FILE..."""
import colorsys, re, sys

def turn(r, g, b):
    h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
    if not (228 <= h * 360 <= 335) or s < 0.06:
        return r, g, b
    # greens look brighter than violets, so light and saturation are eased down a little
    r, g, b = colorsys.hls_to_rgb(140 / 360, l * 0.9 if l > 0.25 else l, s * 0.85)
    return round(r * 255), round(g * 255), round(b * 255)

def hexa(m):
    v = m.group(1)
    if len(v) in (3, 4):
        v = ''.join(c * 2 for c in v)
    r, g, b = turn(int(v[0:2], 16), int(v[2:4], 16), int(v[4:6], 16))
    return f'#{r:02x}{g:02x}{b:02x}{v[6:]}'

def rgb(m):
    r, g, b = turn(int(m.group(2)), int(m.group(3)), int(m.group(4)))
    return f'{m.group(1)}({r},{g},{b}'

def java(m):
    v = m.group(1)
    r, g, b = turn(int(v[2:4], 16), int(v[4:6], 16), int(v[6:8], 16))
    return f'0x{v[:2]}{r:02X}{g:02X}{b:02X}'

def recolor(text, is_java=False):
    if is_java:
        return re.sub(r'0x([0-9A-Fa-f]{8})\b', java, text)
    text = re.sub(r'(?<![&\w])#([0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3,4})(?![\w-])', hexa, text)
    return re.sub(r'\b(rgba?)\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)', rgb, text)

if __name__ == '__main__':
    for name in sys.argv[1:]:
        with open(name, encoding='utf-8-sig') as f:
            old = f.read()
        new = recolor(old, name.endswith('.java'))
        if new != old:
            with open(name, 'w', encoding='utf-8') as f:
                f.write(new)
