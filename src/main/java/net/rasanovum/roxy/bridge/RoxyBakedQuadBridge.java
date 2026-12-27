package net.rasanovum.roxy.bridge;

//? if fabric {
/*import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.rasanovum.roxy.util.RoxyReflection;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class RoxyBakedQuadBridge {
    private static final ClassValue<ConsumerAccess> CONSUMERS = new ClassValue<>() {
        @Override
        protected ConsumerAccess computeValue(Class<?> type) {
            return ConsumerAccess.resolve(type);
        }
    };

    private RoxyBakedQuadBridge() {
    }

    public static Object writeQuad(Object consumer, Object quadObject, int metadata) {
        try {
            ConsumerAccess consumerAccess = CONSUMERS.get(consumer.getClass());
            BakedQuad quad = (BakedQuad) quadObject;

            if (quad.isShade()) {
                consumerAccess.anyShaded.setBoolean(consumer, true);
            }

            TextureAtlasSprite sprite = quad.getSprite();
            if (sprite != null) {
                SpriteContents contents = sprite.contents();
                if (contents != null && contents.animatedTexture != null) {
                    consumerAccess.anyDarkendTex.setBoolean(consumer, true);
                }
            }

            consumerAccess.ensureCanPut.invoke(consumer);
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            if (stride < 6 || stride * 4 != vertices.length) {
                throw new IllegalStateException("Unexpected BakedQuad vertex stride: " + vertices.length);
            }

            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * stride;
                consumerAccess.addVertex.invoke(
                        consumer,
                        Float.intBitsToFloat(vertices[offset]),
                        Float.intBitsToFloat(vertices[offset + 1]),
                        Float.intBitsToFloat(vertices[offset + 2])
                );
                consumerAccess.setUv.invoke(
                        consumer,
                        Float.intBitsToFloat(vertices[offset + 4]),
                        Float.intBitsToFloat(vertices[offset + 5])
                );
                consumerAccess.meta.invoke(consumer, metadata);
            }
            return consumer;
        } catch (InvocationTargetException exception) {
            throw RoxyReflection.rethrowCause(exception, "Unable to write a BakedQuad");
        } catch (RuntimeException | Error exception) {
            throw exception;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to write a BakedQuad", exception);
        }
    }

    private record ConsumerAccess(
            Field anyShaded,
            Field anyDarkendTex,
            Method ensureCanPut,
            Method addVertex,
            Method setUv,
            Method meta
    ) {
        private static ConsumerAccess resolve(Class<?> type) {
            try {
                return new ConsumerAccess(
                        RoxyReflection.findField(type, "anyShaded"),
                        RoxyReflection.findField(type, "anyDarkendTex"),
                        RoxyReflection.findMethod(type, "ensureCanPut"),
                        RoxyReflection.findMethod(type, "addVertex", float.class, float.class, float.class),
                        RoxyReflection.findMethod(type, "setUv", float.class, float.class),
                        RoxyReflection.findMethod(type, "meta", int.class)
                );
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
*///?} else {
import net.rasanovum.roxy.util.RoxyReflection;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public final class RoxyBakedQuadBridge {
    private static final ClassValue<ConsumerAccess> CONSUMERS = new ClassValue<>() {
        @Override
        protected ConsumerAccess computeValue(Class<?> type) {
            return ConsumerAccess.resolve(type);
        }
    };
    private static final ClassValue<QuadAccess> QUADS = new ClassValue<>() {
        @Override
        protected QuadAccess computeValue(Class<?> type) {
            return QuadAccess.resolve(type);
        }
    };
    //? if <=1.19.2 {
    /*private static final ClassValue<Method> ANIMATION_TICKER = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            try {
                return RoxyReflection.findMethod(type, "getAnimationTicker");
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    };
    *///?} else {
    private static final ClassValue<Method> SPRITE_CONTENTS = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            try {
                return RoxyReflection.findMethod(type, "contents");
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    };
    private static final ClassValue<Field> ANIMATED_TEXTURE = new ClassValue<>() {
        @Override
        protected Field computeValue(Class<?> type) {
            try {
                return RoxyReflection.findField(type, "animatedTexture");
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    };
    //?}

    private RoxyBakedQuadBridge() {
    }

    public static Object writeQuad(Object consumer, Object quad, int metadata) {
        try {
            ConsumerAccess consumerAccess = CONSUMERS.get(consumer.getClass());
            QuadAccess quadAccess = QUADS.get(quad.getClass());

            if ((boolean) quadAccess.isShade.invoke(quad)) {
                consumerAccess.anyShaded.setBoolean(consumer, true);
            }

            if (hasAnimatedTexture(quad, quadAccess)) {
                consumerAccess.anyDarkendTex.setBoolean(consumer, true);
            }

            consumerAccess.ensureCanPut.invoke(consumer);
            int[] vertices = (int[]) quadAccess.getVertices.invoke(quad);
            int stride = vertices.length / 4;
            if (stride < 6 || stride * 4 != vertices.length) {
                throw new IllegalStateException("Unexpected BakedQuad vertex stride: " + vertices.length);
            }

            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * stride;
                consumerAccess.addVertex.invoke(
                        consumer,
                        Float.intBitsToFloat(vertices[offset]),
                        Float.intBitsToFloat(vertices[offset + 1]),
                        Float.intBitsToFloat(vertices[offset + 2])
                );
                consumerAccess.setUv.invoke(
                        consumer,
                        Float.intBitsToFloat(vertices[offset + 4]),
                        Float.intBitsToFloat(vertices[offset + 5])
                );
                consumerAccess.meta.invoke(consumer, metadata);
            }
            return consumer;
        } catch (InvocationTargetException exception) {
            throw RoxyReflection.rethrowCause(exception, "Unable to write a BakedQuad");
        } catch (RuntimeException | Error exception) {
            throw exception;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to write a BakedQuad", exception);
        }
    }

    private static boolean hasAnimatedTexture(Object quad, QuadAccess quadAccess) throws ReflectiveOperationException {
        Object sprite = quadAccess.getSprite.invoke(quad);
        if (sprite == null) return false;
        //? if <=1.19.2 {
        /*return ANIMATION_TICKER.get(sprite.getClass()).invoke(sprite) != null;
        *///?} else {
        Object contents = SPRITE_CONTENTS.get(sprite.getClass()).invoke(sprite);
        if (contents == null) return false;
        return ANIMATED_TEXTURE.get(contents.getClass()).get(contents) != null;
        //?}
    }

    private record ConsumerAccess(
            Field anyShaded,
            Field anyDarkendTex,
            Method ensureCanPut,
            Method addVertex,
            Method setUv,
            Method meta
    ) {
        private static ConsumerAccess resolve(Class<?> type) {
            try {
                return new ConsumerAccess(
                        RoxyReflection.findField(type, "anyShaded"),
                        RoxyReflection.findField(type, "anyDarkendTex"),
                        RoxyReflection.findMethod(type, "ensureCanPut"),
                        RoxyReflection.findMethod(type, "addVertex", float.class, float.class, float.class),
                        RoxyReflection.findMethod(type, "setUv", float.class, float.class),
                        RoxyReflection.findMethod(type, "meta", int.class)
                );
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }

    private record QuadAccess(
            Method isShade,
            Method getVertices,
            Method getSprite
    ) {
        private static QuadAccess resolve(Class<?> type) {
            try {
                return new QuadAccess(
                        RoxyReflection.findMethod(type, "isShade"),
                        RoxyReflection.findMethod(type, "getVertices"),
                        RoxyReflection.findMethod(type, "getSprite")
                );
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
//?}
