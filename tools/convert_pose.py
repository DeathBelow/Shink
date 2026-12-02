#!/usr/bin/env python3
"""
Port an original model's out-of-fuel (applyDeadPose) and sit pose (applyNormalPose, sitting, not "bored")
into Java statements for HumanoidShipModel, and work out how far to lower the model so its lowest point
touches the ground (the original's translate values don't fit our model setup exactly).

Usage: convert_pose.py <OldModel.java> <scale> <offsetY> [hidden_part ...]
Prints two Java method bodies (sit, exhausted).
"""
import re, sys, math
sys.path.insert(0, '/home/claude/shink/tools')
import convert_model as cm
import numpy as np

M = '/home/claude/src/ShinColle-mc-1.12.2/src/main/java/com/lulan/shincolle/client/model/'
NUM = r'-?\d+(?:\.\d+)?F?'
CONST = re.compile(r'^[\d\.\sF\+\-\*/\(\)]+$')

def method_body(src, header_regex):
    m = re.search(header_regex, src)
    if not m:
        return None
    i = src.index('{', m.end() - 1)
    depth = 0
    for j in range(i, len(src)):
        if src[j] == '{': depth += 1
        elif src[j] == '}':
            depth -= 1
            if depth == 0:
                return src[i + 1:j]
    return None

def block_after(src, start):
    """Text of the {...} block starting at the first '{' at or after start; returns (body, end_index)."""
    i = src.index('{', start)
    depth = 0
    for j in range(i, len(src)):
        if src[j] == '{': depth += 1
        elif src[j] == '}':
            depth -= 1
            if depth == 0:
                return src[i + 1:j], j + 1
    return None, len(src)

def top_level_lines(body):
    """Statements of a block, skipping nested if/else blocks."""
    out, depth, cond = [], 0, False
    for line in body.splitlines():
        s = line.strip()
        if s.startswith('//') or not s:
            continue
        if depth == 0 and (s.startswith('if') or s.startswith('else') or s.startswith('switch') or s.startswith('for')):
            cond = True
        opens, closes = s.count('{'), s.count('}')
        if depth == 0 and not cond and opens == 0:
            out.append(s)
        depth += opens - closes
        if depth <= 0:
            depth = 0
            if closes or (cond and opens == 0 and s.endswith(';')):
                cond = False
    return out

def ev(expr):
    e = expr.replace('F', '').strip()
    if not CONST.match(e):
        return None
    try:
        return float(eval(e))
    except Exception:
        return None

STMT = re.compile(r'^this\.(\w+)\.(rotateAngle[XYZ]|offset[XYZ])\s*([\+\-\*]?=)\s*(.+);$')
ADDK = re.compile(r'^(addk[12])\s*=\s*(.+);$')
TRANS = re.compile(r'GlStateManager\.translate\(\s*0F?\s*,\s*(' + NUM + r')')

def convert(lines, parts):
    stmts, translate = [], None
    for s in lines:
        t = TRANS.search(s)
        if t and translate is None:
            translate = float(t.group(1).rstrip('F'))
            continue
        m = STMT.match(s)
        if m:
            name, attr, op, expr = m.groups()
            v = ev(expr)
            if v is None or name not in parts:
                continue
            axis = attr[-1].lower()
            stmts.append((cm.snake(name), name, 'rot' if attr.startswith('rotate') else 'off', axis, op, v))
            continue
        m = ADDK.match(s)
        if m:
            v = ev(m.group(2))
            if v is None:
                continue
            leg = 'LegLeft01' if m.group(1) == 'addk1' else 'LegRight01'
            stmts.append((cm.snake(leg), leg, 'rot', 'x', '=', v))
    return stmts, translate

def rotm(rx, ry, rz):
    cx, sx = math.cos(rx), math.sin(rx); cy, sy = math.cos(ry), math.sin(ry); cz, sz = math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]); Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx

def lowest(parts, roots, scale, offset_y, stmts, hidden):
    rot = {n: list(p['rot']) for n, p in parts.items()}
    off = {n: [0.0, 0.0, 0.0] for n in parts}
    for _, n, kind, axis, op, v in stmts:
        k = 'xyz'.index(axis)
        tgt = rot if kind == 'rot' else off
        if op == '=': tgt[n][k] = v
        elif op == '+=': tgt[n][k] += v
        elif op == '-=': tgt[n][k] -= v
        elif op == '*=': tgt[n][k] *= v
    pts = []
    def walk(n, W):
        if n in hidden or parts[n].get('hidden'):
            return
        p = parts[n]
        T = np.eye(4); T[:3, 3] = np.array(p['pivot']) + np.array(off[n]) * 16
        R = np.eye(4); R[:3, :3] = rotm(*rot[n])
        Wn = W @ T @ R
        for vals, infl, _, _, _ in p['boxes']:
            x, y, z, w, h, d = vals
            for cx in (x, x + w):
                for cy in (y, y + h):
                    for cz in (z, z + d):
                        pts.append((Wn @ np.array([cx, cy, cz, 1]))[:3])
        for c in p['children']:
            walk(c, Wn)
    T = np.eye(4); T[1, 3] = scale * offset_y * 16
    S = np.diag([scale, scale, scale, 1])
    for r in roots:
        walk(r, T @ S)
    return max(p[1] for p in pts)

def java(stmts):
    out = []
    for snake_name, _, kind, axis, op, v in stmts:
        fn = ('rot' if kind == 'rot' else 'off') + {'=': 'Set', '+=': 'Add', '-=': 'Add', '*=': 'Mul'}[op]
        val = -v if op == '-=' else v
        out.append(f'        {fn}("{snake_name}", \'{axis}\', {val!r}F);')
    return '\n'.join(out)

def main():
    path, scale, offy = sys.argv[1], float(sys.argv[2]), float(sys.argv[3])
    hidden = set(sys.argv[4:])
    src = open(M + path).read()
    parts, order = {}, []
    cm.parse(open(M + 'ShipModelBaseAdv.java').read(), parts, order)
    cm.parse(src, parts, order)
    hidden_orig = {n for n in parts if cm.snake(n) in hidden}
    roots = ['BodyMain']
    # exhausted
    dead = method_body(src, r'public void applyDeadPose\([^)]*\)\s*\{')
    dstmts, dtrans = convert(top_level_lines(dead), parts) if dead else ([], None)
    # sit: inside applyNormalPose, the sitting block; the non-bored branch if there is one
    normal = method_body(src, r'public void applyNormalPose\([^)]*\)\s*\{')
    sstmts, strans = [], None
    if normal:
        k = normal.find('getIsSitting()')
        if k >= 0:
            sit_body, _ = block_after(normal, k)
            b = sit_body.find('ID.Emotion.BORED')
            if b >= 0:
                bored, end = block_after(sit_body, b)
                e = sit_body.find('else', end)
                body, _ = block_after(sit_body, e) if e >= 0 else (sit_body, 0)
                import os
                if os.environ.get('BORED'):
                    body = bored
            else:
                body = sit_body
            sstmts, strans = convert(top_level_lines(body), parts)
            if not sstmts and '{' in body:
                # e.g. Kirishima: the whole sit pose sits inside one nested (timer) block
                inner, _ = block_after(body, 0)
                sstmts, strans = convert(top_level_lines(inner), parts)
    base = lowest(parts, roots, scale, offy, [], hidden_orig)
    for label, st in (('sit', sstmts), ('exhausted', dstmts)):
        low = lowest(parts, roots, scale, offy, st, hidden_orig)
        ret = (base - low) / (scale * 16)  # lower by this much (blocks, pre-scale) so the pose rests where the standing feet were
        print(f'// ==== {label}: {len(st)} statements, ground offset {ret:.3f}')
        print(java(st))
        print(f'        return {ret:.3f}F;')

main()
