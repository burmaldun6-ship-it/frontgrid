#!/usr/bin/env python3
"""Compare paired results of the fictional Frontgrid arena fixture, never live player telemetry."""
import argparse
import csv
from collections import Counter
from pathlib import Path
import statistics

p=argparse.ArgumentParser(description=__doc__)
p.add_argument('old',type=Path)
p.add_argument('new',type=Path)
p.add_argument('--release',action='store_true',help='require complete release matrix and actual Hard pressure')
args=p.parse_args()

def read(path):
    with path.open(newline='') as f:
        rows={}
        for r in csv.DictReader(f):
            key=(int(r['map']),int(r['bots']),int(r['difficulty']),int(r['seed']),r['route'])
            if key in rows: raise AssertionError(f'Duplicate sample {key}')
            r.pop('revision')
            if not (0<=int(r['player_hp'])<=100 and int(r['amber_hits_to_player'])<=int(r['amber_shots_to_player'])):
                raise AssertionError(f'Invalid telemetry at {key}')
            rows[key]=r
        return rows

old,new=read(args.old),read(args.new)
assert old.keys()==new.keys() and old, 'Match the same arena, roster, difficulty, seed and route'
if args.release:
    assert len(old)==432
    assert {k[0] for k in old}=={0,1,2} and {k[1] for k in old}=={1,7,11} and {k[2] for k in old}=={0,1,2}

def stats(rows):
    n=len(rows)
    if not n:return None
    def series(k): return [int(r[k]) for r in rows]
    hits=sum(series('amber_hits_to_player'))
    view=sum(float(r['open_view_sec']) for r in rows)
    return (n,hits,view,60*hits/max(1e-8,view),sum(x==0 for x in series('player_hp')),
            sum(x==0 for x in series('winner')),sum(x>=5 for x in series('player_kills')),
            statistics.mean(float(r['end_s']) for r in rows))

def paired(label,keys):
    keys=list(keys)
    if not keys:return
    a,b=stats([old[k] for k in keys]),stats([new[k] for k in keys])
    delta=Counter((y>x)-(x>y) for x,y in (
        (int(old[k]['amber_hits_to_player']),int(new[k]['amber_hits_to_player'])) for k in keys))
    print(f'{label}: n={a[0]} per version; NPC hits on player {a[1]}→{b[1]}; '
          f'open NPC contact {a[2]:.1f}→{b[2]:.1f} game s; normalized hits {a[3]:.1f}→{b[3]:.1f} per 60 NPC-contact s.')
    print(f'  Player eliminations {a[4]}→{b[4]}; player team round wins {a[5]}→{b[5]}; '
          f'player scores of 5+ eliminations {a[6]}→{b[6]}; round mean {a[7]:.2f}→{b[7]:.2f} game s; '
          f'paired hits more/equal/fewer {delta[1]}/{delta[0]}/{delta[-1]}.')
    return a,b

for difficulty,label in enumerate(('Easy','Normal')):
    keys=[k for k in old if k[2]==difficulty]
    if keys:
        exact=sum(old[k]==new[k] for k in keys)
        print(f'{label}: {exact}/{len(keys)} paired full telemetry rows identical (excluding revision name).')
        if args.release:assert exact==len(keys),'Easy/normal should not change'
hard=[k for k in old if k[2]==2]
if hard:
    a,b=paired('Hard, all',hard)
    if args.release:assert b[1]>a[1]*1.20 and b[3]>a[3]*1.30,'Hard pressure should improve in actual contacts'
    for bots in sorted({k[1] for k in hard}):
        paired(f'Hard, {bots} NPCs',(k for k in hard if k[1]==bots))
    for index,name in enumerate(('Медный разлом','Док отлива','Меридиан')):
        paired(f'Hard, {name}',(k for k in hard if k[0]==index))
if hard and all("npc_same_target_same_tick" in old[k] and "amber_hits_to_player_in_common_range" in new[k] for k in hard):
    def total(rows,column):return sum(int(rows[k][column]) for k in hard)
    fields=("amber_hits_to_player_in_common_range","npc_same_target_same_tick","early_spawn_attempts")
    vals=[(total(old,key),total(new,key)) for key in fields]
    print(f"Hard hits within the shared distance window: {vals[0][0]}→{vals[0][1]}.")
    print(f"Hard same-tick duplicate attempts at the same target: {vals[1][0]}→{vals[1][1]}.")
    print(f"Hard attempts in the initial spawn window, natural maps: {vals[2][0]}→{vals[2][1]}.")
    if args.release:
        assert vals[0][1]>vals[0][0]*1.18
        assert vals[1][1]==0 and vals[2][1]==0
print('These are paired engine fixtures, not a guarantee about a real player, win rate, or phone gameplay.')
