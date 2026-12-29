package com.candela.minecraft.loader;

import com.candela.minecraft.Candela;
import com.candela.minecraft.game.Read;
import java.lang.reflect.Method;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Forge since Minecraft 1.13 and NeoForge. Their events were renamed and moved
 * about more often than the game itself, so they are looked up by name.
 */
final class Modern {
    /** The end of a client tick, the newest name first. */
    private static final String[] TICKS = {
            "net.neoforged.neoforge.client.event.ClientTickEvent$Post", // NeoForge since 1.20.5
            "net.neoforged.neoforge.event.TickEvent$ClientTickEvent", // NeoForge 1.20.2 to 1.20.4
            "net.minecraftforge.event.TickEvent$ClientTickEvent$Post", // Forge since 1.20.4
            "net.minecraftforge.event.TickEvent$ClientTickEvent", // Forge 1.14 to 1.20.3
            "net.minecraftforge.fml.common.gameevent.TickEvent$ClientTickEvent", // Forge 1.13.2
    };
    private static final String[] BUSES = {
            "net.neoforged.neoforge.common.NeoForge", "net.minecraftforge.common.MinecraftForge",
    };

    private static final Read PHASE = Read.of("phase");

    private Modern() {
    }

    static void forge() {
        try {
            ignoreServers();
        } catch (ReflectiveOperationException e) {
            // Only changes a mark in the list of servers.
            Candela.LOG.info("Servers without Candela may be marked as different in the list: " + e);
        }
        ticks();
    }

    static void ticks() {
        try {
            Class<?> event = first(TICKS);
            try {
                // Forge since 1.21.6: every event has a bus of its own.
                Object bus = event.getField("BUS").get(null);
                open(bus.getClass(), "addListener", Consumer.class).invoke(bus, new Tick());
            } catch (NoSuchFieldException e) {
                Object bus = first(BUSES).getField("EVENT_BUS").get(null);
                for (Method m : bus.getClass().getMethods()) {
                    Class<?>[] types = m.getParameterTypes();
                    if (m.getName().equals("addListener") && types.length == 4 && types[0].isEnum() && types[1] == boolean.class
                            && types[2] == Class.class && types[3] == Consumer.class) {
                        m.setAccessible(true);
                        m.invoke(bus, normal(types[0]), false, event, new Tick());
                        return;
                    }
                }
                throw new NoSuchMethodException("addListener");
            }
        } catch (ReflectiveOperationException e) {
            Candela.LOG.error("Candela doesn't know this version of the mod loader, so nothing goes to Candela: " + e, e);
        }
    }

    private static Object normal(Class<?> priority) {
        for (Object p : priority.getEnumConstants()) {
            if (((Enum<?>) p).name().equals("NORMAL")) {
                return p;
            }
        }
        return priority.getEnumConstants()[0];
    }

    private static Class<?> first(String[] names) throws ClassNotFoundException {
        for (String name : names) {
            if (Loaded.has(name)) {
                return Class.forName(name);
            }
        }
        throw new ClassNotFoundException(names[0]);
    }

    private static Method open(Class<?> type, String name, Class<?>... parameters) throws NoSuchMethodException {
        Method m = type.getMethod(name, parameters);
        m.setAccessible(true);
        return m;
    }

    /** One client tick. Up to 1.20.4 the event comes twice, and says whether it's the start or the end. */
    private static final class Tick implements Consumer<Object> {
        @Override
        public void accept(Object event) {
            Object phase = PHASE.from(event);
            if (phase == null || phase.toString().equals("END")) {
                Candela.tick();
            }
        }
    }

    /**
     * Tells Forge that servers don't need the mod, or its list of servers marks
     * them as different. Since 1.18.2 or so mods.toml says it ({@code displayTest}).
     */
    private static void ignoreServers() throws ReflectiveOperationException {
        Class<?> context = Class.forName("net.minecraftforge.fml.ModLoadingContext");
        Object test;
        Object point;
        Class<?> pointType;
        if (Loaded.has("net.minecraftforge.fml.ExtensionPoint")) { // 1.13.2 to 1.16.5
            pointType = Class.forName("net.minecraftforge.fml.ExtensionPoint");
            point = pointType.getField("DISPLAYTEST").get(null);
            test = Class.forName("org.apache.commons.lang3.tuple.Pair").getMethod("of", Object.class, Object.class)
                    .invoke(null, new Version(), new AnyVersion());
        } else if (Loaded.has("net.minecraftforge.fml.IExtensionPoint$DisplayTest") && has(context, "get")) {
            Class<?> type = Class.forName("net.minecraftforge.fml.IExtensionPoint$DisplayTest");
            pointType = Class.class;
            point = type;
            test = type.getConstructor(Supplier.class, BiPredicate.class).newInstance(new Version(), new AnyVersion());
        } else {
            return;
        }
        final Object result = test;
        context.getMethod("registerExtensionPoint", pointType, Supplier.class)
                .invoke(context.getMethod("get").invoke(null), point, new Supplier<Object>() {
                    @Override
                    public Object get() {
                        return result;
                    }
                });
    }

    private static boolean has(Class<?> type, String method) {
        for (Method m : type.getMethods()) {
            if (m.getName().equals(method)) {
                return true;
            }
        }
        return false;
    }

    private static final class Version implements Supplier<String> {
        @Override
        public String get() {
            return Candela.VERSION;
        }
    }

    private static final class AnyVersion implements BiPredicate<String, Boolean> {
        @Override
        public boolean test(String version, Boolean fromServer) {
            return true;
        }
    }
}
