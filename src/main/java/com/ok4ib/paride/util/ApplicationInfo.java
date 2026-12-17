package com.ok4ib.paride.util;

public final class ApplicationInfo {

    private ApplicationInfo() {}

    public static String getVersion() {
        String version = ApplicationInfo.class
                .getPackage()
                .getImplementationVersion();

        return version != null ? version : "development";
    }
}