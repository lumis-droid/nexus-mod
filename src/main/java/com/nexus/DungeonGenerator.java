package com.nexus;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DungeonGenerator {
    private static final int FLAG = 2, STEP = 15, DROP = 8;
    private static final int A_LOOT=0, A_GARDE=1, A_BIBLIO=2, A_PRISON=3, A_DETECT=4, A_FONTAINE=5;

    private static class Room {
        int x, y, z, half = 3, height = 4, arch = -1;
        boolean boss, start;
        Room from;
        Room(int x,int y,int z){ this.x=x; this.y=y; this.z=z; }
    }

    private static long cell(int x,int z){ return (((long)x)<<32) ^ (z & 0xffffffffL); }
    private static BlockState wall(RandomSource r){
        int n=r.nextInt(10);
        return n<6?Blocks.STONE_BRICKS.defaultBlockState():n<8?Blocks.CRACKED_STONE_BRICKS.defaultBlockState():Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    }
    private static BlockState mod(String rl, BlockState fb){
        var b = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.tryParse(rl)).orElse(null);
        return b!=null ? b.defaultBlockState() : fb;
    }
    private static void set(ServerLevel sl,int x,int y,int z,BlockState s){ sl.setBlock(new BlockPos(x,y,z), s, FLAG); }

    public static int generate(ServerLevel sl, BlockPos clicked, RandomSource rng){
        int floorY = Math.max(sl.getMinBuildHeight()+6, clicked.getY()-6);
        int sx=clicked.getX(), sz=clicked.getZ();
        List<Room> rooms = new ArrayList<>();
        List<int[]> shafts = new ArrayList<>();
        Direction[] dirs={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
        int floors = 2 + rng.nextInt(2);
        int cx=0, cz=0, total=0;
        for (int fl=0; fl<floors; fl++){
            Set<Long> visited=new HashSet<>(); Direction last=null;
            int rcount = 3 + rng.nextInt(3);
            for (int k=0; k<rcount; k++){
                Room rm = new Room(sx+cx*STEP, floorY, sz+cz*STEP);
                rm.start = (total==0);
                if (k>0) rm.from = rooms.get(rooms.size()-1);
                rooms.add(rm); visited.add(cell(cx,cz)); total++;
                if (k<rcount-1){
                    Direction d=null;
                    for (int t=0;t<12;t++){
                        Direction c=dirs[rng.nextInt(4)];
                        if (last!=null && c==last.getOpposite()) continue;
                        if (visited.contains(cell(cx+c.getStepX(), cz+c.getStepZ()))) continue;
                        d=c; break;
                    }
                    if (d==null) break;
                    cx+=d.getStepX(); cz+=d.getStepZ(); last=d;
                }
            }
            if (fl<floors-1){
                Room connector = rooms.get(rooms.size()-1);
                int ny = floorY - DROP;
                shafts.add(new int[]{connector.x, connector.z, ny+1, floorY+1});
                floorY = ny;
            }
        }
        Room boss = rooms.get(rooms.size()-1); boss.boss=true; boss.half=5; boss.height=6;
        int[] arche={A_LOOT,A_GARDE,A_BIBLIO,A_PRISON,A_DETECT,A_FONTAINE};
        for (Room rm: rooms) if (!rm.start && !rm.boss) rm.arch = arche[rng.nextInt(arche.length)];

        Set<Long> air=new HashSet<>();
        for (Room rm: rooms) roomAir(air, rm);
        for (Room rm: rooms) if (rm.from!=null) corridorAir(air, rm.from, rm);
        for (int[] s: shafts) for (int y=s[2]; y<=s[3]; y++) air.add(BlockPos.asLong(s[0],y,s[1]));
        int topY = clicked.getY()+2, baseFloorY = rooms.get(0).y;
        for (int y=baseFloorY+1; y<=topY; y++) air.add(BlockPos.asLong(sx,y,sz));

        Set<Long> walls=new HashSet<>();
        for (long a: air){
            BlockPos p=BlockPos.of(a);
            for (int dx=-1;dx<=1;dx++) for (int dy=-1;dy<=1;dy++) for (int dz=-1;dz<=1;dz++){
                if (dx==0&&dy==0&&dz==0) continue;
                long k=p.offset(dx,dy,dz).asLong();
                if (!air.contains(k)) walls.add(k);
            }
        }
        for (long w: walls) sl.setBlock(BlockPos.of(w), wall(rng), FLAG);
        for (long a: air)  sl.setBlock(BlockPos.of(a), Blocks.AIR.defaultBlockState(), FLAG);

        for (Room rm: rooms) decorate(sl, rm, rng);
        for (Room rm: rooms) if (rm.from!=null) { corridorLight(sl, rm.from, rm); if (rng.nextInt(100) < 40) corridorTrap(sl, rm.from, rm, rng); }

        for (int[] s: shafts) ladders(sl, s[0], s[1], s[2], s[3], rng);
        ladders(sl, sx, sz, baseFloorY+1, topY, rng);
        set(sl, sx, topY+1, sz, Blocks.AIR.defaultBlockState());
        return rooms.size();
    }

    private static void roomAir(Set<Long> air, Room rm){
        for (int x=rm.x-rm.half;x<=rm.x+rm.half;x++)
            for (int z=rm.z-rm.half;z<=rm.z+rm.half;z++)
                for (int y=rm.y+1;y<=rm.y+rm.height;y++)
                    air.add(BlockPos.asLong(x,y,z));
    }
    private static void corridorAir(Set<Long> air, Room a, Room b){
        if (a.x!=b.x){
            for (int x=Math.min(a.x,b.x);x<=Math.max(a.x,b.x);x++)
                for (int dz=-1;dz<=1;dz++) for (int y=a.y+1;y<=a.y+3;y++) air.add(BlockPos.asLong(x,y,a.z+dz));
        } else {
            for (int z=Math.min(a.z,b.z);z<=Math.max(a.z,b.z);z++)
                for (int dx=-1;dx<=1;dx++) for (int y=a.y+1;y<=a.y+3;y++) air.add(BlockPos.asLong(a.x+dx,y,z));
        }
    }
    private static void corridorLight(ServerLevel sl, Room a, Room b){
        set(sl,(a.x+b.x)/2, a.y+3, (a.z+b.z)/2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
    }

    private static void decorate(ServerLevel sl, Room rm, RandomSource r){
        int y=rm.y, yc=rm.y+rm.height, h=rm.half;
        for (int[] c: new int[][]{{rm.x-h+1,rm.z-h+1},{rm.x+h-1,rm.z+h-1},{rm.x-h+1,rm.z+h-1},{rm.x+h-1,rm.z-h+1}})
            set(sl,c[0],yc,c[1], Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        if (rm.start){ place(sl, rm.x, y+1, rm.z, "chests/simple_dungeon", r); return; }
        if (rm.boss){ boss(sl, rm, r); return; }
        switch (rm.arch){
            case A_LOOT -> {
                place(sl, rm.x-h+1, y+1, rm.z, "chests/stronghold_corridor", r);
                place(sl, rm.x+h-1, y+1, rm.z, "chests/simple_dungeon", r);
                set(sl, rm.x, y+1, rm.z-h+1, Blocks.BARREL.defaultBlockState());
                set(sl, rm.x, y+1, rm.z+h-1, mod("supplementaries:item_shelf", Blocks.DECORATED_POT.defaultBlockState()));
            }
            case A_GARDE -> {
                spawner(sl, rm.x, y+1, rm.z, pick(r, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER), r);
                set(sl, rm.x-h+1, y+1, rm.z-h+1, Blocks.COBWEB.defaultBlockState());
                set(sl, rm.x+h-1, y+1, rm.z+h-1, Blocks.COBWEB.defaultBlockState());
                set(sl, rm.x, y+1, rm.z+h-1, mod("supplementaries:sconce", Blocks.TORCH.defaultBlockState()));
            }
            case A_BIBLIO -> {
                for (int z=rm.z-h+1; z<=rm.z+h-1; z++){ set(sl,rm.x-h+1,y+1,z,Blocks.BOOKSHELF.defaultBlockState()); set(sl,rm.x-h+1,y+2,z,Blocks.BOOKSHELF.defaultBlockState()); }
                set(sl, rm.x, y+1, rm.z, Blocks.LECTERN.defaultBlockState());
                set(sl, rm.x+h-1, y+1, rm.z, mod("supplementaries:globe", Blocks.SEA_LANTERN.defaultBlockState()));
                set(sl, rm.x+1, yc-1, rm.z, Blocks.CHAIN.defaultBlockState());
            }
            case A_PRISON -> {
                for (int dx=-1; dx<=1; dx++){ set(sl,rm.x+dx,y+1,rm.z-1,Blocks.IRON_BARS.defaultBlockState()); set(sl,rm.x+dx,y+2,rm.z-1,Blocks.IRON_BARS.defaultBlockState()); }
                set(sl,rm.x-1,y+1,rm.z,Blocks.IRON_BARS.defaultBlockState()); set(sl,rm.x+1,y+1,rm.z,Blocks.IRON_BARS.defaultBlockState());
                spawner(sl, rm.x, y+1, rm.z, EntityType.SKELETON, r);
                set(sl, rm.x, yc-1, rm.z+h-1, Blocks.CHAIN.defaultBlockState());
            }
            case A_DETECT -> {
                set(sl, rm.x, y, rm.z, NexusMod.DETECTEUR.get().defaultBlockState());
                if (sl.getBlockEntity(new BlockPos(rm.x,y,rm.z)) instanceof DetectorBlockEntity be){
                    be.mobId = BuiltInRegistries.ENTITY_TYPE.getKey(pick(r, EntityType.ZOMBIE, EntityType.HUSK, EntityType.SKELETON, EntityType.STRAY)).toString();
                    be.radius=4; be.count=4; be.setChanged();
                }
                place(sl, rm.x, y+1, rm.z+h-1, "chests/stronghold_corridor", r);
            }
            case A_FONTAINE -> {
                for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) set(sl,rm.x+dx,y,rm.z+dz,Blocks.WATER.defaultBlockState());
                set(sl, rm.x, y+1, rm.z, mod("supplementaries:faucet", Blocks.LANTERN.defaultBlockState()));
                set(sl, rm.x-h+1, y+1, rm.z, Blocks.SOUL_LANTERN.defaultBlockState());
                set(sl, rm.x+h-1, y+1, rm.z, Blocks.SOUL_LANTERN.defaultBlockState());
            }
        }
    }

    private static void boss(ServerLevel sl, Room rm, RandomSource r){
        int y=rm.y, yc=rm.y+rm.height, h=rm.half;
        for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) set(sl,rm.x+dx,y,rm.z+dz,Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(sl, rm.x, y+1, rm.z, Blocks.GOLD_BLOCK.defaultBlockState());
        spawner(sl, rm.x, y+2, rm.z, EntityType.WITHER_SKELETON, r);
        for (int[] pc: new int[][]{{rm.x-h+1,rm.z-h+1},{rm.x+h-1,rm.z+h-1},{rm.x-h+1,rm.z+h-1},{rm.x+h-1,rm.z-h+1}}){
            for (int yy=y+1; yy<=yc-1; yy++) set(sl,pc[0],yy,pc[1],Blocks.STONE_BRICKS.defaultBlockState());
            set(sl,pc[0],yc-1,pc[1],Blocks.CHAIN.defaultBlockState());
        }
        place(sl, rm.x, y+1, rm.z+h-1, "chests/stronghold_corridor", r);
        place(sl, rm.x, y+1, rm.z-h+1, "chests/end_city_treasure", r);
    }


    private static void corridorTrap(ServerLevel sl, Room a, Room b, RandomSource r) {
        int mx = (a.x + b.x) / 2, mz = (a.z + b.z) / 2, y = a.y;
        sl.setBlock(new BlockPos(mx, y, mz), NexusMod.DETECTEUR.get().defaultBlockState(), 3);
        if (sl.getBlockEntity(new BlockPos(mx, y, mz)) instanceof DetectorBlockEntity be) {
            be.mobId = BuiltInRegistries.ENTITY_TYPE.getKey(pick(r, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.HUSK)).toString();
            be.radius = 3; be.count = 3; be.disguiseId = "minecraft:stone_bricks";
            be.setChanged();
        }
    }

    @SafeVarargs
    private static EntityType<?> pick(RandomSource r, EntityType<?>... t){ return t[r.nextInt(t.length)]; }
    private static void place(ServerLevel sl,int x,int y,int z,String table,RandomSource r){
        set(sl,x,y,z,Blocks.CHEST.defaultBlockState());
        if (sl.getBlockEntity(new BlockPos(x,y,z)) instanceof ChestBlockEntity c) c.setLootTable(new ResourceLocation("minecraft",table), r.nextLong());
    }
    private static void spawner(ServerLevel sl,int x,int y,int z,EntityType<?> type,RandomSource r){
        set(sl,x,y,z,Blocks.SPAWNER.defaultBlockState());
        if (sl.getBlockEntity(new BlockPos(x,y,z)) instanceof SpawnerBlockEntity s){ s.getSpawner().setEntityId(type, sl, r, new BlockPos(x,y,z)); s.setChanged(); }
    }
    private static void ladders(ServerLevel sl,int x,int z,int y0,int y1,RandomSource r){
        for (int y=y0;y<=y1;y++){
            set(sl,x,y,z-1, wall(r));
            set(sl,x,y,z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
    }
}
