package net.rasanovum.roxy.bridge;

import net.rasanovum.roxy.util.RoxyClassLoaders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RoxyIrisBlockIdBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String[] IRIS_PACKAGES = {"net.irisshaders.iris", "net.coderbot.iris"};
    private static final AtomicBoolean WARNED = new AtomicBoolean();
    private static final ClassValue<ModelFactoryAccess> FACTORY_ACCESS = new ClassValue<>() {
        @Override
        protected ModelFactoryAccess computeValue(Class<?> type) {
            return resolveFactoryAccess(type);
        }
    };
    private static final ClassValue<MapAccess> MAP_ACCESS = new ClassValue<>() {
        @Override
        protected MapAccess computeValue(Class<?> type) {
            return resolveMapAccess(type);
        }
    };

    private RoxyIrisBlockIdBridge() {
    }

    public static Object resolveBlockStateIds(Object existing) {
        try {
            ClassLoader loader = RoxyClassLoaders.findGameLoader(RoxyIrisBlockIdBridge.class.getClassLoader());
            for (String pkg : IRIS_PACKAGES) {
                Object resolved = resolveFromPackage(loader, pkg);
                if (resolved != null) return resolved;
            }
            return existing;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            warnOnce("Unable to resolve Iris block state ID map for Voxy", failure);
            return existing;
        }
    }

    public static void preInitializeModelFactory(Object modelFactory) {
        if (modelFactory == null) return;
        try {
            Object map = resolveBlockStateIds(null);
            if (map == null) return;
            ModelFactoryAccess access = FACTORY_ACCESS.get(modelFactory.getClass());
            if (access.setCustomBlockStateMapping != null) {
                access.setCustomBlockStateMapping.invoke(modelFactory, map);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            warnOnce("Unable to pre-initialize Voxy custom block state ID mapping", failure);
        }
    }

    public static int packFluidAndCustomId(Object modelFactory, Object state, int fluidBlockStateId) {
        if (modelFactory == null || state == null) return fluidBlockStateId;
        try {
            ModelFactoryAccess access = FACTORY_ACCESS.get(modelFactory.getClass());
            if (access.customBlockStateIdMapping == null) return fluidBlockStateId;
            Object map = access.customBlockStateIdMapping.get(modelFactory);
            if (map == null) return fluidBlockStateId;
            MapAccess mapAccess = MAP_ACCESS.get(map.getClass());
            if (!mapAccess.available()) return fluidBlockStateId;
            if (!(boolean) mapAccess.containsKey.invoke(map, state)) return fluidBlockStateId;
            int customId = ((Number) mapAccess.getInt.invoke(map, state)).intValue();
            if (customId <= 0) return fluidBlockStateId;
            int tag = (customId & 0xFFFF) != 0 ? (customId & 0xFFFF) : ((customId >>> 16) & 0xFFFF);
            if (tag == 0) tag = 1;
            int packed = (tag << 16) | ((fluidBlockStateId + 1) & 0xFFFF);
            return packed == -1 ? 0xFFFEFFFF : packed;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            warnOnce("Unable to distinguish Voxy model entry by Iris custom ID", failure);
            return fluidBlockStateId;
        }
    }

    private static Object resolveFromPackage(ClassLoader loader, String pkg) throws ReflectiveOperationException {
        Class<?> irisClass = tryLoad(pkg + ".Iris", loader);
        if (irisClass == null) return null;
        Method getPipelineManager = findMethod(irisClass, "getPipelineManager");
        if (getPipelineManager == null) return null;
        Object manager = getPipelineManager.invoke(null);
        if (manager == null) return null;
        Method getPipelineNullable = findMethod(manager.getClass(), "getPipelineNullable");
        if (getPipelineNullable == null) return null;
        Object pipeline = getPipelineNullable.invoke(manager);
        if (pipeline == null) return null;
        Field packField = findField(pipeline.getClass(), "pack");
        if (packField == null) return null;
        Field initializedField = findField(pipeline.getClass(), "initializedBlockIds");
        if (initializedField != null && !initializedField.getBoolean(pipeline)) {
            Object pack = packField.get(pipeline);
            Object computed = computeBlockStateIds(loader, pkg, pack);
            if (computed != null) return computed;
        }
        return readWorldRenderingBlockStateIds(loader, pkg);
    }

    private static Object computeBlockStateIds(ClassLoader loader, String pkg, Object pack) throws ReflectiveOperationException {
        if (pack == null) return null;
        Method getIdMap = findMethod(pack.getClass(), "getIdMap");
        if (getIdMap == null) return null;
        Object idMap = getIdMap.invoke(pack);
        if (idMap == null) return null;
        Method getBlockProperties = findMethod(idMap.getClass(), "getBlockProperties");
        if (getBlockProperties == null) return null;
        Object blockProperties = getBlockProperties.invoke(idMap);
        if (blockProperties == null) return null;
        Class<?> mappingClass = tryLoad(pkg + ".shaderpack.materialmap.BlockMaterialMapping", loader);
        if (mappingClass == null) {
            mappingClass = tryLoad(pkg + ".block_rendering.BlockMaterialMapping", loader);
        }
        if (mappingClass == null) return null;
        Method getTagEntries = findMethod(idMap.getClass(), "getTagEntries");
        Object tagEntries = getTagEntries != null ? getTagEntries.invoke(idMap) : null;
        if (tagEntries != null) {
            for (Method method : mappingClass.getMethods()) {
                if (Modifier.isStatic(method.getModifiers())
                        && method.getName().equals("createBlockStateIdMap")
                        && method.getParameterCount() == 2
                        && method.getParameterTypes()[0].isInstance(blockProperties)
                        && method.getParameterTypes()[1].isInstance(tagEntries)) {
                    return method.invoke(null, blockProperties, tagEntries);
                }
            }
        }
        for (Method method : mappingClass.getMethods()) {
            if (Modifier.isStatic(method.getModifiers())
                    && method.getName().equals("createBlockStateIdMap")
                    && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].isInstance(blockProperties)) {
                return method.invoke(null, blockProperties);
            }
        }
        if (blockProperties instanceof Map<?, ?>) {
            for (Method method : mappingClass.getMethods()) {
                if (Modifier.isStatic(method.getModifiers())
                        && method.getName().equals("createBlockStateIdMap")
                        && method.getParameterCount() == 1
                        && Map.class.isAssignableFrom(method.getParameterTypes()[0])) {
                    return method.invoke(null, blockProperties);
                }
            }
        }
        return null;
    }

    private static Object readWorldRenderingBlockStateIds(ClassLoader loader, String pkg) throws ReflectiveOperationException {
        Class<?> settingsClass = tryLoad(pkg + ".shaderpack.materialmap.WorldRenderingSettings", loader);
        if (settingsClass == null) {
            settingsClass = tryLoad(pkg + ".block_rendering.BlockRenderingSettings", loader);
        }
        if (settingsClass == null) return null;
        Field instanceField = findField(settingsClass, "INSTANCE");
        if (instanceField == null) return null;
        Object instance = instanceField.get(null);
        if (instance == null) return null;
        Method getter = findMethod(settingsClass, "getBlockStateIds");
        if (getter == null) return null;
        return getter.invoke(instance);
    }

    private static ModelFactoryAccess resolveFactoryAccess(Class<?> type) {
        Field field = findField(type, "customBlockStateIdMapping");
        Method setter = null;
        for (Method method : type.getMethods()) {
            if (method.getName().equals("setCustomBlockStateMapping") && method.getParameterCount() == 1) {
                method.trySetAccessible();
                setter = method;
                break;
            }
        }
        return new ModelFactoryAccess(field, setter);
    }

    private static MapAccess resolveMapAccess(Class<?> type) {
        try {
            Method containsKey = type.getMethod("containsKey", Object.class);
            containsKey.trySetAccessible();
            Method getInt = type.getMethod("getInt", Object.class);
            getInt.trySetAccessible();
            return new MapAccess(containsKey, getInt);
        } catch (NoSuchMethodException ignored) {
            return new MapAccess(null, null);
        }
    }

    private static Class<?> tryLoad(String name, ClassLoader loader) {
        try {
            return Class.forName(name, false, loader);
        } catch (ClassNotFoundException | LinkageError ignored) {
            return null;
        }
    }

    private static Field findField(Class<?> owner, String name) {
        for (Class<?> current = owner; current != null; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.trySetAccessible();
                return field;
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    private static Method findMethod(Class<?> owner, String name) {
        for (Class<?> current = owner; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 0) {
                    method.trySetAccessible();
                    return method;
                }
            }
        }
        return null;
    }

    private static void warnOnce(String message, Throwable failure) {
        if (WARNED.compareAndSet(false, true)) {
            LOGGER.warn(message, failure);
        }
    }

    private record ModelFactoryAccess(Field customBlockStateIdMapping, Method setCustomBlockStateMapping) {
    }

    private record MapAccess(Method containsKey, Method getInt) {
        private boolean available() {
            return containsKey != null && getInt != null;
        }
    }
}
