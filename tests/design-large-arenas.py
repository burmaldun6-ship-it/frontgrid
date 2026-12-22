"""Authoring tool for this game's two original terrain masks. No external input or assets.
Run with no args to print ready-to-embed Java rows. --verify checks the production rows unchanged.
The source is also checked with the native grid, route and simulation tests.
"""
from collections import deque
from pathlib import Path
import argparse, math, re, sys

class Draft:
    def __init__(self,w,h):
        self.w,self.h=w,h
        self.tiles=[["#"]*w for _ in range(h)]
    def fill(self,v,poly):
        for z in range(1,self.h-1):
            for x in range(1,self.w-1):
                inside=False
                for (ax,az),(bx,bz) in zip(poly,poly[1:]+poly[:1]):
                    if (az>z+.5)!=(bz>z+.5) and x+.5<(bx-ax)*(z+.5-az)/(bz-az)+ax:
                        inside=not inside
                if inside:self.tiles[z][x]=v
    def guards(self,groups):
        for line in groups:
            for x,z in line:
                if self.tiles[z][x]==".":self.tiles[z][x]="o"
    def mark(self,ch,spots):
        for x,z in spots:
            if self.tiles[z][x]!=".":raise ValueError((ch,x,z,self.tiles[z][x]))
            self.tiles[z][x]=ch
    def paths(self,start,excluded=()):
        gone=set(excluded);d={start:0};q=deque([start])
        while q:
            x,z=q.popleft()
            for a,b in [(x+1,z),(x-1,z),(x,z+1),(x,z-1)]:
                if 0<=a<self.w and 0<=b<self.h and self.tiles[b][a] not in "#o" and (a,b) not in gone and (a,b) not in d:
                    d[a,b]=d[x,z]+1;q.append((a,b))
        return d
    def startable(self,pt,yaw):
        x,z=pt;rad=math.radians(yaw)
        return all(self.tiles[int(z+.5+n*math.cos(rad))][int(x+.5+n*math.sin(rad))] not in "#o" for n in range(1,6))
    def rows(self):return ["".join(r) for r in self.tiles]
    def data(self,name,yaw,C,A,B,R,P,Z):
        all_=A+B+R+[C]+P+[(x,y) for x,y,_ in Z]
        for x,y in all_:
            if self.tiles[y][x]!=".":raise ValueError((name,"pin or spawn blocked",x,y))
        if not all(self.startable(p,yaw) for p in A):raise ValueError((name,"opening view blocked",yaw,A))
        self.mark("A",A);self.mark("B",B);self.mark("C",[C])
        d=self.paths(C); floor=sum(v not in "#o" for row in self.tiles for v in row)
        assert len(d)==floor,(name,"disconnected",floor,len(d),[(x,z) for z,row in enumerate(self.tiles) for x,v in enumerate(row) if v not in "#o" and (x,z) not in d])
        assert len(set(A+B+R))==17
        for offset in (0,3):
            assert d[P[offset+1]]<max(d[P[offset]],d[P[offset+2]])
            assert math.dist(P[offset],P[offset+2])>10
        cut=[(x,z) for z in range(self.h) for x in range(self.w) if math.dist((x,z),C)<7]
        across=self.paths(A[0],cut)
        assert all(p in across for p in B+R),"A/B separated if middle is impassable"
        print(f"{name}: {self.w}x{self.h}, {floor} ground tiles; steps to objective | red {[d[p] for p in A]} and blue {[d[p] for p in B+R]}, all connected even with center cut away.",
              file=sys.stderr)
        return name,yaw,P,R,Z,self.rows()

def garden():
    m=Draft(72,54)
    # Stepped garden boundary, five carved land masses. Northern and southern rings
    # are joined again behind each spawn and across the center.
    m.fill(".",[(1,19),(5,13),(13,8),(20,5),(30,2),(39,2),(46,5),(54,5),(64,8),(70,16),(71,22),(71,34),(68,41),(62,46),(55,49),(46,52),(30,53),(21,50),(12,49),(6,44),(2,37),(1,29)])
    for p in (
      [(10,14),(15,12),(19,9),(28,8),(32,10),(34,14),(32,18),(27,20),(22,18),(18,20),(17,22),(12,21),(11,18)],
      [(12,35),(18,33),(21,34),(26,33),(29,36),(32,39),(31,44),(27,46),(19,46),(16,44),(12,43),(10,39)],
      [(39,10),(44,9),(48,11),(54,10),(60,14),(63,18),(60,21),(56,21),(53,18),(48,18),(45,19),(41,17),(39,15)],
      [(40,35),(45,33),(51,33),(55,37),(60,40),(60,44),(54,46),(48,46),(44,44),(42,41),(38,41),(38,38)],
      [(19,23),(24,23),(26,25),(25,28),(22,30),(18,29),(16,27)],
      [(32,21),(35,19),(39,20),(42,23),(39,24),(36,23),(33,24),(31,23)],
      [(31,32),(34,30),(36,31),(40,30),(42,31),(42,33),(37,35),(34,35)],
      [(49,24),(54,23),(59,24),(61,28),(56,29),(52,28),(49,29),(47,26)],
      [(58,32),(62,31),(64,32),(65,36),(62,37),(58,35)]
    ):m.fill("#",p)
    m.guards([
      [(9,20),(9,21)],[(12,25),(12,26)],[(16,31),(17,31),(18,31)],[(6,37),(7,37)],[(16,11),(17,10)],
      [(25,6),(26,6),(27,6)],[(36,8),(36,9)],[(44,7),(45,7),(46,7)],[(58,11),(59,11)],
      [(55,22),(56,22)],[(63,25),(63,26)],[(56,32),(57,32)],[(65,39),(66,38)],[(50,49),(51,49)],
      [(36,44),(36,45)],[(35,48),(36,48),(37,48)],[(26,50),(27,50)],[(17,47),(18,47)],
      [(28,25),(29,26)],[(29,31),(30,31)],[(44,25),(44,26)],[(46,30),(47,30)],[(34,16),(35,16)]
    ])
    A=[(x,z) for z in (24,27,30) for x in (5,7)]
    B=[(x,z) for z in (24,27,30) for x in (65,67)]
    reserve=[(64,22),(67,22),(69,26),(69,29),(67,33)]
    pins=[(18,7),(28,27),(23,48),(52,47),(45,28),(54,8)]
    zones=[(6,27,"Западный вестибюль"),(18,7,"Световой обход"),(36,6,"Тихая оранжерея"),
      (53,7,"Северная терраса"),(26,21,"Галерея папоротников"),(36,27,"Двор фонарей"),
      (46,28,"Зеркальный проход"),(66,27,"Восточный вестибюль"),(21,48,"Поливная дуга"),
      (35,47,"Южный павильон"),(51,47,"Узорная аллея")]
    return m.data("Тепличная дуга",88,(36,27),A,B,reserve,pins,zones)

def rail():
    m=Draft(76,56)
    # Rotated stations, stepped street backs and intersecting platform lanes. Unlike
    # the garden's two ring loops, diagonal sectors reconnect through offset gates.
    m.fill(".",[(1,25),(8,19),(13,14),(19,12),(23,7),(31,4),(40,5),(46,7),(51,4),(62,2),(70,3),(74,8),(75,17),(73,24),(70,28),(74,35),(74,43),(70,46),(62,51),(51,53),(40,55),(33,55),(25,52),(18,54),(7,53),(3,50),(1,44)])
    for p in (
      [(8,22),(14,17),(19,15),(25,14),(29,16),(33,19),(32,22),(25,24),(22,26),(20,28),(14,29),(8,27)],
      [(24,8),(30,7),(40,8),(40,12),(36,15),(33,15),(30,12),(25,12)],
      [(44,9),(49,9),(51,11),(58,10),(62,12),(61,15),(57,17),(52,16),(47,15),(45,16),(43,13)],
      [(16,35),(20,32),(24,28),(31,24),(36,24),(39,21),(44,21),(46,20),(49,21),(42,25),(39,26),(36,29),(30,31),(25,35),(23,39),(20,39)],
      [(14,48),(18,48),(22,46),(29,42),(33,43),(37,45),(36,50),(31,51),(26,49),(19,52),(14,51)],
      [(39,38),(46,34),(51,32),(55,33),(57,37),(56,41),(52,43),(47,44),(45,46),(41,44),(39,41)],
      [(59,17),(64,15),(70,17),(70,19),(68,22),(64,23),(62,21),(58,20)],
      [(62,28),(66,25),(68,26),(68,30),(72,31),(72,36),(68,39),(64,38),(60,36),(60,31)],
      [(55,47),(60,45),(64,44),(67,45),(65,48),(62,49),(56,50),(51,50),(51,48)]
    ):m.fill("#",p)
    # The north gallery opens into a second three-cell-wide pass, staggered rather
    # than a single corridor running along the board edge.
    m.fill(".",[(53,9),(56,9),(56,12),(57,13),(57,17),(54,17),(54,14),(53,13)])
    m.guards([
      [(10,32),(10,33)],[(11,39),(12,39)],[(17,42),(18,41)],[(21,44),(22,43)],
      [(32,38),(33,37)],[(31,41),(32,41)],[(38,19),(39,19)],[(43,17),(44,18)],
      [(48,9),(47,9)],[(54,7),(55,7)],[(59,24),(60,23)],[(68,13),(69,13)],
      [(65,23),(65,24)],[(57,28),(57,29)],[(46,30),(47,30)],[(43,34),(42,35)],
      [(35,47),(35,48)],[(46,49),(47,49)],[(59,43),(60,42)],[(67,42),(68,41)],
      [(36,53),(37,53)],[(54,38),(55,38)],[(34,17),(35,17)],[(6,29),(6,30)]
    ])
    A=[(x,z) for z in (42,45,48) for x in (6,8)]
    B=[(x,z) for z in (7,9,11) for x in (66,69)]
    reserve=[(64,6),(68,6),(71,8),(71,11),(72,14)]
    pins=[(14,32),(29,36),(24,51),(65,41),(54,24),(52,7)]
    zones=[(7,44,"Западный перрон"),(16,31,"Кирпичное депо"),(29,36,"Белая насыпь"),
      (24,50,"Нижняя слобода"),(41,30,"Узел развилки"),(51,25,"Подход к галерее"),
      (52,7,"Снежная площадь"),(64,13,"Восточный вокзал"),(65,41,"Двор мастерских"),
      (45,49,"Глухой проезд"),(35,19,"Поперечная улица")]
    return m.data("Белая ветка",108,(41,30),A,B,reserve,pins,zones)

if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("--verify",type=Path);args=p.parse_args()
    D=[garden(),rail()]
    if args.verify:
        s=args.verify.read_text()
        for name,_,_,_,_,rows in D:
            section=s.split('new MapData("'+name+'"',1)[1]
            found=re.findall(r'"([#o.ABC]+)"',section)[:len(rows)]
            assert rows==found,(name,"production mask is different")
        print("PASS: hand-authored polygon masks match production tile for tile.")
    else:
        for name,yaw,pins,spare,zones,rows in D:
            print(name,yaw,pins,spare,zones)
            print(",\n".join('                "'+r+'"' for r in rows))

