import numpy as np, sys
sys.path.insert(0, __import__('os').path.dirname(__import__('os').path.abspath(__file__)))
from scene import *
S=1/16
BODIES={
 'limousine':dict(obj='wood_body.obj',tex='vehicle_wood_oak.png',prefix='vehicle_wood',colors=['oak','black','red','blue','yellow'],
   wheels=[(9.5*S,4*S,8*S),(9.5*S,4*S,-8*S),(-9.5*S,4*S,8*S),(-9.5*S,4*S,-8*S)],wheel='wheel',bump=(0,6*S,-14.5*S),plate=(0,7*S,14.5*S),w=1.3,h=1.6,seats=[(0,-0.378,0)]),
 'van':dict(obj='wood_body_big.obj',tex='vehicle_big_wood_oak.png',prefix='vehicle_big_wood',colors=['oak','black','red','blue','yellow'],
   wheels=[(12.5*S,4*S,10*S),(12.5*S,4*S,-13*S),(-12.5*S,4*S,10*S),(-12.5*S,4*S,-13*S)],wheel='wheel',bump=(0,6*S,-19.5*S),plate=(0,7*S,16.5*S),w=1.625,h=1.6,seats=[(0.2,-0.378,0),(-0.5,-0.378,0)]),
 'sports_car':dict(obj='sport_body.obj',tex='vehicle_sport_white.png',prefix='vehicle_sport',colors=['white','black','red','blue','yellow'],
   wheels=[(9.5*S,4*S,8*S),(9.5*S,4*S,-9*S),(-9.5*S,4*S,8*S),(-9.5*S,4*S,-9*S)],wheel='wheel',bump=None,plate=(0,7*S,14.5*S),w=1.4,h=1.2,seats=[(0,-0.378,0)]),
 'truck':dict(obj='transporter_body.obj',tex='vehicle_transporter_white.png',prefix='vehicle_transporter',colors=['white','black','red','blue','yellow'],
   wheels=[(14.5*S,4*S,12*S),(14.5*S,4*S,-16*S),(-14.5*S,4*S,12*S),(-14.5*S,4*S,-16*S),(14.5*S,4*S,3*S),(-14.5*S,4*S,3*S)],wheel='wheel',bump=None,plate=(0,7*S,17.5*S),w=2.0,h=1.51,seats=[(0.55,-0.378,-0.38),(0.55,-0.378,0.38)]),
 'suv':dict(obj='suv_body.obj',tex='vehicle_suv_white.png',prefix='vehicle_suv',colors=['white','black','red','blue','yellow'],
   wheels=[(11*S,5*S,10*S),(11*S,5*S,-10*S),(-11*S,5*S,10*S),(-11*S,5*S,-10*S)],wheel='big_wheel',bump=(0,6*S,-16.5*S),plate=(0,6*S,16.5*S),w=1.5,h=1.4,seats=[(-5*S,-0.378,0)]),
}
def build(name,color_idx=0,wheels=True,extras=True):
    b=BODIES[name]
    tp=ROOT+'textures/entity/'
    tex_body=tp+(b['tex'] if color_idx==0 else '%s_%s.png'%(b['prefix'],b['colors'][color_idx]))
    parts=[body_part(b['obj'],tex_body)]
    if wheels:
        wtex=tp+('big_wheel.png' if b['wheel']=='big_wheel' else 'wheel.png')
        for o in b['wheels']:
            parts.append(part(b['wheel']+'.obj',wtex,np.eye(3),o))
    if extras:
        if b['bump']: parts.append(body_part('wood_bumper.obj',ROOT+'textures/parts/fender_chrome.png',b['bump']))
        parts.append(part('license_plate.obj',tp+'wheel.png',rx(-90)@rz(90),b['plate']))
    return parts
