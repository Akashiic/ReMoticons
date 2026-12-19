import numpy as np
import scipy.signal as sg
from scipy.io import wavfile
import os,subprocess
R=48000
T=np.arange(2*R)/R
pi=np.pi
def seed(s):
 global rng
 rng=np.random.default_rng(s)
def tone(n):return 440*2**((n-69)/12)
def unit(y):return y/(np.max(abs(y))+1e-12)
def norm(y):return y/np.sqrt(np.mean(y*y)+1e-12)
def band(y,l,h):return sg.sosfilt(sg.butter(2,[l,h],btype='bandpass',output='sos',fs=R),y)
def noise(l,h):return norm(band(rng.normal(size=len(T)),l,h))
def delay(y,t):
 k=int(t*R)
 return np.pad(y,(k,len(T)))[:len(T)]
def env(a,d):return (-np.expm1(-T/a))*np.exp(-T/d)
def body(f,d,g=1):
 p=2*pi*f*T
 return np.sin(p-.19*np.exp(-T*110))*env(.0018,d)*g
def harp(n,d=.24):
 f=tone(n); pluck=rng.uniform(.145,.25); y=0
 for k in range(1,min(39, int(11900/f))):
  w=f*k*(1+.000025*k*k)
  gain=np.sin(k*pluck*pi)*k**(-1.16)*(.8+1.15*np.exp(-((w-490)/150)**2)+.6*np.exp(-((w-1450)/410)**2))
  p=2*pi*w*T-.1*k*np.exp(-T*60)
  y+=gain*(np.sin(p)+.24*np.sin(p*1.0013+1.3))*env(.00055,d/(1+.095*k**1.38))
 y+=noise(750,5600)*env(.0004,.004)*.093+noise(230,780)*env(.002,.021)*.073
 return unit(y)
def bell(n,d=.45,glass=False):
 f=tone(n)
 profiles=[(.499,.26,.94),(1,.83,1),(1.193,.26,.54),(1.506,.065,.65),(2.008,.5,.77),(2.53,.1,.32),(2.994,.2,.42),(3.75,.124,.21),(4.08,.12,.28),(4.93,.078,.16),(5.37,.07,.18),(6.235,.076,.15),(7.1,.04,.115),(8.12,.03,.098)]
 if glass:profiles=[(1,1,1),(2.69,.27,.49),(3.73,.125,.31),(5.09,.097,.22),(6.34,.088,.29),(8.23,.07,.18)]
 y=0
 for k,g,h in profiles:
  if k*f>14200:continue
  p=2*pi*f*k*T; u=rng.uniform(-pi,pi);b=rng.uniform(.6,3.5)
  y+=g*env(.0014,d*h)*(.69*np.sin(p+u)+.39*np.sin(p+u+b*2*pi*T*k**.44))
 y+=.085*noise(1500,7400)*env(.00025,.005)
 return unit(y)
def air(a=.12,light=1):
 q=T/a
 y=0
 for g,f,h in [(1,180,.65),(.76,570,.83),(.4,1300,1.08),(.23*light,3000,1.15),(.15*light,5900,1.28)]:
  y+=g*noise(f,f*2.6)*np.exp(-((q-h)/(.42+h*.19))**2)
 return unit(y*env(.016,1.8))
def halo(ns):
 y=0
 for n in ns:
  for v in range(3):
   f=tone(n)*rng.uniform(.994,1.006)
   p=2*pi*f*T+.21*np.sin(T*31+v)+rng.uniform(0,6)
   for k in range(1,12):
    h=k*f
    g=(.16+np.exp(-((h-510)/190)**2)+.6*np.exp(-((h-920)/210)**2)+.23*np.exp(-((h-2700)/320)**2))/k**.67
    y+=np.sin(k*p)*g*(1+.13*np.sin(9*T+k+v))
 return unit(y*env(.145,.29))
def sparkle(ns,start,end):
 y=np.zeros_like(T)
 for i in range(13):
  n=rng.choice(ns); t=rng.uniform(start,end)
  p=2*pi*tone(n)*rng.uniform(.996,1.004)*T
  y+=delay((np.sin(p)+.21*np.sin(p*2.49))*env(.006,rng.uniform(.021,.088)),t)*rng.uniform(.24,.86)
 return unit(y)
def room(y,wet=.32,rt=.94):
 ir=0
 for l,h,d,g in [(90,950,1,.8),(850,3800,.85,1),(3700,12800,.56,.35)]:
  ir+=noise(l,h)*np.exp(-6.9*T/(rt*d))*np.minimum(1,T/.036)
 o=sg.fftconvolve(y,ir)[:len(y)]
 y0=delay(o*norm_factor(y,o),.021)
 for t,g in [(.011,.11),(.017,-.09),(.027,.093),(.037,-.068),(.054,.049),(.081,.035)]:y0+=delay(y,t)*g*2
 return y+y0*wet
def norm_factor(x,y):return np.linalg.norm(x)/np.linalg.norm(y)
def touch():
 return unit(noise(480,3200)*env(.00045,.004)+.54*noise(3500,9000)*env(.001,.006)+.45*noise(100,660)*env(.0006,.022))
def lift():
 return unit(np.sin(2*pi*(112*T-2.2*np.exp(-T*15)))*env(.004,.049)+noise(110,390)*env(.005,.034)*.34)
def mist():
 z=0
 for j,(f,t,d,g) in enumerate([(110,.093,.083,.83),(330,.123,.078,.43),(740,.081,.045,.24),(1500,.058,.032,.14),(3200,.044,.02,.09),(4900,.22,.13,.043),(310,.26,.17,.13)]):
  z+=g*noise(f,f*2.13)*np.exp(-((T-t)/d)**2)
 return unit(z*env(.015,1.4))
def ring(n,d,material=0):
 f=tone(n)
 rr=[(1,1,1),(1.0035,.41,.84),(1.992,.14,.49),(2.71,.32,.37),(3.87,.119,.32),(5.25,.072,.19),(7.62,.022,.10)]
 if material:rr=[(.501,.44,.76),(1,.85,1),(1.004,.43,.8),(1.203,.09,.33),(1.99,.42,.61),(2.006,.24,.65),(2.399,.14,.47),(2.98,.11,.32),(4.13,.087,.29),(5.62,.038,.15)]
 z=0
 for k,g,b in rr:
  z+=g*np.sin(2*pi*f*k*T+rng.uniform(0,2*pi)+.28*np.exp(-T*37))*env(.004,d*b)
 return unit(z)
def haze(ns):
 z=0
 for n,g in ns:
  for i in range(4):
   f=tone(n+rng.uniform(-.11,.11))
   p=2*pi*f*T+rng.uniform(0,6)+.23*np.sin(19*T+i)
   z+=g*(np.sin(p)+.19*np.sin(2*p+.4)+.062*np.sin(3*p))*env(.106,.31)
 return unit(z)
def struck(f,roll):
 y=0
 for r,g,dt in [(.497,.34,.39),(.999,.47,.48),(1.198,.21,.41),(1.491,.065,.28),(2.003,.66,.29),(2.612,.078,.13),(2.995,.235,.183),(3.359,.09,.155),(3.942,.195,.138),(4.784,.156,.134),(5.696,.076,.085),(6.27,.081,.069),(7.55,.073,.064),(9.09,.044,.05),(10.8,.04,.044),(13.02,.032,.031),(14.43,.029,.029),(17.49,.02,.022),(19.86,.009,.015)]:
  p=2*pi*r*f*T + rng.uniform(-pi,pi)+.12*r**.5*np.exp(-T/.02)
  z=np.sin(p)+rng.uniform(.19,.72)*np.sin(p+2*pi*T*rng.uniform(.65,2.8)*r**.35+rng.uniform(-1.7,1.7))
  y+=g*env(.0006+.003/r,dt*roll)*z
 return unit(y)
def brushed():
 z=noise(800,3800)*env(.001,.006)*.45+noise(320,930)*env(.0009,.017)*.6
 for i in range(18):
  t=rng.uniform(.004,.067)
  z+=delay(noise(2700,10600)*env(.0003,.0016),t)*.23*(1-t/.078)
 return unit(z+.38*body(254,.014))
def glass():
 u=0
 for f,at,lev in [(1762,.109,.72),(1756,.11,.32),(4164,.109,.25),(5948,.109,.091),(2633,.214,.15),(1318,.322,.18),(3161,.322,.043)]:
  u+=delay(np.sin(2*pi*T*f+.2*np.exp(-T*40))*env(.0019,.22 if f<2000 else .03),at)*lev
 return unit(u)
def veil():
 y=0
 for f,g in [(146.83,.46),(220,.39),(293.66,.49),(329.63,.26),(440,.17),(586.9,.12),(659.25,.065),(698.46,.028)]:
  for i in range(4):
   p=2*pi*T*(f+rng.uniform(-1.2,1.2))+.27*np.sin(T*15+i)+rng.uniform(-pi,pi)
   y+=g*np.sin(p)*env(rng.uniform(.092,.219),rng.uniform(.21,.41))
 return unit(y)
def ir():
 z=0
 for l,h,d,g in [(92,610,1.74,.57),(490,2400,1.47,.94),(1900,6030,1.02,.8),(5600,13800,.55,.29)]:
  z+=noise(l,h)*g*np.exp(-6.91*T/d)*np.minimum(1,T/.062)**1.5
 z=delay(z,.025)
 z=z/np.linalg.norm(z)*.83
 for at,g in [(.016,.29),(.024,-.21),(.033,.163),(.042,.2),(.061,-.134),(.079,.11)]:z[int(at*R)]+=g
 return z
