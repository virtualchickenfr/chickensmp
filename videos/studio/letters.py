from film import *
F={'-':['...','...','...','###','...','...','...'],'3':['####.','....#','....#','.###.','....#','....#','####.'],'0':['.###.','#...#','#...#','#...#','#...#','#...#','.###.'],'%':['##..#','##..#','...#.','..#..','.#...','#..##','#..##']}
def letters(x0,y0,z0,depth=3,txt='-30%'):
    """candy cane letters facing +z (south); returns width"""
    x=x0; out=[]
    for ch in txt:
        g=F[ch]; w=len(g[0])
        for r,row in enumerate(g):
            for c,q in enumerate(row):
                if q=='#':
                    y=y0+6-r
                    for d in range(depth): out.append(f'execute in minecraft:overworld run setblock {x+c} {y} {z0-d} {"shroomlight" if d<2 else "snow_block"}')
                    if r==0 or g[r-1][c]!='#':
                        for d in range(depth): out.append(f'execute in minecraft:overworld run setblock {x+c} {y+1} {z0-d} snow[layers={1+(c+d)%3}]')
        x+=w+1
    cmd(*out); return x-1-x0
