from pathlib import Path
from PIL import Image
import sys
for p in sorted(Path(sys.argv[1]).glob('0[3-7]*.png')):
 im=Image.open(p).convert('RGB');w,h=im.size;x,y=w//2,h//2
 def axis(vertical,sgn):
  def value(d,k):
   return im.getpixel((x+k,y+d*sgn) if vertical else (x+d*sgn,y+k))
  scores=[]
  for d in range(2,89):
    lines=[value(d,j) for j in (-1,0)]; bg=[value(d,j) for j in (-5,5)]
    peak=max(map(sum,lines)); floor=max(map(sum,bg)); scores.append((d,peak-floor))
  streaks=[]
  for d,c in scores:
   if c<75: continue
   if streaks and d==streaks[-1][-1][0]+1:streaks[-1].append((d,c))
   else:streaks.append([(d,c)])
  return [a[0][0] for a in streaks if 3<=len(a)<=15]
 l,r=axis(False,-1),axis(False,1);u,d=axis(True,-1),axis(True,1)
 print(p.name,'H',[(a,b) for a in l for b in r if abs(a-b)<=2],'V',[(a,b) for a in u for b in d if abs(a-b)<=2])
