import numpy as np, subprocess, sys
# Mixes a demo of the UI sounds (wheel, then editor) to raw 16-bit mono PCM on stdout:
#   python3 demo.py | ffmpeg -f s16le -ar 44100 -ac 1 -i - demo.mp3
SR=44100
import os
R=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../src/main/resources/assets/remoticons/sounds/')
def load(p):
    raw=subprocess.run(['ffmpeg','-v','error','-i',R+p+'.ogg','-f','s16le','-ac','1','-ar',str(SR),'-'],capture_output=True).stdout
    return np.frombuffer(raw,np.int16).astype(np.float32)/32768
def pitched(x,p):  # minecraft pitch = resample (speed + pitch)
    n=int(len(x)/p); return np.interp(np.arange(n)*p, np.arange(len(x)), x)
pent=[0,2,4,7,9,12,14,16]
slot=lambda s: 0.75*2**(pent[s]/12)
ev=[]  # (time, file, vol, pitch)
t=0.2
ev.append((t,'wheel/open',.55,1)); t+=0.5
ev.append((t,'wheel/center_hover',.45,1)); t+=0.55
for i,s in enumerate([0,1,2,3,4,5,6,7]): ev.append((t+i*0.11,'wheel/hover',.32,slot(s)))
t+=0.11*8+0.25
for i,s in enumerate([6,5,4]): ev.append((t+i*0.13,'wheel/hover',.32,slot(s)))
t+=0.5; ev.append((t,'wheel/use',.7,1)); t+=1.4
ev.append((t,'wheel/open',.55,1)); t+=0.6; ev.append((t,'wheel/close',.4,1)); t+=1.2
ev.append((t,'editor/open',.6,1)); t+=0.9
for i in range(4): ev.append((t+i*0.18,'editor/hover',.25,1+0.06*np.sin(i*2.3)))
t+=0.85; ev.append((t,'editor/pick',.5,1)); t+=0.7; ev.append((t,'editor/drop',.6,1)); t+=0.9
ev.append((t,'editor/pick',.5,1.03)); t+=0.6; ev.append((t,'editor/remove',.55,1)); t+=0.9
ev.append((t,'editor/save',.7,1)); t+=1.8
ev.append((t,'wheel/open',.55,1)); t+=0.4; ev.append((t,'editor/open',.6,1)); t+=1.0; ev.append((t,'editor/close',.5,1)); t+=1.6
out=np.zeros(int(SR*(t+0.5)))
cache={}
for at,f,v,p in ev:
    x=cache.setdefault(f,load(f)); y=pitched(x,p)*v; i=int(at*SR); out[i:i+len(y)]+=y[:len(out)-i]
out/=max(1,np.abs(out).max()/0.89)
sys.stdout.buffer.write((out*32767).astype(np.int16).tobytes())
