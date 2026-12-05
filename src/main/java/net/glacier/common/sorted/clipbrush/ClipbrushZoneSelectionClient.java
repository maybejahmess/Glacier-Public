package net.glacier.common.sorted.clipbrush;

import net.glacier.network.ClipbrushNetwork;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;

/** Trigger-style Clipbrush selector with independently snapshotted quarter-block corners. */
public final class ClipbrushZoneSelectionClient {
    public static final int MAX_FIELD_SIZE = 64;
    public static final int MAX_DISTANCE_FROM_BLOCK = 64;
    private static final int MAX_Q = (MAX_DISTANCE_FROM_BLOCK - 1) * 4;
    private static final int MAX_SIZE_Q = (MAX_FIELD_SIZE - 1) * 4;
    private static final int MAX_P = MAX_DISTANCE_FROM_BLOCK * ClipbrushPassage.PIXEL_GRID;

    public enum Mode { BOUNDARY, PASSAGE }
    public enum PassageSnap {
        FULL(16, "Full"),
        HALF(8, "Half"),
        QUARTER(4, "Quarter"),
        PIXEL(1, "Pixel");

        private final int pixels;
        private final String label;

        PassageSnap(int pixels, String label) {
            this.pixels = pixels;
            this.label = label;
        }

        public int pixels() { return pixels; }
        public String label() { return label; }
    }

    private static ClipbrushZoneTileEntity selected;
    private static int sx,sy,sz,ex,ey,ez;
    private static boolean hasCandidate;
    private static boolean selectingEnd;
    private static int boundaryIndex;
    private static Mode mode = Mode.BOUNDARY;
    private static ClipbrushPassage.Type passageType = ClipbrushPassage.Type.ENTRANCE;
    private static int passageIndex;
    private static Direction passageFace = Direction.NORTH;
    private static Direction candidateFace = Direction.NORTH;
    private static PassageSnap passageSnap = PassageSnap.FULL;
    private static int candidateRawX,candidateRawY,candidateRawZ;
    private static int startRawX,startRawY,startRawZ;
    private static int startMinX,startMinY,startMinZ,startMaxX,startMaxY,startMaxZ;

    private ClipbrushZoneSelectionClient() {}
    public static boolean isSelecting(){
        if (selected == null) return false;
        if (selected.isRemoved() || selected.getLevel() == null
                || selected.getLevel().getBlockEntity(selected.getBlockPos()) != selected) {
            stopSelecting();
            return false;
        }
        return true;
    }
    public static boolean isSelecting(ClipbrushZoneTileEntity z){return selected==z;}
    public static ClipbrushZoneTileEntity selected(){return selected;}
    public static Mode mode(){return mode;}
    public static boolean isPassageSelecting(){return isSelecting()&&mode==Mode.PASSAGE;}

    public static void startSelecting(ClipbrushZoneTileEntity zone, int boundary){
        selected=zone;boundaryIndex=Math.max(0,Math.min(zone.getBoundaryCount()-1,boundary));
        mode=Mode.BOUNDARY;passageIndex=0;passageType=ClipbrushPassage.Type.ENTRANCE;
        hasCandidate=false;selectingEnd=false;
    }
    public static void startSelecting(ClipbrushZoneTileEntity zone){startSelecting(zone,0);}
    public static void startPassageSelecting(ClipbrushZoneTileEntity zone,int boundary,ClipbrushPassage.Type type,int index){
        selected=zone;boundaryIndex=Math.max(0,Math.min(zone.getBoundaryCount()-1,boundary));
        mode=Mode.PASSAGE;passageType=type==null?ClipbrushPassage.Type.ENTRANCE:type;
        passageIndex=Math.max(0,index);hasCandidate=false;selectingEnd=false;
        passageSnap=PassageSnap.FULL;
        candidateRawX=candidateRawY=candidateRawZ=0;
        startRawX=startRawY=startRawZ=0;
        startMinX=startMinY=startMinZ=startMaxX=startMaxY=startMaxZ=0;
    }
    public static int boundaryIndex(){return boundaryIndex;}
    public static ClipbrushPassage.Type passageType(){return passageType;}
    public static int passageIndex(){return passageIndex;}
    public static PassageSnap passageSnap(){return passageSnap;}

    /** Scroll toward finer cells with +1 and toward larger cells with -1. */
    public static PassageSnap changePassageSnap(int direction){
        PassageSnap[] values=PassageSnap.values();
        int next=Math.max(0,Math.min(values.length-1,passageSnap.ordinal()+Integer.signum(direction)));
        if(next==passageSnap.ordinal())return passageSnap;
        passageSnap=values[next];
        if(mode==Mode.PASSAGE){
            if(selectingEnd){
                int[] range=passageCellRange(passageFace,startRawX,startRawY,startRawZ,passageSnap.pixels());
                startMinX=range[0];startMinY=range[1];startMinZ=range[2];
                startMaxX=range[3];startMaxY=range[4];startMaxZ=range[5];
                sx=startMinX;sy=startMinY;sz=startMinZ;
                ex=startMaxX;ey=startMaxY;ez=startMaxZ;
                hasCandidate=true;
            }else if(hasCandidate){
                int[] range=passageCellRange(candidateFace,candidateRawX,candidateRawY,candidateRawZ,passageSnap.pixels());
                applyRange(range);
            }
        }
        return passageSnap;
    }

    /** True only for the saved Entrance/Exit slot currently being redrawn. */
    public static boolean isEditingPassageSlot(ClipbrushZoneTileEntity zone, int boundary,
                                               ClipbrushPassage.Type type, int index) {
        return isPassageSelecting() && selected == zone && boundaryIndex == boundary
                && passageType == type && passageIndex == index;
    }

    public static void updateSelectedQuarter(int x,int y,int z){
        if(mode!=Mode.BOUNDARY)return;
        if(selected==null){stopSelecting();return;}
        if(selected.isRemoved()){abort();return;}
        x=clamp(x,-MAX_Q,MAX_Q);y=clamp(y,-MAX_Q,MAX_Q);z=clamp(z,-MAX_Q,MAX_Q);
        if(selectingEnd){
            ex=clamp(x,Math.max(-MAX_Q,sx-MAX_SIZE_Q),Math.min(MAX_Q,sx+MAX_SIZE_Q));
            ey=clamp(y,Math.max(-MAX_Q,sy-MAX_SIZE_Q),Math.min(MAX_Q,sy+MAX_SIZE_Q));
            ez=clamp(z,Math.max(-MAX_Q,sz-MAX_SIZE_Q),Math.min(MAX_Q,sz+MAX_SIZE_Q));
        }else{sx=x;sy=y;sz=z;ex=x;ey=y;ez=z;}
        hasCandidate=true;
    }

    public static boolean updatePassageCandidate(Direction face,int x,int y,int z){
        if(mode!=Mode.PASSAGE||selected==null||face==null)return false;
        if(selected.isRemoved()){abort();return false;}
        if(selectingEnd&&face!=passageFace)return false;
        candidateFace=face;
        x=clamp(x,-MAX_P,MAX_P);y=clamp(y,-MAX_P,MAX_P);z=clamp(z,-MAX_P,MAX_P);
        candidateRawX=x;candidateRawY=y;candidateRawZ=z;
        int[] range=passageCellRange(face,x,y,z,passageSnap.pixels());
        if(selectingEnd){
            sx=Math.min(startMinX,range[0]);sy=Math.min(startMinY,range[1]);sz=Math.min(startMinZ,range[2]);
            ex=Math.max(startMaxX,range[3]);ey=Math.max(startMaxY,range[4]);ez=Math.max(startMaxZ,range[5]);
        }else{
            applyRange(range);
        }
        hasCandidate=true;
        return true;
    }

    public static void confirmSelection(){
        if(selected==null||!hasCandidate)return;
        if(!selectingEnd){
            selectingEnd=true;
            if(mode==Mode.PASSAGE){
                passageFace=candidateFace;
                startRawX=candidateRawX;startRawY=candidateRawY;startRawZ=candidateRawZ;
                startMinX=sx;startMinY=sy;startMinZ=sz;
                startMaxX=ex;startMaxY=ey;startMaxZ=ez;
            }else{
                ex=sx;ey=sy;ez=sz;
            }
            return;
        }
        if(mode==Mode.PASSAGE){
            ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.EndPassageSelectionPacket(
                    selected.getBlockPos(),boundaryIndex,passageType,passageIndex,passageFace,sx,sy,sz,ex,ey,ez));
        }else{
            ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.EndSelectionPacket(
                    selected.getBlockPos(),boundaryIndex,sx,sy,sz,ex,ey,ez));
        }
        stopSelecting();
    }
    public static void abort(){if(selected!=null)ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.AbortSelectionPacket(selected.getBlockPos()));stopSelecting();}
    public static void stopSelecting(){
        selected=null;boundaryIndex=0;hasCandidate=false;selectingEnd=false;mode=Mode.BOUNDARY;passageIndex=0;
        passageFace=Direction.NORTH;candidateFace=Direction.NORTH;passageSnap=PassageSnap.FULL;
        candidateRawX=candidateRawY=candidateRawZ=0;startRawX=startRawY=startRawZ=0;
        startMinX=startMinY=startMinZ=startMaxX=startMaxY=startMaxZ=0;
    }
    public static AxisAlignedBB getBox(){if(mode!=Mode.BOUNDARY||!hasCandidate)return null;int ax=selectingEnd?ex:sx,ay=selectingEnd?ey:sy,az=selectingEnd?ez:sz;return box(sx,sy,sz,ax,ay,az);}
    public static ClipbrushPassage getPassagePreview(){
        if(mode!=Mode.PASSAGE||!hasCandidate)return null;
        Direction face=selectingEnd?passageFace:candidateFace;
        return new ClipbrushPassage(passageType,face,sx,sy,sz,ex,ey,ez);
    }
    public static boolean hasFractionalSelection(){return hasCandidate&&(((sx|sy|sz|(selectingEnd?ex:sx)|(selectingEnd?ey:sy)|(selectingEnd?ez:sz))&3)!=0);}

    private static int[] passageCellRange(Direction face,int x,int y,int z,int step){
        int minX=x,minY=y,minZ=z,maxX=x,maxY=y,maxZ=z;
        if(face.getAxis()!=Direction.Axis.X){minX=snapCell(x,step);maxX=minX+step-1;}
        if(face.getAxis()!=Direction.Axis.Y){minY=snapCell(y,step);maxY=minY+step-1;}
        if(face.getAxis()!=Direction.Axis.Z){minZ=snapCell(z,step);maxZ=minZ+step-1;}
        return new int[]{minX,minY,minZ,maxX,maxY,maxZ};
    }

    private static int snapCell(int value,int step){
        if(step<=1)return value;
        return Math.floorDiv(value,step)*step;
    }

    private static void applyRange(int[] range){
        sx=range[0];sy=range[1];sz=range[2];ex=range[3];ey=range[4];ez=range[5];
    }

    private static AxisAlignedBB box(int ax,int ay,int az,int bx,int by,int bz){return new AxisAlignedBB(Math.min(ax,bx)/4.0D,Math.min(ay,by)/4.0D,Math.min(az,bz)/4.0D,Math.max(ax,bx)/4.0D+1.0D,Math.max(ay,by)/4.0D+1.0D,Math.max(az,bz)/4.0D+1.0D);}
    private static int clamp(int v,int min,int max){return Math.max(min,Math.min(max,v));}
}
