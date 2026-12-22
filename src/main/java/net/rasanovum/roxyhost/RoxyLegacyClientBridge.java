package net.rasanovum.roxyhost;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;

public final class RoxyLegacyClientBridge {
    private static volatile Field fpsField;
    private static volatile boolean fpsLookupDone;

    private RoxyLegacyClientBridge() {
    }

    public static int fps(Minecraft minecraft) {
        Field field = fpsField;
        if (field == null) {
            if (fpsLookupDone) return 0;
            try {
                field = Minecraft.class.getDeclaredField("fps");
                field.setAccessible(true);
                fpsField = field;
            } catch (ReflectiveOperationException exception) {
                fpsLookupDone = true;
                return 0;
            }
            fpsLookupDone = true;
        }
        try {
            return field.getInt(null);
        } catch (ReflectiveOperationException exception) {
            return 0;
        }
    }
}
