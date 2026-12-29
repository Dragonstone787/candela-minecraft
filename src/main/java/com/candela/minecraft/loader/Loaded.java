package com.candela.minecraft.loader;

/** Tells the loaders apart by the classes they have. */
public final class Loaded {
    private Loaded() {
    }

    public static boolean has(String type) {
        try {
            Class.forName(type, false, Loaded.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
