import os
"""the classic set reference renderer: skins the source's biped mesh with an animation frame (like the source's renderer) and draws the
held sword; plus our PAL/vanilla result from the converted JSON, side by side."""
import json,sys,math,numpy as np
sys.path.insert(0,os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
import convert as E
import matplotlib; matplotlib.use('Agg'); import matplotlib.pyplot as plt
from matplotlib.patches import Polygon
from scipy.spatial.transform import Rotation as Rot
A=os.environ['CLASSIC_ANIMMODELS'].rstrip('/')+'/'
mesh=json.load(open(A+'entity/biped.json'))
V=mesh['vertices']
def arr(k): return np.array(json.loads(V[k]['array']) if isinstance(V[k]['array'],str) else V[k]['array'],float)
pos=arr('positions').reshape(-1,3); vc=arr('vcounts').astype(int); w=arr('weights'); vi=arr('vindices').astype(int)
joints=mesh['armature']['joints']
infl=[];k=0
for c in vc:
    infl.append([(vi[k+2*i],w[vi[k+2*i+1]]) for i in range(c)]); k+=2*c
parts={n:np.array(p['array']).reshape(-1,3)[:,0] for n,p in V['parts'].items()}
PCOL={'rightArm':'#e06666','rightSleeve':'#e06666','leftArm':'#93c47d','leftSleeve':'#93c47d','torso':'#6fa8dc','jacket':'#6fa8dc','head':'#bbbbbb','hat':'#bbbbbb','rightLeg':'#c27ba0','rightPants':'#c27ba0','leftLeg':'#76a5af','leftPants':'#76a5af'}
armature=E.load_armature(A+'entity/biped.json'); parents,local=armature
rest=E.globals_from(parents,local)
def to_model(p): return (E.B2M@p)*16+np.array([0,24.0,0])
def sword_points(F,org):
    """Item model points -> model space, given the pre-display frame rotation F (model space) at origin org (px).
    Display: thirdperson_righthand of item/handheld (rotation [0,-90,55], translation [0,4,0.5], scale .85)."""
    D=Rot.from_euler('XYZ',[0,-90,55],degrees=True).as_matrix(); t=np.array([0,4,0.5]); s=0.85*1.8  # test greatsword ~1.8x
    pts=[]
    for p in (np.array([2.5,2.5,8]),np.array([15,15,8])):  # grip, tip (item pixels)
        q=t+D@(s*(p-8))
        pts.append(org+F@q)
    return pts
def classic_frame(anim_path,t):
    # reuse converter internals: compute globals at t (with Coord handling) via a small re-implementation
    data=json.load(open(anim_path))['animation']; samp={e['name']:E.sampler(e)[0] for e in data}
    loc=dict(local)
    for n,a in samp.items():
        if n in loc: loc[n]=a(t)
    g={}
    def G(n):
        if n not in g:
            p=parents[n]
            if p is None:
                base=loc[n]
                if 'Coord' in samp:
                    c=samp['Coord'](t).copy(); c[:3,3]=samp['Coord'](0)[:3,3]; base=c@loc[n]
                g[n]=base
            else: g[n]=G(p)@loc[n]
        return g[n]
    for n in parents: G(n)
    root_now=g['Root'][:3,3]; root_rest=rest['Root'][:3,3]
    shift=np.array([root_now[0]-root_rest[0],root_now[1]-root_rest[1],0])
    for n in g: g[n]=g[n].copy(); g[n][:3,3]-=shift
    return g
def classic_mesh(g):
    skin={j:g[j]@np.linalg.inv(rest[j]) for j in joints}
    out=[]
    for i,p in enumerate(pos):
        h=np.append(p,1); v=sum(wt*(skin[joints[j]]@h) for j,wt in infl[i]); out.append(to_model(v[:3]))
    return np.array(out)
def draw(ax,proj,depth,tris,sword):
    polys=[(np.mean([depth(q) for q in tri]),[proj(q) for q in tri],c) for tri,c in tris]
    for _,pts,c in sorted(polys,key=lambda x:-x[0]): ax.add_patch(Polygon(pts,closed=True,fc=c,ec=c,lw=0.2,alpha=0.95))
    a,b=[proj(q) for q in sword]; ax.plot([a[0],b[0]],[a[1],b[1]],color='k',lw=3); ax.plot([a[0]],[a[1]],'o',color='orange',ms=4)
