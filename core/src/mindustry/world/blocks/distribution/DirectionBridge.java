package mindustry.world.blocks.distribution;

import arc.func.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import mindustry.annotations.Annotations.*;
import mindustry.core.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.input.*;
import mindustry.world.*;
import mindustry.world.meta.*;

import static mindustry.Vars.*;

public class DirectionBridge extends Block{
    private int otherDst = 0;

    public @Load("@-bridge") TextureRegion bridgeRegion;
    public @Load("@-bridge-bottom") TextureRegion bridgeBotRegion;
    public @Load("@-bridge-liquid") TextureRegion bridgeLiquidRegion;
    public @Load("@-arrow") TextureRegion arrowRegion;
    public @Load("@-dir") TextureRegion dirRegion;

    public int range = 4;

    public DirectionBridge(String name){
        super(name);
        update = true;
        solid = true;
        rotate = true;
        group = BlockGroup.transportation;
        noUpdateDisabled = true;
        priority = TargetPriority.transport;
        envEnabled = Env.space | Env.terrestrial | Env.underwater;
        drawArrow = false;
        allowDiagonal = false;
        regionRotated1 = 1;
        drawCached = true;
    }

    @Override
    public void init(){
        updateClipRadius((range + 0.5f) * tilesize);
        super.init();
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        Draw.rect(region, plan.drawx(), plan.drawy());
        Draw.rect(dirRegion, plan.drawx(), plan.drawy(), Hex.angle(plan.rotation));
    }

    private static BuildPlan currentPlan, otherPlan;
    private Boolf<BuildPlan> planFinder = other -> {
        if(other.block == this && currentPlan != other && Hex.absoluteRelativeTo(currentPlan.x, currentPlan.y, other.x, other.y) == currentPlan.rotation){
            int dst = Hex.distance(currentPlan.x, currentPlan.y, other.x, other.y);
            if(dst <= otherDst){
                otherPlan = other;
                otherDst = dst;
            }
        }
        return false;
    };

    @Override
    public void drawPlanConfigTop(BuildPlan plan, Eachable<BuildPlan> list){
        otherDst = range;
        otherPlan = null;
        currentPlan = plan;
        findPlan(list, plan.x, plan.y, range * 2 + 1, planFinder);

        if(otherPlan != null){
            drawBridge(plan.rotation, plan.drawx(), plan.drawy(), otherPlan.drawx(), otherPlan.drawy(), null);
        }
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{region, dirRegion};
    }

    @Override
    public void changePlacementPath(Seq<Point2> points, int rotation){
        Placement.calculateNodes(points, this, rotation, (point, other) -> positionsValid(point.x, point.y, other.x, other.y));
    }

    public void drawPlace(int x, int y, int rotation, boolean valid, boolean line){
        int length = range;
        float wx = Hex.worldX(x, y), wy = Hex.worldY(y);

        if(line){
            //find input links
            for(int d = 0; d < 6; d++){
                if(d == Hex.opposite(rotation)) continue;

                int backDir = Hex.opposite(d);
                int cx = x, cy = y;
                for(int i = 1; i <= range; i++){
                    Point2 off = Hex.getOffset(cy, backDir);
                    cx += off.x;
                    cy += off.y;
                    Tile other = world.tile(cx, cy);

                    if(other != null && other.build instanceof DirectionBridgeBuild build && build.block == this && build.team == player.team()){
                        if(build.rotation == d){
                            var from = other.build;

                            Drawf.dashLine(Pal.place, from.x, from.y, wx, wy);
                            Drawf.square(from.x, from.y, (from.block.size * 2 - 1) * tilesize/2f + 2.5f, 0f, Pal.place);
                        }
                        //always stop when a bridge is encountered, as it blocks incoming bridges from this side
                        break;
                    }
                }
            }
        }

        Building found = null;
        int endX = x, endY = y;
        int cx = x, cy = y;

        //find the output link
        for(int i = 1; i <= range; i++){
            Point2 off = Hex.getOffset(cy, rotation);
            cx += off.x;
            cy += off.y;
            endX = cx;
            endY = cy;
            Tile other = world.tile(cx, cy);

            if(other != null && other.build instanceof DirectionBridgeBuild build && build.block == this && build.team == player.team()){
                length = i;
                found = other.build;
                break;
            }
        }

        if(line || found != null){
            Drawf.dashLine(Pal.placing,
            wx,
            wy,
            found != null ? found.x : Hex.worldX(endX, endY),
            found != null ? found.y : Hex.worldY(endY)
            );
        }

        if(found != null){
            if(line){
                Drawf.square(found.x, found.y, (found.block.size * 2 - 1) * tilesize/2f + 2.5f, 0f);
            }else{
                Drawf.square(found.x, found.y, 2f);
            }
        }
    }

    @Override
    public void drawPlace(int x, int y, int rotation, boolean valid){
        super.drawPlace(x, y, rotation, valid);

        drawPlace(x, y, rotation, valid, true);
    }

    public void drawBridge(int rotation, float x1, float y1, float x2, float y2, @Nullable Color liquidColor){
        Draw.alpha(Renderer.bridgeOpacity);
        float
        angle = Angles.angle(x1, y1, x2, y2),
        cx = (x1 + x2)/2f,
        cy = (y1 + y2)/2f,
        len = Mathf.dst(x1, y1, x2, y2) - size * tilesize;

        Draw.rect(bridgeRegion, cx, cy, len, bridgeRegion.height * bridgeRegion.scl(), angle);
        if(liquidColor != null){
            Draw.color(liquidColor, liquidColor.a * Renderer.bridgeOpacity);
            Draw.rect(bridgeLiquidRegion, cx, cy, len, bridgeLiquidRegion.height * bridgeLiquidRegion.scl(), angle);
            Draw.color();
            Draw.alpha(Renderer.bridgeOpacity);
        }
        if(bridgeBotRegion.found()){
            Draw.color(0.4f, 0.4f, 0.4f, 0.4f * Renderer.bridgeOpacity);
            Draw.rect(bridgeBotRegion, cx, cy, len, bridgeBotRegion.height * bridgeBotRegion.scl(), angle);
            Draw.reset();
        }
        Draw.alpha(Renderer.bridgeOpacity);

        if(Lod.l1){
            Draw.alpha(Lod.alpha1);
            Tmp.v1.trns(angle, 1f);
            for(float i = 6f; i <= len + size * tilesize - 5f; i += 5f){
                Draw.rect(arrowRegion, x1 + Tmp.v1.x * i, y1 + Tmp.v1.y * i, angle);
            }
        }

        Draw.reset();
    }

    public boolean positionsValid(int x1, int y1, int x2, int y2){
        return Hex.absoluteRelativeTo(x1, y1, x2, y2) != -1 && Hex.distance(x1, y1, x2, y2) <= range;
    }

    public class DirectionBridgeBuild extends Building{
        public DirectionBridgeBuild[] occupied = new DirectionBridgeBuild[6];
        public @Nullable DirectionBridgeBuild lastLink;

        @Override
        public void drawCached(){
            Draw.rect(block.region, x, y);
            Draw.rect(dirRegion, x, y, rotdeg());
        }

        @Override
        public void draw(){
            var link = findLink();
            if(link != null){
                Draw.z(Layer.power - 1);
                drawBridge(rotation, x, y, link.x, link.y, null);
            }
        }

        @Override
        public void drawSelect(){
            drawPlace(tile.x, tile.y, rotation, true, false);
            //draw incoming bridges
            for(int dir = 0; dir < 6; dir++){
                if(dir != rotation){
                    Building found = occupied[Hex.opposite(dir)];

                    if(found != null){
                        Drawf.dashLine(Pal.place, found.x, found.y, x, y);
                        Drawf.square(found.x, found.y, 2f, 45f, Pal.place);
                    }
                }
            }
        }

        @Nullable
        public DirectionBridgeBuild findLink(){
            int cx = tile.x, cy = tile.y;
            for(int i = 1; i <= range; i++){
                Point2 off = Hex.getOffset(cy, rotation);
                cx += off.x;
                cy += off.y;
                Tile other = world.tile(cx, cy);
                if(other != null && other.build instanceof DirectionBridgeBuild build && build.block == DirectionBridge.this && build.team == team){
                    return build;
                }
            }
            return null;
        }
    }
}
