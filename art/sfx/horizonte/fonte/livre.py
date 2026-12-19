from space import *
def airy(n,m,k,ed):
 seed(12354+23*k+m+ed*8)
 f=tone(n)
 take=(.90+.17*m)*(.68 if ed else 1.)
 v=noise(1350+90*k,6800)*env(.009,.032*take)
 v+=.42*noise(340,1790)*env(.006,.022*take)
 v=unit(v)
 soft=delay(felt(n-12,.047*take,.84),.003*k/8)
 glint=delay(ring(n,.041*take),.006+.004*m)
 return .105*v+(.021+.016*m)*soft+(.051-.017*m)*glint+.071*air(.029,.24)
def gesture(n):
 seed(61042+n)
 if n==0:
  # Moment the gem sinks into the socket.
  return .174*touch()+.18*delay(lift(),.006)+.15*harp(57,.156)+.24*delay(ring(74,.169,1),.017)+.096*delay(felt(81,.128),.026)+.04*delay(air(.08),.011)
 if n==1:
  return .156*touch()+.116*lift()+.195*harp(50,.218)+.182*delay(struck(tone(69),.56),.027)+.11*delay(ring(74,.21),.048)+.046*delay(ring(88,.137),.088)+.132*air(.11)
 if n==2:
  return .058*touch()+.14*air(.141)+.124*ring(74,.18)+.093*delay(harp(57,.175),.087)+.091*delay(harp(50,.144),.145)
 if n==3:
  y=.119*brushed()+.187*mist()+.072*delay(brushed(),.063)
  for nt,t,v in [(50,0,.227),(57,.058,.159),(64,.11,.126),(69,.208,.101)]:
   y+=delay(harp(nt,.295),t)*v
  return y+.142*delay(struck(439,.95),.096)+.083*delay(ring(86,.282),.244)+.025*delay(ring(81,.176),.447)+.062*delay(veil(),.064)
 if n==4:
  y=.147*mist()+.064*brushed()+.085*delay(veil(),.054)
  for nt,t,g in [(50,0,.25),(57,.051,.164),(62,.138,.127),(69,.254,.087)]:
   y+=g*delay(harp(nt,.28),t)
  return y+.09*delay(felt(76,.188),.047)+.092*delay(ring(69,.139),.174)+.23*delay(struck(tone(74),1.06),.298)+.062*delay(ring(81,.263),.318)+.023*delay(ring(86,.196),.471)+.02*sparkle([74,81,86,93],.31,.56)
# length, LUFS-M, decay, first diffuse return, reflected/direct energy amplitude, glint
settings={
'wheel_open':(3.18,-19.5,3.08,.061,1.01,.255),
'center_hover':(.83,-29,1.05,.026,.61,.09),
'emote_use':(1.81,-21.5,2.02,.044,.81,.14),
'wheel_close':(1.68,-25,1.87,.05,.75,.1),
'editor_open':(3.3,-20,3.22,.068,.99,.198),
'editor_pickup':(.88,-29,1.06,.032,.67,.2),
'editor_drop':(1.32,-22.5,1.53,.041,.67,.15),
'editor_remove':(1.01,-29,1.21,.036,.71,.19),
'editor_invalid':(.51,-26,.68,.029,.32,0),
'editor_save':(3.92,-18,3.85,.073,1.185,.19),
'editor_cancel':(1.18,-26,1.54,.041,.69,.08)}
def build(n,x):
 feed=None
 if n=='wheel_open':
  x,feed=start()
 elif n.startswith('wheel_hover') or n.startswith('editor_hover'):
  ed=n.startswith('editor_hover')
  k=int(n.split('_')[2]);m=k%2 if ed else int(n[-1]=='b')
  nt=[86,90,93,88,95][k] if ed else [86,88,90,93,95,93,90,88][k]
  x=airy(nt,m,k,ed)
  settings[n]=(.212,-40.5,.28,.016,.91,.1) if ed else (.289,-37.5,.38,.022,.96,.16)
 elif n in ['editor_drop','emote_use','wheel_close','editor_open','editor_save']:
  x=gesture(['editor_drop','emote_use','wheel_close','editor_open','editor_save'].index(n))
 if feed is None:feed=x
 d,v,rt,pr,wt,z=settings[n]
 samples=round(d*R)
 x=campo(pad(x,samples),pad(feed,samples),rt,pr,wt,shine=z)
 y=mix('masters/'+n,x,d,v)
 p='eclipse/'+n+'.ogg'
 ff('-i','masters/'+n+'.wav','-ar','44100','-ac','1','-c:a','libvorbis','-q:a','8',p)
 a=read(p)
 print(n,d,round(loud(a,44100),1),round(tp(a),1),round(db(np.std(a[-221:])),1),flush=True)
if __name__=='__main__':
 for n,x,*_ in score():build(n,x)
