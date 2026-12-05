package net.glacier.common.sorted.clipbrush;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Direction;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;

/** One directional opening cut into a Clipbrush shell face. */
public final class ClipbrushPassage {
    public enum Type { ENTRANCE, EXIT }

    public static final int PIXEL_GRID = 16;
    private static final int LEGACY_GRID = 4;

    private final Type type;
    private final Direction face;
    private final int ax, ay, az, bx, by, bz;
    private final int grid;
    private final boolean cellCoordinates;

    /** New passages: exact 1/16-block cells. */
    public ClipbrushPassage(Type type, Direction face, int ax, int ay, int az, int bx, int by, int bz) {
        this(type, face, ax, ay, az, bx, by, bz, PIXEL_GRID, true);
    }

    private ClipbrushPassage(Type type, Direction face, int ax, int ay, int az,
                             int bx, int by, int bz, int grid, boolean cellCoordinates) {
        this.type = type == null ? Type.ENTRANCE : type;
        this.face = face == null ? Direction.NORTH : face;
        this.ax = ax; this.ay = ay; this.az = az;
        this.bx = bx; this.by = by; this.bz = bz;
        this.grid = grid <= 0 ? PIXEL_GRID : grid;
        this.cellCoordinates = cellCoordinates;
    }

    public Type getType() { return type; }
    public Direction getFace() { return face; }
    public int getAX() { return ax; } public int getAY() { return ay; } public int getAZ() { return az; }
    public int getBX() { return bx; } public int getBY() { return by; } public int getBZ() { return bz; }
    public int getGrid() { return grid; }
    public boolean usesCellCoordinates() { return cellCoordinates; }

    /** Local, controller-relative face patch. */
    public AxisAlignedBB getLocalPatch(AxisAlignedBB field) {
        if (field == null) return null;

        double x0, x1, y0, y1, z0, z1;
        if (cellCoordinates) {
            // Each stored tangent coordinate is the lower edge index of one texture pixel cell.
            x0 = Math.min(ax, bx) / (double)grid;
            x1 = (Math.max(ax, bx) + 1) / (double)grid;
            y0 = Math.min(ay, by) / (double)grid;
            y1 = (Math.max(ay, by) + 1) / (double)grid;
            z0 = Math.min(az, bz) / (double)grid;
            z1 = (Math.max(az, bz) + 1) / (double)grid;
        } else {
            // Compatibility: old clicks were quarter-cell centres.
            final double halfCell = 0.5D / grid;
            x0 = Math.min(ax, bx) / (double)grid; x1 = Math.max(ax, bx) / (double)grid;
            y0 = Math.min(ay, by) / (double)grid; y1 = Math.max(ay, by) / (double)grid;
            z0 = Math.min(az, bz) / (double)grid; z1 = Math.max(az, bz) / (double)grid;
            if (face.getAxis() != Direction.Axis.X) { x0 -= halfCell; x1 += halfCell; }
            if (face.getAxis() != Direction.Axis.Y) { y0 -= halfCell; y1 += halfCell; }
            if (face.getAxis() != Direction.Axis.Z) { z0 -= halfCell; z1 += halfCell; }
        }

        x0 = clamp(x0, field.minX, field.maxX); x1 = clamp(x1, field.minX, field.maxX);
        y0 = clamp(y0, field.minY, field.maxY); y1 = clamp(y1, field.minY, field.maxY);
        z0 = clamp(z0, field.minZ, field.maxZ); z1 = clamp(z1, field.minZ, field.maxZ);

        switch (face) {
            case WEST:  x0 = x1 = field.minX; break;
            case EAST:  x0 = x1 = field.maxX; break;
            case DOWN:  y0 = y1 = field.minY; break;
            case UP:    y0 = y1 = field.maxY; break;
            case NORTH: z0 = z1 = field.minZ; break;
            case SOUTH: z0 = z1 = field.maxZ; break;
        }
        return new AxisAlignedBB(x0, y0, z0, x1, y1, z1);
    }

    public AxisAlignedBB getWorldPatch(ClipbrushZoneTileEntity zone, int boundary) {
        if (zone == null) return null;
        AxisAlignedBB local = getLocalPatch(zone.getField(boundary));
        return local == null ? null : local.move(zone.getBlockPos());
    }

    public boolean containsWorldPoint(ClipbrushZoneTileEntity zone, int boundary, Vector3d point, double tolerance) {
        AxisAlignedBB p = getWorldPatch(zone, boundary);
        if (p == null || point == null) return false;
        switch (face.getAxis()) {
            case X:
                return point.y >= p.minY - tolerance && point.y <= p.maxY + tolerance
                        && point.z >= p.minZ - tolerance && point.z <= p.maxZ + tolerance;
            case Y:
                return point.x >= p.minX - tolerance && point.x <= p.maxX + tolerance
                        && point.z >= p.minZ - tolerance && point.z <= p.maxZ + tolerance;
            case Z:
            default:
                return point.x >= p.minX - tolerance && point.x <= p.maxX + tolerance
                        && point.y >= p.minY - tolerance && point.y <= p.maxY + tolerance;
        }
    }

    public CompoundNBT save() {
        CompoundNBT nbt = new CompoundNBT();
        nbt.putString("Type", type.name());
        nbt.putByte("Face", (byte)face.get3DDataValue());
        nbt.putInt("AX", ax); nbt.putInt("AY", ay); nbt.putInt("AZ", az);
        nbt.putInt("BX", bx); nbt.putInt("BY", by); nbt.putInt("BZ", bz);
        nbt.putInt("Grid", grid);
        nbt.putBoolean("Cells", cellCoordinates);
        return nbt;
    }

    public static ClipbrushPassage load(CompoundNBT nbt) {
        if (nbt == null) return null;
        Type type;
        try { type = Type.valueOf(nbt.getString("Type")); }
        catch (IllegalArgumentException ex) { type = Type.ENTRANCE; }
        Direction face = Direction.from3DDataValue(nbt.getByte("Face"));
        boolean hasGrid = nbt.contains("Grid", 3);
        int grid = hasGrid ? Math.max(1, nbt.getInt("Grid")) : LEGACY_GRID;
        boolean cells = hasGrid && nbt.contains("Cells", 1) && nbt.getBoolean("Cells");
        return new ClipbrushPassage(type, face,
                nbt.getInt("AX"), nbt.getInt("AY"), nbt.getInt("AZ"),
                nbt.getInt("BX"), nbt.getInt("BY"), nbt.getInt("BZ"), grid, cells);
    }

    public ClipbrushPassage rotate(Rotation rotation) {
        if (rotation == null || rotation == Rotation.NONE) return this;
        int[] a = cellCoordinates ? rotateCellXZ(ax, az, rotation, face) : rotatePointXZ(ax, az, rotation);
        int[] b = cellCoordinates ? rotateCellXZ(bx, bz, rotation, face) : rotatePointXZ(bx, bz, rotation);
        return new ClipbrushPassage(type, rotateDirection(face, rotation), a[0], ay, a[1], b[0], by, b[1], grid, cellCoordinates);
    }

    public ClipbrushPassage mirror(Mirror mirror) {
        if (mirror == null || mirror == Mirror.NONE) return this;
        int nax=ax, naz=az, nbx=bx, nbz=bz;
        Direction nf = face;
        if (mirror == Mirror.FRONT_BACK) {
            boolean xIsPlane=cellCoordinates&&face.getAxis()==Direction.Axis.X;
            nax=xIsPlane?-ax:(cellCoordinates?-ax-1:-ax);
            nbx=xIsPlane?-bx:(cellCoordinates?-bx-1:-bx);
            if (face == Direction.EAST) nf=Direction.WEST; else if (face == Direction.WEST) nf=Direction.EAST;
        } else if (mirror == Mirror.LEFT_RIGHT) {
            boolean zIsPlane=cellCoordinates&&face.getAxis()==Direction.Axis.Z;
            naz=zIsPlane?-az:(cellCoordinates?-az-1:-az);
            nbz=zIsPlane?-bz:(cellCoordinates?-bz-1:-bz);
            if (face == Direction.NORTH) nf=Direction.SOUTH; else if (face == Direction.SOUTH) nf=Direction.NORTH;
        }
        return new ClipbrushPassage(type,nf,nax,ay,naz,nbx,by,nbz,grid,cellCoordinates);
    }

    private static int[] rotatePointXZ(int x, int z, Rotation r) {
        switch (r) {
            case CLOCKWISE_90: return new int[]{-z, x};
            case CLOCKWISE_180: return new int[]{-x, -z};
            case COUNTERCLOCKWISE_90: return new int[]{z, -x};
            default: return new int[]{x, z};
        }
    }

    /** Rotate lower-edge pixel cells while keeping the face-normal coordinate as an exact plane. */
    private static int[] rotateCellXZ(int x, int z, Rotation r, Direction face) {
        Direction.Axis normal=face.getAxis();
        if(normal==Direction.Axis.Y){
            switch(r){
                case CLOCKWISE_90:return new int[]{-z-1,x};
                case CLOCKWISE_180:return new int[]{-x-1,-z-1};
                case COUNTERCLOCKWISE_90:return new int[]{z,-x-1};
                default:return new int[]{x,z};
            }
        }
        if(normal==Direction.Axis.X){
            switch(r){
                case CLOCKWISE_90:return new int[]{-z-1,x};
                case CLOCKWISE_180:return new int[]{-x,-z-1};
                case COUNTERCLOCKWISE_90:return new int[]{z,-x};
                default:return new int[]{x,z};
            }
        }
        // Z-normal: z is a plane coordinate, x is a tangent cell.
        switch(r){
            case CLOCKWISE_90:return new int[]{-z,x};
            case CLOCKWISE_180:return new int[]{-x-1,-z};
            case COUNTERCLOCKWISE_90:return new int[]{z,-x-1};
            default:return new int[]{x,z};
        }
    }

    private static Direction rotateDirection(Direction d, Rotation r) {
        if (d.getAxis() == Direction.Axis.Y) return d;
        switch (r) {
            case CLOCKWISE_90: return d.getClockWise();
            case CLOCKWISE_180: return d.getOpposite();
            case COUNTERCLOCKWISE_90: return d.getCounterClockWise();
            default: return d;
        }
    }

    private static double clamp(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }
}
