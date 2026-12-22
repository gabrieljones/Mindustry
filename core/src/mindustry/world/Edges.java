package mindustry.world;

import arc.func.*;
import arc.math.*;
import arc.math.geom.*;
import mindustry.gen.*;

import static mindustry.Vars.*;

public class Edges{
    private static final int maxRadius = 12;
    private static Vec2[][] polygons = new Vec2[maxRadius * 2][0];

    static{
        for(int i = 0; i < maxRadius * 2; i++){
            polygons[i] = Geometry.pixelCircle((i + 1) / 2f);
        }
    }

    public static void iterateEdges(int size, int x, int y, Intc2 consumer){
        Hex.getRing(x, y, size, consumer);
    }

    public static void iterateInsideEdges(int size, int x, int y, Intc2 consumer){
        if(size <= 1){
            consumer.get(x, y);
        }else{
            Hex.getRing(x, y, size - 1, consumer);
        }
    }

    public static Tile getFacingEdge(Building tile, Building other){
        Tile res = getFacingEdge(tile.block, tile.tileX(), tile.tileY(), other.tile);
        return res == null ? tile.tile : res;
    }

    public static Tile getFacingEdge(Tile tile, Tile other){
        Tile res = getFacingEdge(tile.block, tile.x, tile.y, other);
        return res == null ? tile : res;
    }

    public static Tile getFacingEdge(Block block, int tilex, int tiley, Tile other){
        if(!block.isMultiblock() || other == null) return world.tile(tilex, tiley);
        int radius = block.size - 1;

        int cq = Hex.offsetToAxialQ(tilex, tiley);
        int cr = tiley;
        int dq = Hex.offsetToAxialQ(other.x, other.y) - cq;
        int dr = other.y - cr;
        int ds = -dq - dr;

        int dist = Math.max(Math.abs(dq), Math.max(Math.abs(dr), Math.abs(ds)));
        if(dist <= radius){
            return other;
        }

        // Scale cube displacement onto the block's outer occupied ring and cube-round
        float scale = (float)radius / dist;
        float fq = dq * scale;
        float fr = dr * scale;
        float fs = ds * scale;

        int rq = Math.round(fq);
        int rr = Math.round(fr);
        int rs = Math.round(fs);

        float qDiff = Math.abs(rq - fq);
        float rDiff = Math.abs(rr - fr);
        float sDiff = Math.abs(rs - fs);

        if(qDiff > rDiff && qDiff > sDiff){
            rq = -rr - rs;
        }else if(rDiff > sDiff){
            rr = -rq - rs;
        }

        int fx = Hex.axialToOffsetX(cq + rq, cr + rr);
        int fy = cr + rr;
        return world.tile(fx, fy);
    }

    public static Vec2[] getPixelPolygon(float radius){
        if(radius < 1 || radius > maxRadius)
            throw new RuntimeException("Polygon size must be between 1 and " + maxRadius);
        return polygons[(int)(radius * 2) - 1];
    }
}
