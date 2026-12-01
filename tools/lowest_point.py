import re, math, sys
import numpy as np
sys.path.insert(0,'/home/claude/shink/tools')
import convert_model as cm
M='/home/claude/src/ShinColle-mc-1.12.2/src/main/java/com/lulan/shincolle/client/model/'
def load(name):
    parts,order={},[]
    cm.parse(open(M+'ShipModelBaseAdv.java').read(),parts,order)
    cm.parse(open(M+name).read(),parts,order)
    return parts
def rot(rx,ry,rz):
    cx,sx=math.cos(rx),math.sin(rx); cy,sy=math.cos(ry),math.sin(ry); cz,sz=math.cos(rz),math.sin(rz)
    Rx=np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]]);Ry=np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]]);Rz=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
    return Rz@Ry@Rx
def walk(parts,name,M4,overr,hidden,out):
    p=parts[name]
    if name in hidden: return
    r=list(p['rot']); 
    if name in overr: r=[overr[name].get(i,r[k]) for k,i in enumerate('xyz')]
    T=np.eye(4); T[:3,3]=p['pivot']; R=np.eye(4); R[:3,:3]=rot(*r)
    W=M4@T@R
    for vals,infl,_,_,_ in p['boxes']:
        x,y,z,w,h,d=vals
        for cx in (x,x+w):
            for cy in (y,y+h):
                for cz in (z,z+d):
                    out.append((W@np.array([cx,cy,cz,1]))[:3])
    for c in p['children']: walk(parts,c,W,overr,hidden,out)
def lowest(name,roots,rootpose,overr={},hidden=()):
    parts=load(name)
    ty,ry,sc=rootpose
    T=np.eye(4);T[1,3]=ty;R=np.eye(4);R[:3,:3]=rot(0,ry,0);S=np.diag([sc[0],sc[1],sc[2],1])
    pts=[]
    for r in roots: walk(parts,r,T@R@S,overr,hidden,pts)
    ys=[p[1] for p in pts]; return max(ys),min(ys)
# Akatsuki (renders on ground in screenshots) for reference
s=0.4;print('akatsuki', lowest('ModelDestroyerAkatsuki.java',['BodyMain'],(s*2.28*16,0,(s,s,s))))
s=0.45;print('kongou', lowest('ModelBBKongou.java',['BodyMain'],(s*1.79*16,0,(s,s,s))))
ov={'PBack':{'z':-0.31},'PLegLeft':{'z':-0.6},'PLegRight':{'z':-0.6},'PLegLeftEnd':{'z':-0.4},'PLegRightEnd':{'z':-0.4},'PNeck':{'z':0.2},'PHead':{'z':0.2},'PJawBottom':{'z':-0.3}}
hid={'PKisaragi00','PKisaragi01','PKisaragi02','PKisaragi03'}
print('destroyerI y=6.72', lowest('ModelDestroyerI.java',['PBack'],(6.72,math.pi/2,(0.4,0.4,0.45)),ov,hid))
print('destroyerI y=0', lowest('ModelDestroyerI.java',['PBack'],(0,math.pi/2,(0.4,0.4,0.45)),ov,hid))
sit={'PBack':{'z':-0.8},'PNeck':{'z':-0.3},'PLegLeft':{'z':-0.8},'PLegRight':{'z':-0.8},'PLegLeftEnd':{'z':-1.4},'PLegRightEnd':{'z':-1.4},'PTail':{'z':0.4},'PTailEnd':{'z':0.4},'PJawBottom':{'z':-0.3},'PHead':{'z':0.4}}
print('destroyerI sit y=0', lowest('ModelDestroyerI.java',['PBack'],(0,math.pi/2,(0.4,0.4,0.45)),sit,hid))
