package mindustry.graphics;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import mindustry.core.*;
import mindustry.gen.*;
import mindustry.world.*;

import static arc.Core.*;
import static mindustry.Vars.*;

public class DebugCollisionRenderer{
    static final float[] edges = {
    1, -1,
    1, 1,
    -1, 1,
    -1, -1,
    };

    public static void draw(){
        Rect rect = camera.bounds(new Rect());
        Draw.draw(Layer.overlayUI, () -> {
            //hitboxes
            Draw.color(Color.green, 0.3f);
            Groups.draw.each(d -> {
                if(d instanceof Hitboxc h && rect.overlaps(Tmp.r1.setCentered(d.x(), d.y(), d.clipSize()))){
                    Fill.square(d.x(), d.y(), h.hitSize()/2f);
                }
            });

            //tile hitboxes for units
            Lines.stroke(0.4f, Color.magenta);

            int rx = Mathf.clamp((int)(Core.camera.width / tilesize / 2) + 1, 0, world.width()/2);
            int ry = Mathf.clamp((int)(Core.camera.height / Hex.HEX_Y_STEP / 2) + 1, 0, world.height()/2);
            Point2 centerTile = Hex.worldToTile(Core.camera.position.x, Core.camera.position.y, Tmp.p1);

            for(int x = -rx; x <= rx; x++){
                for(int y = -ry; y <= ry; y++){
                    int wx = centerTile.x + x;
                    int wy = centerTile.y + y;
                    Tile tile = world.tile(wx, wy);
                    if(tile != null && tile.solid()){
                        float cx = tile.worldx(), cy = tile.worldy();
                        for(int i = 0; i < 6; i++){
                            Tile other = tile.nearby(i);
                            if(other == null || !other.solid()){
                                float a1 = i * 60f - 30f;
                                float a2 = i * 60f + 30f;
                                Lines.line(
                                    cx + Angles.trnsx(a1, Hex.HEX_RADIUS),
                                    cy + Angles.trnsy(a1, Hex.HEX_RADIUS),
                                    cx + Angles.trnsx(a2, Hex.HEX_RADIUS),
                                    cy + Angles.trnsy(a2, Hex.HEX_RADIUS)
                                );
                            }
                        }
                    }

                    if(debugDrawAvoidance && tile != null){
                        int[] avoid = avoidance.getAvoidance();
                        if(avoid != null && avoid[tile.array()] != 0){
                            Draw.color(0f, 1f, 1f, 0.25f);
                            Fill.poly(tile.worldx(), tile.worldy(), 6, Hex.HEX_RADIUS, 30f);
                        }
                    }
                }
            }

            Groups.draw.each(d -> {
                if(d instanceof Unit u && rect.overlaps(Tmp.r1.setCentered(u.x, u.y, d.clipSize())) && !u.isFlying()){
                    u.hitboxTile(Tmp.r1);

                    Lines.rect(Tmp.r1);
                }
            });

            //physics hitboxes
            Lines.stroke(0.5f);
            Draw.color(Color.red, 0.5f);
            Groups.draw.each(d -> {
                if(d instanceof Unit u && rect.overlaps(Tmp.r1.setCentered(u.x, u.y, u.clipSize()))){
                    Lines.circle(u.x, u.y, u.hitSize * unitCollisionRadiusScale);
                }
            });
            Draw.reset();

        });


        Draw.reset();
    }
}
