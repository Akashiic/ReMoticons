from timbres import *
import timbres as ins
import json,base64
stem=[np.frombuffer(base64.b64decode(t),'<i2').astype(float)/32768 for t in json.load(open('stems.json'))]
def bruma():
    # Remistura das seis pistas de Bruma. A ressonância longa perde energia antes da borda.
    return sum(10**(db/20)*(stem[k]+4*stem[k+6]*.56*np.exp(-T*2.6)) for k,db in enumerate([-24,-21,-16,-22,-26,-18]))*np.exp(-1.06*T)
def felt(n,d,soft=.6):
    f=tone(n)
    out=0
    for u,amp,h in [(1,.8,1),(1.002,.26,.8),(2.008,.34,.5),(3.97,.149,.3),(5.45,.105,.25),(7.31,.04,.16)]:
        if u*f>12500: continue
        ph=ins.rng.uniform(-1,1)
        out+=amp*u**(-soft)*np.sin(2*pi*f*T*u+ph)*env(.0015+soft*.003,d*h)
    return unit(out)
def jade(n,idx,v,small=False):
    seed(13791+idx*5+v+small*101)
    t=(.75 if small else 1)*(.051+.002*(idx%4))
    i=ins.rng.uniform(-.08,.08)
    palm=air(.029+.001*idx,.43)
    # Ataque de feltro e raspagem da borda, brilho com tempos diferentes por tomada.
    scrape=unit(noise(910+idx*60,4170+80*idx)*env(.006 if v else .003,.024 if v else .028))
    y=(.30 if small else .31)*scrape+.172*palm
    y+=(.121 if v else .086)*felt(n-12+i,t*.85,.76)
    y+=(.076 if v else .108)*delay(ring(n+i,t),(.005 if v else .001))
    y+=delay(.031*felt(n-24,t*.83),.003)
    y+=.035*body(tone(n)*2.51,.011)
    return y
def score():
    yield 'wheel_open',bruma(),788,-17,450,800,'Seis pistas Bruma: bronze, vento, contato, cordas, cristal e névoa'
    for i,n in enumerate([86,88,90,93,95,93,90,88]):
        for a,b in enumerate('ab'):
            yield f'wheel_hover_{i}_{b}',jade(n,i,a),116+3*(i%3)+a*2,-29.5,60,150,'Cristal e feltro, variações de pressão, ataque e decaimento'
    seed(219)
    y=.11*touch()+.23*air(.066)+.21*ring(62,.073,1)+.11*delay(felt(69,.069),.013)+.045*delay(ring(81,.057),.022)
    yield 'center_hover',room(y,.135,.35),227,-26.5,120,250,'Bronze suave e quinta em Ré e Lá'
    seed(302)
    y=.17*lift()+.134*touch()+.14*air(.068)+.185*harp(50,.18)+.159*delay(felt(69,.147),.015)
    y+=.183*delay(ring(74,.163),.027)+.058*delay(ring(81,.115),.046)+.08*delay(struck(tone(62),.42),.034)+.048*sparkle([74,81,86],.019,.139)
    yield 'emote_use',room(y,.225,.5),423,-18.5,220,450,'Quinta aberta com base de corda em Ré e ressonância de vidro'
    seed(113)
    y=.132*air(.101,.66)+.06*touch()+.107*delay(lift(),.061)
    y+=.071*ring(81,.131)+.126*delay(felt(74,.123),.039)+.186*delay(harp(57,.14),.092)+.139*delay(harp(50,.11),.108)
    yield 'wheel_close',room(y,.214,.53),468,-22.5,250,500,'Resposta descendente de vidro, feltro e harpa'
    seed(789)
    y=.11*brushed()+.18*mist()+.074*delay(brushed(),.074)
    for n,t,v in [(50,0,.24),(57,.032,.228),(64,.087,.134),(69,.126,.142),(74,.205,.082)]:
        y+=delay(harp(n,.275),t)*v
    y+=.15*delay(struck(439,.71),.07)+.10*delay(ring(86,.191),.222)+.028*delay(ring(81,.139),.366)+.084*delay(veil(),.042)
    yield 'editor_open',room(y,.33,.766),865,-17.5,500,900,'Arpejo suspenso, metal escovado, cristal e névoa'
    for i,n in enumerate([86,90,93,88,95]):
        y=jade(n,i,i%2,True)*.62+.061*felt(n-12,.034)+.032*felt(n,.021)
        yield 'editor_hover_'+str(i),y,78+2*i,-33,50,110,'Toque de feltro com cristal velado'
    seed(514)
    y=.12*air(.079,.7)+.066*touch()+.136*felt(69,.065)+.075*delay(ring(76,.064),.058)+.035*delay(felt(81,.042),.083)
    yield 'editor_pickup',room(y,.145,.29),224,-27,120,250,'Sopro curto e intervalo ascendente'
    seed(119)
    y=.224*touch()+.168*delay(lift(),.008)+.123*delay(touch(),.025)+.16*harp(57,.085)+.238*delay(felt(62,.077),.01)
    y+=.197*delay(ring(74,.111),.026)+.097*delay(ring(81,.069),.032)+.061*delay(air(.043),.009)
    yield 'editor_drop',room(y,.22,.38),327,-20,180,350,'Encaixe de duas peças, madeira, bronze e cristal'
    seed(931)
    y=.128*air(.075)+.112*felt(76,.071)+.098*delay(ring(69,.072),.055)+.035*sparkle([81,76,74,69],.026,.132)
    yield 'editor_remove',room(y,.116,.38),273,-26.5,150,300,'Cristal descendente e grãos dispersos'
    seed(151)
    y=.13*lift()+.12*touch()+.25*felt(62,.052)+.14*delay(felt(67,.055),.029)+.08*delay(air(.044,.35),.02)
    yield 'editor_invalid',band(y,82,1290),221,-23,120,250,'Quarta suspensa abafada em Ré e Sol'
    seed(9821)
    y=.19*mist()+.076*brushed()+.122*delay(veil(),.025)
    for n,t,g in [(50,0,.22),(57,.022,.19),(62,.09,.148),(66,.18,.076),(69,.19,.13)]:
        y+=g*delay(harp(n,.238),t)
    y+=.113*delay(felt(76,.128),.028)+.153*delay(ring(69,.123),.127)+.197*delay(struck(tone(74),.72),.247)
    y+=.073*delay(ring(81,.208),.256)+.026*delay(ring(86,.166),.368)+.033*sparkle([74,81,86,93],.234,.39)
    yield 'editor_save',room(y,.313,.74),916,-15.5,550,950,'Resolução em Ré com terceira discreta, cordas e bronze'
    seed(691)
    y=.09*touch()+.19*air(.089,.48)+.14*felt(69,.089)+.156*delay(felt(64,.098),.076)+.089*delay(harp(57,.113),.061)
    yield 'editor_cancel',room(y,.166,.43),326,-23.5,180,350,'Despedida de feltro e harpa, Lá para Mi'
