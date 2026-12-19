import numpy as np, scipy.signal as ss
from scipy.io import wavfile
SR=44100; rng=np.random.default_rng(7)
def t(d): return np.arange(int(SR*d))/SR
def env(n, a, d):  # attack s, exp decay tau s
    x=np.arange(n)/SR; e=np.exp(-x/d); k=int(a*SR)
    if k>0: e[:k]*=np.linspace(0,1,k)**0.5
    return e
def bell(f, d=0.6, amp=1.0, glass=True):
    # inharmonic glass partials
    parts=[(1,1,1),(2.76,.45,.55),(5.40,.22,.35),(8.93,.10,.22)] if glass else [(1,1,1),(2,.3,.6),(3,.12,.4)]
    n=int(SR*(d*8)); x=np.arange(n)/SR; out=np.zeros(n)
    for r,a,dk in parts:
        if f*r<18000: out+=a*np.sin(2*np.pi*f*r*x+rng.random()*6)*env(n,0.002,d*dk)
    k=int(0.02*SR); out[-k:]*=np.linspace(1,0,k)
    return amp*out
def place(buf, s, at):
    i=int(at*SR); e=min(len(buf), i+len(s)); buf[i:e]+=s[:e-i]
def noise_sweep(d, f0, f1, amp, rise=True):
    n=int(SR*d); blk=1024; hop=512; out=np.zeros(n+blk); win=np.hanning(blk)
    for i in range(0,n,hop):
        p=i/n; fc=f0*(f1/f0)**p
        b,a=ss.butter(2,[max(fc*0.6,40)/(SR/2),min(fc*1.6,20000)/(SR/2)],'band')
        seg=ss.lfilter(b,a,rng.standard_normal(blk+1024))[1024:]
        out[i:i+blk]+=seg*win
    out=out[:n]
    sh=np.sin(np.pi*np.linspace(0,1,n))**(1.5 if rise else 0.8)
    return amp*out*sh
def reverb(x, tail=1.2, mix=0.3):
    n=int(SR*tail); ir=rng.standard_normal(n)*np.exp(-np.arange(n)/SR/(tail/5))
    b,a=ss.butter(1,6000/(SR/2)); ir=ss.lfilter(b,a,ir); ir/=np.sqrt((ir**2).sum())
    wet=ss.fftconvolve(x,ir)[:len(x)]
    return (1-mix)*x+mix*wet
def finish(x, name, peak=-3.0, fade=0.05):
    # trim silence tail
    thr=10**(-60/20)*np.abs(x).max(); last=np.nonzero(np.abs(x)>thr)[0][-1]
    x=x[:last+1]; k=int(fade*SR); x[-k:]*=np.linspace(1,0,k)**2
    x=x/np.abs(x).max()*10**(peak/20)
    b,a=ss.butter(2,80/(SR/2),'high'); x=ss.lfilter(b,a,x)
    wavfile.write(f'out/{name}.wav',SR,(x*32767).astype(np.int16))
# E lydian-ish pentatonic, glassy register
N=lambda m: 440*2**((m-69)/12)
scale=[76,78,80,83,85,88,90,92,95,97,100]   # E5..E7 pentatonic + #4
# wheel_open: airy rising whoosh + ascending sparkle run + soft root bloom
d=1.0; buf=np.zeros(int(SR*2.2))
place(buf, noise_sweep(0.55,600,9000,0.18), 0.0)
for i,m in enumerate(scale[2:10]):
    place(buf, bell(N(m),0.35,0.55*(0.75+0.25*rng.random())), 0.06+i*0.045+rng.random()*0.008)
place(buf, bell(N(64),0.9,0.35,False)+bell(N(71),0.9,0.2,False), 0.30)
for k in range(14): place(buf, bell(N(rng.choice(scale[6:])),0.12,0.12), 0.35+rng.random()*0.45)
finish(reverb(buf,1.4,0.35),'wheel_open',-3)
# wheel_close: descending reversed-ish shimmer, short
buf=np.zeros(int(SR*1.4))
sw=noise_sweep(0.35,7000,700,0.14); place(buf,sw,0.0)
for i,m in enumerate(reversed(scale[3:9])):
    place(buf, bell(N(m),0.18,0.45*(0.8+0.2*rng.random())), 0.02+i*0.04)
finish(reverb(buf,0.9,0.3),'wheel_close',-5)
# wheel_hover: tiny glass ping (pitch varied in code)
buf=np.zeros(int(SR*0.8)); place(buf,bell(N(88),0.12,1.0),0.0); place(buf,bell(N(100),0.06,0.25),0.004)
finish(reverb(buf,0.5,0.2),'wheel_hover',-8)
# editor_close: three-note descending chime + light whoosh
buf=np.zeros(int(SR*1.6)); place(buf,noise_sweep(0.3,4000,800,0.1,False),0)
for i,m in enumerate([88,83,76]): place(buf,bell(N(m),0.3 if i<2 else 0.5,0.6),0.01+i*0.08)
finish(reverb(buf,1.0,0.3),'editor_close',-4)
# pick: plucked glass harp string (Karplus-Strong) + tiny sparkle
def ks(f,d,bright=0.5):
    n=int(SR*d); p=int(SR/f); buf=rng.uniform(-1,1,p); out=np.zeros(n)
    for i in range(n):
        out[i]=buf[i%p]; buf[i%p]=0.996*(bright*buf[i%p]+(1-bright)*buf[(i-1)%p])
    return out*np.linspace(1,0,n)**0.7
buf=np.zeros(int(SR*0.9)); place(buf,ks(N(83),0.6,0.55)*0.8,0); place(buf,bell(N(95),0.08,0.3),0.003)
finish(reverb(buf,0.6,0.2),'pick',-5)
# remove: airy poof (noise burst) + downward sparkle
buf=np.zeros(int(SR*1.2)); nb=noise_sweep(0.28,3000,500,0.5,False); place(buf,nb,0)
for i,m in enumerate([97,92,88,83,80]): place(buf,bell(N(m),0.09,0.25),0.03+i*0.035)
finish(reverb(buf,0.8,0.3),'remove',-5)
print('ok')
