#!/usr/bin/env python3
"""Offline Chromium UI and per-catalog-art regression; builds reviewable PDF."""
from pathlib import Path
from io import BytesIO
import argparse, base64, hashlib, json, os, shutil, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from playwright.sync_api import sync_playwright

ROOT=Path(__file__).resolve().parents[2]
def font(size,bold=False):
    name='DejaVuSans-Bold.ttf' if bold else 'DejaVuSans.ttf'
    for candidate in (name, '/usr/share/fonts/truetype/dejavu/'+name):
        try:return ImageFont.truetype(candidate,size)
        except OSError:pass
    raise RuntimeError('Install DejaVu Sans fonts (regular and bold) for Cyrillic atlas rendering')
def fitted_text(draw,xy,text,size,fill,bold=False,max_width=220):
    f=font(size,bold)
    while size>9 and draw.textlength(text,font=f)>max_width:
        size-=1;f=font(size,bold)
    draw.text(xy,text,font=f,fill=fill)
def decode(uri): return Image.open(BytesIO(base64.b64decode(uri.split(',',1)[1]))).convert('RGBA')
def arr(im): return np.asarray(im).astype(np.int16)
def crop(im): return im.getchannel('A').getbbox()
def delta(a,b):
    a,b=arr(a),arr(b)
    shared=(a[:,:,3]>120)&(b[:,:,3]>120)
    if not shared.any(): return 0.,0.
    err=np.max(np.abs(a[:,:,:3]-b[:,:,:3]),axis=2)
    return float(np.mean(err[shared]>8)), float(np.mean(err[shared]))
def shape_delta(a,b):
    a,b=arr(a)[:,:,3]>30,arr(b)[:,:,3]>30
    return float(np.count_nonzero(a^b)/max(1,np.count_nonzero(a|b)))
def check_frame(im):
    x=np.asarray(im)[:,:,3]
    b=crop(im)
    if not b: return False
    return not any(np.any(l>0) for l in (x[0],x[-1],x[:,0],x[:,-1]))
def composite(dst,im,box,held=False):
    x0,y0,x1,y1=box
    # Crop only the lower game view, rather than let the disconnected HUD
    # marks determine the printable prop's greatly enlarged bounding box.
    if held:im=im.crop((0,int(im.height*.57),im.width,im.height))
    bbox=crop(im)
    if not bbox:return
    img=im.crop(bbox)
    fit=min((x1-x0)/img.width,(y1-y0)/img.height)
    img=img.resize((max(1,round(img.width*fit)),max(1,round(img.height*fit))),Image.Resampling.LANCZOS)
    dst.alpha_composite(img,(x0+(x1-x0-img.width)//2,y0+(y1-y0-img.height)//2))
def atlas_row(page, item, imgs, i, global_idx):
    d=ImageDraw.Draw(page)
    y=154+i*195
    d.rounded_rectangle((36,y,1564,y+181),radius=15,fill='#171f29',outline='#344153',width=2)
    fitted_text(d,(54,y+10),f'{global_idx+1:02d}   {item["name"]}',24,'#f0f3f6',True)
    fitted_text(d,(55,y+44),item['group'],16,'#9eb4c6')
    fitted_text(d,(55,y+68),item['skins'][0]['name'],16,'#a3d8d1')
    fitted_text(d,(55,y+90),item['skins'][1]['name'],16,'#f3c68f')
    fitted_text(d,(55,y+132),item['id'],15,'#8299aa')
    for j,key in enumerate(('paintA','paintB','npcA','hipA')):
        x=286+j*318
        d.rounded_rectangle((x,y+8,x+307,y+173),radius=10,fill='#0e151d')
        composite(page,imgs[key],(x+8,y+18,x+299,y+163),held=(key=="hipA"))
def sheet(n):
    p=Image.new('RGBA',(1600,1740),'#101720')
    d=ImageDraw.Draw(p)
    d.text((36,23),'ФРОНТ: СЕКТОР / СТУДИЯ',font=font(45,True),fill='#f3f5f8')
    d.text((38,83),'Каталог / подлинная отрисовка HTML на Chromium',font=font(23),fill='#afc4d2')
    for i,t in enumerate(('3D / Отделка 1','3D / Отделка 2','NPC / Отделка 1','В руках / фрагмент')):
        d.text((295+i*318,121),t,font=font(20,True),fill='#bad0dd')
    d.text((37,1706),f'Лист {n+1}/6 • 48 позиций • локальный автономный HTML',font=font(20),fill='#8c9fae')
    return p
def wait(page):
    page.wait_for_function('!!(window.frontgridStudio && window.frontgridStudio.ready && window.frontgridStudio.snapshot)')
    page.evaluate('async()=>{await new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)));await window.frontgridStudio.ready;}')
def snap(page):
    wait(page);return page.evaluate('window.frontgridStudio.snapshot()')
def proof(page,id,kind,skin=0,yaw=22,pitch=13,width=440,height=250,quality=4):
    view,mode=kind
    raw=page.evaluate('''async ({id,skin,view,material,yaw,pitch,quality,width,height})=>{
      const c=await window.frontgridStudio.proof({id,skin,view,material,yaw,pitch,quality,width,height,zoom:1});
      if(!(c instanceof HTMLCanvasElement))throw new Error('proof did not return HTMLCanvasElement');
      return c.toDataURL('image/png');
    }''',dict(id=id,skin=skin,view=view,material=mode,yaw=yaw,pitch=pitch,quality=quality,width=width,height=height))
    return decode(raw)
def record_fail(fail,cond,msg):
    if not cond: fail.append(msg);print('FAIL',msg,flush=True)
def browser_ui(page,catalog,fail,metrics,out):
    def action(name,fn,predicate):
        try:
            fn(); ss=snap(page)
            record_fail(fail,predicate(ss),name+': '+str(ss))
            metrics[name]=ss
        except Exception as e: record_fail(fail,False,name+': '+str(e))
    initial=snap(page);metrics['initial']=initial
    ids=page.locator('#model option').evaluate_all('(x)=>x.map(o=>o.value)')
    record_fail(fail,set(x['id'] for x in catalog).issubset(set(ids)),f'catalog selector has {len(ids)} ids')
    model=catalog[1]['id']
    action('model',lambda:page.select_option('#model',model),lambda s:s['id']==model)
    action('skin',lambda:page.select_option('#skin','1'),lambda s:int(s['skin'])==1)
    action('orbit',lambda:page.select_option('#view','orbit'),lambda s:s['view']=='orbit')
    action('npc',lambda:page.select_option('#material','npc'),lambda s:s['material']=='npc')
    action('quality',lambda:page.select_option('#quality','0'),lambda s:int(s['quality'])==0)
    action('quality4',lambda:page.select_option('#quality','4'),lambda s:int(s['quality'])==4)
    action('compare',lambda:page.click('#compare'),lambda s:s['compare'] and page.locator('#compare').get_attribute('aria-pressed')=='true')
    action('compare off',lambda:page.click('#compare'),lambda s:not s['compare'])
    before=snap(page)
    action('rotate',lambda:page.click('#rotateLeft'),lambda s:s['yaw']!=before['yaw'])
    before=snap(page)
    action('zoom in',lambda:page.click('#zoomIn'),lambda s:s['zoom']>before['zoom'])
    before=snap(page)
    action('zoom out',lambda:page.click('#zoomOut'),lambda s:s['zoom']<before['zoom'])
    before=snap(page)
    def drag():
        box=page.locator('#stage').bounding_box(); x,y=box['x']+box['width']/2,box['y']+box['height']/2
        page.mouse.move(x,y);page.mouse.down();page.mouse.move(x+55,y-24,steps=6);page.mouse.up()
    action('drag',drag,lambda s:(s['yaw'],s['pitch'])!=(before['yaw'],before['pitch']))
    before_pixels=page.locator('#stage').evaluate('(c)=>c.toDataURL()')
    action('projection',lambda:page.click('#projection'),lambda s:page.locator('#stage').evaluate('(c)=>c.toDataURL()')!=before_pixels)
    action('reset',lambda:page.click('#reset'),lambda s:abs(s['zoom']-1)<.01)
    for v in ('card','hip','ads','orbit'):
        action(v,lambda v=v:page.select_option('#view',v),lambda s,v=v:s['view']==v)
    for m in ('paint','mask','wire','npc','paint'):
        action(m,lambda m=m:page.select_option('#material',m),lambda s,m=m:s['material']==m)
    try:
        with page.expect_download(timeout=12000) as dl:page.click('#shot')
        download=dl.value; dest=out/'QA-downloaded.png';download.save_as(dest)
        im=Image.open(dest);im.load()
        record_fail(fail,im.format=='PNG' and min(im.size)>100 and np.asarray(im).std()>5,'download is not valid image')
        metrics['png']={'name':download.suggested_filename,'size':im.size,'bytes':dest.stat().st_size}
    except Exception as e:record_fail(fail,False,'download: '+str(e))
    page.screenshot(path=str(out/'QA-desktop.png'))
def mobile_ui(browser, html, fail, metrics, out):
    # Responsive/touch-emulated Chromium viewport, not a physical Android test.
    p=browser.new_page(viewport={'width':360,'height':800},device_scale_factor=1,is_mobile=True,has_touch=True,accept_downloads=True)
    p.set_default_timeout(12000)
    p.route('http://**/*',lambda route:route.abort())
    p.route('https://**/*',lambda route:route.abort())
    errs=[];p.on('pageerror',lambda e:errs.append(str(e)))
    try:
        p.goto(html.resolve().as_uri(),wait_until='load',timeout=120000);wait(p)
        layout=p.evaluate("() => ({viewport: innerWidth,doc:document.documentElement.scrollWidth,stage:document.querySelector('#stage').getBoundingClientRect().toJSON()})")
        record_fail(fail,layout['viewport']==360 and layout['doc']<=360 and layout['stage']['width']<=360,'mobile horizontal overflow: '+str(layout))
        p.select_option('#model','vortex-m');wait(p)
        p.select_option('#skin','1');wait(p)
        p.tap('#compare');s=snap(p)
        record_fail(fail,s['compare'] and p.locator('#compare').get_attribute('aria-pressed')=='true','mobile A/B not toggled')
        p.screenshot(path=str(out/'QA-mobile-360.png'),full_page=True)
        p.locator('#stage').screenshot(path=str(out/'QA-mobile-ab-360.png'))
        with p.expect_download(timeout=12000) as dl:p.tap('#shot')
        d=dl.value;dest=out/'QA-mobile-downloaded.png';d.save_as(dest)
        im=Image.open(dest);im.load()
        record_fail(fail,im.format=='PNG' and min(im.size)>100 and np.asarray(im).std()>5,'mobile PNG not valid')
        metrics['mobile']={'layout':layout,'snapshot':s,'png':{'name':d.suggested_filename,'size':im.size,'bytes':dest.stat().st_size},'errors':errs}
        record_fail(fail,not errs,'mobile runtime errors: '+str(errs))
    except Exception as e:record_fail(fail,False,'mobile QA: '+str(e))
    finally:p.close()
def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--html',type=Path,default=ROOT/'build/Frontgrid-Studio.html')
    parser.add_argument('--out',type=Path,default=ROOT/'build/studio-qa')
    parser.add_argument('--chromium',help='Path to clean Chromium (or set CHROMIUM)')
    parser.add_argument('--ui-only',action='store_true')
    args=parser.parse_args();out=args.out.resolve();out.mkdir(parents=True,exist_ok=True)
    if not args.html.is_file():parser.error('HTML not found: '+str(args.html))
    fail=[];metrics={'models':[],'html_sha256':hashlib.sha256(args.html.read_bytes()).hexdigest()};pages=[]
    with sync_playwright() as pw:
        exe=args.chromium or os.environ.get('CHROMIUM')
        if not exe:
            exe=next((x for x in (pw.chromium.executable_path,shutil.which('chromium'),shutil.which('chromium-browser'),shutil.which('google-chrome')) if x and Path(x).is_file()),None)
        launch={'headless':True,'args':['--no-sandbox','--disable-dev-shm-usage','--allow-file-access-from-files']}
        if exe:launch['executable_path']=exe
        browser=pw.chromium.launch(**launch);metrics['chromium_version']=browser.version
        page=browser.new_page(viewport={'width':1366,'height':900},accept_downloads=True)
        page.set_default_timeout(12000)
        errors=[];external=[]
        page.on('pageerror',lambda e:errors.append(str(e)))
        page.on('request',lambda r:external.append(r.url) if r.url.startswith(('http://','https://')) else None)
        page.route('http://**/*',lambda route:route.abort())
        page.route('https://**/*',lambda route:route.abort())
        page.goto(args.html.resolve().as_uri(),wait_until='load',timeout=120000);wait(page)
        catalog=page.locator('#catalog').evaluate('''el=>JSON.parse(el.textContent).items.map(({id,name,group,skins})=>({id,name,group,skins:skins.map(({name})=>({name}))}))''')
        assert len(catalog)==48 and len(set(x['id'] for x in catalog))==48
        browser_ui(page,catalog,fail,metrics,out)
        mobile_ui(browser,args.html,fail,metrics,out)
        if not args.ui_only:
            for i,item in enumerate(catalog):
                ident=item['id']; imgs={}
                for name,kind,skin,yaw,pitch in (
                    ('paintA',('orbit','paint'),0,22,13),('paintB',('orbit','paint'),1,22,13),
                    ('npcA',('orbit','npc'),0,22,13),('npcB',('orbit','npc'),1,22,13),
                    ('hipA',('hip','paint'),0,22,13),('cardA',('card','paint'),0,0,0),
                    ('mask0',('orbit','mask'),0,0,0),('mask1',('orbit','mask'),0,70,25),
                    ('mask2',('orbit','mask'),0,150,-30),('mask3',('orbit','mask'),0,-90,65)):
                    imgs[name]=proof(page,ident,kind,skin,yaw,pitch)
                pd,pm=delta(imgs['paintA'],imgs['paintB']);nd,nm=delta(imgs['npcA'],imgs['npcB'])
                ad=shape_delta(imgs['mask0'],imgs['mask1']);rend=delta(imgs['paintA'],imgs['npcA'])
                frames={name:check_frame(imgs[name]) for name in ('paintA','paintB','npcA','npcB','mask0','mask1','mask2','mask3')}
                row={'id':ident,'paint_changed_fraction':pd,'paint_mean_channel_delta':pm,'npc_changed_fraction':nd,'npc_mean_channel_delta':nm,'angle_shape_delta':ad,'paint_npc_delta':rend,'inside_frame':frames,'bounds':{name:crop(im) for name,im in imgs.items()}}
                metrics['models'].append(row)
                record_fail(fail,pd>.025 and nd>.025,ident+' skin colors too similar '+str((pd,nd)))
                record_fail(fail,ad>.025,ident+' orbit shapes too similar '+str(ad))
                record_fail(fail,rend[0]>.025,ident+' paint/npc modes too similar '+str(rend))
                record_fail(fail,all(frames.values()),ident+' blank or border-touching frame '+str(frames))
                if i%8==0: pages.append(sheet(i//8))
                atlas_row(pages[-1],item,imgs,i%8,i)
                if i%8==7:
                    nm=f'QA-atlas-{i//8+1:02}.png';pages[-1].convert('RGB').save(out/nm,optimize=True)
                print(f'{i+1:02}/48 {ident}: paint delta {pd:.2f} NPC {nd:.2f} angle {ad:.2f}',flush=True)
        errors+=external;record_fail(fail,not errors,'page errors or external requests: '+str(errors))
        metrics['page_errors_or_network']=errors
        browser.close()
    if pages:
        rgb=[p.convert('RGB') for p in pages]
        rgb[0].save(out/'Frontgrid-Studio-Atlas.pdf',save_all=True,append_images=rgb[1:],resolution=150,quality=90)
    metrics['failures']=fail
    (out/'QA-browser-metrics.json').write_text(json.dumps(metrics,ensure_ascii=False,indent=2))
    print(f'QA COMPLETE: {len(metrics["models"])} model rows; {len(fail)} failures',flush=True)
    return bool(fail)
if __name__=='__main__':sys.exit(main())
