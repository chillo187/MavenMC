import os
import sys,json,numpy as np
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from compare import *
import matplotlib.image as mpimg
conv=json.load(open(sys.argv[1]))['animations']; name=sys.argv[2]; src=sys.argv[3]; hold=sys.argv[4]; bench=sys.argv[5]; ticks=[int(x) for x in sys.argv[6].split(',')]; out=sys.argv[7]
L=conv[name]['animation_length']
img=mpimg.imread(bench); cell=img.shape[0]//4
n=len(ticks); fig,axs=plt.subplots(2,n,figsize=(2.0*n,4.6))
proj,depth=(lambda v:(v[0],-v[1])),(lambda v:v[2])
for i,tk in enumerate(ticks):
    t=tk/20
    tris,sw=efside(src,t) if t<=L else efside(hold,0.0)
    ax=axs[0][i]; draw(ax,proj,depth,tris,sw); ax.set_xlim(-22,22);ax.set_ylim(-36,14);ax.set_aspect('equal');ax.set_xticks([]);ax.set_yticks([])
    ax.set_title(f'Epic Fight  {tk} Ticks',fontsize=7)
    ax=axs[1][i]; ax.imshow(img[0:cell, i*cell:(i+1)*cell]); ax.set_xticks([]);ax.set_yticks([]); ax.set_title('True Combat (im Spiel)',fontsize=7)
plt.suptitle(name.replace('ef_','')+': oben Epic-Fight-Vorlage (Skelett-Modell), unten unser Spiel – Ansicht von vorne',fontsize=9)
plt.tight_layout(); plt.savefig(out,dpi=80)
