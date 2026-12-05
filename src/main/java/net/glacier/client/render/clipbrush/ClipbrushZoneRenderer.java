package net.glacier.client.render.clipbrush;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneSelectionClient;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.glacier.common.sorted.clipbrush.ClipbrushPassage;
import net.glacier.init.ItemInit;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.portalmod.common.items.WrenchItem;

import java.util.ArrayList;
import java.util.List;

/** Renders the same tiled field box used by PortalMod's base Trigger. */
public class ClipbrushZoneRenderer extends TileEntityRenderer<ClipbrushZoneTileEntity> {
    private static final ResourceLocation OUTSIDE =
            new ResourceLocation("glacier", "block/clipbrush_zone_field_outside");
    private static final ResourceLocation INSIDE =
            new ResourceLocation("glacier", "block/clipbrush_zone_field_inside");

    private final ClipbrushFieldBakedModel fieldModel = new ClipbrushFieldBakedModel();

    public ClipbrushZoneRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(ClipbrushZoneTileEntity be, float partialTicks, MatrixStack matrixStack,
                       IRenderTypeBuffer renderBuffer, int light, int overlay) {
        // Match PortalMod's Trigger editing behavior: the controller is always visible.
        PlayerEntity player = Minecraft.getInstance().player;
        if (player == null || (player.getMainHandItem().getItem() != ItemInit.HAMMER.get()
                && player.getOffhandItem().getItem() != ItemInit.HAMMER.get()
                && !WrenchItem.holdingWrench(player))) {
            return;
        }

        // PortalMod's TriggerTER bakes these quads lazily from render(), after the block texture atlas is available.
        this.fieldModel.bakeQuadsOnce(OUTSIDE, INSIDE);

        boolean selecting = ClipbrushZoneSelectionClient.isSelecting(be);
        int editingBoundary = selecting ? ClipbrushZoneSelectionClient.boundaryIndex() : -1;
        AxisAlignedBB preview = selecting ? ClipbrushZoneSelectionClient.getBox() : null;

        boolean rendered = false;
        for (int boundary = 0; boundary < be.getBoundaryCount(); boundary++) {
            AxisAlignedBB aabb = boundary == editingBoundary && preview != null
                    ? preview : be.getField(boundary);
            if (aabb == null) continue;
            boolean enabled = be.isBoundaryEnabled(boundary);
            float tint = enabled ? 1.0F : 0.34F;
            int fieldLight = enabled ? LightTexture.pack(15, 0) : LightTexture.pack(5, 0);
            renderField(aabb, be, boundary, matrixStack, renderBuffer, fieldLight, overlay, tint);
            rendered = true;
        }
        if (!rendered && preview != null) {
            int boundary = Math.max(0, editingBoundary);
            boolean enabled = be.isBoundaryEnabled(boundary);
            float tint = enabled ? 1.0F : 0.34F;
            int fieldLight = enabled ? LightTexture.pack(15, 0) : LightTexture.pack(5, 0);
            renderField(preview, be, boundary, matrixStack, renderBuffer, fieldLight, overlay, tint);
        }

        // Entrance/Exit patches are part of Clipbrush edit visualization.
        boolean holdingHammer = player.getMainHandItem().getItem() == ItemInit.HAMMER.get()
                || player.getOffhandItem().getItem() == ItemInit.HAMMER.get();
        boolean holdingWrench = WrenchItem.holdingWrench(player);
        if (holdingHammer || holdingWrench) {
            int passageLight=LightTexture.pack(15,15);
            boolean editingBoundaryShape=selecting&&ClipbrushZoneSelectionClient.mode()==ClipbrushZoneSelectionClient.Mode.BOUNDARY;
            for(int boundary=0;boundary<be.getBoundaryCount();boundary++){
                // A boundary resize invalidates its old openings.
                if(editingBoundaryShape&&boundary==editingBoundary)continue;
                int entranceIndex=0, exitIndex=0;
                for(ClipbrushPassage passage:be.getPassages(boundary)){
                    if(passage==null)continue;
                    int typeIndex=passage.getType()==ClipbrushPassage.Type.ENTRANCE?entranceIndex++:exitIndex++;
                    // Redrawing a saved slot behaves like moving a Trigger boundary: temporarily remove the old marker while the live replacement moves.
                    if(ClipbrushZoneSelectionClient.isEditingPassageSlot(be,boundary,passage.getType(),typeIndex))continue;
                    if (passage.getType() == ClipbrushPassage.Type.ENTRANCE) {
                        renderPassage(passage,be,boundary,matrixStack,renderBuffer,passageLight,overlay,0.10F,1.0F,0.18F);
                    } else {
                        renderPassage(passage,be,boundary,matrixStack,renderBuffer,passageLight,overlay,1.0F,0.10F,0.10F);
                    }
                }
            }
            // The live placement marker is drawn by ClipbrushPassagePlacementOverlayRenderer in RenderWorldLast so translucent sorting cannot make it disappear.
        }
    }

    private void renderField(AxisAlignedBB aabb, ClipbrushZoneTileEntity be, int boundary,
                             MatrixStack stack, IRenderTypeBuffer buffer,
                             int light, int overlay, float tint) {
        float x0 = (float) aabb.minX;
        float y0 = (float) aabb.minY;
        float z0 = (float) aabb.minZ;
        float x1 = (float) aabb.maxX;
        float y1 = (float) aabb.maxY;
        float z1 = (float) aabb.maxZ;

        // One-way openings are asymmetric visually: Entrance is marked green outside; Exit is marked red inside.
        for (int iy = floorCell(y0); iy < ceilCell(y1); iy++) {
            float ly0 = Math.max(y0, iy), ly1 = Math.min(y1, iy + 1.0F);
            for (int iz = floorCell(z0); iz < ceilCell(z1); iz++) {
                float lz0 = Math.max(z0, iz), lz1 = Math.min(z1, iz + 1.0F);
                for (FaceRect rect : remainingRects(be,boundary,Direction.WEST,ClipbrushPassage.Type.ENTRANCE,ly0,ly1,lz0,lz1))
                    renderQuad(buffer,stack,light,overlay,tint,x0,iy,iz,0,1,rect.a0-iy,rect.a1-iy,rect.b0-iz,rect.b1-iz,Direction.WEST,OUTSIDE);
                for (FaceRect rect : remainingRects(be,boundary,Direction.WEST,ClipbrushPassage.Type.EXIT,ly0,ly1,lz0,lz1))
                    renderQuad(buffer,stack,light,overlay,tint,x0-1.0F,iy,iz,0,1,rect.a0-iy,rect.a1-iy,rect.b0-iz,rect.b1-iz,Direction.EAST,INSIDE);

                for (FaceRect rect : remainingRects(be,boundary,Direction.EAST,ClipbrushPassage.Type.ENTRANCE,ly0,ly1,lz0,lz1))
                    renderQuad(buffer,stack,light,overlay,tint,x1-1.0F,iy,iz,0,1,rect.a0-iy,rect.a1-iy,rect.b0-iz,rect.b1-iz,Direction.EAST,OUTSIDE);
                for (FaceRect rect : remainingRects(be,boundary,Direction.EAST,ClipbrushPassage.Type.EXIT,ly0,ly1,lz0,lz1))
                    renderQuad(buffer,stack,light,overlay,tint,x1,iy,iz,0,1,rect.a0-iy,rect.a1-iy,rect.b0-iz,rect.b1-iz,Direction.WEST,INSIDE);
            }
        }

        for (int iz = floorCell(z0); iz < ceilCell(z1); iz++) {
            float lz0 = Math.max(z0, iz), lz1 = Math.min(z1, iz + 1.0F);
            for (int ix = floorCell(x0); ix < ceilCell(x1); ix++) {
                float lx0 = Math.max(x0, ix), lx1 = Math.min(x1, ix + 1.0F);
                for (FaceRect rect : remainingRects(be,boundary,Direction.DOWN,ClipbrushPassage.Type.ENTRANCE,lx0,lx1,lz0,lz1))
                    renderQuad(buffer,stack,light,overlay,tint,ix,y0,iz,rect.a0-ix,rect.a1-ix,0,1,rect.b0-iz,rect.b1-iz,Direction.DOWN,OUTSIDE);
                for (FaceRect rect : remainingRects(be,boundary,Direction.DOWN,ClipbrushPassage.Type.EXIT,lx0,lx1,lz0,lz1))
                    renderQuad(buffer,stack,light,overlay,tint,ix,y0-1.0F,iz,rect.a0-ix,rect.a1-ix,0,1,rect.b0-iz,rect.b1-iz,Direction.UP,INSIDE);

                for (FaceRect rect : remainingRects(be,boundary,Direction.UP,ClipbrushPassage.Type.ENTRANCE,lx0,lx1,lz0,lz1))
                    renderQuad(buffer,stack,light,overlay,tint,ix,y1-1.0F,iz,rect.a0-ix,rect.a1-ix,0,1,rect.b0-iz,rect.b1-iz,Direction.UP,OUTSIDE);
                for (FaceRect rect : remainingRects(be,boundary,Direction.UP,ClipbrushPassage.Type.EXIT,lx0,lx1,lz0,lz1))
                    renderQuad(buffer,stack,light,overlay,tint,ix,y1,iz,rect.a0-ix,rect.a1-ix,0,1,rect.b0-iz,rect.b1-iz,Direction.DOWN,INSIDE);
            }
        }

        for (int iy = floorCell(y0); iy < ceilCell(y1); iy++) {
            float ly0 = Math.max(y0, iy), ly1 = Math.min(y1, iy + 1.0F);
            for (int ix = floorCell(x0); ix < ceilCell(x1); ix++) {
                float lx0 = Math.max(x0, ix), lx1 = Math.min(x1, ix + 1.0F);
                for (FaceRect rect : remainingRects(be,boundary,Direction.NORTH,ClipbrushPassage.Type.ENTRANCE,lx0,lx1,ly0,ly1))
                    renderQuad(buffer,stack,light,overlay,tint,ix,iy,z0,rect.a0-ix,rect.a1-ix,rect.b0-iy,rect.b1-iy,0,1,Direction.NORTH,OUTSIDE);
                for (FaceRect rect : remainingRects(be,boundary,Direction.NORTH,ClipbrushPassage.Type.EXIT,lx0,lx1,ly0,ly1))
                    renderQuad(buffer,stack,light,overlay,tint,ix,iy,z0-1.0F,rect.a0-ix,rect.a1-ix,rect.b0-iy,rect.b1-iy,0,1,Direction.SOUTH,INSIDE);

                for (FaceRect rect : remainingRects(be,boundary,Direction.SOUTH,ClipbrushPassage.Type.ENTRANCE,lx0,lx1,ly0,ly1))
                    renderQuad(buffer,stack,light,overlay,tint,ix,iy,z1-1.0F,rect.a0-ix,rect.a1-ix,rect.b0-iy,rect.b1-iy,0,1,Direction.SOUTH,OUTSIDE);
                for (FaceRect rect : remainingRects(be,boundary,Direction.SOUTH,ClipbrushPassage.Type.EXIT,lx0,lx1,ly0,ly1))
                    renderQuad(buffer,stack,light,overlay,tint,ix,iy,z1,rect.a0-ix,rect.a1-ix,rect.b0-iy,rect.b1-iy,0,1,Direction.NORTH,INSIDE);
            }
        }
    }

    /** Remaining tangent-plane rectangles for one visible side after its legal one-way holes are cut out. */
    private List<FaceRect> remainingRects(ClipbrushZoneTileEntity be, int boundary, Direction face,
                                          ClipbrushPassage.Type cutType,
                                          float a0, float a1, float b0, float b1) {
        ArrayList<FaceRect> rects = new ArrayList<>();
        rects.add(new FaceRect(a0, a1, b0, b1));
        if (be == null || boundary < 0 || boundary >= be.getBoundaryCount()) return rects;

        // While resizing this boundary, old passage geometry is hidden.
        if(ClipbrushZoneSelectionClient.isSelecting(be)
                &&ClipbrushZoneSelectionClient.mode()==ClipbrushZoneSelectionClient.Mode.BOUNDARY
                &&ClipbrushZoneSelectionClient.boundaryIndex()==boundary)return rects;

        AxisAlignedBB field = be.getField(boundary);
        if (field == null) return rects;
        ArrayList<ClipbrushPassage> cuts = new ArrayList<>();
        int entranceIndex=0, exitIndex=0;
        for(ClipbrushPassage saved:be.getPassages(boundary)){
            if(saved==null)continue;
            int typeIndex=saved.getType()==ClipbrushPassage.Type.ENTRANCE?entranceIndex++:exitIndex++;
            // When an existing numbered passage is being redrawn, hide that saved hole/marker visually.
            if(ClipbrushZoneSelectionClient.isEditingPassageSlot(be,boundary,saved.getType(),typeIndex))continue;
            cuts.add(saved);
        }
        // The live two-point Entrance/Exit preview is VISUAL ONLY.
        for (ClipbrushPassage passage : cuts) {
            if (passage == null || passage.getFace() != face) continue;
            if (passage.getType()!=cutType) continue;
            AxisAlignedBB patch = passage.getLocalPatch(field);
            if (patch == null) continue;
            FaceRect cut;
            switch (face.getAxis()) {
                case X: cut = new FaceRect((float)patch.minY, (float)patch.maxY, (float)patch.minZ, (float)patch.maxZ); break;
                case Y: cut = new FaceRect((float)patch.minX, (float)patch.maxX, (float)patch.minZ, (float)patch.maxZ); break;
                case Z:
                default: cut = new FaceRect((float)patch.minX, (float)patch.maxX, (float)patch.minY, (float)patch.maxY); break;
            }
            rects = subtractRectangles(rects, cut);
            if (rects.isEmpty()) break;
        }
        return rects;
    }

    private static ArrayList<FaceRect> subtractRectangles(List<FaceRect> input, FaceRect cut) {
        ArrayList<FaceRect> out = new ArrayList<>();
        final float eps = 1.0E-5F;
        for (FaceRect r : input) {
            float ca0 = Math.max(r.a0, cut.a0), ca1 = Math.min(r.a1, cut.a1);
            float cb0 = Math.max(r.b0, cut.b0), cb1 = Math.min(r.b1, cut.b1);
            if (ca1 <= ca0 + eps || cb1 <= cb0 + eps) { out.add(r); continue; }
            if (ca0 > r.a0 + eps) out.add(new FaceRect(r.a0, ca0, r.b0, r.b1));
            if (ca1 < r.a1 - eps) out.add(new FaceRect(ca1, r.a1, r.b0, r.b1));
            if (cb0 > r.b0 + eps) out.add(new FaceRect(ca0, ca1, r.b0, cb0));
            if (cb1 < r.b1 - eps) out.add(new FaceRect(ca0, ca1, cb1, r.b1));
        }
        return out;
    }

    private static final class FaceRect {
        private final float a0, a1, b0, b1;
        private FaceRect(float a0, float a1, float b0, float b1) {
            this.a0 = a0; this.a1 = a1; this.b0 = b0; this.b1 = b1;
        }
    }

    private static int floorCell(float value) {
        return (int) Math.floor(value + 1.0E-5F);
    }

    private static int ceilCell(float value) {
        return (int) Math.ceil(value - 1.0E-5F);
    }

    private void renderQuad(IRenderTypeBuffer buffer, MatrixStack stack, int light, int overlay, float tint,
                            float x, float y, float z,
                            float minX, float maxX, float minY, float maxY, float minZ, float maxZ,
                            Direction face, ResourceLocation texture) {
        renderQuadColor(buffer,stack,light,overlay,tint,tint,tint,x,y,z,minX,maxX,minY,maxY,minZ,maxZ,face,texture);
    }

    private void renderQuadColor(IRenderTypeBuffer buffer, MatrixStack stack, int light, int overlay,float r,float g,float b,
                            float x, float y, float z,
                            float minX, float maxX, float minY, float maxY, float minZ, float maxZ,
                            Direction face, ResourceLocation texture) {
        stack.pushPose();stack.translate(x,y,z);
        net.minecraft.client.renderer.model.BakedQuad quad=this.fieldModel.getQuad(face,texture,minX,maxX,minY,maxY,minZ,maxZ);
        if(quad!=null)buffer.getBuffer(RenderType.translucentMovingBlock()).putBulkData(stack.last(),quad,r,g,b,light,overlay);
        stack.popPose();
    }

    /** Live Hammer placement marker. */
    private void renderPassagePreview(ClipbrushPassage passage, ClipbrushZoneTileEntity be, int boundary,
                                      MatrixStack stack, IRenderTypeBuffer buffer, int light, int overlay) {
        if (passage == null || be == null || boundary < 0 || boundary >= be.getBoundaryCount()) return;
        AxisAlignedBB patch = passage.getLocalPatch(be.getField(boundary));
        if (patch == null) return;
        Direction outside = passage.getFace();
        boolean exit = passage.getType() == ClipbrushPassage.Type.EXIT;
        float r = exit ? 1.0F : 0.10F;
        float g = exit ? 0.10F : 1.0F;
        float b = exit ? 0.10F : 0.18F;
        renderPassageFace(patch, outside, outside, OUTSIDE, stack, buffer, light, overlay, r, g, b, 0.012F);
        renderPassageFace(patch, outside, outside.getOpposite(), INSIDE, stack, buffer, light, overlay, r, g, b, 0.012F);
    }

    private void renderPassage(ClipbrushPassage passage, ClipbrushZoneTileEntity be, int boundary,
                               MatrixStack stack, IRenderTypeBuffer buffer, int light, int overlay,
                               float r, float g, float b) {
        if (passage == null || be == null || boundary < 0 || boundary >= be.getBoundaryCount()) return;
        AxisAlignedBB patch = passage.getLocalPatch(be.getField(boundary));
        if (patch == null) return;

        // Entrances are marked on the outside face.
        Direction boundaryFace = passage.getFace();
        boolean exit = passage.getType() == ClipbrushPassage.Type.EXIT;
        Direction visibleFace = exit ? boundaryFace.getOpposite() : boundaryFace;
        ResourceLocation texture = exit ? INSIDE : OUTSIDE;
        renderPassageFace(patch, boundaryFace, visibleFace, texture, stack, buffer, light, overlay, r, g, b, 0.004F);
    }

    private void renderPassageFace(AxisAlignedBB patch, Direction boundaryFace, Direction visibleFace,
                                   ResourceLocation texture, MatrixStack stack, IRenderTypeBuffer buffer,
                                   int light, int overlay, float r, float g, float b, float offset) {
        float x0 = (float)patch.minX, y0 = (float)patch.minY, z0 = (float)patch.minZ;
        float x1 = (float)patch.maxX, y1 = (float)patch.maxY, z1 = (float)patch.maxZ;
        float nx = visibleFace.getStepX() * offset;
        float ny = visibleFace.getStepY() * offset;
        float nz = visibleFace.getStepZ() * offset;

        if (boundaryFace.getAxis() == Direction.Axis.X) {
            float plane = x0 + nx;
            for (int iy = floorCell(y0); iy < ceilCell(y1); iy++) {
                float ly0 = Math.max(y0, iy) - iy, ly1 = Math.min(y1, iy + 1F) - iy;
                for (int iz = floorCell(z0); iz < ceilCell(z1); iz++) {
                    float lz0 = Math.max(z0, iz) - iz, lz1 = Math.min(z1, iz + 1F) - iz;
                    float base = visibleFace == Direction.WEST ? plane : plane - 1F;
                    renderQuadColor(buffer, stack, light, overlay, r, g, b,
                            base, iy, iz, 0, 1, ly0, ly1, lz0, lz1, visibleFace, texture);
                }
            }
        } else if (boundaryFace.getAxis() == Direction.Axis.Y) {
            float plane = y0 + ny;
            for (int iz = floorCell(z0); iz < ceilCell(z1); iz++) {
                float lz0 = Math.max(z0, iz) - iz, lz1 = Math.min(z1, iz + 1F) - iz;
                for (int ix = floorCell(x0); ix < ceilCell(x1); ix++) {
                    float lx0 = Math.max(x0, ix) - ix, lx1 = Math.min(x1, ix + 1F) - ix;
                    float base = visibleFace == Direction.DOWN ? plane : plane - 1F;
                    renderQuadColor(buffer, stack, light, overlay, r, g, b,
                            ix, base, iz, lx0, lx1, 0, 1, lz0, lz1, visibleFace, texture);
                }
            }
        } else {
            float plane = z0 + nz;
            for (int iy = floorCell(y0); iy < ceilCell(y1); iy++) {
                float ly0 = Math.max(y0, iy) - iy, ly1 = Math.min(y1, iy + 1F) - iy;
                for (int ix = floorCell(x0); ix < ceilCell(x1); ix++) {
                    float lx0 = Math.max(x0, ix) - ix, lx1 = Math.min(x1, ix + 1F) - ix;
                    float base = visibleFace == Direction.NORTH ? plane : plane - 1F;
                    renderQuadColor(buffer, stack, light, overlay, r, g, b,
                            ix, iy, base, lx0, lx1, ly0, ly1, 0, 1, visibleFace, texture);
                }
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ClipbrushZoneTileEntity be) {
        return true;
    }
}
