package net.rasanovum.roxy.bridge;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.concurrent.ConcurrentHashMap;

public final class RoxyMatrixBridge {
    private static final ConcurrentHashMap<Class<?>, Method> SOURCE_GET_METHODS = new ConcurrentHashMap<>();
    private static volatile Constructor<?> jomlConstructor;
    private static volatile Method jomlSetMethod;
    private static volatile Constructor<?> minecraftConstructor;
    private static volatile Method minecraftLoadMethod;

    private RoxyMatrixBridge() {
    }

    private static Method sourceGetMethod(Class<?> sourceClass) throws NoSuchMethodException {
        Method cached = SOURCE_GET_METHODS.get(sourceClass);
        if (cached != null) return cached;
        Method method = sourceClass.getMethod("get", float[].class);
        SOURCE_GET_METHODS.putIfAbsent(sourceClass, method);
        return method;
    }

    public static Object convert(Object source) {
        try {
            float[] elements = new float[16];
            sourceGetMethod(source.getClass()).invoke(source, (Object) elements);
            Constructor<?> ctor = jomlConstructor;
            Method set = jomlSetMethod;
            if (ctor == null || set == null) {
                Class<?> matrix = Class.forName("org.joml.Matrix4f", true, source.getClass().getClassLoader());
                ctor = matrix.getConstructor();
                set = matrix.getMethod("set", float[].class);
                jomlConstructor = ctor;
                jomlSetMethod = set;
            }
            Object result = ctor.newInstance();
            set.invoke(result, (Object) elements);
            return result;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not convert Embeddium's matrix", exception);
        }
    }

    public static Object toMinecraft(Object source) {
        try {
            float[] elements = new float[16];
            sourceGetMethod(source.getClass()).invoke(source, (Object) elements);
            Constructor<?> ctor = minecraftConstructor;
            Method load = minecraftLoadMethod;
            if (ctor == null || load == null) {
                Class<?> matrix = Class.forName("com.mojang.math.Matrix4f", false,
                        Thread.currentThread().getContextClassLoader());
                ctor = matrix.getConstructor();
                load = matrix.getMethod("load", FloatBuffer.class);
                minecraftConstructor = ctor;
                minecraftLoadMethod = load;
            }
            Object result = ctor.newInstance();
            load.invoke(result, FloatBuffer.wrap(elements));
            return result;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Roxy could not convert the Minecraft matrix", exception);
        }
    }
}
