package net.glacier.portal;

/** Glacier-owned Hammer channel metadata layered onto PortalMod Auto Portals. */
public interface AutoPortalChannelAccess {
    String glacier$getAutoPortalChannel();
    void glacier$setAutoPortalChannel(String channel);
}
