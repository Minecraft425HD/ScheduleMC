import numpy as np, sys, math
from PIL import Image, ImageDraw
sys.path.insert(0, __import__('os').path.dirname(__import__('os').path.abspath(__file__)))
from objlib import load
import os
ROOT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','src','main','resources','assets','schedulemc')+'/'
TEXCACHE={}
def tex(path):
    if path not in TEXCACHE: TEXCACHE[path]=np.array(Image.open(path).convert('RGBA'))
    return TEXCACHE[path]
def rx(deg):
    a=math.radians(deg);c,s=math.cos(a),math.sin(a)
    return np.array([[1,0,0],[0,c,-s],[0,s,c]])
def rz(deg):
    a=math.radians(deg);c,s=math.cos(a),math.sin(a)
    return np.array([[c,-s,0],[s,c,0],[0,0,1]])
def part(obj,texpath,R=np.eye(3),off=(0,0,0)):
    m=load(ROOT+'models/entity/'+obj)
    v=(m['v']@R.T)+np.array(off)
    return dict(m=m,v=v,tex=tex(texpath),name=obj)
def body_part(obj,texpath,off=(0,0.25,0)):  # OBJ Z-up -> game: rot X -90 ; plus offset
    return part(obj,texpath,rx(-90),off)
def camera(az,el):
    a=math.radians(az);e=math.radians(el)
    c=np.array([math.sin(a)*math.cos(e),math.sin(e),math.cos(a)*math.cos(e)])
    right=np.cross([0,1,0],c); 
    if np.linalg.norm(right)<1e-6: right=np.array([1.0,0,0])
    right/=np.linalg.norm(right); up=np.cross(c,right)
    return right,up,-c
def render_scene(parts,az,el,size=420,bg=(70,78,90),bounds=None,extra_lines=None,grid=True):
    right,up,d=camera(az,el)
    allv=np.vstack([p['v'] for p in parts])
    P=np.stack([allv@right,allv@up],1)
    if bounds is None:
        lo,hi=P.min(0),P.max(0)
    else: lo,hi=bounds
    scale=size*0.86/max(hi[0]-lo[0],hi[1]-lo[1]); c=(lo+hi)/2
    img=np.zeros((size,size,4),dtype=np.uint8); img[...,:3]=bg; img[...,3]=255
    zb=np.full((size,size),1e9)
    L=np.array([-0.4,0.8,0.5]);L/=np.linalg.norm(L)
    def proj(p): 
        return ((p@right-c[0])*scale+size/2, size/2-((p@up)-c[1])*scale, p@d)
    # ground grid
    im0=Image.fromarray(img)
    if grid:
        dr=ImageDraw.Draw(im0)
        g=np.arange(-2,2.01,0.5)
        for t in g:
            for (a,b) in (((-2,0,t),(2,0,t)),((t,0,-2),(t,0,2))):
                x1,y1,_=proj(np.array(a,float));x2,y2,_=proj(np.array(b,float))
                dr.line([(x1,y1),(x2,y2)],fill=(95,105,118),width=1)
        # front arrow marker (-Z)
        x1,y1,_=proj(np.array([0,0,-1.9]));x2,y2,_=proj(np.array([0,0,-1.5]))
        dr.line([(x1,y1),(x2,y2)],fill=(255,170,60),width=3)
        dr.text((x1+4,y1-10),"FRONT(-Z)",fill=(255,170,60))
    img=np.array(im0)
    for p in parts:
        m=p['m'];v=p['v'];vt=m['vt'];T=p['tex'];H,W=T.shape[:2]
        for idx,mat,g in m['faces']:
            wp=[v[vi-1] for vi,_,_ in idx]
            n=np.cross(wp[1]-wp[0],wp[2]-wp[0]);ln=np.linalg.norm(n)
            n=n/ln if ln>1e-12 else n
            shade=0.5+0.5*abs(float(n@L))
            pts=[proj(q) for q in wp];uvs=[vt[t-1] if t else (0,0) for _,t,_ in idx]
            for i in range(1,len(pts)-1):
                tri=[pts[0],pts[i],pts[i+1]];tuv=[uvs[0],uvs[i],uvs[i+1]]
                xs=[t[0] for t in tri];ys=[t[1] for t in tri]
                x0=max(int(min(xs)),0);x1=min(int(max(xs))+1,size-1);y0=max(int(min(ys)),0);y1=min(int(max(ys))+1,size-1)
                if x1<x0 or y1<y0: continue
                (ax,ay,az_),(bx,by,bz),(cx,cy_,cz)=tri
                den=(by-cy_)*(ax-cx)+(cx-bx)*(ay-cy_)
                if abs(den)<1e-9: continue
                gx,gy=np.meshgrid(np.arange(x0,x1+1)+0.5,np.arange(y0,y1+1)+0.5)
                l1=((by-cy_)*(gx-cx)+(cx-bx)*(gy-cy_))/den;l2=((cy_-ay)*(gx-cx)+(ax-cx)*(gy-cy_))/den;l3=1-l1-l2
                mask=(l1>=-1e-6)&(l2>=-1e-6)&(l3>=-1e-6)
                if not mask.any(): continue
                z=l1*az_+l2*bz+l3*cz
                u=l1*tuv[0][0]+l2*tuv[1][0]+l3*tuv[2][0];vv=l1*tuv[0][1]+l2*tuv[1][1]+l3*tuv[2][1]
                tx=np.clip((u*W).astype(int),0,W-1);ty=np.clip(((1-vv)*H).astype(int),0,H-1)
                col=T[ty,tx]
                sub=zb[y0:y1+1,x0:x1+1];im=img[y0:y1+1,x0:x1+1]
                upd=mask&(z<sub)&(col[...,3]>10)
                sub[upd]=z[upd];c2=col[upd].astype(float);c2[:,:3]*=shade;im[upd]=c2.astype(np.uint8)
    return Image.fromarray(img)
