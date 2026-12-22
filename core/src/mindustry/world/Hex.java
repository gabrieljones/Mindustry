package mindustry.world;

import arc.func.*;
import arc.math.*;
import arc.math.geom.*;
import mindustry.Vars;

/**
 * Utility methods for pointy-topped hexagonal grids using odd-r offset coordinates
 * in Mindustry's Y-up world space.
 *
 * Directions 0..5 run counter-clockwise starting from +X (0 deg):
 * 0: 0 deg (East), 1: 60 deg (North-East), 2: 120 deg (North-West),
 * 3: 180 deg (West), 4: 240 deg (South-West), 5: 300 deg (South-East).
 */
public class Hex{
    public static final int DIRECTIONS = 6;
    public static final float SQRT3 = Mathf.sqrt3;
    public static final float SQRT3_2 = Mathf.sqrt3 / 2f;
    public static final float HEX_Y_STEP = Vars.tilesize * SQRT3_2;
    public static final float HEX_RADIUS = Vars.tilesize / SQRT3;

    /** Neighbor offsets for even rows ((y & 1) == 0), CCW from +X. */
    public static final Point2[] neighborsEven = {
        new Point2(1, 0), new Point2(0, 1), new Point2(-1, 1),
        new Point2(-1, 0), new Point2(-1, -1), new Point2(0, -1)
    };

    /** Neighbor offsets for odd rows ((y & 1) != 0), CCW from +X. */
    public static final Point2[] neighborsOdd = {
        new Point2(1, 0), new Point2(1, 1), new Point2(0, 1),
        new Point2(-1, 0), new Point2(0, -1), new Point2(1, -1)
    };

    /** Normalizes any integer direction into [0, 5]. */
    public static int modDir(int direction){
        int d = direction % 6;
        return d < 0 ? d + 6 : d;
    }

    /** Returns the opposite hex direction (rotated by 180 degrees / 3 steps). */
    public static int opposite(int direction){
        return modDir(direction + 3);
    }

    /** Returns the angle in degrees for a hex direction. */
    public static float angle(int direction){
        return modDir(direction) * 60f;
    }

    /** Snaps a world angle in degrees to the nearest hex direction [0, 5]. */
    public static int angleToDir(float angle){
        return modDir(Math.round(angle / 60f));
    }

    /** Returns the static neighbor offset for row {@code y} in {@code direction}. */
    public static Point2 getOffset(int y, int direction){
        Point2[] neighbors = ((y & 1) == 0) ? neighborsEven : neighborsOdd;
        return neighbors[modDir(direction)];
    }

    /** Returns the neighbor X coordinate without allocation. */
    public static int nearbyX(int x, int y, int direction){
        return x + getOffset(y, direction).x;
    }

    /** Returns the neighbor Y coordinate without allocation. */
    public static int nearbyY(int y, int direction){
        return y + getOffset(y, direction).y;
    }

    /** Writes the immediate neighbor into {@code out} without allocation. */
    public static Point2 nearby(int x, int y, int direction, Point2 out){
        Point2 offset = getOffset(y, direction);
        return out.set(x + offset.x, y + offset.y);
    }

    /** Returns a new Point2 for the immediate neighbor. Prefer {@link #nearby(int, int, int, Point2)} on hot paths. */
    public static Point2 nearby(int x, int y, int direction){
        return nearby(x, y, direction, new Point2());
    }

    /** Steps {@code length} tiles in {@code direction}, writing the result into {@code out}. */
    public static Point2 nearby(int x, int y, int direction, int length, Point2 out){
        int dir = modDir(direction);
        int cx = x, cy = y;
        if(length < 0){
            dir = (dir + 3) % 6;
            length = -length;
        }
        for(int i = 0; i < length; i++){
            Point2 offset = getOffset(cy, dir);
            cx += offset.x;
            cy += offset.y;
        }
        return out.set(cx, cy);
    }

    /** Steps {@code length} tiles in {@code direction}. */
    public static Point2 nearby(int x, int y, int direction, int length){
        return nearby(x, y, direction, length, new Point2());
    }

    /** Converts odd-r offset X to axial q coordinate. */
    public static int offsetToAxialQ(int x, int y){
        return x - ((y - (y & 1)) >> 1);
    }

    /** Converts axial (q, r) to odd-r offset X coordinate. */
    public static int axialToOffsetX(int q, int r){
        return q + ((r - (r & 1)) >> 1);
    }

    /** Returns the hex grid distance between two odd-r tile coordinates. */
    public static int distance(int x1, int y1, int x2, int y2){
        int dq = offsetToAxialQ(x2, y2) - offsetToAxialQ(x1, y1);
        int dr = y2 - y1;
        int ds = -dq - dr;
        return Math.max(Math.abs(dq), Math.max(Math.abs(dr), Math.abs(ds)));
    }

    /** Returns the number of tiles occupied by a hex block of the given {@code size} (radius = size - 1). */
    public static int area(int size){
        return 3 * size * (size - 1) + 1;
    }

    /** Iterates over all tiles on the hex ring at exact distance {@code radius} from (x, y) without allocating. */
    public static void getRing(int x, int y, int radius, Intc2 cons){
        if(radius <= 0){
            cons.get(x, y);
            return;
        }

        int cx = x, cy = y;
        for(int i = 0; i < radius; i++){
            Point2 o = getOffset(cy, 4);
            cx += o.x;
            cy += o.y;
        }

        for(int dir = 0; dir < 6; dir++){
            for(int step = 0; step < radius; step++){
                cons.get(cx, cy);
                Point2 o = getOffset(cy, dir);
                cx += o.x;
                cy += o.y;
            }
        }
    }

    /** Iterates over all tiles within hex distance {@code radius} (inclusive) of (x, y). */
    public static void getDisk(int x, int y, int radius, Intc2 cons){
        cons.get(x, y);
        for(int r = 1; r <= radius; r++){
            getRing(x, y, r, cons);
        }
    }

    /** World X coordinate of tile center (x, y). */
    public static float worldX(int x, int y){
        return (x + (y & 1) * 0.5f) * Vars.tilesize;
    }

    /** World Y coordinate of tile center for row y. */
    public static float worldY(int y){
        return y * HEX_Y_STEP;
    }

    /** Converts world coordinates to the exact containing odd-r hex tile using axial cube rounding (zero-allocation). */
    public static Point2 worldToTile(float wx, float wy, Point2 out){
        float fr = wy / HEX_Y_STEP;
        float fq = wx / Vars.tilesize - fr * 0.5f;
        float fs = -fq - fr;

        int rq = Math.round(fq);
        int rr = Math.round(fr);
        int rs = Math.round(fs);

        float dq = Math.abs(rq - fq);
        float dr = Math.abs(rr - fr);
        float ds = Math.abs(rs - fs);

        if(dq > dr && dq > ds){
            rq = -rr - rs;
        }else if(dr > ds){
            rr = -rq - rs;
        }

        return out.set(axialToOffsetX(rq, rr), rr);
    }

    /** Converts world coordinates to a newly allocated odd-r hex tile coordinate. */
    public static Point2 worldToTile(float wx, float wy){
        return worldToTile(wx, wy, new Point2());
    }

    /** Zero-allocation, thread-safe conversion from world coordinates to odd-r hex tile X. */
    public static int worldToTileX(float wx, float wy){
        float fr = wy / HEX_Y_STEP;
        float fq = (wx / Vars.tilesize) - 0.5f * fr;
        float fs = -fq - fr;

        int rq = Math.round(fq);
        int rr = Math.round(fr);
        int rs = Math.round(fs);

        float dq = Math.abs(rq - fq);
        float dr = Math.abs(rr - fr);
        float ds = Math.abs(rs - fs);

        if(dq > dr && dq > ds){
            rq = -rr - rs;
        }else if(dr > ds){
            rr = -rq - rs;
        }

        return axialToOffsetX(rq, rr);
    }

    /** Zero-allocation, thread-safe conversion from world coordinates to odd-r hex tile Y. */
    public static int worldToTileY(float wx, float wy){
        float fr = wy / HEX_Y_STEP;
        float fq = (wx / Vars.tilesize) - 0.5f * fr;
        float fs = -fq - fr;

        int rq = Math.round(fq);
        int rr = Math.round(fr);
        int rs = Math.round(fs);

        float dq = Math.abs(rq - fq);
        float dr = Math.abs(rr - fr);
        float ds = Math.abs(rs - fs);

        if(dq <= dr || dq <= ds){
            if(dr > ds){
                rr = -rq - rs;
            }
        }

        return rr;
    }

    /** Returns the hex direction [0..5] if (cx, cy) is an immediate neighbor of (x, y), or -1 otherwise. */
    public static byte relativeTo(int x, int y, int cx, int cy){
        Point2[] neighbors = ((y & 1) == 0) ? neighborsEven : neighborsOdd;
        int dx = cx - x, dy = cy - y;
        for(int i = 0; i < 6; i++){
            if(neighbors[i].x == dx && neighbors[i].y == dy) return (byte)i;
        }
        return -1;
    }

    /**
     * Returns the hex direction [0..5] if (cx, cy) lies strictly along one of the 6 hex rays from (x, y)
     * at any positive distance, or -1 otherwise.
     */
    public static byte absoluteRelativeTo(int x, int y, int cx, int cy){
        if(x == cx && y == cy) return -1;
        int dq = offsetToAxialQ(cx, cy) - offsetToAxialQ(x, y);
        int dr = cy - y;
        if(dr == 0) return (byte)(dq > 0 ? 0 : 3);
        if(dq == 0) return (byte)(dr > 0 ? 1 : 4);
        if(dq + dr == 0) return (byte)(dr > 0 ? 2 : 5);
        return -1;
    }

    /** Returns the nearest hex direction [0..5] from world position (x, y) to (cx, cy). */
    public static int relativeTo(float x, float y, float cx, float cy){
        if(Mathf.equal(x, cx) && Mathf.equal(y, cy)) return -1;
        return angleToDir(Angles.angle(x, y, cx, cy));
    }

    /** Rotates odd-r coordinate (x, y) around pivot (cx, cy) by {@code steps * 60} degrees CCW. */
    public static Point2 rotateAround(int x, int y, int cx, int cy, int steps, Point2 out){
        int s = modDir(steps);
        int cq = offsetToAxialQ(cx, cy);
        int cr = cy;
        int q = offsetToAxialQ(x, y) - cq;
        int r = y - cr;
        int z = -q - r;

        for(int i = 0; i < s; i++){
            int nq = -r;
            int nr = -z;
            int nz = -q;
            q = nq;
            r = nr;
            z = nz;
        }

        int fq = cq + q;
        int fr = cr + r;
        return out.set(axialToOffsetX(fq, fr), fr);
    }

    /** Exact circumradius for a regular hexagon enclosing a hex block of the given size. */
    public static float blockRadius(int size){
        return size <= 1 ? HEX_RADIUS : (size - 1f / 3f) * Vars.tilesize;
    }

    /** Outline polygon rotation in degrees (30 = pointy-topped single tile, 0 = flat-topped hex cluster). */
    public static float blockOutlineAngle(int size){
        return size <= 1 ? 30f : 0f;
    }
}
