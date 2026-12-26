package com.masterstrap.rbx.Enums;

/** The two Roblox Android app variants supported by the launcher. */
public enum RobloxAppType {
    GLOBAL("Global", "com.roblox.client"),
    VNG("VNG", "com.roblox.client.vnggames");

    private final String displayName;
    private final String packageName;

    RobloxAppType(String displayName, String packageName) {
        this.displayName = displayName;
        this.packageName = packageName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPackageName() {
        return packageName;
    }

    public static RobloxAppType fromStored(String stored) {
        if (stored != null && "VNG".equalsIgnoreCase(stored.trim())) {
            return VNG;
        }
        return GLOBAL;
    }
}
