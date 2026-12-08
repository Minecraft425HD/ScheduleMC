import numpy as np,sys
sys.path.insert(0, __import__('os').path.dirname(__import__('os').path.abspath(__file__)))
from scene import *
from bodies import BODIES
def face_cov(obj,texpath):
    m=load(ROOT+'models/entity/'+obj);vt=m['vt'];v=m['v'];T=tex(texpath);H,W=T.shape[:2]
    res=[]
    for fi,(idx,mat,g) in enumerate(m['faces']):
        uv=np.array([vt[t-1] for _,t,_ in idx])
        px=uv*np.array([W,H]);px[:,1]=H-px[:,1]*1  # v flip handled below
        # sample barycentric points in triangle
        pts=[]
        a,b,c=uv[0],uv[1],uv[2]
        n=14;tot=0;tr=0
        for i in range(n+1):
            for j in range(n+1-i):
                l1=i/n;l2=j/n;l3=1-l1-l2
                u,vv=(l1*a+l2*b+l3*c)
                tx=min(max(int(u*W),0),W-1);ty=min(max(int((1-vv)*H),0),H-1)
                tot+=1
                if T[ty,tx,3]<10: tr+=1
        wp=[v[vi-1] for vi,_,_ in idx]
        nrm=np.cross(wp[1]-wp[0],wp[2]-wp[0]);ar=np.linalg.norm(nrm)/2
        res.append((fi,tr/tot,ar,nrm/(np.linalg.norm(nrm)+1e-12),np.mean(wp,0)))
    return res
if __name__=='__main__':
    for n,b in BODIES.items():
        r=face_cov(b['obj'],ROOT+'textures/entity/'+b['tex'])
        bad=[x for x in r if x[1]>0.5 and x[2]>0.002]
        print(n,'faces',len(r),'mostly transparent faces:',len(bad),'area',round(sum(x[2] for x in bad),3),'of',round(sum(x[2] for x in r),3))
        for fi,fr,ar,nr,c in bad[:8]: print('   face',fi,'transp',round(fr,2),'area',round(ar,3),'normal(obj)',np.round(nr,2),'center',np.round(c,2))
