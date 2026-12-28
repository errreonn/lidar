/*
 * Decompiled with CFR 0.152.
 */
package com.lidarhorror;

public class Edition {
    public static final boolean ENTITY = !Edition.present("com.lidarhorror.WithoutEntity");

    private static boolean present(String name) {
        try {
            Class.forName(name, false, Edition.class.getClassLoader());
            return true;
        }
        catch (ClassNotFoundException missing) {
            return false;
        }
    }
}

