"""Builds web art from Workout Guide / Everkinetic SVGs (CC BY-SA 4.0): two poses per exercise, cropped together, as one alpha image."""
import base64,io,json,sys
from playwright.sync_api import sync_playwright
from PIL import Image,ImageChops
WG=sys.argv[1]+'/packages/workout-guide/assets/%s/frame-%d.svg'
m=dict(x.split() for x in open('art-map.txt').read().strip().replace('\n',';').split(';') if x)
H=260;out={};seen={}
with sync_playwright() as p:
    b=p.chromium.launch();g=b.new_page(viewport=dict(width=1024,height=1024))
    def shot(s,f):
        svg=open(WG%(s,f)).read().replace('width="512" height="512"','width="1024" height="1024"',1)
        g.set_content('<body style="margin:0">'+svg);return Image.open(io.BytesIO(g.screenshot(omit_background=True))).split()[3]
    for k,v in m.items():
        if v in seen:out[k]=seen[v];continue
        seen[v]=k
        s,o=v.split('/');fr=[shot(s,int(c)) for c in o]
        u=fr[0] if len(fr)==1 else ImageChops.lighter(*fr);x0,y0,x1,y1=u.point(lambda a:255*(a>40)).getbbox();x0-=10;y0-=10;x1+=10;y1+=10
        h=H;w=round((x1-x0)*H/(y1-y0))
        if w>290:w=290;h=round((y1-y0)*290/(x1-x0))
        sp=Image.new('L',(w*len(fr),h))
        for i,f in enumerate(fr):sp.paste(f.crop((x0,y0,x1,y1)).resize((w,h),Image.LANCZOS).point(lambda a:min(255,int(a*1.7))).quantize(8).convert('L'),(w*i,0))
        im=Image.new('LA',sp.size,0);im.putalpha(sp);q=io.BytesIO();im.convert('RGBA').save(q,'WEBP',lossless=False,quality=1,alpha_quality=55,method=6);out[k]=[w,h,len(fr),base64.b64encode(q.getvalue()).decode()]
json.dump(out,open('art.json','w'),separators=(',',':'));import os;print(len(out),os.path.getsize('art.json'))
