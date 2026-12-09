package dev.celestia.dungeons;

import java.util.List;

public enum M7Dragon {
    POWER(0xE02B2B, "c20ef06dd60499766ac8ce15d2bea41d2813fe55718864b52dc41cbaae1ea913",
            27, 59, new Point(27, 20, 59), new Point(16, 5, 89)),
    FLAME(0xE87C46, "aace6bb3aa4ccac031168202f6d4532597bcac6351059abd9d10b28610493aeb",
            85, 56, new Point(84, 20, 56), new Point(48, 4, 80)),
    APEX(0x168A16, "816f0073c58703d8d41e55e0a3abb042b73f8c105bc41c2f02ffe33f0383cf0a",
            26, 94, new Point(27, 20, 94), new Point(62, 5, 109)),
    ICE(0x18D2DB, "e4e71671db5f69d2c46a0d72766b249c1236d726782c00a0e22668df5772d4b9",
            85, 94, new Point(85, 20, 94), new Point(41, 5, 108)),
    SOUL(0x8D18DB, "cad8cc982786fb4d40b0b6e64a41f0d9736f9c26affb898f4a7faea88ccf8997",
            56, 125, new Point(56, 20, 124), new Point(24, 5, 92), new Point(88, 5, 92));

    public record Point(int x, int y, int z) {}
    public final int color;
    public final Point aim;
    public final List<Point> stacks;
    private final String texture;
    private final int cueX;
    private final int cueZ;

    M7Dragon(int color, String texture, int cueX, int cueZ, Point aim, Point... stacks) {
        this.color = color;
        this.texture = texture;
        this.cueX = cueX;
        this.cueZ = cueZ;
        this.aim = aim;
        this.stacks = List.of(stacks);
    }

    public static M7Dragon fromFlameCue(double x, double y, double z, int count,
                                      float xSpread, float ySpread, float zSpread,
                                      float xSpeed, float ySpeed, float zSpeed) {
        if (count != 20 || y != 19 || xSpread != 2 || ySpread != 3 || zSpread != 2
                || xSpeed != 0 || ySpeed != 0 || zSpeed != 0
                || x % 1 != 0 || z % 1 != 0) return null;
        for (var dragon : values()) {
            if (Math.abs(x - dragon.cueX) <= 3 && Math.abs(z - dragon.cueZ) <= 3) return dragon;
        }
        return null;
    }

    public static M7Dragon fromTexture(String url) {
        for (var dragon : values()) {
            String path = "://textures.minecraft.net/texture/" + dragon.texture;
            if (url.equals("http" + path) || url.equals("https" + path)) return dragon;
        }
        return null;
    }

    public static boolean phaseAfter(String message, boolean active) {
        return switch (message.strip()) {
            case "[BOSS] Wither King: You... again?", "[BOSS] Wither King: Ohhh?" -> true;
            case "[NPC] Mort: Here, I found this map when I first entered the dungeon." -> false;
            default -> active && !message.stripLeading().startsWith("Team Score:");
        };
    }
}
