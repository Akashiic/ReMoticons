from audioio import *
from functools import lru_cache
def pad(x,n):
 return np.pad(x,(0,max(n-len(x),0)))[:n]
def shift(x,ds):
 return np.pad(x,(int(R*ds),0))[:len(x)]
def rms(x):return np.linalg.norm(x)
def same(x,y):return x*rms(y)/(rms(x)+1e-14)
def eq(x):
 return sg.sosfilt(sg.butter(3,[77,12300],fs=R,btype='band',output='sos'),x)
@lru_cache(None)
def vault(rt,pre,path=0):
 # A continuous diffuse field following discrete stone and timber returns.
 rng=np.random.default_rng(9088+path)
 t=np.arange(int(R*rt*1.09))/R
 w=0
 for lo,hi,scale,gain in [(100,450,.92,.55),(410,1610,1.02,1),(1490,3450,.9,.93),(3275,6800,.64,.86),(6400,12000,.42,.36)]:
  f=band(rng.standard_normal(len(t)),lo,hi)
  w+=gain*f*np.exp(-6.908*t/(rt*scale))*(1-np.exp(-(t/(.045*rt))**2))
 w=shift(w,pre)
 return w/(rms(w)+1e-14)
def campo(dry,feed,rt=3,pre=.055,wet=.85,seed=23,shine=.16):
 n=len(dry)
 rng=np.random.default_rng(seed)
 t=np.arange(n)/R
 f=band(feed,155,9200)
 early=np.zeros(n)
 for dt,lev in [(.43,.143),(.81,-.095),(1.08,.189),(1.65,-.123),(2.33,.13),(3.26,.087),(4.61,-.047)]:
  early+=lev*shift(f,pre*dt)
 # Five independent dispersive paths; slow continuous drift in late reflections.
 late=0
 for i in range(5):
  u,v=rng.uniform(.22,1.8,2);p,q=rng.uniform(0,2*pi,2)
  offset=(.0016*np.sin(t*u*2*pi+p)+.00045*np.sin(2*pi*t*v+q)+.0028)*R
  echo=sg.fftconvolve(f,vault(rt,pre,i))[:n]
  if i>0:echo=np.interp(t*R-offset,np.arange(n),echo,left=0,right=0)
  late=late+echo
 if shine>0:
  upper=pad(sg.resample_poly(f,1,2),n)
  upper=band(upper,650,6900)
  sh=sg.fftconvolve(upper,vault(rt*.86,pre*2.4))[:n]
  sh*=1-np.exp(-t*4)
  late+=same(sh,late)*shine
 return dry+early+same(late,dry)*wet
def start():
 seed(1598)
 # Bruma, separated dry tracks. Preserve their original decay.
 y=sum(10**(db/20)*stem[k] for k,db in enumerate([-23,-21,-17.5,-23,-26,-21]))
 y+=.028*delay(ring(76,.31),.128)+.012*delay(ring(81,.21),.314)
 tail=stem[2]*.22+stem[4]*.068+stem[3]*.09+stem[1]*.042+stem[5]*.088
 return y,tail
def mix(name,x,length,level):
 y=eq(pad(x,round(length*R)))
 # final short edge only
 nf=int(R*min(.16,length*.14))
 y[:36]*=np.sin(np.linspace(0,pi/2,36))**2
 y[-nf:]*=np.cos(np.linspace(0,pi/2,nf))**2
 y-=np.hanning(len(y))*y.mean()*2
 y*=10**((level-loud(y))/20)
 wavfile.write(name+'.wav',R,y.astype('f'))
 return y
if __name__=='__main__':
 x,s=start();x,s=pad(x,4*R),pad(s,4*R)
 arr=[]
 for i,(rt,pr,wt,z) in enumerate([(2.45,.049,.78,.21),(3.6,.077,1.23,.35),(4.33,.091,1.52,.17)]):
  m=mix('test'+str(i),campo(x,s,rt,pr,wt,shine=z),3.6,-19.6)
  print(i,tp(m),[round(db(np.std(v)),1) for v in np.array_split(m,9)])
  arr.append(m)
 wavfile.write('test.wav',R,np.concatenate(arr).astype('f'))
