#!/usr/bin/env python3
"""Input + capture only: open an ACTIVE match, select Minimum first, then run this on the QA Android.
No install, app reset, debug hooks or synthetic simulation. Footage still needs frame inspection.
"""
import argparse, os, re, struct, subprocess as sp, time
from pathlib import Path
import shutil
from concurrent.futures import ThreadPoolExecutor

def pair(value):
    try:
        x,y=map(int,value.split(','))
        return (x,y)
    except ValueError:
        raise argparse.ArgumentTypeError('expected physical x,y')

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--serial',default=os.getenv('ANDROID_SERIAL'),required=not os.getenv('ANDROID_SERIAL'))
    p.add_argument('--adb',default='adb')
    p.add_argument('--out',type=Path,required=True)
    p.add_argument('--pulse',type=pair,help='optional physical x,y of the visible Pulse button')
    p.add_argument('--mist',type=pair,help='optional physical x,y of the visible Mist button')
    p.add_argument('--module',type=pair,help='optional physical x,y of the visible quiet-module button')
    p.add_argument('--only',choices=('pulse','mist','both','module'),default='both')
    p.add_argument('--module-once',action='store_true',help='capture just one quiet-module tap; --only module otherwise taps twice')
    p.add_argument('--hold-ms',type=int,default=760)
    p.add_argument('--gap',type=float,default=3.0,help='recording seconds between consecutive throws')
    p.add_argument('--length',type=int,default=10)
    p.add_argument('--emulator-frames',action='store_true',help='sample host emulator framebuffer PNGs instead of requiring guest video encoding')
    p.add_argument('--frame-rate',type=float,default=5,help='target host screenshots/sec in --emulator-frames mode')
    p.add_argument('--rotate-portrait',choices=('ccw','cw'),help='rotate portrait PNGs from this capture route into the verified landscape input orientation (requires Pillow)')
    p.add_argument('--input-size',help='optional physical touch viewport WxH if it differs from the oriented framebuffer')
    p.add_argument('--screenrecord-size',help='optional Android-supported landscape size such as 960x432')
    args=p.parse_args()
    if args.length<4 or args.length>120 or not 1<=args.hold_ms<=5000 or args.gap<.3:p.error('unsupported duration')
    if not .3<=args.frame_rate<=12:p.error('--frame-rate must be between .3 and 12')
    if args.out.exists() and any(args.out.iterdir()):p.error('choose a fresh output directory')
    args.out.mkdir(parents=True,exist_ok=True)
    def cmd(*a):return [args.adb,'-s',args.serial,*map(str,a)]
    def adb(*a):return sp.check_output(cmd(*a),timeout=40)
    def image_size(path):
        with path.open('rb') as f:header=f.read(24)
        if not header.startswith(b'\x89PNG\r\n\x1a\n'):raise RuntimeError('No valid Android PNG capture')
        w,h=struct.unpack('>II',header[16:24])
        if w<h and args.rotate_portrait:
            from PIL import Image
            with Image.open(path) as im:
                rotated=im.transpose(Image.Transpose.ROTATE_90 if args.rotate_portrait=='ccw' else Image.Transpose.ROTATE_270)
            rotated.save(path)
            w,h=h,w
        return w,h
    def emu_screen(path):
        prior=set(path.parent.glob('Screenshot_*.png'))
        adb('emu','screenrecord','screenshot',path.parent.absolute())
        incoming=set(path.parent.glob('Screenshot_*.png'))-prior
        if len(incoming)!=1:raise RuntimeError('No unique emulator framebuffer screenshot')
        incoming.pop().replace(path)
        return image_size(path)
    def screen(path):
        if args.emulator_frames:return emu_screen(path)
        path.write_bytes(adb('exec-out','screencap','-p'))
        return image_size(path)
    capture_size=screen(args.out/'input-before.png')
    if args.input_size:
        try:w,h=map(int,args.input_size.lower().split('x'))
        except ValueError:p.error('--input-size needs a landscape WxH')
    else:w,h=capture_size
    if w<=h or h<1:
        raise RuntimeError('Expected active fullscreen landscape match. Verify orientation, use --rotate-portrait ccw or cw if appropriate, or give --input-size with measured touch coordinates')
    scale=max(.42,min(w/954,h/502))
    # 0.7.6 fresh/immersive defaults; pass --pulse/--mist/--module for a custom HUD or cutout.
    densities=re.findall(r"density:\s*(\d+)",adb('shell','wm','density').decode(),re.I)
    density=float(densities[-1])/160 if densities else 1.0
    tap_hud=max(48,48*density/scale); cap=max(76,tap_hud+9); edge=7+max(31,tap_hud*.5)
    field_h=h/scale-10
    ux=5+(179 if field_h<460 or 5+10+137+27+max(35,tap_hud*.5)+5>h/scale-5-264 else 50)
    mist=args.mist or (round(ux*scale),round(h-269*scale))
    pulse=args.pulse or (round((ux+max(82,tap_hud+10))*scale),mist[1])
    module=args.module or (round(w-(5+edge+2*cap)*scale),round((5+edge)*scale))
    # Unique file: neither this script nor the user needs to overwrite an existing device movie.
    ref=f'/data/local/tmp/frontgrid-utility-{int(time.time()*1000)}.mp4'
    movie=args.out/'touch-session.mp4'
    if movie.exists():raise RuntimeError('Choose a fresh output directory')
    argv=['shell','screenrecord','--bit-rate','4500000','--time-limit',args.length]
    if args.screenrecord_size:argv+=['--size',args.screenrecord_size]
    proc=None;pool=None;frames=None
    t0=time.monotonic();events=[]
    def capture_frames():
        directory=args.out/'framebuffer'
        directory.mkdir(exist_ok=False)
        log=[];next_tick=t0
        while time.monotonic()-t0<args.length:
            time.sleep(max(0,next_tick-time.monotonic()))
            t=time.monotonic()-t0;name=f'frame-{len(log):04d}.png'
            emu_screen(directory/name)
            log.append(f'{name} {t:.3f}')
            next_tick=max(time.monotonic(),next_tick+1/args.frame_rate)
        (directory/'frame-times.txt').write_text('\n'.join(log)+'\n')
        if len(log)<3:raise RuntimeError('Insufficient emulator framebuffer samples for review')
        return directory
    if args.emulator_frames:
        pool=ThreadPoolExecutor(max_workers=1);frames=pool.submit(capture_frames)
    else:proc=sp.Popen(cmd(*argv,ref),stdout=sp.PIPE,stderr=sp.PIPE)
    def record(label):events.append(f'{time.monotonic()-t0:.3f}s  {label}')
    try:
        time.sleep(.8)
        if proc is not None and proc.poll() is not None:raise RuntimeError('Android screenrecord failed before input: '+proc.communicate()[1].decode(errors='replace'))
        if args.only=='module':
            for n in range(1 if args.module_once else 2):
                if n:time.sleep(args.gap)
                record(f'tap quiet-module button at {module}, tap {n+1}')
                adb('shell','input','tap',*module);record('Module input returned')
        if args.only in ('both','pulse'):
            record(f'tap Pulse at {pulse}');adb('shell','input','tap',*pulse);record('Pulse input returned')
        if args.only=='both':time.sleep(args.gap)
        if args.only in ('both','mist'):
            x,y=mist;end=(x+round(17*scale),y-round(8*scale))
            record(f'Mist press at {mist}, drag to {end}, release after {args.hold_ms} ms')
            adb('shell','input','swipe',x,y,*end,args.hold_ms);record('Mist input returned')
        if args.emulator_frames:
            directory=frames.result(timeout=args.length+45)
        else:
            stdout,stderr=proc.communicate(timeout=args.length+15)
            if proc.returncode:raise RuntimeError('screenrecord: '+(stderr+stdout).decode(errors='replace'))
            adb('pull',ref,movie)
            if movie.stat().st_size<2048 or b'ftyp' not in movie.read_bytes()[:64]:raise RuntimeError('Not a usable MP4')
    finally:
        if proc is not None and proc.poll() is None:proc.terminate()
        if pool:pool.shutdown(wait=True)
    screen(args.out/'input-after.png')
    (args.out/'touch-times.txt').write_text(f'Android {args.serial}, capture {capture_size[0]}x{capture_size[1]}, touch {w}x{h}. Time relative to record request.\n'+'\n'.join(events)+'\n')
    if shutil.which('ffmpeg') and not args.emulator_frames:
        try:
            sp.run(['ffmpeg','-hide_banner','-loglevel','error','-i',str(movie),'-vf','fps=8,scale=256:-2,tile=8x9:padding=2:margin=2','-frames:v','1',str(args.out/'frames.jpg')],check=True)
        except sp.CalledProcessError:
            print('Contact sheet unavailable; the MP4 remains available for review.')
    print('Captured Android touch session (not an automatic visual PASS):',directory if args.emulator_frames else movie)
    print('\n'.join(events))

if __name__=='__main__':main()
