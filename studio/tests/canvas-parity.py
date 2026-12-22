#!/usr/bin/env python3
"""Compare finished HTML to independently decoded PNGs from the Java game drawing calls."""
import argparse, base64, json, os
from pathlib import Path
from playwright.sync_api import sync_playwright
def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("html",type=Path);p.add_argument("java_export",type=Path)
    p.add_argument("--chromium",default=os.getenv("CHROMIUM"));p.add_argument("--json",type=Path)
    a=p.parse_args();catalog=json.loads((a.java_export/"catalog.json").read_text())["items"];results=[]
    with sync_playwright() as pw:
        b=pw.chromium.launch(headless=True,executable_path=a.chromium,args=["--disable-dev-shm-usage"])
        page=b.new_page();page.route("http://**/*",lambda r:r.abort());page.route("https://**/*",lambda r:r.abort());page.goto(a.html.resolve().as_uri());page.wait_for_function("!!window.frontgridStudio")
        for it in catalog:
            for skin in (0,1):
                for detail,q in (("l",0),("h",4)):
                    for view in ("card","hip","ads"):
                        src=a.java_export/it["id"]/f"{view}{detail}{skin}.png"
                        r=page.evaluate("""async o=>{
                            const im=new Image();im.src='data:image/png;base64,'+o.png;await im.decode();
                            const c=await window.frontgridStudio.proof({id:o.id,skin:o.skin,view:o.view,quality:o.q,width:im.width,height:im.height});
                            const ref=document.createElement('canvas');ref.width=im.width;ref.height=im.height;
                            const a=ref.getContext('2d',{willReadFrequently:true});a.drawImage(im,0,0);
                            const expected=a.getImageData(0,0,im.width,im.height).data,actual=c.getContext('2d').getImageData(0,0,im.width,im.height).data;
                            let changed=0,amax=0,pmax=0,opaque=0,omax=0,edgesOverOne=0;
                            for(let i=0;i<actual.length;i+=4){const aa=actual[i+3],ea=expected[i+3];amax=Math.max(amax,Math.abs(aa-ea));
                              if(!ea&&!aa)continue;opaque++;let d=0;for(let j=0;j<3;j++)d=Math.max(d,Math.abs(actual[i+j]*aa-expected[i+j]*ea)/255);
                              pmax=Math.max(pmax,d);if(aa===255&&ea===255)omax=Math.max(omax,d);
                              if(d>1.01)edgesOverOne++;
                              // Chrome decodes PNG/WebP and copies their premultiplied borders through different paths.
                              // Demand exact alpha and solid colour. At partly covered pixels allow <=2/255 of premultiplied RGB.
                              if(aa!==ea || (ea===255?d>0:d>2.000001))changed++;}
                            return {pixels:opaque,changed,amax,pmax,omax,edgesOverOne};}""",
                            dict(id=it["id"],skin=skin,view=view,q=q,png=base64.b64encode(src.read_bytes()).decode()))
                        results.append(dict(id=it["id"],skin=skin,detail=detail,view=view,**r))
        b.close()
    if a.json:a.json.write_text(json.dumps(results))
    bad=[i for i in results if i["changed"]];print(len(results),"layers; max alpha delta",max(i["amax"] for i in results),"; worst premultiplied channel delta",round(max(i["pmax"] for i in results),3),"; max opaque RGB delta",max(i["omax"] for i in results),"; failures",len(bad))
    if bad:print(bad[:4]);raise SystemExit(1)
if __name__=="__main__":main()
