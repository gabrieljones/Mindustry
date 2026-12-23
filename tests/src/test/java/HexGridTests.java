import arc.math.geom.*;
import arc.struct.*;
import mindustry.core.*;
import mindustry.entities.units.*;
import mindustry.world.*;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

public class HexGridTests{

    @Test
    void worldToTileRoundTrip(){
        Point2 out = new Point2();
        for(int y = -10; y <= 10; y++){
            for(int x = -10; x <= 10; x++){
                float wx = Hex.worldX(x, y);
                float wy = Hex.worldY(y);
                Hex.worldToTile(wx, wy, out);
                assertEquals(x, out.x, "X mismatch at (" + x + ", " + y + ")");
                assertEquals(y, out.y, "Y mismatch at (" + x + ", " + y + ")");
                assertEquals(x, Hex.worldToTileX(wx, wy), "worldToTileX mismatch at (" + x + ", " + y + ")");
                assertEquals(y, Hex.worldToTileY(wx, wy), "worldToTileY mismatch at (" + x + ", " + y + ")");

                //test slightly perturbed point inside Voronoi cell
                assertEquals(x, Hex.worldToTileX(wx + 1.5f, wy - 1.2f));
                assertEquals(y, Hex.worldToTileY(wx + 1.5f, wy - 1.2f));
            }
        }

        assertEquals(Hex.HEX_RADIUS, Hex.blockRadius(1), 1e-4f);
        assertEquals(30f, Hex.blockOutlineAngle(1), 1e-4f);
        assertEquals(0f, Hex.blockOutlineAngle(2), 1e-4f);
        assertTrue(Hex.blockRadius(2) > Hex.blockRadius(1));
        assertTrue(Hex.blockRadius(3) > Hex.blockRadius(2));
    }

    @Test
    void neighborSymmetryAndOpposites(){
        Point2 p = new Point2();
        Point2 back = new Point2();
        for(int y = -4; y <= 4; y++){
            for(int x = -4; x <= 4; x++){
                for(int dir = 0; dir < 6; dir++){
                    Hex.nearby(x, y, dir, p);
                    assertEquals((byte)dir, Hex.relativeTo(x, y, p.x, p.y));
                    assertEquals((byte)dir, Hex.absoluteRelativeTo(x, y, p.x, p.y));
                    assertEquals(1, Hex.distance(x, y, p.x, p.y));

                    Hex.nearby(p.x, p.y, Hex.opposite(dir), back);
                    assertEquals(x, back.x);
                    assertEquals(y, back.y);
                }
            }
        }
    }

    @Test
    void hexRaysAndDistance(){
        Point2 p = new Point2();
        for(int dir = 0; dir < 6; dir++){
            for(int len = 1; len <= 8; len++){
                Hex.nearby(3, 5, dir, len, p);
                assertEquals((byte)dir, Hex.absoluteRelativeTo(3, 5, p.x, p.y), "Ray dir " + dir + " len " + len);
                assertEquals(len, Hex.distance(3, 5, p.x, p.y), "Ray dist dir " + dir + " len " + len);
            }
        }
    }

    @Test
    void hexRingAndDiskCounts(){
        for(int size = 1; size <= 5; size++){
            Seq<Point2> disk = new Seq<>();
            Hex.getDisk(5, 5, size - 1, (x, y) -> disk.add(new Point2(x, y)));
            assertEquals(Hex.area(size), disk.size);

            ObjectSet<Point2> unique = new ObjectSet<>();
            disk.each(unique::add);
            assertEquals(disk.size, unique.size, "Disk tiles must be unique for size " + size);

            Seq<Point2> ring = new Seq<>();
            Edges.iterateEdges(size, 5, 5, (x, y) -> ring.add(new Point2(x, y)));
            assertEquals(6 * size, ring.size);
            for(Point2 pt : ring){
                assertEquals(size, Hex.distance(5, 5, pt.x, pt.y));
            }
        }
    }

    @Test
    void rotateAroundSixTimesReturnsOrigin(){
        Point2 cur = new Point2();
        int cx = 4, cy = 7;
        int sx = 8, sy = 10;
        int x = sx, y = sy;
        for(int i = 0; i < 6; i++){
            Hex.rotateAround(x, y, cx, cy, 1, cur);
            x = cur.x;
            y = cur.y;
            assertEquals(Hex.distance(cx, cy, sx, sy), Hex.distance(cx, cy, x, y));
        }
        assertEquals(sx, x);
        assertEquals(sy, y);
    }

    @Test
    void worldRaycastProducesConnectedHexPath(){
        Seq<Point2> path = new Seq<>();
        World.raycastEach(0, 0, 7, 5, (x, y) -> {
            path.add(new Point2(x, y));
            return false;
        });

        assertEquals(new Point2(0, 0), path.first());
        assertEquals(new Point2(7, 5), path.peek());
        assertEquals(Hex.distance(0, 0, 7, 5) + 1, path.size);
        for(int i = 1; i < path.size; i++){
            Point2 prev = path.get(i - 1), cur = path.get(i);
            assertEquals(1, Hex.distance(prev.x, prev.y, cur.x, cur.y), "Step " + i + " must be hex-adjacent");
        }
    }

    @Test
    void hexAngleAndModDirChecks(){
        for(int dir = -12; dir <= 12; dir++){
            int m = Hex.modDir(dir);
            assertTrue(m >= 0 && m < 6);
            assertEquals(m, Hex.angleToDir(Hex.angle(m)));
            assertEquals(m, Hex.opposite(Hex.opposite(m)));
        }
    }

    @Test
    void hexAutotileBitmaskMapping(){
        assertEquals(39, mindustry.world.blocks.TileBitmask.fromHex(0));
        assertEquals(13, mindustry.world.blocks.TileBitmask.fromHex(63));
        for(int mask = 0; mask < 64; mask++){
            int idx = mindustry.world.blocks.TileBitmask.fromHex(mask);
            assertTrue(idx >= 0 && idx < 47, "Out-of-range TileBitmask index for mask " + mask + ": " + idx);
        }
    }
}
