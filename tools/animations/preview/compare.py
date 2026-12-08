import os
import sys,json,math,numpy as np
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from mesh import *
import render2 as R2  # reuse boxes()
FACES=R2.FACES
def ours(anim,t):
    tris=[]
    for p,c in R2.boxes(anim,t):
        for fc in FACES:
            q=[c[k] for k in fc]; tris.append(([q[0],q[1],q[2]],R2.COL[p])); tris.append(([q[0],q[2],q[3]],R2.COL[p]))
    b=anim['bones']; rot=R2.sample(b['right_arm']['rotation'],t); ps=R2.sample(b['right_arm']['position'],t)
    Ra=Rot.from_euler('ZYX',[rot[2],rot[1],rot[0]],degrees=True).as_matrix()
    bend=math.radians(R2.sample(b['right_arm']['bend'],t)[0]) if 'bend' in b['right_arm'] else 0
    it=R2.sample(b['right_item']['rotation'],t) if 'right_item' in b else [0,0,0]
    Q=Rot.from_euler('z',-it[1],degrees=True).as_matrix()@Rot.from_euler('y',-it[2],degrees=True).as_matrix()@Rot.from_euler('x',-it[0],degrees=True).as_matrix()
    piv=np.array([-5,2,0])+np.array([ps[0],-ps[1],ps[2]])
    Rxy=E.rot_x(-math.pi/2)@E.rot_y(math.pi); E4=np.array([0,4.0,0])
    def chain(pt): return piv+Ra@(E4+E.rot_x(bend)@(-E4+Rxy@(np.array([1,2,-10.0])+Q@pt)))
    F=None
    D=Rot.from_euler('XYZ',[0,-90,55],degrees=True).as_matrix(); tt=np.array([0,4,0.5]); s=0.85*1.8
    sword=[chain(tt+D@(s*(p-8))) for p in (np.array([2.5,2.5,8]),np.array([15,15,8]))]
    return tris,sword
def efside(anim_path,t):
    g=classic_frame(anim_path,t); m=classic_mesh(g); tris=[]
    for n,idx in parts.items():
        if n in('hat','jacket','leftSleeve','rightSleeve','leftPants','rightPants'): continue
        for i in range(0,len(idx),3): tris.append(([m[idx[i]],m[idx[i+1]],m[idx[i+2]]],PCOL[n]))
    F=E.B2M@g['Tool_R'][:3,:3]@E.rot_x(-math.pi/2)
    org=to_model((g['Tool_R']@np.array([0,0,-0.13,1]))[:3])
    return tris,sword_points(F,org)
if __name__=='__main__':
    conv,name,src,n,out=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4]),sys.argv[5]
    anim=json.load(open(conv))['animations'][name]; L=anim['animation_length']
    views=[('front',lambda v:(v[0],-v[1]),lambda v:v[2]),('right side',lambda v:(-v[2],-v[1]),lambda v:-v[0])]
    fig,axs=plt.subplots(4,n,figsize=(2.4*n,12),squeeze=False)
    for i in range(n):
        t=L*i/(n-1)
        for r,(vn,proj,depth) in enumerate(views):
            for k,(label,(tris,sw)) in enumerate((('the classic set',efside(src,t)),('True Combat',ours(anim,t)))):
                ax=axs[r*2+k][i]; draw(ax,proj,depth,tris,sw)
                ax.set_xlim(-20,20);ax.set_ylim(-34,14);ax.set_aspect('equal');ax.set_xticks([]);ax.set_yticks([])
                ax.set_title(f'{label} {vn} {t:.2f}s',fontsize=6)
    plt.tight_layout(); plt.savefig(out,dpi=65)
