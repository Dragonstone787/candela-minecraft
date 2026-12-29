package com.candela.minecraft.game;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Reads one thing from Minecraft's objects by whichever of its names this
 * version of the game uses.
 *
 * <p>Minecraft's own names were hidden from mods for years, so the same method
 * goes by several names while the game runs. With Forge it's a number from an old
 * list up to Minecraft 1.16.5 ({@code func_110143_aJ}), one from a newer list from
 * 1.17 to 1.20.4 ({@code m_21223_}), and Mojang's own from 1.20.5 on
 * ({@code getHealth}). Fabric has a list of its own up to 1.21.11
 * ({@code method_6032}) and Mojang's names from 26.1 on. A {@code Read} lists them
 * all, and the first one the object has is used. That's how one jar runs on every
 * version.
 *
 * <p>Something a version doesn't have reads as {@code null}, 0 or {@code false}:
 * freezing in 1.12, say. Nothing here throws, so a game update that renames
 * something costs a light effect and never the game.
 */
public final class Read {
    private final String[] names;

    /** What was found for each class asked about. */
    private final ConcurrentMap<Class<?>, Found> found = new ConcurrentHashMap<>();

    private Read(String[] names) {
        this.names = names;
    }

    /** A method or field that goes by one of {@code names}, Mojang's first. */
    public static Read of(String... names) {
        return new Read(names);
    }

    /** The value in {@code from}, or what the method returns for {@code args}; {@code null} without one. */
    public Object from(Object from, Object... args) {
        return from == null ? null : read(from.getClass(), from, args);
    }

    /** Like {@link #from}, for something static in {@code type}. */
    public Object in(Class<?> type, Object... args) {
        return type == null ? null : read(type, null, args);
    }

    public double number(Object from, double without, Object... args) {
        Object value = from(from, args);
        return value instanceof Number ? ((Number) value).doubleValue() : without;
    }

    public int whole(Object from, int without, Object... args) {
        Object value = from(from, args);
        return value instanceof Number ? ((Number) value).intValue() : without;
    }

    public boolean flag(Object from, Object... args) {
        return Boolean.TRUE.equals(from(from, args));
    }

    /** The value as text; empty without one. */
    public String text(Object from, Object... args) {
        Object value = from(from, args);
        return value == null ? "" : value.toString();
    }

    /** Whether objects like {@code from} have this at all, for {@code args} arguments. */
    public boolean isIn(Object from, Object... args) {
        return from != null && find(from.getClass(), args) != null;
    }

    /** Sets the field in {@code from}; {@code false} when there is none. */
    public boolean set(Object from, Object value) {
        Member member = from == null ? null : find(from.getClass(), new Object[0]);
        if (!(member instanceof Field)) {
            return false;
        }
        try {
            ((Field) member).set(from, value);
            return true;
        } catch (IllegalAccessException | IllegalArgumentException e) {
            return false;
        }
    }

    /** The type of the method's parameter {@code i}, for {@code count} parameters. */
    public Class<?> parameter(Object from, int count, int i) {
        for (Class<?> c = from.getClass(); c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (named(m.getName()) && m.getParameterTypes().length == count) {
                    return m.getParameterTypes()[i];
                }
            }
        }
        return null;
    }

    private boolean named(String name) {
        for (String n : names) {
            if (n.equals(name)) {
                return true;
            }
        }
        return false;
    }

    private Object read(Class<?> type, Object from, Object[] args) {
        Member member = find(type, args);
        if (member == null) {
            return null;
        }
        try {
            return member instanceof Method ? ((Method) member).invoke(from, args) : ((Field) member).get(from);
        } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {
            return null;
        }
    }

    private Member find(Class<?> type, Object[] args) {
        Found f = found.get(type);
        if (f == null || f.args != args.length) {
            f = new Found(args.length, search(type, args));
            found.put(type, f);
        }
        return f.member;
    }

    private Member search(Class<?> type, Object[] args) {
        for (String name : names) {
            Member member = search(type, name, args);
            if (member != null) {
                return member;
            }
        }
        return null;
    }

    private static Member search(Class<?> type, String name, Object[] args) {
        try {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getName().equals(name) && takes(m, args) && open(m)) {
                        return m;
                    }
                }
                if (args.length == 0) {
                    for (Field f : c.getDeclaredFields()) {
                        if (f.getName().equals(name) && open(f)) {
                            return f;
                        }
                    }
                }
            }
            // Methods an interface brings along (Minecraft's worlds are full of them).
            for (Method m : type.getMethods()) {
                if (m.getName().equals(name) && takes(m, args) && open(m)) {
                    return m;
                }
            }
        } catch (LinkageError e) {
            // Another mod's half-loaded class in the way.
            return null;
        }
        return null;
    }

    private static boolean takes(Method m, Object[] args) {
        Class<?>[] types = m.getParameterTypes();
        boolean abstractInClass = Modifier.isAbstract(m.getModifiers()) && !m.getDeclaringClass().isInterface();
        if (types.length != args.length || m.getReturnType() == void.class || abstractInClass) {
            return false;
        }
        for (int i = 0; i < types.length; i++) {
            boolean fits = types[i] == int.class ? args[i] instanceof Integer
                    : types[i] == float.class ? args[i] instanceof Float
                    : types[i].isPrimitive() ? false
                    : args[i] == null || types[i].isInstance(args[i]);
            if (!fits) {
                return false;
            }
        }
        return true;
    }

    private static boolean open(AccessibleObject member) {
        try {
            member.setAccessible(true);
            return true;
        } catch (RuntimeException e) {
            // Java keeps this one shut.
            return false;
        }
    }

    /** Runs the method called this in {@code from}, one that returns nothing; {@code false} when there is none. */
    public boolean run(Object from, Object... args) {
        if (from == null) {
            return false;
        }
        for (String name : names) {
            for (Class<?> c = from.getClass(); c != null; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getName().equals(name) && m.getParameterTypes().length == args.length && open(m)) {
                        try {
                            m.invoke(from, args);
                            return true;
                        } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException e) {
                            return false;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static final class Found {
        final int args;
        final Member member;

        Found(int args, Member member) {
            this.args = args;
            this.member = member;
        }
    }
}
