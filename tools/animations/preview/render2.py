import os
import json,sys,math,numpy as np
import matplotlib; matplotlib.use('Agg'); import matplotlib.pyplot as plt
from matplotlib.patches import Polygon
from scipy.spatial.transform import Rotation as Rot
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
PARTS={'head':((0,0,0),(-4,-8,-4),(4,0,4)),'torso':((0,0,0),(-4,0,-2),(4,12,2)),
 'right_arm':((-5,2,0),(-3,-2,-2),(1,10,2)),'left_arm':((5,2,0),(-1,-2,-2),(3,10,2)),
 'right_leg':((-1.9,12,0),(-2,0,-2),(2,12,2)),'left_leg':((1.9,12,0),(-2,0,-2),(2,12,2))}
COL={'head':'#bbbbbb','torso':'#6fa8dc','right_arm':'#e06666','left_arm':'#93c47d','right_leg':'#c27ba0','left_leg':'#76a5af'}
FACES=[(0,1,3,2),(4,5,7,6),(0,1,5,4),(2,3,7,6),(0,2,6,4),(1,3,7,5)]
def sample(keys,t):
  ks=sorted((float(k),v) for k,v in keys.items())
  if t<=ks[0][0]: return ks[0][1]
  for (t0,v0),(t1,v1) in zip(ks,ks[1:]):
    if t0<=t<=t1: f=(t-t0)/(t1-t0) if t1>t0 else 0; return [a+(b-a)*f for a,b in zip(v0,v1)]
  return ks[-1][1]
def cube(a,b): return [np.array([x,y,z],float) for x in (a[0],b[0]) for y in (a[1],b[1]) for z in (a[2],b[2])]
def boxes(anim,t):
  out=[]
  for p,(piv,a,b) in PARTS.items():
    bone=anim['bones'].get(p,{})
    rot=sample(bone['rotation'],t) if 'rotation' in bone else [0,0,0]
    pos=sample(bone['position'],t) if 'position' in bone else [0,0,0]
    pv=np.array(piv)+np.array([pos[0],-pos[1],pos[2]])
    R=Rot.from_euler('ZYX',[rot[2],rot[1],rot[0]],degrees=True).as_matrix()
    bend=math.radians(sample(bone['bend'],t)[0]) if 'bend' in bone else 0.0
    if p!='head' and p!='torso':
      c=(a[1]+b[1])/2; C=np.array([0,c,0]); Rb=Rot.from_euler('x',bend).as_matrix()
      out.append((p,[pv+R@q for q in cube(a,(b[0],c,b[2]))]))
      out.append((p,[pv+R@(C+Rb@(q-C)) for q in cube((a[0],c,a[2]),b)]))
    else: out.append((p,[pv+R@q for q in cube(a,b)]))
  return out
VIEWS={'front':(lambda v:(v[0],-v[1]), lambda v:v[2]), 'right side':(lambda v:(-v[2],-v[1]), lambda v:-v[0]), 'top':(lambda v:(v[0],v[2]), lambda v:-v[1])}
CH=[('Arm_R','Hand_R','Tool_R'),('Arm_L','Hand_L','Tool_L'),('Thigh_R','Leg_R'),('Thigh_L','Leg_L'),('Chest','Head')]
if __name__=='__main__':
  f,name,n,out=sys.argv[1],sys.argv[2],int(sys.argv[3]),sys.argv[4]
  views=sys.argv[5].split(',') if len(sys.argv)>5 else ['front','right side']
  anim=json.load(open(f))['animations'][name]; L=anim['animation_length']; J=anim.get('_joints')
  fig,axs=plt.subplots(len(views),n,figsize=(2.6*n,3.3*len(views)),squeeze=False)
  for i in range(n):
    t=L*i/(n-1) if n>1 else 0
    for r,v in enumerate(views):
      proj,depth=VIEWS[v]; ax=axs[r][i]
      polys=[]
      for p,c in boxes(anim,t):
        for fc in FACES:
          pts=[c[k] for k in fc]; polys.append((np.mean([depth(q) for q in pts]),[proj(q) for q in pts],COL[p]))
      for _,pts,col in sorted(polys,key=lambda x:-x[0]): ax.add_patch(Polygon(pts,closed=True,fc=col,ec='k',lw=0.3,alpha=0.9))
      if J:
        key=min(J,key=lambda k:abs(float(k)-t))
        for ch in CH:
          pts=[proj(np.array(J[key][j])) for j in ch]; ax.plot([p[0] for p in pts],[p[1] for p in pts],'-o',color='k',lw=1.5,ms=2.5)
      ax.set_xlim(-18,18);ax.set_ylim(-30,10) if v!='top' else ax.set_ylim(-18,18); ax.set_aspect('equal'); ax.set_xticks([]);ax.set_yticks([])
      ax.set_title(f'{v} {t:.2f}s',fontsize=7)
  plt.suptitle(name+' (black = the classic set skeleton; red right arm, green left arm)',fontsize=9);plt.tight_layout();plt.savefig(out,dpi=70)
