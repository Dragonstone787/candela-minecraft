package net.minecraftforge.fml.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Forge since 1.8. Up to 1.12.2 a mod gives {@code modid} and the rest, since 1.13 only
 * {@code value}. Each ignores what it doesn't know, so one class can be a mod in all of them.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mod {
    /** Since 1.13. */
    String value();

    /** Up to 1.12.2, like everything below. */
    String modid();

    String name();

    String version();

    String acceptableRemoteVersions();

    boolean clientSideOnly();
}
