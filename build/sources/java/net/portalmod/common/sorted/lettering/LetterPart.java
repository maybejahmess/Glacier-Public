package net.portalmod.common.sorted.lettering;

import net.minecraft.item.DyeColor;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Direction;

public class LetterPart {
    public String letterId;
    public DyeColor color;
    public int customColor = -1;
    public boolean glowing;
    private boolean rainbow;
    public int scale;
    public int offsetX;
    public int offsetY;
    public Direction face;
    public Direction rotation;

    public LetterPart(String letterId, DyeColor color, boolean glowing, int scale, int offsetX, int offsetY, Direction face) {
        this(letterId, color, glowing, scale, offsetX, offsetY, face, Direction.NORTH);
    }

    public LetterPart(String letterId, DyeColor color, boolean glowing, int scale, int offsetX, int offsetY, Direction face, Direction rotation) {
        this.letterId = letterId == null ? "a" : letterId;
        this.color = color == null ? DyeColor.WHITE : color;
        this.customColor = -1;
        this.glowing = glowing;
        this.rainbow = false;
        this.scale = clamp(scale, 1, 16);
        this.offsetX = clamp(offsetX, -15, 15);
        this.offsetY = clamp(offsetY, -15, 15);
        this.face = face == null ? Direction.NORTH : face;
        this.rotation = horizontal(rotation);
    }

    public LetterPart(String letterId, DyeColor color, int customColor, boolean glowing, int scale, int offsetX, int offsetY, Direction face, Direction rotation) {
        this(letterId, color, glowing, scale, offsetX, offsetY, face, rotation);
        this.customColor = customColor;
    }

    public LetterPart(String letterId, DyeColor color, int customColor, boolean glowing, boolean rainbow, int scale, int offsetX, int offsetY, Direction face, Direction rotation) {
        this(letterId, color, customColor, glowing, scale, offsetX, offsetY, face, rotation);
        this.rainbow = rainbow;
    }



    private static Direction horizontal(Direction direction) {
        if (direction == null || direction.getAxis().isVertical()) return Direction.NORTH;
        return direction;
    }

    public LetterPart copy() {
        return new LetterPart(this.letterId, this.color, this.customColor, this.glowing, this.rainbow, this.scale, this.offsetX, this.offsetY, this.face, this.rotation);
    }

    public LetterPart shifted(int dx, int dy) {
        return new LetterPart(this.letterId, this.color, this.customColor, this.glowing, this.rainbow, this.scale, this.offsetX + dx, this.offsetY + dy, this.face, this.rotation);
    }

    public boolean isRainbow() {
        return this.rainbow;
    }

    public void setRainbow(boolean rainbow) {
        this.rainbow = rainbow;
    }

    public CompoundNBT save() {
        CompoundNBT tag = new CompoundNBT();
        tag.putString("Letter", this.letterId);
        tag.putString("Color", this.color.getName());
        tag.putInt("CustomColor", this.customColor);
        tag.putBoolean("Glowing", this.glowing);
        tag.putBoolean("Rainbow", this.rainbow);
        tag.putInt("Scale", this.scale);
        tag.putInt("OffsetX", this.offsetX);
        tag.putInt("OffsetY", this.offsetY);
        tag.putInt("Face", this.face.ordinal());
        tag.putInt("Rotation", this.rotation.ordinal());
        return tag;
    }

    public static LetterPart load(CompoundNBT tag) {
        String letter = tag.contains("Letter") ? tag.getString("Letter") : "a";
        DyeColor color = DyeColor.byName(tag.getString("Color"), DyeColor.WHITE);
        int customColor = tag.contains("CustomColor") ? tag.getInt("CustomColor") : -1;
        boolean glowing = tag.getBoolean("Glowing");
        boolean rainbow = tag.getBoolean("Rainbow");
        int scale = tag.contains("Scale") ? tag.getInt("Scale") : 16;
        int offsetX = tag.getInt("OffsetX");
        int offsetY = tag.getInt("OffsetY");
        Direction face = Direction.from3DDataValue(tag.getInt("Face"));
        Direction rotation = tag.contains("Rotation") ? Direction.from3DDataValue(tag.getInt("Rotation")) : Direction.NORTH;
        return new LetterPart(letter, color, customColor, glowing, rainbow, scale, offsetX, offsetY, face, rotation);
    }

    public boolean overlaps(LetterPart other) {
        if (other == null || this.face != other.face) return false;

        HitBounds a = this.getHitBounds();
        HitBounds b = other.getHitBounds();

        return a.minX < b.maxX && a.maxX > b.minX && a.minY < b.maxY && a.maxY > b.minY;
    }

    public boolean containsPixel(int x, int y) {
        HitBounds bounds = getHitBounds();
        return x >= bounds.minX && x < bounds.maxX && y >= bounds.minY && y < bounds.maxY;
    }
    public HitBounds getHitBounds() {
        HitInsets insets = HitInsets.forLetter(this.letterId);

        // Regular letters only get the reduced/custom hitbox at 16x16 and 8x8.
        if (!insets.symbolGrid && this.scale != 16 && this.scale != 8) {
            return fullSquareBounds();
        }

        int minX;
        int maxX;
        int minY;
        int maxY;

        if (this.scale == 16) {
            minX = insets.left;
            maxX = 16 - insets.right;
            minY = insets.bottom;
            maxY = 16 - insets.top;
        } else {
            minX = scaledCoordinate(insets.left, this.scale);
            maxX = scaledCoordinate(16 - insets.right, this.scale);
            minY = scaledCoordinate(insets.bottom, this.scale);
            maxY = scaledCoordinate(16 - insets.top, this.scale);
        }

        if (maxX <= minX) {
            int center = scaledCoordinate(insets.left + (16 - insets.right), this.scale * 2) / 2;
            minX = clamp(center, 0, Math.max(0, this.scale - 1));
            maxX = minX + 1;
        }

        if (maxY <= minY) {
            int center = scaledCoordinate(insets.bottom + (16 - insets.top), this.scale * 2) / 2;
            minY = clamp(center, 0, Math.max(0, this.scale - 1));
            maxY = minY + 1;
        }

        return new HitBounds(
                this.offsetX + minX,
                this.offsetY + minY,
                this.offsetX + maxX,
                this.offsetY + maxY
        );
    }

    private HitBounds fullSquareBounds() {
        return new HitBounds(
                this.offsetX,
                this.offsetY,
                this.offsetX + this.scale,
                this.offsetY + this.scale
        );
    }

    public static int[] getPlacementAnchor(String letterId, int scale) {
        scale = clamp(scale, 1, 16);

        HitInsets insets = HitInsets.forLetter(letterId);
        if (!insets.symbolGrid) {
            return new int[] {scale / 2, scale / 2};
        }

        HitBounds local = getLocalHitBounds(letterId, scale);
        int anchorX = clamp((local.minX + local.maxX - 1) / 2, 0, Math.max(0, scale - 1));
        int anchorY = clamp((local.minY + local.maxY - 1) / 2, 0, Math.max(0, scale - 1));
        return new int[] {anchorX, anchorY};
    }

    private static HitBounds getLocalHitBounds(String letterId, int scale) {
        scale = clamp(scale, 1, 16);
        HitInsets insets = HitInsets.forLetter(letterId);

        int minX;
        int maxX;
        int minY;
        int maxY;

        if (scale == 16) {
            minX = insets.left;
            maxX = 16 - insets.right;
            minY = insets.bottom;
            maxY = 16 - insets.top;
        } else {
            minX = scaledCoordinate(insets.left, scale);
            maxX = scaledCoordinate(16 - insets.right, scale);
            minY = scaledCoordinate(insets.bottom, scale);
            maxY = scaledCoordinate(16 - insets.top, scale);
        }

        if (maxX <= minX) {
            int center = scaledCoordinate(insets.left + (16 - insets.right), scale * 2) / 2;
            minX = clamp(center, 0, Math.max(0, scale - 1));
            maxX = minX + 1;
        }

        if (maxY <= minY) {
            int center = scaledCoordinate(insets.bottom + (16 - insets.top), scale * 2) / 2;
            minY = clamp(center, 0, Math.max(0, scale - 1));
            maxY = minY + 1;
        }

        return new HitBounds(minX, minY, maxX, maxY);
    }



    private static int scaledCoordinate(int baseCoordinate, int scale) {
        return clamp(Math.round((baseCoordinate * scale) / 16.0F), 0, scale);
    }

    public static final class HitBounds {
        public final int minX;
        public final int minY;
        public final int maxX;
        public final int maxY;

        private HitBounds(int minX, int minY, int maxX, int maxY) {
            this.minX = minX;
            this.minY = minY;
            this.maxX = Math.max(minX + 1, maxX);
            this.maxY = Math.max(minY + 1, maxY);
        }
    }

    private static final class HitInsets {
        final int left;
        final int right;
        final int top;
        final int bottom;
        final boolean symbolGrid;

        HitInsets(int left, int right, int top, int bottom) {
            this(left, right, top, bottom, false);
        }

        HitInsets(int left, int right, int top, int bottom, boolean symbolGrid) {
            this.left = left;
            this.right = right;
            this.top = top;
            this.bottom = bottom;
            this.symbolGrid = symbolGrid;
        }

        static HitInsets forLetter(String letterId) {
            if (letterId == null) return NONE;

            switch (letterId) {
                case "lowercase_a": return lrTop(4, 5);
                case "b": return lr(2);
                case "lowercase_b": return lr(3);
                case "c": return lr(1);
                case "lowercase_c": return lrTop(3, 5);
                case "d": return lr(2);
                case "lowercase_d": return lr(3);
                case "e": return lr(2);
                case "lowercase_e": return lrTop(3, 5);
                case "f": return lr(2);
                case "lowercase_f": return lr(4);
                case "g": return lr(1);
                case "lowercase_g": return lrTop(3, 3);
                case "h": return lr(2);
                case "lowercase_h": return lr(3);
                case "i": return lr(3);
                case "lowercase_i": return new HitInsets(7, 7, 3, 0);
                case "j": return lr(3);
                case "lowercase_j": return new HitInsets(4, 4, 2, 0);
                case "k": return lr(3);
                case "lowercase_k": return lr(4);
                case "l": return lr(3);
                case "lowercase_l": return lr(5);
                case "m": return lr(1);
                case "lowercase_m": return lrTop(3, 5);
                case "n": return lr(1);
                case "lowercase_n": return lrTop(3, 5);
                case "lowercase_o": return lrTop(3, 6);
                case "p": return lr(2);
                case "lowercase_p": return new HitInsets(3, 3, 2, 0);
                case "lowercase_q": return new HitInsets(3, 3, 2, 0);
                case "r": return lr(2);
                case "lowercase_r": return lrTop(4, 5);
                case "s": return lr(2);
                case "lowercase_s": return lrTop(3, 5);
                case "t": return lr(2);
                case "lowercase_t": return lr(4);
                case "u": return lr(1);
                case "lowercase_u": return lrTop(3, 6);
                case "v": return lr(1);
                case "lowercase_v": return lrTop(3, 6);
                case "w": return lr(1);
                case "lowercase_w": return lrTop(2, 6);
                case "x": return lr(1);
                case "lowercase_x": return lrTop(3, 6);
                case "y": return lr(2);
                case "lowercase_y": return new HitInsets(4, 4, 4, 0);
                case "z": return lr(1);
                case "lowercase_z": return lrTop(3, 5);

                case "exclamation": return symbol(7, 7, 0, 0);
                case "question": return symbol(4, 3, 0, 0);
                case "full_stop": return symbol(6, 6, 12, 0);
                case "comma": return symbol(6, 6, 11, 0);
                case "addition": return symbol(3, 3, 3, 3);
                case "subtract": return symbol(3, 3, 7, 7);
                case "equal": return symbol(2, 2, 4, 4);
                case "underscore": return symbol(0, 0, 14, 0);
                case "hashtag": return symbol(2, 2, 1, 1);
                case "left_bracket": return symbol(5, 5, 0, 0);
                case "right_bracket": return symbol(5, 5, 0, 0);
                case "middlescore": return symbol(0, 0, 7, 7);
                case "upperscore": return symbol(0, 0, 0, 14);
                                case "left_paranthesis": return NONE;
                                case "right_paranthesis": return NONE;
                                case "less_than": return NONE;
                                case "greater_than": return NONE;
                                case "bar": return NONE;
                                case "colon": return NONE;
                                case "semicolon": return NONE;
                                case "slash": return NONE;
                                case "backward_slash": return NONE;
                                case "left_brace": return NONE;
                                case "right_brace": return NONE;
                                case "apostrophe": return NONE;
                                case "quotation": return NONE;
                default: return NONE;
            }
        }

        private static HitInsets lr(int amount) {
            return new HitInsets(amount, amount, 0, 0);
        }

        private static HitInsets lrTop(int lr, int top) {
            return new HitInsets(lr, lr, top, 0);
        }

        private static HitInsets symbol(int left, int right, int top, int bottom) {
            return new HitInsets(left, right, top, bottom, true);
        }

        private static final HitInsets NONE = new HitInsets(0, 0, 0, 0);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
