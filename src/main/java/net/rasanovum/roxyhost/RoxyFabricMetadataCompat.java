package net.rasanovum.roxyhost;

import net.minecraftforge.fml.ModList;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

public final class RoxyFabricMetadataCompat {
    private RoxyFabricMetadataCompat() {
    }

    public static boolean isModLoaded(Object loader, String modId) {
        String forgeId = switch (modId) {
            case "iris" -> "oculus";
            case "sodium" -> "embeddium";
            default -> null;
        };
        //? if <=1.19.2 {
        /*if (forgeId == null) return ((net.rasanovum.roxyfabric.loader.api.FabricLoader) loader).isModLoaded(modId);
        *///?} else {
        if (forgeId == null) return ((net.fabricmc.loader.api.FabricLoader) loader).isModLoaded(modId);
        //?}
        ModList mods = ModList.get();
        return mods != null ? mods.isLoaded(forgeId)
                : net.minecraftforge.fml.loading.LoadingModList.get().getModFileById(forgeId) != null;
    }

    public static Object getCustomValue(Object metadata, String key) {
        Object value = invokeCustomValue(metadata, key);
        if (value != null) return value;
        if ("commit".equals(key)) {
            return stringValue(metadata, readCommit());
        }
        return null;
    }

    private static String readCommit() {
        ModList modList = ModList.get();
        String commit = modList == null ? "" : modList.getModContainerById("voxy")
                .map(container -> container.getModInfo().getModProperties().get("commit"))
                .map(Object::toString)
                .filter(candidate -> !candidate.isBlank())
                .orElse("roxycompat0000000000000000000000000000000");
        return commit.isBlank() ? "roxycompat0000000000000000000000000000000" : commit;
    }

    private static Object invokeCustomValue(Object metadata, String key) {
        if (metadata == null) return null;
        try {
            Method method = findCustomValueMethod(metadata.getClass());
            if (method == null) return null;
            return method.invoke(metadata, key);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) throw runtimeException;
            if (cause instanceof Error error) throw error;
            return null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Method findCustomValueMethod(Class<?> type) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Class<?> iface : current.getInterfaces()) {
                Method resolved = findInterfaceCustomValueMethod(iface);
                if (resolved != null) return resolved;
            }
        }
        try {
            Method method = type.getMethod("getCustomValue", String.class);
            if (method.trySetAccessible()) return method;
            return method;
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private static Method findInterfaceCustomValueMethod(Class<?> iface) {
        if (java.lang.reflect.Modifier.isPublic(iface.getModifiers())) {
            try {
                return iface.getMethod("getCustomValue", String.class);
            } catch (NoSuchMethodException ignored) {
            }
        }
        for (Class<?> parent : iface.getInterfaces()) {
            Method resolved = findInterfaceCustomValueMethod(parent);
            if (resolved != null) return resolved;
        }
        return null;
    }

    private static Object stringValue(Object metadata, String value) {
        Class<?> customValueType = customValueType(metadata);
        if (customValueType == null || !customValueType.isInterface()) return null;

        ClassLoader loader = customValueType.getClassLoader();
        return Proxy.newProxyInstance(
                loader == null ? RoxyFabricMetadataCompat.class.getClassLoader() : loader,
                new Class<?>[]{customValueType},
                (proxy, method, arguments) -> switch (method.getName()) {
                    case "getAsString" -> value;
                    case "getType" -> enumValue(method.getReturnType(), "STRING");
                    case "toString" -> value;
                    case "hashCode" -> value.hashCode();
                    case "equals" -> proxy == (arguments == null ? null : arguments[0]);
                    default -> throw new UnsupportedOperationException(
                            "Roxy's commit value does not support " + method.getName()
                    );
                }
        );
    }

    private static Class<?> customValueType(Object metadata) {
        if (metadata == null) return null;
        Method method = findCustomValueMethod(metadata.getClass());
        return method == null ? null : method.getReturnType();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object enumValue(Class<?> type, String name) {
        return Enum.valueOf((Class<? extends Enum>) type.asSubclass(Enum.class), name);
    }
}
