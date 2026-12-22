package net.rasanovum.roxy.compat;

import net.rasanovum.roxy.util.RoxyClassLoaders;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;

public final class RoxyMetalUpscalerCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final String DH_DEPTH_SOURCE = "com.metalupscaler.compat.DhDepthSource";

    private static volatile Fields fields;
    private static volatile boolean lookupAttempted;
    private static volatile boolean logged;

    private RoxyMetalUpscalerCompat() {
    }

    public static boolean provideVoxyDepth() {
        RoxyLodEntityOcclusion.DepthSnapshot depth = RoxyLodEntityOcclusion.currentDepthSnapshot();
        if (depth == null) return false;
        Fields current = getFields();
        if (current == null) return false;
        try {
            Object inverseProjection = current.inverseProjection.get(null);
            if (!(inverseProjection instanceof Matrix4f targetMatrix)) return false;
            float empty = depth.reverseZ() ? 0.0F : 1.0F;
            targetMatrix.set(depth.inverseProjection());
            current.texture.setInt(null, depth.depthTexture());
            current.zeroToOne.setBoolean(null, depth.zeroToOne());
            current.emptyValue.setFloat(null, empty);
            if (current.source != null) {
                current.source.set(null, "Voxy");
            }
            if (!logged) {
                logged = true;
                LOGGER.info(
                        "Bridged Voxy depth into Metal Upscaler DLSS (texture {}, clip {}, empty at {})",
                        depth.depthTexture(),
                        depth.zeroToOne() ? "0..1" : "-1..1",
                        empty
                );
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            fields = null;
            if (!logged) {
                logged = true;
                LOGGER.warn("Unable to bridge Voxy depth into Metal Upscaler", exception);
            }
            return false;
        }
    }

    private static Fields getFields() {
        Fields current = fields;
        if (current != null || lookupAttempted) return current;
        synchronized (RoxyMetalUpscalerCompat.class) {
            current = fields;
            if (current != null || lookupAttempted) return current;
            lookupAttempted = true;
            try {
                ClassLoader loader = RoxyClassLoaders.tryFindLoaderFor(DH_DEPTH_SOURCE);
                if (loader == null) loader = RoxyClassLoaders.findGameLoader();
                Class<?> target = Class.forName(DH_DEPTH_SOURCE, false, loader);
                Field texture = target.getField("texture");
                Field inverseProjection = target.getField("INVERSE_PROJECTION");
                Field zeroToOne = target.getField("zeroToOne");
                Field emptyValue = target.getField("emptyValue");
                Field source = null;
                try {
                    source = target.getField("source");
                } catch (NoSuchFieldException ignored) {
                }
                current = new Fields(texture, inverseProjection, zeroToOne, emptyValue, source);
                fields = current;
                return current;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
                if (!logged) {
                    logged = true;
                    LOGGER.warn("Unable to resolve Metal Upscaler DhDepthSource fields for Voxy depth bridge", exception);
                }
                return null;
            }
        }
    }

    private record Fields(
            Field texture,
            Field inverseProjection,
            Field zeroToOne,
            Field emptyValue,
            Field source
    ) {
    }
}
