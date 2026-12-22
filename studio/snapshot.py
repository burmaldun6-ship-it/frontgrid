#!/usr/bin/env python3
"""Photograph an exact studio view from a built local HTML in a clean Chromium."""
import argparse, base64, os
from pathlib import Path
from playwright.sync_api import sync_playwright

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("html",type=Path);p.add_argument("model",help="stable ID from the catalogue, e.g. m24 or loom")
    p.add_argument("output",type=Path);p.add_argument("--skin",type=int,choices=(0,1),default=0)
    p.add_argument("--view",choices=("orbit","card","hip","ads"),default="orbit")
    p.add_argument("--material",choices=("paint","npc","mask","wire"),default="paint")
    p.add_argument("--quality",type=int,choices=range(5),default=4);p.add_argument("--yaw",type=float,default=-22);p.add_argument("--pitch",type=float,default=14)
    p.add_argument("--width",type=int,default=900);p.add_argument("--height",type=int,default=480)
    p.add_argument("--chromium",default=os.getenv("CHROMIUM"),help="optional local Chromium binary; default is Playwright's installation")
    a=p.parse_args()
    with sync_playwright() as pw:
        browser=pw.chromium.launch(headless=True,executable_path=a.chromium,args=["--disable-dev-shm-usage"])
        page=browser.new_page();page.route("http://**/*",lambda route:route.abort());page.route("https://**/*",lambda route:route.abort())
        page.goto(a.html.resolve().as_uri());page.wait_for_function("!!window.frontgridStudio")
        raw=page.evaluate("""async opt=>{await window.frontgridStudio.ready;return (await window.frontgridStudio.proof(opt)).toDataURL("image/png");}""",
            dict(id=a.model,skin=a.skin,view=a.view,material=a.material,quality=a.quality,yaw=a.yaw,pitch=a.pitch,width=a.width,height=a.height))
        browser.close()
    a.output.parent.mkdir(parents=True,exist_ok=True);a.output.write_bytes(base64.b64decode(raw.split(",",1)[1]));print(a.output)
if __name__=="__main__":main()
