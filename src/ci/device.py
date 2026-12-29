"""Runs the real app on an Android emulator: start a workout, log a set, notification, bubble, pause, stop, in-app update, rollback."""
import re,subprocess,sys,time,os,threading,http.server,functools
SH='shots';os.makedirs(SH,exist_ok=True);n=[0]
def adb(*a,t=60,b=False):
    r=subprocess.run(['adb',*a],capture_output=True,timeout=t);return r.stdout if b else r.stdout.decode('utf8','replace')
sh=lambda c,t=60:adb('shell',c,t=t)
def shot(name):n[0]+=1;open(f'{SH}/{n[0]:02d}-{name}.png','wb').write(adb('exec-out','screencap','-p',b=True))
def nodes():
    sh('uiautomator dump /sdcard/u.xml');x=sh('cat /sdcard/u.xml')
    return [(t or d,tuple(map(int,b))) for t,d,b in ((m[1],m[2],re.findall(r'\d+',m[3])) for m in re.finditer(r' text="([^"]*)"[^>]*? content-desc="([^"]*)"[^>]*? bounds="([^"]+)"',x))]
def find(s,wait=40):
    end=time.time()+wait
    while True:
        ns=nodes()
        for t,b in ns:
            if s in t and b[2]>b[0]:return b
        # a slow emulator may say that its own launcher is stuck, over our app: press Wait. If it is our app that is stuck, the test fails
        stuck=[t for t,_ in ns if 'responding' in t]
        if stuck and 'עוד סט' not in stuck[0]:
            print('emulator dialog closed:',stuck[0])
            for t,b in ns:
                if t=='Wait':sh(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}')
        if time.time()>end:shot('missing');print('visible:',[t for t,_ in nodes() if t][:60]);print(adb('logcat','-d','-t','300')[-6000:]);sys.exit('NOT FOUND: '+s)
        time.sleep(1)
def tap(s,wait=40):
    b=find(s,wait);sh(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}');time.sleep(1.2)
def dbg(a,*x):sh('am broadcast -n app.yoman/.Dbg --include-stopped-packages --es a '+a+' '+' '.join(x));time.sleep(1.5)
def state():
    dbg('x');l=[x for x in adb('logcat','-d','-s','YT:I').splitlines() if 'phase' in x][-1];return re.search(r'"phase":"(\w+)"',l)[1],int(re.search(r'"paused":(\d+)',l)[1])
def ok(c,m):
    print(('ok   ' if c else 'FAIL ')+m)
    if not c:shot('fail');print(adb('logcat','-d','-t','300')[-6000:]);sys.exit(1)
adb('install','-r','out/yoman.apk',t=200)
sh('pm grant app.yoman android.permission.POST_NOTIFICATIONS');sh('appops set app.yoman SYSTEM_ALERT_WINDOW allow');dbg('bubble')
sh('am start -W -n app.yoman/.MainActivity');find('התחלת אימון',90);shot('home');find('עוד סט');ok(True,'journal opens')
tap('התחלת אימון');find('סיימתי סט 1');shot('set');ok(state()[0]=='ready','workout started')
tap('סיימתי סט 1');find('להתחיל עכשיו');shot('rest');ok(state()[0]=='rest','rest after a set')
# our own floating window, not just any window of that type: the system keeps some of its own
over=lambda:any('package=app.yoman' in w and 'SYSTEM_ALERT_WINDOW' in w and 'mHasSurface=true' in w for w in re.split(r'\n  Window #',sh('dumpsys window windows')))
ok(not over(),'no floating timer inside the app')
def leave(how,cmd,stay=6):
    # seconds from leaving the app until the floating timer is on the screen, and whether it is still there later
    t=time.time();sh(cmd)
    while not over() and time.time()-t<20:time.sleep(.1)
    d=time.time()-t;time.sleep(stay);print(f'left by {how}: floating timer after {d:.1f}s, still there: {over()}');return d
# without -W: when the emulator's own launcher is stuck that call never returns. find() closes the launcher's dialog, and fails if our app is the one stuck
back=lambda:(sh('am start -n app.yoman/.MainActivity'),find('כל התרגילים'),time.sleep(1))
for how,cmd in (('home','input keyevent HOME'),('back','input keyevent BACK'),('another app','am start -a android.settings.SETTINGS')):d=leave(how,cmd,1);ok(d<6 and over(),'floating timer soon after leaving by '+how);sh('input keyevent HOME');back();ok(not over(),'and gone inside the app')
# switching through the recent apps screen: what counts is the app the owner lands in
sh('input keyevent APP_SWITCH');time.sleep(3);shot('recents');print('on the recent apps screen: floating timer',over(),'|',sh('dumpsys activity activities | grep -m1 topResumedActivity').strip()[-90:]);print([w[:60] for w in re.split(r'\n  Window #',sh('dumpsys window windows')) if 'package=app.yoman' in w],[l for w in re.split(r'\n  Window #',sh('dumpsys window windows')) if 'package=app.yoman' in w and 'SYSTEM_ALERT' in w for l in w.splitlines() if 'orceHide' in l or 'mHasSurface' in l or 'Hidden' in l])
d=leave('recent apps, then another app','am start -a android.settings.SETTINGS',1);ok(d<6 and over(),'floating timer after going through the recent apps');sh('input keyevent HOME');back()
adb('root');time.sleep(4);sh('input keyevent HOME');time.sleep(3);sh('kill -9 $(pidof app.yoman)');time.sleep(8);print('killed in the background: floating timer back:',over());back();d=leave('home after a kill','input keyevent HOME',1);ok(d<6 and over(),'floating timer after the phone killed the app');back()
sh('input keyevent HOME');time.sleep(5);shot('bubble');ok(over(),'floating timer over the home screen')
sh('cmd statusbar expand-notifications');time.sleep(2);find('מנוחה');shot('notification');ok('app.yoman' in sh('dumpsys notification --noredact'),'notification');sh('cmd statusbar collapse')
dbg('pause');ok(state()[1]>0,'pause');dbg('pause');ok(state()[1]==0,'resume');dbg('skip');ok(state()[0]=='work','timed set');shot('bubble-set')
dbg('done');ok(state()[0]=='rest','set logged from outside the app')
sh('am start -n app.yoman/.MainActivity');find('להתחיל עכשיו');find('2/');shot('back-in-app');ok(True,'the app shows the set logged outside')
tap('עצירת הטיימר');ok(state()[0]=='idle','stop')
tap('איור');shot('drawing');tap('איור');tap('וידאו');time.sleep(5);top=sh('dumpsys activity activities | grep -m1 topResumedActivity');shot('video');ok('yoman' not in top and top.strip()!='','demo opens outside the app: '+top.strip()[-70:]);sh('am start -n app.yoman/.MainActivity');find('הפעלת הטיימר')
sh('input keyevent HOME');time.sleep(1);sh('input swipe 540 1700 540 400 250');time.sleep(3);shot('launcher')
sh('am force-stop app.yoman');sh('am start -W -n app.yoman/.MainActivity');find('הפעלת הטיימר',60);find('2/');ok(True,'data survives closing the app')
# runs from Health Connect: allow through Android's own screen, then a run saved by "another app" enters the journal once
def exact(s,wait=40):
    end=time.time()+wait
    while time.time()<end:
        for t,b in nodes():
            if t.strip().lower()==s.lower() and b[2]>b[0]:sh(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}');time.sleep(1.5);return
        time.sleep(1)
    find(s,0)
for p in ('EXERCISE','DISTANCE'):sh('pm grant app.yoman android.permission.health.WRITE_'+p)
dbg('run');ok('RUN saved' in adb('logcat','-d','-s','YT:I'),'a run was saved in Health Connect')
tap('כל התרגילים');exact('אירובי');find('ריצות נכנסות לבד');shot('health-off');tap('חיבור');time.sleep(4);shot('health-ask');exact('Get started');time.sleep(3);shot('health-allow');exact('Allow all');exact('Allow');time.sleep(3)
find('✓ ריצות נכנסות לבד');find('5 ק״מ');find('30 דק׳');shot('health-on');ok(True,'the run entered the journal, without the pause')
sh('input keyevent HOME');time.sleep(1);sh('am start -n app.yoman/.MainActivity');time.sleep(4);tap('5 ק״מ');tap('מחיקה');tap('בטוח');sh('input keyevent HOME');time.sleep(1);sh('am start -n app.yoman/.MainActivity');time.sleep(4);find('עוד אין ריצות רשומות');shot('health-deleted');ok(True,'a deleted import stays deleted')
sh('am force-stop app.yoman');sh('am start -W -n app.yoman/.MainActivity');find('הפעלת הטיימר',60)
# update from a local copy of the repository, one version ahead
srv=http.server.ThreadingHTTPServer(('0.0.0.0',8000),functools.partial(http.server.SimpleHTTPRequestHandler,directory='next'));threading.Thread(target=srv.serve_forever,daemon=True).start()
dbg('update','--es base http://10.0.2.2:8000/');find('גרסה חדשה מוכנה');shot('update');tap('טעינה');time.sleep(4);find('בדיקת עדכון מוצלחת');ok(True,'one-tap update');find('2/');ok(True,'data survives the update');shot('updated')
# a page changed after signing must be refused
s=open('next/index.html',encoding='utf-8').read();open('next/index.html','w',encoding='utf-8').write(s+' ');j=open('next/latest.json').read();open('next/latest.json','w').write(re.sub(r'"web": (\d+)',lambda m:'"web": '+str(int(m[1])+1),j))
adb('logcat','-c');dbg('update','--es base http://10.0.2.2:8000/');time.sleep(5);ok('signature' in adb('logcat','-d','-s','yoman:W'),'tampered update refused')
ok('FATAL EXCEPTION' not in adb('logcat','-d','-b','crash'),'no crashes');print('ALL GOOD')
