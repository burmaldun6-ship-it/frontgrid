package com.dotstudio.frontgrid;

/** Slot lookup is common to the menu, persisted settings and the actual match. */
final class ArenaSelection {
    private ArenaSelection(){}
    static int clamp(int index){return Math.max(0,Math.min(MapData.ALL.length-1,index));}
    static MapData at(int index){return MapData.ALL[clamp(index)];}
    static int walkable(MapData map){
        int count=0;
        for(int z=0;z<map.height;z++)for(int x=0;x<map.width;x++)if(!map.solid(x,z))count++;
        return count;
    }
}
