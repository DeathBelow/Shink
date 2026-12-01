#!/usr/bin/env python3
"""Turn an old axis-aligned entity-style model (rendered by a 1.12 TESR with the usual
translate(0.5, 1.5, 0.5) + rotate 180 around Z) into a block model JSON with per-face UVs."""
import json, re, sys

def convert(java_src, texture, tex_w, tex_h):
    boxes = {}
    for m in re.finditer(r'(\w+) = new ModelRenderer\(this, (\d+), (\d+)\)', java_src):
        boxes[m.group(1)] = {'u': int(m.group(2)), 'v': int(m.group(3))}
    for m in re.finditer(r'(\w+)\.addBox\(([-\d.F, ]+)\)', java_src):
        vals = [float(x.strip().rstrip('F')) for x in m.group(2).split(',')]
        boxes[m.group(1)]['box'] = vals
    for m in re.finditer(r'(\w+)\.setRotationPoint\(([-\d.F, ]+)\)', java_src):
        boxes[m.group(1)]['pivot'] = [float(x.strip().rstrip('F')) for x in m.group(2).split(',')]
    su, sv = 16.0 / tex_w, 16.0 / tex_h
    def uv(u0, v0, u1, v1):
        return [round(u0 * su, 4), round(v0 * sv, 4), round(u1 * su, 4), round(v1 * sv, 4)]
    elements = []
    for name, b in boxes.items():
        x, y, z, w, h, d = b['box']
        px, py, pz = b.get('pivot', [0, 0, 0])
        mx0, my0, mz0 = px + x, py + y, pz + z
        # model -> block space: X = 8 - mx, Y = 24 - my, Z = 8 + mz
        X0, X1 = 8 - (mx0 + w), 8 - mx0
        Y0, Y1 = 24 - (my0 + h), 24 - my0
        Z0, Z1 = 8 + mz0, 8 + mz0 + d
        u, v = b['u'], b['v']
        faces = {
            'west':  uv(u + d + w, v + d, u + d + w + d, v + d + h),   # model +X
            'east':  uv(u, v + d, u + d, v + d + h),                   # model -X
            'up':    uv(u + d, v, u + d + w, v + d),                   # model -Y
            'down':  uv(u + d + w, v, u + d + w + w, v + d),           # model +Y
            'north': uv(u + d, v + d, u + d + w, v + d + h),           # model -Z
            'south': uv(u + d + w + d, v + d, u + d + w + d + w, v + d + h),
        }
        elements.append({
            'name': name,
            'from': [round(X0, 4), round(Y0, 4), round(Z0, 4)],
            'to': [round(X1, 4), round(Y1, 4), round(Z1, 4)],
            'faces': {f: {'uv': c, 'texture': '#tex'} for f, c in faces.items()},
        })
    return {'parent': 'minecraft:block/block', 'textures': {'tex': texture, 'particle': texture}, 'elements': elements}

if __name__ == '__main__':
    src = open(sys.argv[1]).read()
    print(json.dumps(convert(src, sys.argv[2], int(sys.argv[3]), int(sys.argv[4])), indent=2))
