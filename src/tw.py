# page tests, with a JS stand-in for the native engine that follows Engine.java
import json,datetime
from playwright.sync_api import sync_playwright
T=datetime.date.today().isoformat()
def st(n,d,r,w,rir=None):return [dict(w=w,r=r,rir=rir,done=i<d) for i in range(n)]
seed={"settings/main":{"swaps":{"UA.csrow":"bbrow","UA.incdb":"incbb"}},"sessions/"+T+"_UA":dict(id=T+"_UA",date=T,day="UA",week=1,block=1,goal="muscle",note="",done=False,startedAt=1,savedAt=2,ex=dict(bench=dict(ex="bench",sets=st(3,0,7,25,1)),csrow=dict(ex="bbrow",sets=st(3,2,8,40)),incdb=dict(ex="incbb",sets=st(3,2,8,60)),pulldown=dict(ex="pulldown",sets=st(3,0,10,None)),latraise=dict(ex="latraise",sets=st(3,0,12,None)),ohtri=dict(ex="ohtri",sets=st(3,0,10,None)),inccurl=dict(ex="inccurl",sets=st(3,0,10,None))))}
MOCK='''(()=>{const S=sessionStorage;if(!S.db)S.db=SEED;const D=()=>JSON.parse(S.db),W=d=>{S.db=JSON.stringify(d)};let s=JSON.parse(S.st||'{"phase":"idle","items":[],"pending":[]}');const sv=()=>S.st=JSON.stringify(s),now=()=>Date.now();
const go=()=>{const i=s.items[0];s.start=now();if(i.auto){s.phase='work';s.end=now()+i.work*1000}else{s.phase='ready';s.end=0}},rest=()=>{if(!s.items[0].rest)return go();s.phase='rest';s.start=now();s.end=now()+s.items[0].rest*1000};
const mark=i=>{const d=D(),x=d['sessions/'+s.sid];x.ex[i.k].sets[i.j].done=true;x.savedAt=now();W(d)};
const next=l=>{const i=s.items.shift();l?mark(i):s.pending.push(i);if(!s.items.length){s.phase='finished';s.start=now()}else rest()};
const ev=()=>{sv();setTimeout(()=>window.onNative&&onNative(),0)};
window.YNative={all:()=>S.db,put:(p,j)=>{const d=D();d[p]=JSON.parse(j);W(d)},del:p=>{const d=D();delete d[p];W(d)},state:()=>JSON.stringify(s),
begin:(sid,q,h)=>{s={sid,phase:'x',items:JSON.parse(q),pending:[]};if(!s.items.length){s.phase='finished';s.start=now()}else h==='rest'?rest():go();sv()},
queue:q=>{const e=!s.items.length;s.items=JSON.parse(q);if(!s.items.length){s.phase='finished';s.start=now()}else if(e)go();sv()},
act:a=>{if(a==='done')next(true);if(a==='skip')go();if(a==='plus')s.end+=30000;if(a==='pause'){if(s.paused){s.end+=now()-s.paused;s.paused=0}else s.paused=now()}if(a==='stop')s={phase:'idle',items:[],pending:[]};ev()},pref:k=>S['p'+k]==='1',setPref:(k,v)=>S['p'+k]=v?'1':'0',num:(k,d)=>+(S['n'+k]||d),setNum:(k,v)=>S['n'+k]=v,update:()=>JSON.stringify(window.__u||{web:2,app:2,status:'latest'}),checkUpdate:()=>{},applyUpdate:()=>window.__ap=1,booted:()=>window.__bt=1,perms:()=>'o',ask:k=>window.__ask=k,__exp:()=>{s.phase==='work'?next(false):go();ev()}}})()'''.replace('SEED',json.dumps(json.dumps(seed)))
with sync_playwright() as p:
    b=p.chromium.launch();c=b.new_context(viewport=dict(width=384,height=800));g=c.new_page();er=[];g.on('pageerror',lambda e:er.append(str(e)));bad=[]
    def rt(r):
        q=r.request.url.split('/',3)[3]
        (r.fulfill(body=open('web/index.html',encoding='utf-8').read().replace('/*ART*/{}',open('art/art.json').read()),content_type='text/html') if q=='index.html' else r.fulfill(path='web/'+q)) if r.request.url.startswith('https://yoman.local/') else (bad.append(r.request.url),r.abort())
    c.route('**/*',rt);c.add_init_script(MOCK)
    g.goto('https://yoman.local/index.html');g.wait_for_timeout(600)
    S=lambda:g.evaluate("(()=>{const s=JSON.parse(YNative.state());return [s.phase,s.items.length,s.items.slice(0,1).map(i=>[i.k,i.j,i.rest,i.auto,i.txt]),s.pending.length]})()")
    bar=lambda:[g.inner_text(x) for x in ('#rtm','#rlb','#rnx','#prim')] if g.locator('#rest').is_visible() else g.inner_text('#prim')
    sc=lambda:g.evaluate("[document.documentElement.scrollHeight,innerHeight,document.querySelector('.fx .ibar')?.getBoundingClientRect().bottom|0,document.getElementById('dock').getBoundingClientRect().top|0]")
    shot=lambda n:g.screenshot(path=f'out/{n}.png')
    print('resumed',bar(),g.inner_text('.fx h2'),g.evaluate("__bt"));print('scroll/fit',sc());shot('s1')
    g.click('#prim');g.wait_for_timeout(400);print('started',S(),bar());shot('s2')
    def ui(n,v):
        print('ui',n,v)
        if not v:er.append('ui '+n)
    ui('menu hidden on the exercise screen',g.locator('#nav').is_hidden());ui('one large set',g.locator('.set.now').count()==1 and g.locator('.set.now [data-a="w+"]').bounding_box()['height']>=56 and g.locator('.set:not(.now) [data-a="w+"]:visible').count()==0)
    g.set_viewport_size(dict(width=384,height=480));g.wait_for_timeout(150);kb=g.locator('#dock').is_hidden();g.set_viewport_size(dict(width=384,height=800));g.wait_for_timeout(150);ui('timer steps aside for the keyboard',kb and g.locator('#dock').is_visible())
    ui('exercise fits above the timer',(lambda a:a[2]<=a[3])(sc()))
    g.click('#prim');g.wait_for_timeout(400);print('done',S(),bar(),g.locator('.set.done').count(),g.locator('.set.rq:visible .rir').count());shot('s3');ui('rest bar full at the start',g.locator('#rbar').is_visible() and g.evaluate("parseFloat(document.querySelector('#rbar i').style.width)")>97)
    g.click('.set.rq [data-a=rir][data-v="2"]');print('rir',g.inner_text('.set[data-i="0"] .no').replace('\n','/'))
    g.click('#cpause');g.wait_for_timeout(1300);a=g.inner_text('#rtm');g.wait_for_timeout(1200);print('paused',a==g.inner_text('#rtm'),bar());g.click('#cpause');g.wait_for_timeout(300)
    g.click('#cstop');g.wait_for_timeout(400);print('stopped',S()[0],bar());g.click('#prim');g.wait_for_timeout(300);print('resume',S())
    g.click('[data-a=fgo][aria-label="התרגיל הבא"]');g.wait_for_timeout(200);print('browse',g.inner_text('.fx h2'))
    g.click('.fx [data-p=swap]');print('panel',g.inner_text('.fx .pan')[:40].replace('\n',' '));g.click('.fx [data-p=swap]')
    g.click('#flist');g.wait_for_timeout(200);print('list',g.locator('.ex[data-k]').count());shot('s4');g.click('[data-a=ordopen]');g.click('[data-a=ordup][data-i="3"]');g.click('[data-a=ordday]');g.wait_for_timeout(300);print('order',S()[2])
    g.evaluate('nativeBack()');g.wait_for_timeout(200)
    n=0
    while S()[0]!='finished' and n<80:g.evaluate("YNative.act(JSON.parse(YNative.state()).phase==='rest'?'skip':'done')");g.wait_for_timeout(50);n+=1
    g.wait_for_timeout(400);print('all',S(),bar(),g.inner_text('#fcnt'));shot('s5');g.click('#prim');g.wait_for_timeout(400);print(g.inner_text('#analysis')[:40].replace('\n',' '),S()[0],g.locator('#ftb').is_visible(),g.locator('header').is_visible())
    g.click('#analysis [data-a=next]');g.wait_for_timeout(300);print('next',g.locator('.chips [aria-pressed=true]').first.inner_text(),bar());shot('s6');ui('next workout: menu, drawings and length',g.locator('#nav').is_visible() and g.locator('.exl .th i').count()==7 and 'דק׳' in g.inner_text('.hero'))
    left=g.locator('#ft .off').count();g.click('#ft [data-ft=n]');ui('timer outside the app: asks for notifications first',left==3 and g.evaluate('__ask')=='n')
    g.evaluate("YNative.perms=()=>'nb';onShow()");g.click('#ft [data-ft=o]');ui('then for the floating window',g.evaluate('__ask')=='o' and g.evaluate("YNative.pref('bubble')"))
    g.evaluate("YNative.perms=()=>'nbo';onShow()");ui('and is gone once all is on',g.locator('#ft').is_hidden())
    g.click('#prim');g.wait_for_timeout(300);print('start2',S(),bar());g.click('#flist');g.click('#wcancel');g.click('#wcancel');g.wait_for_timeout(500);print('cancel',S()[0],bar(),g.evaluate("Object.keys(JSON.parse(YNative.all())).length"))
    print('volume',g.evaluate("(()=>{const v=volume('muscle');return Object.entries(MUSC).map(([m,[n,lo,hi]])=>m+' '+v[m].t+(v[m].t<lo?' LOW':v[m].t>hi?' HIGH':'')).join(', ')})()"))
    up=g.evaluate("(()=>{const U=/^(chest|back|sdelt|rdelt|fdelt|tri|bi)$/,bad=[];for(const d of ORDER)for(const s of DAYS[d].x)for(const i of [s.d,...s.alt]){const m=MW[i].filter(x=>x[1]===1).map(x=>x[0]);if(m.some(x=>U.test(x))===(d[0]==='L')&&!m.includes('abs'))bad.push(d+':'+i)}for(const i in LIB)if(!VID[i]||!MW[i])bad.push('novid '+i);return bad})()")
    if up:er.append('misplaced '+str(up))
    g.click('.ex[data-k]:nth-of-type(6)>summary');print('LA6',g.inner_text('.ex[data-k][open] .exn').replace('\n',' '),g.get_attribute('.ex[data-k][open] [data-p=how]','href'))
    if g.evaluate("Object.keys(LIB).some(k=>!artOf(k))"):er.append('no drawing')
    g.click('.ex[data-k][open] [data-p=art]');g.wait_for_timeout(300);print('art',g.locator('.art i').count());g.locator('.art').scroll_into_view_if_needed();shot('s10');g.evaluate("document.documentElement.style.colorScheme='dark'");shot('s11');g.evaluate("document.documentElement.style.colorScheme=''")
    g.click('.ex[data-k][open] [data-p=swap]');print(g.inner_text('.ex[data-k][open] .pan')[:90].replace('\n',' | '));shot('s9')
    g.evaluate("__u={web:2,app:2,status:'web'};onUpdate()");print('banner',g.inner_text('#upd').replace('\n',' '));g.click('#upd button');print(g.evaluate('__ap'));shot('s7')
    g.click('a[href="#me"]');g.wait_for_timeout(200);g.click('#a-timer>summary');g.locator('#vol').scroll_into_view_if_needed();g.click('#vol [data-v="3"]');shot('s8')
    for t in ['run','progress','plan']:g.click(f'a[href="#{t}"]')
    g.wait_for_timeout(200);ui('plan opens one card at a time',g.locator('#plan details.acc').count()>=9 and g.locator('#plan .in:visible').count()==0);g.click('#plan [data-top=UA]>summary');ui('plan day',g.locator('#plan [data-top=UA] .pr:visible').count()==7)
    # an older app has no Health Connect bridge: the page says an update is needed. Then the bridge appears.
    g.click('a[href="#run"]');old=g.inner_text('#hc');g.evaluate("__u={web:2,app:2,status:'apk'};onUpdate();__ap=0");g.click('#hc [data-up]');hid='גרסה חדשה' in old and 'להתקין' in g.inner_text('#hc') and g.evaluate('__ap')==1 and g.is_visible('#upd button');g.evaluate("__u={web:2,app:2,status:'latest'};onUpdate()")
    R=lambda:g.evaluate("Object.fromEntries(Object.entries(JSON.parse(YNative.all())).filter(([k])=>k.startsWith('runs/')))")
    def ck(n,v):
        print('health',n,v)
        if not v:er.append('health '+n)
    ck('older apps are told to update',hid)
    g.evaluate('''()=>{window.__h='off';YNative.health=()=>__h;YNative.healthRead=k=>{window.__k=JSON.parse(k);setTimeout(()=>onHealth({runs:__runs.map(r=>({...r,m:__k.includes(r.id)?undefined:r.m}))}),0)};
     const d=n=>{const x=new Date(Date.now()-n*864e5);return x.getFullYear()+'-'+String(x.getMonth()+1).padStart(2,'0')+'-'+String(x.getDate()).padStart(2,'0')};window.__r=(id,app,n,min,m,o=0)=>{const start=Date.now()-n*864e5-72e5+o;return{id,app,start,end:start+min*6e4,date:d(n),min,m}};
     window.__runs=[__r('a','com.strava',0,31.04,5204),__r('b','com.strava',2,40,7000),__r('c','com.strava',3,1,100)];onShow()}''')
    ck('offers to connect',g.locator('#hc').is_visible());shot('h1');g.click('#hc [data-hc=health]');ck('asks Android',g.evaluate('__ask')=='health')
    g.evaluate("date=>db.doc('runs/hand').set({date,type:'run',min:41,km:null,eff:3,note:'חם',ts:1})",g.evaluate("__runs[1].date"))
    g.evaluate("__h='on';onShow()");g.wait_for_timeout(300);r=R();print(g.inner_text('#toast'),'|',g.inner_text('#hc'));shot('h2')
    ck('one new, one joined to the manual entry, the tiny one ignored',sorted(r)==['runs/hand','runs/hc_a'] and r['runs/hand']['eff']==3 and r['runs/hand']['min']==41 and r['runs/hand']['km']==7 and r['runs/hc_a']['km']==5.2 and r['runs/hc_a']['min']==31)
    g.click('[data-reff="4"]');g.evaluate('onShow()');g.wait_for_timeout(200);ck('effort kept, no duplicates',R()['runs/hc_a']['eff']==4 and len(R())==2 and 'הרגישה קשה' in g.inner_text('#runrec'))
    g.evaluate("__runs.push(__r('d','com.sec.android.app.shealth',0,32,5100,30000),__r('e','com.sec.android.app.shealth',5,20,3000));onShow()");g.wait_for_timeout(200);shot('h3')
    ck('two apps: waits for a choice',len(R())==2 and g.locator('#hc [data-src]').count()==2);g.click('#hc [data-src="com.sec.android.app.shealth"]');g.wait_for_timeout(200)
    ck('same run from another app is not doubled',sorted(R())==['runs/hand','runs/hc_a','runs/hc_e'])
    g.locator('#rlist .it',has=g.locator('[data-del="runs/hc_e"]')).locator('summary').click();g.click('[data-del="runs/hc_e"]');g.click('[data-del="runs/hc_e"]');g.wait_for_timeout(200);g.evaluate('onShow()');g.wait_for_timeout(200);ck('deleted stays deleted','runs/hc_e' not in R() and len(R())==2)
    g.evaluate("__runs.push(__r('f','com.sec.android.app.shealth',1,25,4000));onShow()");g.wait_for_timeout(200);g.evaluate("document.getElementById('rform').open=true");g.fill('#rdate',g.evaluate("__runs.at(-1).date"));g.fill('#rmin','25');g.fill('#rkm','4');g.click('#reff [data-v="2"]');g.click('#rsave');g.wait_for_timeout(200)
    ck('typing an imported run adds the effort to it',len(R())==3 and R()['runs/hc_f']['eff']==2);g.evaluate("onHealth({error:true})");ck('read error is said','לא הצלחתי' in g.inner_text('#hc'))
    # last time and personal best, shown before the first set
    D=lambda n:(datetime.date.today()-datetime.timedelta(n)).isoformat()
    def old(n,ex):return dict(id=D(n)+'_UA',date=D(n),day='UA',week=2,block=1,goal='muscle',note='',done=True,startedAt=1,ex=ex)
    s2=lambda *a:[dict(w=w,r=r,rir=3,done=True) for w,r in a]
    past=[old(14,dict(bench=dict(ex='bench',sets=s2((70,5),(60,8))),csrow=dict(ex='csrow',sets=s2((20,9))))),old(7,dict(bench=dict(ex='bench',sets=s2((60,8),(60,8),(60,7))),incdb=dict(ex='incdb',sets=s2((22.5,30),(22.5,30),(22.5,30)))))]
    c=b.new_context(viewport=dict(width=384,height=800));g=c.new_page();g.on('pageerror',lambda e:er.append(str(e)));c.route('**/*',rt)
    c.add_init_script(MOCK.replace(json.dumps(json.dumps(seed)),json.dumps(json.dumps({'settings/main':{},**{'sessions/'+x['id']:x for x in past}}))))
    g.goto('https://yoman.local/index.html');g.wait_for_timeout(600);g.click('.chips [data-d=UA]')
    L=lambda k:g.inner_text(f'.ex[data-k={k}] .last').replace('\n',' ')
    g.click('.ex[data-k=bench]>summary');a=L('bench');print(a);shot('l1');ui('last time and best, before the workout starts','60 ק״ג × 8, 8, 7' in a and '70 ק״ג × 5' in a)
    g.click('#prim');g.wait_for_timeout(300);shot('l2');ui('the same on the exercise screen',L('bench')==a and g.locator('.fx .last').bounding_box()['y']<g.locator('.set.now').bounding_box()['y'] and (lambda z:z[2]<=z[3])(sc()))
    for _ in range(7):
        k=g.get_attribute('.fx','data-k')
        if k=='incdb':print(L(k));shot('l3');ui('says when the weight goes up','היום עולים' in L(k))
        if k=='csrow':ui('the last time may be older than the last workout','20 ק״ג × 9' in L(k))
        if k=='latraise':ui('first time is said','עוד לא רשמת' in L(k))
        n=g.locator('[data-a=fgo][aria-label="התרגיל הבא"]')
        if n.is_enabled():n.click()
    # version 11: warm-up, a set nobody logged, superset or apart, time off, the easy week, correcting a workout
    def opn(docs):
        c=b.new_context(viewport=dict(width=384,height=800));g=c.new_page();g.on('pageerror',lambda e:er.append(str(e)));c.route('**/*',rt)
        c.add_init_script(MOCK.replace(json.dumps(json.dumps(seed)),json.dumps(json.dumps({'settings/main':{},**{'sessions/'+x['id']:x for x in docs}}))));g.goto('https://yoman.local/index.html');g.wait_for_timeout(500);return g
    ua=lambda n,wk,w,r:{**old(n,{k:dict(ex=k,sets=s2(*[(v,r)]*3)) for k,v in (('bench',w),('ohtri',20),('inccurl',12))}),'week':wk}
    P=lambda:g.wait_for_timeout(200);N=lambda:g.evaluate("(()=>{const s=JSON.parse(YNative.state()),i=s.items[0]||{};return [s.phase,i.k,i.j,i.work,Math.round((s.end-Date.now())/1000)]})()")
    g=opn([ua(5,2,60,8)]);g.click('.chips [data-d=UA]');g.click('#prim');P();a=g.inner_text('.wu');shot('v1');ui('warm-up with plates',all(x in a for x in ('32.5 × 8','45 × 5','52.5 × 2','15+1.25')) and (lambda z:z[2]<=z[3])(sc()))
    g.click('#prim');P();g.evaluate("YNative.act('skip')");P();ui('the time for a set follows its reps',N()[3]==35 and g.locator('.wu').is_hidden())
    g.evaluate('YNative.__exp()');P();shot('v2');ui('an unlogged set is shown, the next one is current',g.locator('#missb').is_visible() and g.get_attribute('.set.now','data-i')=='2')
    g.click('.set[data-i="1"] [data-a=done]');P();ui('logging it late keeps the clock',N()[:3]==['rest','bench',2] and g.locator('#missb').is_hidden())
    g.evaluate("fK='ohtri';renderWorkout()");g.click('.set.now [data-a=done]');P();x=N();g.click('[data-a=ss]');P();y=N();shot('v3');ui('superset, then apart with a full rest',x[1]=='inccurl' and x[4]<=10 and y[1:3]==['ohtri',1] and y[4]>60)
    g.reload();g.wait_for_timeout(400);ui('apart is kept',g.evaluate("curX().every(x=>!x.ss)"));g.evaluate("fK='ohtri';renderWorkout()");g.click('[data-a=ss]');P();ui('and joined again',N()[1]=='inccurl')
    g=opn([ua(60,2,60,8)]);g.click('.chips [data-d=UA]');g.click('.ex[data-k=bench]>summary');ui('lighter after a long break','אחרי 60 ימי הפסקה' in g.inner_text('.ex[data-k=bench] .last') and g.evaluate("cur.ex.bench.sets[0].w")==47.5)
    g=opn([ua(20,4,600,8),ua(9,5,60,8),ua(3,6,60,6)]);g.click('a[href="#progress"]');g.click('#hist [data-open]');ui('the easy week is not a decline','▼' not in g.inner_text('#popen'))
    g.click('#hist [data-open]:nth-of-type(3)');g.click('[data-a=fix]');shot('v4')
    for i in range(3):g.locator('.fr[data-k=bench] [data-f=w]').nth(i).fill('60')
    g.click('[data-a=fixsave]');P();ui('a corrected workout changes the best',g.evaluate("Math.max(...histOf('bench').flatMap(h=>h.sets.map(x=>x.w)))")==60 and '600' not in g.evaluate('YNative.all()'))
    # nutrition: targets from the weigh-in, calories after the details, correction by the scale
    def nut(kg,**st):
        c=b.new_context(viewport=dict(width=384,height=800));g=c.new_page();g.on('pageerror',lambda e:er.append(str(e)));c.route('**/*',rt)
        c.add_init_script(MOCK.replace(json.dumps(json.dumps(seed)),json.dumps(json.dumps({'settings/main':st,**{'body/'+D(n):dict(date=D(n),kg=k) for n,k in kg}}))))
        g.goto('https://yoman.local/index.html');g.wait_for_timeout(600);g.click('#nut>summary');return g
    flat=[(n,78) for n in range(0,28,3)];N=lambda:g.inner_text('#nut').replace('\n',' ')
    g=nut([]);ui('nutrition asks for a weigh-in first','רשום שקילה' in N() and g.locator('#nut a.go').get_attribute('href').startswith('https://claude.ai/artifact/'))
    g=nut(flat[:1]);a=N();shot('n1');ui('protein from the weight alone','155' in a and '40 גרם' in a and g.locator('#nut .tile').count()==1 and g.locator('[data-nutadj]').count()==0)
    g.fill('[data-nut=h]','17');g.click('[data-nut=born]');ui('a wrong height is refused',g.evaluate("S.nut===undefined") and 'הגובה' in g.inner_text('#toast'))
    g.fill('[data-nut=h]','178');g.fill('[data-nut=born]',str(datetime.date.today().year-30));g.select_option('[data-nut=sex]','m');g.wait_for_timeout(900);a=N();print(a);shot('n2')
    ui('calories like the meal page',g.evaluate("nutTarget().kcal")==3000 and '3,000' in a and g.evaluate("JSON.parse(YNative.all())['settings/main'].nut.h")==178)
    me=dict(h=178,born=datetime.date.today().year-30,sex='m',act='high');g=nut(flat,nut=me);shot('n3');g.click('[data-nutadj]');g.wait_for_timeout(900)
    ui('a flat scale adds 200, then waits',g.evaluate("[nutTarget().kcal,nutStep(),JSON.parse(YNative.all())['settings/main'].nut.adj].join()")=='3200,0,200' and g.locator('[data-nutadj]').count()==0)
    g=nut([(n,round(78-n*.04,2)) for n in range(0,28,3)],nut=me);ui('a good pace changes nothing',g.locator('[data-nutadj]').count()==0)
    g=nut(flat,nut=me,goal='cut');ui('cutting lowers the calories and asks for less',g.evaluate("nutTarget().kcal")==2200 and g.get_attribute('[data-nutadj]','data-nutadj')=='-200')
    g.click('#prim');g.wait_for_timeout(300);ui('hidden during a workout',g.locator('#nut').is_hidden())
    # the weekly swim: first swim, pool length, short version, when to swim, saving, effort, the test
    def sw(docs,**st):
        c=b.new_context(viewport=dict(width=384,height=800));g=c.new_page();g.on('pageerror',lambda e:er.append(str(e)));c.route('**/*',rt)
        c.add_init_script(MOCK.replace(json.dumps(json.dumps(seed)),json.dumps(json.dumps({'settings/main':st,**docs}))));g.goto('https://yoman.local/index.html');g.wait_for_timeout(500);g.click('a[href="#run"]');g.click('[data-aer=swim]');return g
    W=lambda:g.inner_text('#swim').replace('\n',' ');DB=lambda:g.evaluate('JSON.parse(YNative.all())')
    swam=lambda n,**k:{'runs/s%d'%n:dict(date=D(n),type='swim',min=35,km=1.2,eff=3,note='',ts=1,**k)}
    done=lambda *ds:{'sessions/'+D(n)+'_'+d:{**old(n,{}),'id':D(n)+'_'+d,'day':d,'ex':dict(x=dict(ex='bench',sets=s2((60,8))))} for n,d in ds}
    six=lambda k,last=2:done(*[(last+2*(k-1-i),['UA','LA','UB','LB'][i%4]) for i in range(k)])
    g=sw({});g.click('[data-aer=run]');ui('run or swim: one of them is enough',g.locator('#runrec').is_visible() and g.locator('#swim').is_hidden() and 'אחת מספיקה' in g.inner_text('#aerh'));shot('w0');g.click('[data-aer=swim]');ui('the switch shows the swim',g.locator('#runrec').is_hidden() and g.locator('#swim').is_visible());a=W();print(a);shot('w1');ui('first swim',all(x in a for x in ('1,200 מ׳','6 × 100 מ׳','מאמץ 7 מתוך 10','20 שנ׳','4 × 50 מ׳')) and g.evaluate('document.documentElement.scrollWidth')==384)
    g.click('[data-pool="50"]');P();ui('a 50 m pool rests longer','25 שנ׳' in W());g.click('[data-swshort]');ui('short version','4 × 100 מ׳' in W() and 'מאמץ 6' in W() and '1,000 מ׳' in W());g.click('[data-swshort]')
    g.fill('#swt','150');g.click('[data-swsave]');P();ui('a wrong time is refused',not any(k.startswith('runs/') for k in DB()));g.fill('#swt','1:52');g.click('[data-swsave]');g.wait_for_timeout(700);x=DB();r=x['runs/'+T+'_swim_plan'];shot('w2');ui('the effort question is on the screen',(lambda b:b['y']>60 and b['y']<680)(g.locator('#swim [data-reff="5"]').bounding_box()))
    ui('swim saved with its details',r['km']==1.2 and r['t']==112 and r['pool']==50 and r['wk']==1 and x['settings/main']['pool']==50 and 'תוספת, לא חובה' in g.inner_text('#aerh') and '1,200 מ׳' in g.inner_text('#rlist'))
    g.click('#swim [data-reff="5"]');P();ui('effort from the card',DB()['runs/'+T+'_swim_plan']['eff']==5 and 'קצרה יותר' in W());g.click('#rlist summary');g.click('#rlist [data-del]');g.click('#rlist [data-del]');P();ui('deleting brings the plan back','6 × 100' in W())
    g=sw({**six(13),**swam(8)});ui('week 4 sprints, 25 m','10 × 50 מ׳' in W() and '4 × 25 מ׳ מהר בראש מורם' in W() and '1,200 מ׳' in W());g.click('[data-pool="50"]');ui('and 50 m','חצי בריכה מהר' in W() and '1,300 מ׳' in W())
    g=sw({**swam(2),'runs/r':dict(date=D(1),type='run',min=30,km=5,eff=2,note='',ts=2)});ui('a run and a swim fill the week','הגעת ליעד' in g.inner_text('#aerh'))
    g=sw(swam(1),goal='cut');ui('cutting asks for more, in any mix','שילוב' in g.inner_text('#aerh'))
    g=sw({**six(13),'runs/h':dict(date=D(8),type='swim',min=35,km=1.2,eff=5,note='',ts=1)});ui('shorter after a very hard swim','7 × 50 מ׳' in W() and 'קוצרה' in W() and 'ספרינטים' not in W())
    g=sw({**six(21),**swam(40,pool=25,t=450,td=400)});shot('w3');ui('week 6 is the test, against the same pool','400 מ׳ חתירה על זמן' in W() and '7:30' in W() and g.locator('[data-swshort]').count()==0)
    g=sw({**six(21),**swam(90)});ui('back to number 1 after two months','6 × 100' in W())
    for ds,want in (([(1,'UA')],'יום טוב לשחות'),([(1,'LB')],'השאר יום מנוחה'),([(0,'LA')],'עדיף לשחות מחר')):g=sw(done(*ds));ui('when to swim: '+want,want in W())
    print('errors',er,'external',bad,g.evaluate('document.documentElement.scrollWidth'))
