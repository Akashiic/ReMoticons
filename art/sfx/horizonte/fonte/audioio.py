from compose import *
from pathlib import Path
import ctypes as ct
dll=ct.CDLL('libsndfile.so.1')
class Info(ct.Structure):
    _fields_=[('frames',ct.c_int64)]+[(k,ct.c_int) for k in 'sr channels fmt sections seekable'.split()]
dll.sf_open.restype=ct.c_void_p
def read(p):
    info=Info()
    f=ct.c_void_p(dll.sf_open(str(p).encode(),16,ct.byref(info)))
    assert f and info.sr==44100 and info.channels==1 and (info.fmt&0xffff)==0x60
    y=np.empty(info.frames)
    assert dll.sf_read_double(f,ct.c_void_p(y.ctypes.data),ct.c_int64(info.frames))==info.frames
    dll.sf_close(f)
    return y
def loud(x,rate=48000):
    if rate==44100:x=sg.resample_poly(x,160,147)
    x=sg.lfilter([1.53512485958697,-2.69169618940638,1.19839281085285],[1,-1.69065929318241,.73248077421585],x)
    x=sg.lfilter([1,-2,1],[1,-1.99004745483398,.99007225036621],x)
    q=np.cumsum(np.r_[0,x*x,np.zeros(19200)])
    return 10*np.log10(np.max((q[19200:]-q[:-19200])[::480])/19200)-.691
def ff(*args):
    return subprocess.check_output(['ffmpeg','-v','error','-y',*map(str,args)])
def db(x):return 20*np.log10(max(1e-12,x))
def tp(x):return db(np.max(abs(sg.resample_poly(x,4,1))))
