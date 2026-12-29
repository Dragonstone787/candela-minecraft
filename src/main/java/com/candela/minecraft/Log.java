package com.candela.minecraft;

import com.candela.minecraft.core.Pusher;
import java.lang.reflect.InvocationTargetException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Writes to the game's log: Log4j since Minecraft 1.7, Java's own logging before. */
public final class Log implements Pusher.Log {
    private final String name;
    private Object log4j;
    private boolean looked;

    Log(String name) {
        this.name = name;
    }

    @Override
    public void info(String message) {
        if (!write("info", new Class<?>[] {String.class}, message)) {
            old().info(message);
        }
    }

    public void error(String message, Throwable e) {
        if (!write("error", new Class<?>[] {String.class, Throwable.class}, message, e)) {
            old().log(Level.SEVERE, message, e);
        }
    }

    private synchronized boolean write(String level, Class<?>[] types, Object... args) {
        try {
            if (!looked) {
                looked = true;
                Class<?> manager = Class.forName("org.apache.logging.log4j.LogManager");
                log4j = manager.getMethod("getLogger", String.class).invoke(null, name);
            }
            if (log4j == null) {
                return false;
            }
            Class.forName("org.apache.logging.log4j.Logger").getMethod(level, types).invoke(log4j, args);
            return true;
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException e) {
            return false;
        } catch (InvocationTargetException | LinkageError e) {
            return false;
        }
    }

    private Logger old() {
        Logger logger = Logger.getLogger(name);
        // Only what goes through Forge's logger reaches the log file up to 1.6.4.
        logger.setParent(Logger.getLogger("ForgeModLoader"));
        return logger;
    }
}
