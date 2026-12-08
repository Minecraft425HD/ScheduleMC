import re,math
import numpy as np
def load(path):
    v=[];vt=[];vn=[];faces=[];groups=[];mat=None;cur=None
    for line in open(path,encoding='utf-8',errors='replace'):
        p=line.split()
        if not p: continue
        if p[0]=='v': v.append([float(x) for x in p[1:4]])
        elif p[0]=='vt': vt.append([float(x) for x in p[1:3]])
        elif p[0]=='vn': vn.append([float(x) for x in p[1:4]])
        elif p[0] in('o','g'): cur=p[1] if len(p)>1 else ''; groups.append(cur)
        elif p[0]=='usemtl': mat=p[1]
        elif p[0]=='f':
            idx=[]
            for t in p[1:]:
                a=t.split('/')
                vi=int(a[0]); ti=int(a[1]) if len(a)>1 and a[1] else None; ni=int(a[2]) if len(a)>2 and a[2] else None
                idx.append((vi,ti,ni))
            faces.append((idx,mat,cur))
    return dict(v=np.array(v),vt=np.array(vt) if vt else np.zeros((0,2)),vn=np.array(vn) if vn else np.zeros((0,3)),faces=faces,groups=groups)
def stats(m):
    v=m['v'];vt=m['vt']
    sizes={}
    bad=0;degen=0;area=0.0;uvarea=0.0;nouv=0;nonorm=0
    for idx,mat,g in m['faces']:
        sizes[len(idx)]=sizes.get(len(idx),0)+1
        pts=[]
        for vi,ti,ni in idx:
            if not(1<=vi<=len(v)): bad+=1;continue
            pts.append(v[vi-1])
        if any(t is None for _,t,_ in idx): nouv+=1
        if any(n is None for _,_,n in idx): nonorm+=1
        if len(pts)>=3:
            a=0.0
            for i in range(1,len(pts)-1):
                a+=np.linalg.norm(np.cross(pts[i]-pts[0],pts[i+1]-pts[0]))/2
            area+=a
            if a<1e-9: degen+=1
        uv=[vt[t-1] for _,t,_ in idx if t is not None and 1<=t<=len(vt)]
        if len(uv)>=3:
            a=0.0
            for i in range(1,len(uv)-1):
                d1=uv[i]-uv[0];d2=uv[i+1]-uv[0];a+=abs(d1[0]*d2[1]-d1[1]*d2[0])/2
            uvarea+=a
    return dict(verts=len(v),uvs=len(vt),normals=len(m['vn']),faces=len(m['faces']),facesizes=sizes,badidx=bad,degenerate=degen,
        bbox=(v.min(0).tolist(),v.max(0).tolist()),surface=area,uvarea=uvarea,nouv=nouv,nonorm=nonorm,
        uvrange=(vt.min(0).tolist(),vt.max(0).tolist()) if len(vt) else None,
        mats=sorted({mt for _,mt,_ in m['faces'] if mt}),groups=sorted(set(m['groups'])))
