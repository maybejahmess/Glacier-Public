package net.glacier.client.compat;

import net.glacier.network.GlacierNetwork;
import net.portalmod.common.sorted.portal.PortalEnd;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optional reflection-only bridge for Customizable PortalGun Skins (CPGS).
 *
 * Normal two-end Portal Guns remain entirely on CPGS's own relay. Tri-Shot guns,
 * however, synchronize all three portal appearances over Glacier's Minecraft
 * channel so every client keys Primary/Secondary/Tertiary to the exact same
 * owner/root UUID instead of splitting one gun across two unrelated relays.
 */
public final class CustomizablePortalGunSkinsCompat {
    private static final String RELAY_CLASS = "com.openai.portalmodskinsearch.relay.RelaySkinSync";
    private static final String OVERRIDE_SETTINGS_CLASS = "com.openai.portalmodskinsearch.config.PortalColorOverrideSettings";
    private static final String PORTAL_SKIN_SETTINGS_CLASS = "com.openai.portalmodskinsearch.portal.PortalSkinSettings";
    private static final String PORTAL_SKIN_CATALOG_CLASS = "com.openai.portalmodskinsearch.portal.PortalSkinCatalog";

    private static volatile boolean resolved;
    private static volatile Method getLocalPortalRgb;
    private static volatile Method overrideEnabled;
    private static volatile Method getPrimaryRgb;
    private static volatile Method getSecondaryRgb;
    private static volatile Method portalSkinSettingsGet;
    private static volatile Method portalSkinCatalogGet;

    /** Roots that genuinely belong to this Minecraft client because it owns the gun item. */
    private static final Set<UUID> LOCAL_TRI_SHOT_ROOTS = ConcurrentHashMap.newKeySet();

    /** Normal/two-end Portal Gun UUIDs genuinely owned by this Minecraft client. */
    private static final Set<UUID> LOCAL_PORTAL_GUN_ROOTS = ConcurrentHashMap.newKeySet();

    /** Server-relayed CPGS appearance for every Tri-Shot root. */
    private static final Map<UUID, TriShotAppearance> SYNCED_TRI_SHOT = new ConcurrentHashMap<>();

    /** Server-relayed CPGS appearance for ordinary Portal Gun UUIDs. */
    private static final Map<UUID, PortalGunAppearance> SYNCED_PORTAL_GUN = new ConcurrentHashMap<>();

    /** Last payload sent by this client per owned Tri-Shot root; prevents inventoryTick spam. */
    private static final Map<UUID, String> LAST_SENT = new ConcurrentHashMap<>();

    /** Last payload sent by this client per owned normal Portal Gun. */
    private static final Map<UUID, String> LAST_SENT_PORTAL_GUN = new ConcurrentHashMap<>();

    private CustomizablePortalGunSkinsCompat() {}

    @Nullable
    public static Integer getLocalPortalRgb(PortalEnd end) {
        if (end == null) return null;
        resolve();
        Method method = getLocalPortalRgb;
        if (method == null) return null;
        try {
            Object value = method.invoke(null, end);
            return value instanceof Integer ? (Integer) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Local Tertiary RGB, matching CPGS's local enabled/animated semantics. */
    @Nullable
    public static Integer getTertiaryPortalRgb() {
        if (!isPortalColorOverrideEnabled()) return null;
        Object skin = getTertiarySkinDefinition();
        Integer animated = colorAt(skin);
        return animated != null ? animated : TriShotCpgsSettings.getTertiaryRgb();
    }

    @Nullable
    public static Object getTertiarySkinDefinition() {
        return resolveSkin(TriShotCpgsSettings.getTertiarySkinId());
    }

    /** Marks a root as local and publishes all three current CPGS channels if needed. */
    public static void rememberLocalTriShotRoot(UUID root) {
        if (root == null) return;
        LOCAL_TRI_SHOT_ROOTS.add(root);
        sendLocalTriShotAppearanceIfChanged(root, false);
    }

    public static boolean isLocalTriShotRoot(UUID root) {
        return root != null && LOCAL_TRI_SHOT_ROOTS.contains(root);
    }

    /** Marks an ordinary Portal Gun UUID as local and publishes its two CPGS channels if needed. */
    public static void rememberLocalPortalGunRoot(UUID root) {
        if (root == null) return;
        LOCAL_PORTAL_GUN_ROOTS.add(root);
        sendLocalPortalGunAppearanceIfChanged(root, false);
    }

    /** True when the optional CPGS classes/settings are actually present. */
    public static boolean isAvailable() {
        resolve();
        return getLocalPortalRgb != null || portalSkinSettingsGet != null || overrideEnabled != null;
    }

    /** Called whenever any Primary/Secondary/Tertiary CPGS setting changes. */
    public static void onPortalSettingsChanged() {
        for (UUID root : LOCAL_TRI_SHOT_ROOTS) {
            sendLocalTriShotAppearanceIfChanged(root, true);
        }
        for (UUID root : LOCAL_PORTAL_GUN_ROOTS) {
            sendLocalPortalGunAppearanceIfChanged(root, true);
        }
    }

    /** Backwards-compatible name used by existing Tertiary settings code. */
    public static void onTertiarySettingsChanged() {
        onPortalSettingsChanged();
    }

    private static void sendLocalPortalGunAppearanceIfChanged(UUID root, boolean force) {
        if (root == null || !isAvailable()) return;

        boolean enabled = isPortalColorOverrideEnabled();
        int primaryRgb = getConfiguredPortalRgb(PortalEnd.PRIMARY, 0x0593F7);
        int secondaryRgb = getConfiguredPortalRgb(PortalEnd.SECONDARY, 0xFC962D);
        String primarySkin = getLocalPortalSkinId(PortalEnd.PRIMARY);
        String secondarySkin = getLocalPortalSkinId(PortalEnd.SECONDARY);

        String signature = enabled + ":" + primaryRgb + ":" + secondaryRgb
                + ":" + primarySkin + ":" + secondarySkin;
        if (!force && signature.equals(LAST_SENT_PORTAL_GUN.get(root))) return;
        LAST_SENT_PORTAL_GUN.put(root, signature);

        GlacierNetwork.sendPortalGunCpgsAppearance(root, enabled,
                primaryRgb, secondaryRgb, primarySkin, secondarySkin);
    }

    private static void sendLocalTriShotAppearanceIfChanged(UUID root, boolean force) {
        if (root == null) return;

        boolean enabled = isPortalColorOverrideEnabled();
        int primaryRgb = getConfiguredPortalRgb(PortalEnd.PRIMARY, 0x0593F7);
        int secondaryRgb = getConfiguredPortalRgb(PortalEnd.SECONDARY, 0xFC962D);
        int tertiaryRgb = TriShotCpgsSettings.getTertiaryRgb() & 0xFFFFFF;
        String primarySkin = getLocalPortalSkinId(PortalEnd.PRIMARY);
        String secondarySkin = getLocalPortalSkinId(PortalEnd.SECONDARY);
        String tertiarySkin = TriShotCpgsSettings.getTertiarySkinId();

        String signature = enabled + ":" + primaryRgb + ":" + secondaryRgb + ":" + tertiaryRgb
                + ":" + primarySkin + ":" + secondarySkin + ":" + tertiarySkin;
        if (!force && signature.equals(LAST_SENT.get(root))) return;
        LAST_SENT.put(root, signature);

        GlacierNetwork.sendTriShotCpgsAppearance(root, enabled,
                primaryRgb, secondaryRgb, tertiaryRgb,
                primarySkin, secondarySkin, tertiarySkin);
    }

    /** Clientbound application point for Glacier's authoritative Tri-Shot CPGS sync. */
    public static void applySyncedTriShotAppearance(UUID root, boolean enabled,
                                                     int primaryRgb, int secondaryRgb, int tertiaryRgb,
                                                     String primarySkin, String secondarySkin, String tertiarySkin) {
        if (root == null) return;
        SYNCED_TRI_SHOT.put(root, new TriShotAppearance(enabled,
                primaryRgb, secondaryRgb, tertiaryRgb,
                primarySkin, secondarySkin, tertiarySkin));
    }

    /** Clientbound application point for ordinary Portal Gun CPGS sync. */
    public static void applySyncedPortalGunAppearance(UUID root, boolean enabled,
                                                       int primaryRgb, int secondaryRgb,
                                                       String primarySkin, String secondarySkin) {
        if (root == null) return;
        SYNCED_PORTAL_GUN.put(root, new PortalGunAppearance(enabled,
                primaryRgb, secondaryRgb, primarySkin, secondarySkin));
    }

    public static boolean hasSyncedPortalGunAppearance(UUID root) {
        return root != null && SYNCED_PORTAL_GUN.containsKey(root);
    }

    @Nullable
    public static Integer getSyncedPortalGunRgb(UUID root, PortalEnd end) {
        if (root == null || (end != PortalEnd.PRIMARY && end != PortalEnd.SECONDARY)) return null;
        PortalGunAppearance appearance = SYNCED_PORTAL_GUN.get(root);
        if (appearance == null || !appearance.enabled) return null;
        String skinId = appearance.skinId(end);
        Integer animated = colorAt(resolveSkin(skinId));
        return animated != null ? animated : appearance.rgb(end);
    }

    @Nullable
    public static Object getSyncedPortalGunSkinDefinition(UUID root, PortalEnd end) {
        if (root == null || (end != PortalEnd.PRIMARY && end != PortalEnd.SECONDARY)) return null;
        PortalGunAppearance appearance = SYNCED_PORTAL_GUN.get(root);
        if (appearance == null || !appearance.enabled) return null;
        return resolveSkin(appearance.skinId(end));
    }

    /** Returns the synchronized RGB for Tri-Shot portal slot 1/2/3. */
    @Nullable
    public static Integer getSyncedTriShotPortalRgb(UUID root, int slot) {
        if (root == null || slot < 1 || slot > 3) return null;
        TriShotAppearance appearance = SYNCED_TRI_SHOT.get(root);

        if (appearance == null && isLocalTriShotRoot(root)) {
            if (!isPortalColorOverrideEnabled()) return null;
            String skinId = slot == 1 ? getLocalPortalSkinId(PortalEnd.PRIMARY)
                    : slot == 2 ? getLocalPortalSkinId(PortalEnd.SECONDARY)
                    : TriShotCpgsSettings.getTertiarySkinId();
            Integer animated = colorAt(resolveSkin(skinId));
            if (animated != null) return animated;
            if (slot == 1) return getConfiguredPortalRgb(PortalEnd.PRIMARY, 0x0593F7);
            if (slot == 2) return getConfiguredPortalRgb(PortalEnd.SECONDARY, 0xFC962D);
            return TriShotCpgsSettings.getTertiaryRgb() & 0xFFFFFF;
        }

        if (appearance == null || !appearance.enabled) return null;
        String skinId = appearance.skinId(slot);
        Integer animated = colorAt(resolveSkin(skinId));
        return animated != null ? animated : appearance.rgb(slot);
    }

    /** Returns the synchronized CPGS skin definition for Tri-Shot portal slot 1/2/3. */
    @Nullable
    public static Object getSyncedTriShotSkinDefinition(UUID root, int slot) {
        if (root == null || slot < 1 || slot > 3) return null;
        TriShotAppearance appearance = SYNCED_TRI_SHOT.get(root);

        if (appearance == null && isLocalTriShotRoot(root)) {
            if (!isPortalColorOverrideEnabled()) return null;
            String skinId = slot == 1 ? getLocalPortalSkinId(PortalEnd.PRIMARY)
                    : slot == 2 ? getLocalPortalSkinId(PortalEnd.SECONDARY)
                    : TriShotCpgsSettings.getTertiarySkinId();
            return resolveSkin(skinId);
        }

        if (appearance == null || !appearance.enabled) return null;
        return resolveSkin(appearance.skinId(slot));
    }

    /** Compatibility wrappers retained for older call sites. */
    @Nullable
    public static Integer getSyncedTertiaryPortalRgb(UUID root) {
        return getSyncedTriShotPortalRgb(root, 3);
    }

    @Nullable
    public static Object getSyncedTertiarySkinDefinition(UUID root) {
        return getSyncedTriShotSkinDefinition(root, 3);
    }

    public static boolean isPortalColorOverrideEnabled() {
        resolve();
        if (overrideEnabled == null) return false;
        try {
            Object value = overrideEnabled.invoke(null);
            return value instanceof Boolean && (Boolean) value;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static int getConfiguredPortalRgb(PortalEnd end, int fallback) {
        resolve();
        Method method = end == PortalEnd.PRIMARY ? getPrimaryRgb : getSecondaryRgb;
        if (method == null) return fallback & 0xFFFFFF;
        try {
            Object value = method.invoke(null);
            return value instanceof Integer ? ((Integer) value) & 0xFFFFFF : fallback & 0xFFFFFF;
        } catch (Throwable ignored) {
            return fallback & 0xFFFFFF;
        }
    }

    private static String getLocalPortalSkinId(PortalEnd end) {
        resolve();
        if (portalSkinSettingsGet == null || end == null) return "";
        try {
            Object value = portalSkinSettingsGet.invoke(null, end);
            return value instanceof String ? ((String) value).trim() : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    @Nullable
    private static Object resolveSkin(String id) {
        resolve();
        if (id == null || id.trim().isEmpty() || portalSkinCatalogGet == null) return null;
        try {
            return portalSkinCatalogGet.invoke(null, id.trim());
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    private static Integer colorAt(@Nullable Object skin) {
        if (skin == null) return null;
        try {
            Method colorAt = skin.getClass().getMethod("colorAt", long.class);
            Object rgb = colorAt.invoke(skin, System.currentTimeMillis());
            return rgb instanceof Integer ? ((Integer) rgb) & 0xFFFFFF : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void resolve() {
        if (resolved) return;
        synchronized (CustomizablePortalGunSkinsCompat.class) {
            if (resolved) return;
            ClassLoader loader = CustomizablePortalGunSkinsCompat.class.getClassLoader();
            try {
                Class<?> relay = Class.forName(RELAY_CLASS, false, loader);
                getLocalPortalRgb = relay.getMethod("getLocalPortalRgb", PortalEnd.class);
                getLocalPortalRgb.setAccessible(true);
            } catch (Throwable ignored) {
                getLocalPortalRgb = null;
            }
            try {
                Class<?> settings = Class.forName(OVERRIDE_SETTINGS_CLASS, false, loader);
                overrideEnabled = settings.getMethod("isEnabled");
                getPrimaryRgb = settings.getMethod("getPrimaryRgb");
                getSecondaryRgb = settings.getMethod("getSecondaryRgb");
                overrideEnabled.setAccessible(true);
                getPrimaryRgb.setAccessible(true);
                getSecondaryRgb.setAccessible(true);
            } catch (Throwable ignored) {
                overrideEnabled = null;
                getPrimaryRgb = null;
                getSecondaryRgb = null;
            }
            try {
                Class<?> settings = Class.forName(PORTAL_SKIN_SETTINGS_CLASS, false, loader);
                portalSkinSettingsGet = settings.getMethod("getSkinId", PortalEnd.class);
                portalSkinSettingsGet.setAccessible(true);
            } catch (Throwable ignored) {
                portalSkinSettingsGet = null;
            }
            try {
                Class<?> catalog = Class.forName(PORTAL_SKIN_CATALOG_CLASS, false, loader);
                portalSkinCatalogGet = catalog.getMethod("get", String.class);
                portalSkinCatalogGet.setAccessible(true);
            } catch (Throwable ignored) {
                portalSkinCatalogGet = null;
            }
            resolved = true;
        }
    }

    private static final class PortalGunAppearance {
        private final boolean enabled;
        private final int primaryRgb;
        private final int secondaryRgb;
        private final String primarySkin;
        private final String secondarySkin;

        private PortalGunAppearance(boolean enabled, int primaryRgb, int secondaryRgb,
                                    String primarySkin, String secondarySkin) {
            this.enabled = enabled;
            this.primaryRgb = primaryRgb & 0xFFFFFF;
            this.secondaryRgb = secondaryRgb & 0xFFFFFF;
            this.primarySkin = clean(primarySkin);
            this.secondarySkin = clean(secondarySkin);
        }

        private int rgb(PortalEnd end) {
            return end == PortalEnd.PRIMARY ? primaryRgb : secondaryRgb;
        }

        private String skinId(PortalEnd end) {
            return end == PortalEnd.PRIMARY ? primarySkin : secondarySkin;
        }

        private static String clean(String value) {
            return value == null ? "" : value.trim();
        }
    }

    private static final class TriShotAppearance {
        private final boolean enabled;
        private final int primaryRgb;
        private final int secondaryRgb;
        private final int tertiaryRgb;
        private final String primarySkin;
        private final String secondarySkin;
        private final String tertiarySkin;

        private TriShotAppearance(boolean enabled,
                                  int primaryRgb, int secondaryRgb, int tertiaryRgb,
                                  String primarySkin, String secondarySkin, String tertiarySkin) {
            this.enabled = enabled;
            this.primaryRgb = primaryRgb & 0xFFFFFF;
            this.secondaryRgb = secondaryRgb & 0xFFFFFF;
            this.tertiaryRgb = tertiaryRgb & 0xFFFFFF;
            this.primarySkin = clean(primarySkin);
            this.secondarySkin = clean(secondarySkin);
            this.tertiarySkin = clean(tertiarySkin);
        }

        private int rgb(int slot) {
            return slot == 1 ? primaryRgb : slot == 2 ? secondaryRgb : tertiaryRgb;
        }

        private String skinId(int slot) {
            return slot == 1 ? primarySkin : slot == 2 ? secondarySkin : tertiarySkin;
        }

        private static String clean(String value) {
            return value == null ? "" : value.trim();
        }
    }
}
