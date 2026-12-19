from PIL import Image,ImageDraw,ImageCms,ImageFont
import numpy as np,math,os,re,zipfile,subprocess
from math import sin,cos,pi
icc=ImageCms.ImageCmsProfile(ImageCms.createProfile('sRGB')).tobytes()
S=4
N='#16203F';G='#E9BE58';W='#FFFFFF'
imgs={}
def new(w,h=None):
 global im,d,x,y,r,a
 h=h or w
 im=Image.new('RGBA',(w*S,h*S));d=ImageDraw.Draw(im)
 y,x=np.mgrid[:h*S,:w*S].astype('f')/S+.5/S
 x-=w/2;y-=h/2;r=np.hypot(x,y);a=np.arctan2(x,-y)
def col(s):return np.array(list(bytes.fromhex(s.strip('#'))),dtype='f')
def paint(mask,c,b=0,alpha=255):
 global im,d
 rgb=np.clip(col(c)+np.asarray(b)[...,None],0,255)
 z=np.empty((*mask.shape,4),'B');z[:,:,:3]=rgb;z[:,:,3]=np.where(mask,alpha,0)
 im.alpha_composite(Image.fromarray(z));d=ImageDraw.Draw(im)
def gold(t,m):
 v=np.interp(t,[0,.09,.18,.32,.52,.7,.86,1],[-139,-73,11,48,-16,-64,25,-115])
 paint(m,'#E9B749',v+13*np.cos(4*a+.5))
def pts(p):return [(round(i*S),round(j*S)) for i,j in p]
def poly(p,c):d.polygon(pts(p),c)
def line(p,c,w):d.line(pts(p),c,round(w*S),joint='curve')
def dot(i,j,k,c):d.ellipse(pts([(i-k,j-k),(i+k,j+k)]),c)
def star(i,j,k):
 p=[(i+sin(t*pi/4)*q,j-cos(t*pi/4)*q) for t,q in enumerate([k,k*.29]*4)]
 for l in range(8):poly([(i,j),p[l],p[(l+1)%8]],['#fff6b7','#e6a229','#ffdb66','#ab6618'][l%4])
 line(p+p[:1],'#9c7222',min(.8,k/14));dot(i,j,k*.14,'#fffbe0')
def save(name):
 name=group+'/'+name
 os.makedirs(group,exist_ok=True);os.makedirs('hi/'+group,exist_ok=True)
 for q in [2,1]:
  o=im.resize(tuple(i*q//S for i in im.size),Image.Resampling.BOX)
  if group=='emotes':o.paste('white',(0,0,*o.size),None) if False else None;o.putalpha(im.getchannel('A').resize(o.size,Image.Resampling.BOX));A=o.getchannel('A');o=Image.new('RGBA',o.size,'white');o.putalpha(A)
  o.save(('hi/' if q==2 else '')+name+'.png',icc_profile=icc)
 imgs[name]=o
group='wheel'
new(512)
u=x+.68*y+6*np.sin(y/18+x/35)+2*np.sin(x/7)+.7*np.sin(y/2)
v=np.abs(np.sin(u/24+np.sin(y/38)*.6))
edge=(pi/8-np.abs((a+pi/8)%(pi/4)-pi/8))*r
paint((r>=96)&(r<226),'#f6f0e6',3*np.sin(u/10)-13*np.exp(-v*30)-6*np.exp(-v*5)-22*np.exp(-np.minimum(np.minimum(r-96,226-r),edge)/5))
gold((r-226)/14,(r>=226)&(r<240));gold((r-91)/5,(r>=91)&(r<96))
gold(edge/2,(edge<2)&(r>=96)&(r<226))
for i,j in [(16,256),(496,256),(256,496)]:star(i,j,16)
save('base')
for drop in [0,1]:
 new(512);m=(r>=96)&(r<226)&(abs(a)<=pi/8)
 paint(m,N,19*np.exp(-((r-165)/50)**2)-10*np.exp(-edge/8))
 if drop:
  paint(m&((((abs(edge-7)<1.6)&(r%17<10))|((abs(r-218)<1.6)&((a+.4)*218%17<10))|((abs(r-104)<1.6)&((a+.4)*104%17<10)))),'#ffda72')
 else:
  for p in [(-53,62,9),(53,62,9),(-45,84,3),(40,94,3),(23,48,3),(-30,51,2),(61,73,2),(-21,145,3),(20,145,2)]:star(256+p[0],*p[1:])
 save('slice_drop' if drop else 'slice_hover')
for h in range(2):
 new(256)
 if h:paint((r>99)&(r<128),G,20,230*np.exp(-((r-99)/10)**2))
 paint(r<94,N,16*h+16*np.exp(-r*r/4500));gold((r-94)/6,(r>=94)&(r<100))
 save('center_hover' if h else 'center')
def moon(i,j,k):
 X=x+im.width/S/2-i;Y=y+im.height/S/2-j
 t=np.minimum(k-np.hypot(X,Y),np.hypot(X-k*.35,Y+k*.29)-k*.84)
 gold(np.minimum(.45,t/(k*.44)),t>=0)
new(64);moon(32,32,29);save('moon')
new(128)
for l in range(32):
 t=l*pi/16
 def sun(t,k):return (64+k*sin(t),64-k*cos(t))
 for f,c in [(-1,'#fff08a'),(1,'#d68b1c')]:poly([sun(t,31),sun(t,55 if l%2==0 else 44),sun(t+f*.09,33)],c)
paint(r<34,G,35-r*.9-y*.65)
for j,i in [(49,73),(64,55),(79,69)]:
 line([(41,j),(87,j)],N,4);dot(i,j,6,N);dot(i,j,2.3,'#ffe488')
save('center_icon')
def box(name,w,h,k,dark=False,b=0):
 new(w,h);X=abs(x)-w/2+k;Y=abs(y)-h/2+k
 t=k-np.hypot(X.clip(0),Y.clip(0))-np.minimum(np.maximum(X,Y),0)
 if b==2:paint(t>=0,G,27,220*np.exp(-((t-5)/3)**2));t-=4
 z=(3 if name=='window' else 1.6)+b
 gold(t/z,(t>=0)&(t<z))
 paint(t>=z,N if dark else ('#ebe0cd' if name=='window' else '#f6f0e6'),b*8+np.interp(t-z,[0,1,2,4],[-22,7,2,0])+(6 if name=='section' else 0))
 save(name)
box('key',24,24,5,True);box('hint',64,24,8,True)
group='editor'
box('window',128,128,25);box('section',64,64,13);box('search',64,24,10);box('title_bar',128,40,14,True)
for i,s in enumerate(['','_hover','_selected']):
 box('tile'+s,64,64,11,False,i)
 if i<2:
  for c in ['light','dark']:box('button_'+c+s,96,32,11,c=='dark',i)
new(192,40);moon(96,20,18)
for f in [-1,1]:
 for j in [-2,-1,0,1,2]:poly([(96+f*22,20+j*3-1),(96+f*(86-17*abs(j)),20+j*8),(96+f*22,21+j*3)],G)
 star(96+f*69,12,3)
save('title_moon')
new(32);star(16,16,15);save('sparkle')
for i in [0,1]:
 new(32)
 for j in [6,26]:
  p=[(6,j),(26,32-j)];line(p,'#9c7222',5);line(p,'#fff5b3' if i else G,3.5)
 save('close_hover' if i else 'close')
new(32);paint((np.hypot(x+3,y+3)<10)&(np.hypot(x+3,y+3)>7),'#7A7F92');line([(19,19),(29,29)],'#7A7F92',4);save('search_icon')
new(32);d.rounded_rectangle(pts([(6,1),(26,31)]),9*S,outline=N,width=2*S);line([(6,13),(26,13)],N,2);line([(16,1),(16,13)],N,2);save('mouse')
new(32);poly([(13,3),(19,3),(19,17),(27,17),(16,30),(5,17),(13,17)],G);line([(15,4),(15,20),(10,20)],'#fff0a4',1);save('drop_arrow')
group='emotes'
ids='dance clap no cheer lie sit yes wave laugh think jump spin victory'.split()
def rect(i,j,w,h,t=0):
 t=t*pi/180;poly([(i+u*cos(t)-v*sin(t),j+u*sin(t)+v*cos(t)) for u in [-w/2,w/2] for v in ([-h/2,h/2] if u<0 else [h/2,-h/2])],W)
for e in ids:
 new(64)
 if e=='lie':
  rect(12,41,15,15,-8);rect(31,43,18,11);rect(50,45,17,8);rect(29,33,17,5,-12);rect(47,36,12,6,20)
 elif e=='sit':
  rect(32,17,16,16);rect(32,35,16,16);rect(19,37,7,20);rect(45,37,7,20)
  for i in [25,39]:rect(i,51,12,12)
 else:
  jump=e=='jump'
  rect(32,14,15,15,20 if e in ['no','think'] else -15 if e in ['laugh','dance'] else 0)
  if e not in ['think','laugh','clap','spin']:rect(32,33,16,19)
  else:
   rect(32,33,16,19)
   if e=='spin':
    d.arc(pts([(5,24),(59,43)]),-10,195,W,3*S);poly([(4,28),(14,29),(6,37)],W)
    d.arc(pts([(8,23),(56,39)]),10,170,(0,0,0,0),2*S)
   else:
    p={'clap':[(18,37),(30,29),(34,29),(46,37)],'think':[(18,40),(31,26)],'laugh':[(18,34),(33,38)]}[e]
    line(p,(0,0,0,0),11);line(p,W,7)
  for f in [-1,1]:
   t=43 if jump else 24 if e=='dance' else 6
   rect(32+f*(5+8*sin(t*pi/180)),50 if not jump else 47,8,17,-t*f)
   if e=='no' and f==1:rect(45,30,7,14);rect(51,32,7,7);rect(55,25,7,15);
   elif e in ['dance','cheer','jump','victory'] or (e in ['wave','no'] and f==1):
    t={'cheer':12,'jump':63,'dance':48 if f==1 else 24,'victory':36,'wave':22,'no':0}[e]
    rect(32+f*(13+8*sin(t*pi/180)),22 if not jump else 26,7,21,t*f)
   elif e=='yes' and f==-1:
    rect(15,32,13,10);rect(18,25,5,8,12)
   elif e=='spin':rect(32+f*16,27,12,6)
   else:rect(32+f*13,31 if e in ['clap','think','laugh'] else 34,7,15 if e in ['clap','think','laugh'] else 20)
  if e in ['victory','wave','laugh','clap','jump']:
   for f in ([-1,1] if e in ['victory','jump','clap'] else [1]):
    for j in range(2):
     if jump:line([(32+f*(4+j*5),52),(32+f*(4+j*6),59-j*2)],W,2)
     elif e=='clap':line([(32+f*19,23-j*4),(32+f*25,22-j*7)],W,2)
     else:line([(32+f*22,22+j*5),(32+f*27,18+j*7)],W,2)
 save(e)
spec={p:(int(w),int(h)) for p,w,h in re.findall(r'\x60([a-z_/]+).png\x60 \| (\d+) x (\d+)',open('upload/ASSETS.md').read())}
spec.update({'emotes/'+e:(64,64) for e in ids})
assert len(spec)==len(imgs)==40
with zipfile.ZipFile('ReMoticons-Eclipse.zip','w',8) as z:
 for p,size in spec.items():
  o=Image.open(p+'.png');assert o.mode=='RGBA' and o.size==size and o.info['icc_profile']
  if p.startswith('emotes'):assert np.all(np.asarray(o)[:,:,:3]==255)
  z.write(p+'.png')
print(len(spec))
out=Image.new('RGB',(1152,760),'#101933')
def put(p,x,y,w=None,tint=None):
 o=imgs[p].copy()
 if tint:o=Image.new('RGBA',o.size,tint);o.putalpha(imgs[p].getchannel('A'))
 if w:o=o.resize((w,round(o.height*w/o.width)),Image.Resampling.LANCZOS)
 out.paste(o,(round(x-o.width/2),round(y-o.height/2)),o)
for i in range(2):
 X=288+i*576
 for p in ['base','slice_drop' if i else 'slice_hover']:put('wheel/'+p,X,288)
 put('wheel/moon',X,48);put('wheel/center'+('_hover' if i else ''),X,288,236)
 put('wheel/center_icon',X,278,106)
 for j,e in enumerate(ids[:8]):
  if i and not j:put('editor/drop_arrow',X,124,44);continue
  put('emotes/'+e,X+160*sin(j*pi/4),288-160*cos(j*pi/4),60,N if j else W)
for j,e in enumerate(ids):
 X=72+84*j
 put('editor/tile'+['','_hover','_selected'][j%3],X,609);put('emotes/'+e,X,609,46,N)
put('editor/tile',683,696)
for j,p in enumerate(['title_moon','button_dark','button_light','close','sparkle','mouse','search_icon','search','key','hint']):
 put(('wheel/' if j>=8 else 'editor/')+p,[135,320,449,550,616,683,750,842,935,1035][j],696)
out.save('Eclipse.png')
with zipfile.ZipFile('Eclipse-Fontes.zip','w',8) as z:
 z.write('art.py');z.write('upload/ASSETS.md')
 for g,name in [('wheel','roda'),('editor','editor'),('emotes','emotes')]:
  sz={'wheel':(2048,2048),'editor':(1536,1152),'emotes':(800,480)}[g]
  sheet=Image.new('RGBA',sz);args=[]
  for i,p in enumerate(q for q in imgs if q.startswith(g+'/')):
   obj=Image.open('hi/'+p+'.png')
   if g=='wheel':xx,yy=[(0,0),(1024,0),(0,1024),(1024,1600),(1024,1024),(1536,1024),(1200,1600),(1490,1600),(1660,1600)][i]
   else:
    w,h,n=(384,230,4) if g=='editor' else (160,160,5)
    xx=i%n*w+(w-obj.width)//2; yy=i//n*h+(h-obj.height)//2
   sheet.alpha_composite(obj,(xx,yy))
   args+=['(','hi/'+p+'.png','-set','label',p.split('/')[1],'-repage',f'+{xx}+{yy}',')']
  sheet.save('flat.png')
  subprocess.run(['convert','flat.png',*args,'-depth','8','-type','TrueColorAlpha',name+'.psd'],check=True)
  z.write(name+'.psd')
for j in range(8):
 sl=imgs['wheel/slice_hover'].rotate(-45*j)
 assert sl.getpixel((int(256+155*sin(j*pi/4)),int(256-155*cos(j*pi/4))))[3]==255
assert imgs['wheel/base'].getpixel((256,256))[3]==0
