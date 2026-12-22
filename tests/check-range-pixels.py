from pathlib import Path
from PIL import Image,ImageChops
import sys
root=Path(sys.argv[1])
for i in range(5):
    for preset in (0,4):
        counts={}
        for name in ('open','wall','smoke'):
            a,b=(Image.open(root/f'range-{i}-p{preset}-{name}-{what}.png').convert('RGB') for what in ('actor','empty'))
            d=ImageChops.difference(a,b)
            data=d.get_flattened_data() if hasattr(d,'get_flattened_data') else d.getdata()
            counts[name]=sum(max(px)>3 for px in data)
        print(i+1,preset,counts)
        assert counts['open']>=200,(i,preset,counts)
        assert counts['wall']==counts['smoke']==0,(i,preset,counts)
