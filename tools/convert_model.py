#!/usr/bin/env python3
"""
Convert an old ShinColle (1.12.2, Tabula-style ModelRenderer) model class into a
modern Minecraft LayerDefinition (MeshDefinition / PartDefinition / CubeListBuilder).

Usage: convert_model.py <OldModel.java> <ShipModelBaseAdv.java> <NewClassName> <package> [roots...]
Writes Java source to stdout. Shapes only; animations are written by hand.
"""
import re, sys

num = r'(-?[0-9.]+(?:[eE]-?[0-9]+)?)F?'

N = r'(?:this\.)?([A-Za-z_]\w*(?:\[\d+\])?)'

def args(n):
    return r',\s*'.join([num] * n)

def parse(src, parts, order):
    """Parse ModelRenderer statements (Tabula style and older named-box style) into `parts`."""
    texmap = {}
    for m in re.finditer(r'setTextureOffset\("([\w.]+)",\s*(\d+),\s*(\d+)\)', src):
        texmap[m.group(1)] = (int(m.group(2)), int(m.group(3)))
    for line in src.splitlines():
        line = line.strip()
        m = re.match(N + r'\s*=\s*new\s+\w*ModelRenderer\(this,\s*(\d+),\s*(\d+)\)', line)
        m2 = re.match(N + r'\s*=\s*new\s+\w*ModelRenderer\(this,\s*"(\w+)"\)', line)
        if m or m2:
            name = (m or m2).group(1)
            u, v = (int(m.group(2)), int(m.group(3))) if m else (0, 0)
            parts[name] = dict(u=u, v=v, mirror=False, label=(m2.group(2) if m2 else None),
                               pivot=(0.0, 0.0, 0.0), rot=(0.0, 0.0, 0.0), boxes=[], children=[],
                               parent=None, hidden=False)
            order.append(name)
            continue
        m = re.match(N + r'\.mirror\s*=\s*(true|false)', line)
        if m and m.group(1) in parts:
            parts[m.group(1)]['mirror'] = m.group(2) == 'true'
            continue
        m = re.match(N + r'\.setRotationPoint\(' + args(3) + r'\)', line)
        if m and m.group(1) in parts:
            parts[m.group(1)]['pivot'] = tuple(float(m.group(i)) for i in (2, 3, 4))
            continue
        m = re.match(N + r'\.addBox\(' + args(6) + r'(?:,\s*' + num + r')?\)', line)
        if m and m.group(1) in parts:
            p = parts[m.group(1)]
            vals = [float(m.group(i)) for i in range(2, 8)]
            infl = float(m.group(8)) if m.group(8) else 0.0
            p['boxes'].append((vals, infl, p['mirror'], p['u'], p['v']))
            if '.isHidden = true' in line:
                p['hidden'] = True
            continue
        m = re.match(N + r'\.addBox\("(\w+)",\s*' + args(6) + r'\)', line)
        if m and m.group(1) in parts:
            p = parts[m.group(1)]
            u, v = texmap.get(f"{p['label']}.{m.group(2)}", (p['u'], p['v']))
            vals = [float(m.group(i)) for i in range(3, 9)]
            p['boxes'].append((vals, 0.0, p['mirror'], u, v))
            continue
        m = re.match(r'(?:this\.)?setRot(?:ateAngle|ation)\(\s*' + N + r',\s*' + args(3) + r'\)', line)
        if m and m.group(1) in parts:
            parts[m.group(1)]['rot'] = tuple(float(m.group(i)) for i in (2, 3, 4))
            continue
        m = re.match(N + r'\.addChild\(' + N + r'\)', line)
        if m and m.group(1) in parts and m.group(2) in parts:
            parts[m.group(1)]['children'].append(m.group(2))
            parts[m.group(2)]['parent'] = m.group(1)

def snake(name):
    name = re.sub(r'\[(\d+)\]', r'\1', name)
    s = re.sub(r'(?<=[a-z0-9])([A-Z])', r'_\1', name)
    return s.lower()

def f(x):
    s = repr(float(x))
    return s + 'F'

def emit_part(parts, name, parent_var, out, indent):
    p = parts[name]
    var = 'p_' + snake(name)
    cubes = 'CubeListBuilder.create()'
    for vals, infl, mirror, u, v in p['boxes']:
        cubes += f'.texOffs({u}, {v})'
        cubes += '.mirror()' if mirror else '.mirror(false)'
        x, y, z, w, h, d = vals
        deform = 'CubeDeformation.NONE' if infl == 0 else f'new CubeDeformation({f(infl)})'
        cubes += f'.addBox({f(x)}, {f(y)}, {f(z)}, {f(w)}, {f(h)}, {f(d)}, {deform})'
    px, py, pz = p['pivot']
    rx, ry, rz = p['rot']
    pose = f'PartPose.offsetAndRotation({f(px)}, {f(py)}, {f(pz)}, {f(rx)}, {f(ry)}, {f(rz)})'
    if p.get('hidden'):
        out.append(f'{indent}// "{snake(name)}" was hidden by default in the original model')
    out.append(f'{indent}PartDefinition {var} = {parent_var}.addOrReplaceChild("{snake(name)}", {cubes}, {pose});')
    for c in p['children']:
        emit_part(parts, c, var, out, indent)

def main():
    old_model, base_model, cls, pkg = sys.argv[1:5]
    roots = sys.argv[5:] or ['BodyMain', 'GlowBodyMain']
    parts, order = {}, []
    parse(open(base_model, encoding='utf-8').read(), parts, order)   # shared face parts
    parse(open(old_model, encoding='utf-8').read(), parts, order)
    src = open(old_model, encoding='utf-8').read()
    m = re.search(r'textureWidth\s*=\s*(\d+)', src); tw = int(m.group(1)) if m else 64
    m = re.search(r'textureHeight\s*=\s*(\d+)', src); th = int(m.group(1)) if m else 64

    reach = set()
    def walk(n):
        reach.add(n)
        for c in parts[n]['children']: walk(c)
    for r in roots: walk(r)
    unused = [n for n in order if n not in reach and parts[n]['parent'] is None and n in parts]

    out = []
    out.append(f'package {pkg};')
    out.append('')
    out.append('import net.minecraft.client.model.geom.PartPose;')
    out.append('import net.minecraft.client.model.geom.builders.CubeDeformation;')
    out.append('import net.minecraft.client.model.geom.builders.CubeListBuilder;')
    out.append('import net.minecraft.client.model.geom.builders.LayerDefinition;')
    out.append('import net.minecraft.client.model.geom.builders.MeshDefinition;')
    out.append('import net.minecraft.client.model.geom.builders.PartDefinition;')
    out.append('')
    out.append(f'/** Generated by tools/convert_model.py from the original ShinColle model ({old_model.split("/")[-1]}). Shapes only. */')
    out.append(f'public final class {cls} {{')
    out.append(f'    public static final int TEXTURE_WIDTH = {tw};')
    out.append(f'    public static final int TEXTURE_HEIGHT = {th};')
    out.append('')
    out.append(f'    private {cls}() {{}}')
    out.append('')
    out.append('    public static LayerDefinition create() {')
    out.append('        MeshDefinition mesh = new MeshDefinition();')
    out.append('        PartDefinition root = mesh.getRoot();')
    for r in roots:
        emit_part(parts, r, 'root', out, '        ')
    out.append(f'        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);')
    out.append('    }')
    out.append('}')
    print('\n'.join(out))
    sys.stderr.write(f'parts: {len(reach)} converted, unused roots skipped: {unused}\n')

if __name__ == '__main__':
    main()
