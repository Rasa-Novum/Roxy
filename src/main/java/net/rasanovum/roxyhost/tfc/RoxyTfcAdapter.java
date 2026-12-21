package net.rasanovum.roxyhost.tfc;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
//? if !forge {
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.MultiPartBakedModel;
import net.minecraft.client.resources.model.WeightedBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.level.block.state.properties.Property;
import org.apache.commons.lang3.tuple.Pair;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.rasanovum.roxy.bridge.RoxyFluidStateBridge;
import net.rasanovum.roxy.tfc.TfcCompatConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RoxyTfcAdapter {
    private static final Logger LOGGER = LoggerFactory.getLogger("Roxy");
    private static final ThreadLocal<Object> CLIMATE = new ThreadLocal<>();
    private static final ThreadLocal<long[]> CALENDAR = new ThreadLocal<>();
    private static final java.util.Set<Block> LOGGED_FLUIDS = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static boolean attempted;
    private static boolean available;
    private static boolean colourProviderAttempted;
    private static boolean warned;
    private static Class<?> leafClass;
    //? if forge {
    /*private static Method leafDistance;
    *///?} else {
    private static IntegerProperty leafDistance;
    //?}
    private static BooleanProperty leafPersistent;
    //? if !forge {
    private static Class<?> modelClass;
    private static Class<?> plantModelClass;
    //?}
    private static Constructor<?> chunkConstructor;
    private static Constructor<?> layerConstructor;
    private static Method updatePacket;
    //? if !forge {
    private static Method selectModel;
    private static Method selectPlantModel;
    //?}
    private static Method colourProvider;
    //? if !forge {
    private static Field denseModel;
    private static Field weightedModels;
    private static Field totalModelWeight;
    private static Field multiPartSelectors;
    //?}
    private static Method day;
    private static Method calendarTicks;
    private static Method monthDays;
    private static Object calendar;
    private static Object forest;
    private static Method capture;
    private static Field[] layers;
    private static Method[] corners;
    private static Method chunkPosition;
    private static Method climateModel;
    private static Class<?> overworldClimate;
    private static volatile boolean snapshotHookInstalled;
    private static volatile boolean calendarHookInstalled;

    private RoxyTfcAdapter() {}

    public static synchronized boolean available() {
        return available(null);
    }

    public static synchronized boolean available(ClassLoader voxyLoader) {
        if (!TfcCompatConfig.enabled()) return false;
        return apiAvailable(voxyLoader);
    }

    private static synchronized boolean apiAvailable(ClassLoader voxyLoader) {
        if (!attempted) {
            attempted = true;
            try {
                ClassLoader loader = RoxyTfcAdapter.class.getClassLoader();
                leafClass = Class.forName("net.dries007.tfc.common.blocks.wood.TFCLeavesBlock", false, loader);
                //? if forge {
                /*leafPersistent = (BooleanProperty) leafClass.getField("PERSISTENT").get(null);
                leafDistance = leafClass.getDeclaredMethod("getDistanceProperty");
                leafDistance.setAccessible(true);
                climateModel = Class.forName("net.dries007.tfc.util.climate.Climate", false, loader)
                        .getMethod("model", net.minecraft.world.level.Level.class);
                overworldClimate = Class.forName("net.dries007.tfc.util.climate.OverworldClimateModel", false, loader);
                Class<?> chunk = Class.forName("net.dries007.tfc.world.chunkdata.ChunkData", true, loader);
                Class<?> layer = Class.forName("net.dries007.tfc.world.chunkdata.LerpFloatLayer", false, loader);
                Class<?> forestClass = Class.forName("net.dries007.tfc.world.chunkdata.ForestType", false, loader);
                chunkConstructor = chunk.getConstructor(ChunkPos.class);
                layerConstructor = layer.getConstructor(float.class, float.class, float.class, float.class);
                updatePacket = chunk.getMethod("onUpdatePacket", layer, layer, forestClass, float.class, float.class);
                forest = forestClass.getEnumConstants()[0];
                Class<?> calendars = Class.forName("net.dries007.tfc.util.calendar.Calendars", true, loader);
                calendar = calendars.getField("CLIENT").get(null);
                Class<?> calendarApi = Class.forName("net.dries007.tfc.util.calendar.ICalendar", false, loader);
                day = calendarApi.getMethod("getTotalCalendarDays");
                calendarTicks = calendarApi.getMethod("getCalendarTicks");
                monthDays = calendarApi.getMethod("getCalendarDaysInMonth");
                layers = new Field[2];
                String[] names = {"rainfallLayer", "temperatureLayer"};
                for (int i = 0; i < layers.length; i++) {
                    layers[i] = chunk.getDeclaredField(names[i]);
                    layers[i].setAccessible(true);
                }
                *///?} else {
                leafDistance = (IntegerProperty) leafClass.getField("DISTANCE").get(null);
                leafPersistent = (BooleanProperty) leafClass.getField("PERSISTENT").get(null);
                climateModel = Class.forName("net.dries007.tfc.util.climate.Climate", false, loader)
                        .getMethod("get", net.minecraft.world.level.Level.class);
                overworldClimate = Class.forName("net.dries007.tfc.util.climate.OverworldClimateModel", false, loader);
                modelClass = Class.forName("net.dries007.tfc.client.model.LeavesBlockModel", false, loader);
                try {
                    plantModelClass = Class.forName("net.dries007.tfc.client.model.PlantBlockModel", false, loader);
                    selectPlantModel = plantModelClass.getDeclaredMethod("getModelFromBlockState", BlockState.class, BlockPos.class);
                    selectPlantModel.setAccessible(true);
                } catch (ClassNotFoundException | NoSuchMethodException ignored) {
                    plantModelClass = null;
                    selectPlantModel = null;
                }
                Class<?> chunk = Class.forName("net.dries007.tfc.world.chunkdata.ChunkData", true, loader);
                Class<?> layer = Class.forName("net.dries007.tfc.world.chunkdata.LerpFloatLayer", false, loader);
                Class<?> forestClass = Class.forName("net.dries007.tfc.world.chunkdata.ForestType", false, loader);
                chunkConstructor = chunk.getConstructor(ChunkPos.class);
                layerConstructor = layer.getConstructor(float.class, float.class, float.class, float.class);
                updatePacket = chunk.getMethod("onUpdatePacket", layer, layer, layer, layer, forestClass);
                forest = forestClass.getEnumConstants()[0];
                selectModel = modelClass.getDeclaredMethod("getModelFromBlockState", BlockState.class, BlockPos.class);
                selectModel.setAccessible(true);
                denseModel = modelClass.getDeclaredField("denseLeavesBakedModel");
                denseModel.setAccessible(true);
                weightedModels = WeightedBakedModel.class.getDeclaredField("list");
                weightedModels.setAccessible(true);
                totalModelWeight = WeightedBakedModel.class.getDeclaredField("totalWeight");
                totalModelWeight.setAccessible(true);
                multiPartSelectors = MultiPartBakedModel.class.getDeclaredField("selectors");
                multiPartSelectors.setAccessible(true);
                Class<?> calendars = Class.forName("net.dries007.tfc.util.calendar.Calendars", true, loader);
                calendar = calendars.getField("CLIENT").get(null);
                Class<?> calendarApi = Class.forName("net.dries007.tfc.util.calendar.ICalendar", false, loader);
                day = calendarApi.getMethod("getTotalCalendarDays");
                calendarTicks = calendarApi.getMethod("getCalendarTicks");
                monthDays = calendarApi.getMethod("getCalendarDaysInMonth");
                layers = new Field[4];
                String[] names = {"rainfallLayer", "rainVarianceLayer", "baseGroundwaterLayer", "temperatureLayer"};
                for (int i = 0; i < 4; i++) {
                    layers[i] = chunk.getDeclaredField(names[i]);
                    layers[i].setAccessible(true);
                }
                //?}
                corners = new Method[]{layer.getMethod("value00"), layer.getMethod("value01"),
                        layer.getMethod("value10"), layer.getMethod("value11")};
                chunkPosition = chunk.getMethod("getPos");
                capture = Class.forName("net.rasanovum.roxy.tfc.TfcVoxyBridge", true, loader)
                        .getMethod("capture", Object.class, int.class, int.class, float[].class);
                available = true;
            } catch (ClassNotFoundException absent) {
                //? if forge {
                /*if (leafClass != null) warn(absent);
                *///?}
            } catch (ReflectiveOperationException | LinkageError failure) {
                warn(failure);
            }
        }
        if (available && voxyLoader != null && !colourProviderAttempted) {
            colourProviderAttempted = true;
            try {
                Class<?> modelFactory = Class.forName("me.cortex.voxy.client.core.model.ModelFactory", false, voxyLoader);
                colourProvider = modelFactory.getDeclaredMethod("getColourProvider", Block.class);
                colourProvider.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                colourProvider = null;
            }
        }
        return available;
    }

    public static Object resolveStaticModel(Object state, Object model) {
        //? if forge {
        /*return model;
        *///?} else {
        if (state == null || model == null || !apiAvailable(null)) return model;
        if (!(state instanceof BlockState blockState) || !(model instanceof BakedModel bakedModel)) return model;
        boolean tfcNamespace = "tfc".equals(BuiltInRegistries.BLOCK.getKey(blockState.getBlock()).getNamespace());
        if (!tfcNamespace && !isTfcDynamicModel(bakedModel)) return model;
        try {
            Minecraft minecraft = Minecraft.getInstance();
            BlockPos samplePos = sampleCameraPos(minecraft);
            BakedModel resolved = resolveModelForPosition(blockState, bakedModel, samplePos, minecraft);
            resolved = resolveEmptyPartnerModel(blockState, resolved, samplePos, minecraft);
            return resolved != null ? resolved : model;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            warn(failure);
            return model;
        }
        //?}
    }

    public static boolean isLeaf(Object state) {
        return TfcCompatConfig.enabled() && available()
                && state instanceof BlockState blockState && leafClass.isInstance(blockState.getBlock());
    }

    private static boolean isTfcTintedFluid(BlockState blockState) {
        if (!RoxyFluidStateBridge.isFluidBlockState(blockState)) return false;
        var fluidState = blockState.getFluidState();
        if (fluidState.isEmpty()) return false;
        var key = BuiltInRegistries.BLOCK.getKey(blockState.getBlock());
        String namespace = key.getNamespace();
        String path = key.getPath();
        if ("minecraft".equals(namespace) && "water".equals(path)) return true;
        return "tfc".equals(namespace) && path.contains("water");
    }

    private static int fluidTint(BlockState blockState, Minecraft minecraft, BlockPos position) {
        var fluidState = blockState.getFluidState();
        //? if forge {
        /*int argb = net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions
                .of(fluidState)
                .getTintColor(fluidState, minecraft.level, position);
        *///?} else {
        int argb = net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions
                .of(fluidState)
                .getTintColor(fluidState, minecraft.level, position);
        //?}
        return argb & 0xFFFFFF;
    }

    public static boolean supports(Object state) {
        if (!TfcCompatConfig.enabled() || !available() || !(state instanceof BlockState blockState)
                || RoxyFluidStateBridge.isFluidBlockState(blockState)) return false;
        Block block = blockState.getBlock();
        if (leafClass.isInstance(block)) return true;
        boolean tfcNamespace = "tfc".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace());
        if (!tfcNamespace) return false;
        //? if !forge {
        if (containsDynamicTfcModel(blockState)) return true;
        //?}
        if (colourProvider == null) return false;
        try {
            return colourProvider.invoke(null, block) != null;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            warn(failure);
            return false;
        }
    }

    public static Object normalize(Object state) {
        if (!isLeaf(state)) return state;
        BlockState leaf = (BlockState) state;
        BlockState defaults = leaf.getBlock().defaultBlockState();
        BlockState normalized = leaf;
        //? if forge {
        /*try {
            IntegerProperty distance = (IntegerProperty) leafDistance.invoke(leaf.getBlock());
            if (distance != null && normalized.hasProperty(distance) && defaults.hasProperty(distance)) {
                normalized = normalized.setValue(distance, defaults.getValue(distance));
            }
            if (leafPersistent != null && normalized.hasProperty(leafPersistent) && defaults.hasProperty(leafPersistent)) {
                normalized = normalized.setValue(leafPersistent, defaults.getValue(leafPersistent));
            }
            return normalized;
        } catch (ReflectiveOperationException | RuntimeException failure) {
            warn(failure);
            return leaf;
        }
        *///?} else {
        if (leafDistance != null && normalized.hasProperty(leafDistance) && defaults.hasProperty(leafDistance)) {
            normalized = normalized.setValue(leafDistance, defaults.getValue(leafDistance));
        }
        if (leafPersistent != null && normalized.hasProperty(leafPersistent) && defaults.hasProperty(leafPersistent)) {
            normalized = normalized.setValue(leafPersistent, defaults.getValue(leafPersistent));
        }
        return normalized;
        //?}
    }

    public static long calendarDay() {
        if (!TfcCompatConfig.enabled() || !available()) return Long.MIN_VALUE;
        try { return ((Number) day.invoke(calendar)).longValue(); }
        catch (ReflectiveOperationException failure) { warn(failure); return Long.MIN_VALUE; }
    }

    public static long[] calendarSnapshot() {
        if (!TfcCompatConfig.enabled() || !available()) return null;
        try { return new long[]{((Number) calendarTicks.invoke(calendar)).longValue(),
                ((Number) monthDays.invoke(calendar)).longValue()}; }
        catch (ReflectiveOperationException failure) { warn(failure); return null; }
    }

    public static Object clientLevel() { return Minecraft.getInstance().level; }

    public static boolean isOverworldClimate(Object level) {
        if (level == null || !available() || climateModel == null || overworldClimate == null) return false;
        try {
            Object model = climateModel.invoke(null, level);
            return overworldClimate.isInstance(model);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            return false;
        }
    }

    public static void requestClimate(Object level, int x, int z) {
        if (TfcCompatConfig.enabled()) RoxyTfcBackfill.request(level, x, z);
    }
    public static void tickClimate() {
        if (TfcCompatConfig.enabled()) {
            RoxyTfcBackfill.tick();
            Object level = clientLevel();
            long[] time = isOverworldClimate(level) ? calendarSnapshot() : null;
            if (time != null) RoxyTfcTerrainRefresh.tick(level, time[0], time[1]);
            else RoxyTfcTerrainRefresh.reset();
        } else {
            RoxyTfcBackfill.disable();
            RoxyTfcTerrainRefresh.disable();
        }
    }
    public static int pendingClimate() {
        return TfcCompatConfig.enabled() ? RoxyTfcBackfill.pendingCount() : 0;
    }

    public static int[] cameraChunk() {
        var position = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return new int[]{net.minecraft.util.Mth.floor(position.x) >> 4, net.minecraft.util.Mth.floor(position.z) >> 4};
    }

    private static BlockPos sampleCameraPos(Minecraft minecraft) {
        if (minecraft == null || minecraft.level == null || minecraft.gameRenderer == null) return null;
        var camera = minecraft.gameRenderer.getMainCamera();
        if (camera == null) return null;
        BlockPos pos = camera.getBlockPosition();
        return pos != null ? pos.immutable() : null;
    }

    public static Object[] evaluate(Object state, int x, int y, int z, Object climateSnapshot, Object calendarSnapshot) {
        if (!supports(state)) return null;
        boolean leaf = isLeaf(state);
        long[] time = calendarSnapshot instanceof long[] values && values.length == 2
                && values[1] > 0 && values[1] <= Integer.MAX_VALUE ? values : null;
        float[] snapshot = snapshotHookInstalled && calendarHookInstalled && time != null
                && climateSnapshot instanceof float[] values && values.length == 16 ? values : null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.isSameThread()) return null;
        BlockState blockState = (BlockState) state;
        Object sourceModel = minecraft.getBlockRenderer().getBlockModel(blockState);
        if (sourceModel == null) return null;
        Object previous = CLIMATE.get();
        long[] previousCalendar = CALENDAR.get();
        try {
            //? if forge {
            /*if (snapshot != null && climateModel.invoke(null, minecraft.level).getClass() != overworldClimate) snapshot = null;
            if (snapshot == null) {
                BlockPos samplePos = sampleCameraPos(minecraft);
                Object selected = sourceModel;
                int tint0 = samplePos != null
                        ? minecraft.getBlockColors().getColor(blockState, minecraft.level, samplePos, 0)
                        : minecraft.getBlockColors().getColor(blockState, null, null, 0);
                int tint1 = leaf ? -1 : (samplePos != null
                        ? minecraft.getBlockColors().getColor(blockState, minecraft.level, samplePos, 1)
                        : minecraft.getBlockColors().getColor(blockState, null, null, 1));
                return selected == null ? null : new Object[]{selected, tint0, tint1};
            }
            Object chunk = chunkConstructor.newInstance(new ChunkPos(x >> 4, z >> 4));
            CLIMATE.set(chunk);
            CALENDAR.set(time);
            Object rainfall = layerConstructor.newInstance(snapshot[0], snapshot[1], snapshot[2], snapshot[3]);
            Object temperature = layerConstructor.newInstance(snapshot[12], snapshot[13], snapshot[14], snapshot[15]);
            updatePacket.invoke(chunk, rainfall, temperature, forest, 0.0f, 0.0f);
            BlockPos position = new BlockPos(x, y, z);
            Object selected = sourceModel;
            int tint0 = minecraft.getBlockColors().getColor(blockState, minecraft.level, position, 0);
            int tint1 = leaf ? -1 : minecraft.getBlockColors().getColor(blockState, minecraft.level, position, 1);
            return new Object[]{selected, tint0, tint1};
            *///?} else {
            if (snapshot != null && climateModel.invoke(null, minecraft.level).getClass() != overworldClimate) snapshot = null;
            if (snapshot == null) {
                BlockPos samplePos = sampleCameraPos(minecraft);
                BakedModel selected = sourceModel instanceof BakedModel baked
                        ? resolveEmptyPartnerModel(blockState,
                                resolveModelForPosition(blockState, baked, samplePos, minecraft),
                                samplePos, minecraft)
                        : null;
                int tint0 = samplePos != null
                        ? minecraft.getBlockColors().getColor(blockState, minecraft.level, samplePos, 0)
                        : minecraft.getBlockColors().getColor(blockState, null, null, 0);
                int tint1 = leaf ? -1 : (samplePos != null
                        ? minecraft.getBlockColors().getColor(blockState, minecraft.level, samplePos, 1)
                        : minecraft.getBlockColors().getColor(blockState, null, null, 1));
                return selected == null ? null : new Object[]{selected, tint0, tint1};
            }
            Object chunk = chunkConstructor.newInstance(new ChunkPos(x >> 4, z >> 4));
            CLIMATE.set(chunk);
            CALENDAR.set(time);
            Object[] values = new Object[5];
            for (int i = 0; i < 4; i++) {
                int offset = i * 4;
                values[i] = layerConstructor.newInstance(snapshot[offset], snapshot[offset + 1],
                        snapshot[offset + 2], snapshot[offset + 3]);
            }
            values[4] = forest;
            updatePacket.invoke(chunk, values);
            BlockPos position = new BlockPos(x, y, z);
            Object selected = sourceModel instanceof BakedModel baked
                    ? resolveEmptyPartnerModel(blockState,
                            resolveModelForPosition(blockState, baked, position, minecraft),
                            position, minecraft)
                    : sourceModel;
            int tint0 = minecraft.getBlockColors().getColor(blockState, minecraft.level, position, 0);
            int tint1 = leaf ? -1 : minecraft.getBlockColors().getColor(blockState, minecraft.level, position, 1);
            return new Object[]{selected, tint0, tint1};
            //?}
        } catch (ReflectiveOperationException | RuntimeException failure) {
            warn(failure);
            return null;
        } finally {
            if (previous == null) CLIMATE.remove(); else CLIMATE.set(previous);
            if (previousCalendar == null) CALENDAR.remove(); else CALENDAR.set(previousCalendar);
        }
    }

    //? if !forge {
    private static boolean isTfcDynamicModel(BakedModel model) {
        return (modelClass != null && modelClass.isInstance(model))
                || (plantModelClass != null && plantModelClass.isInstance(model));
    }

    private static boolean containsDynamicTfcModel(BlockState state) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.getBlockRenderer() == null) return false;
            BakedModel model = minecraft.getBlockRenderer().getBlockModel(state);
            if (containsDynamicModel(state, model, 0)) return true;
            PartnerInfo partner = findEmptyPartner(state);
            if (partner != null) {
                BakedModel partnerModel = minecraft.getBlockRenderer().getBlockModel(partner.state);
                return containsDynamicModel(partner.state, partnerModel, 0);
            }
            return false;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    private static boolean containsDynamicModel(BlockState state, BakedModel model, int depth) throws IllegalAccessException {
        if (model == null || depth > 8) return false;
        if (isTfcDynamicModel(model)) return true;
        if (model instanceof WeightedBakedModel weighted) {
            BakedModel chosen = unwrapWeighted(weighted);
            return containsDynamicModel(state, chosen, depth + 1);
        }
        if (model instanceof MultiPartBakedModel multiPart && multiPartSelectors != null) {
            BitSet bits = multiPart.getSelectors(state);
            @SuppressWarnings("unchecked")
            List<Pair<Predicate<BlockState>, BakedModel>> list =
                    (List<Pair<Predicate<BlockState>, BakedModel>>) multiPartSelectors.get(multiPart);
            if (bits == null || list == null) return false;
            for (int i = bits.nextSetBit(0); i >= 0 && i < list.size(); i = bits.nextSetBit(i + 1)) {
                if (containsDynamicModel(state, list.get(i).getRight(), depth + 1)) return true;
            }
        }
        return false;
    }

    private static BakedModel unwrapWeighted(WeightedBakedModel weighted) throws IllegalAccessException {
        RandomSource random = RandomSource.create(42L);
        BakedModel current = weighted;
        while (current instanceof WeightedBakedModel w) {
            int totalWeight = totalModelWeight.getInt(w);
            if (totalWeight <= 0) return null;
            @SuppressWarnings("unchecked")
            List<WeightedEntry.Wrapper<?>> models = (List<WeightedEntry.Wrapper<?>>) weightedModels.get(w);
            //? if >=1.21.1 {
            Object picked = WeightedRandom.getWeightedItem(models, Math.abs((int) random.nextLong()) % totalWeight)
                    .map(WeightedEntry.Wrapper::data).orElse(null);
            //?} else {
            /*Object picked = WeightedRandom.getWeightedItem(models, Math.abs((int) random.nextLong()) % totalWeight)
                    .map(WeightedEntry.Wrapper::getData).orElse(null);
            *///?}
            if (!(picked instanceof BakedModel next)) return null;
            current = next;
        }
        return current;
    }

    private static BakedModel resolveModelForPosition(BlockState state, BakedModel model, BlockPos pos, Minecraft minecraft)
            throws ReflectiveOperationException {
        return resolveModelForPosition(state, model, pos, minecraft, 0);
    }

    private static BakedModel resolveModelForPosition(
            BlockState state,
            BakedModel model,
            BlockPos pos,
            Minecraft minecraft,
            int depth
    ) throws ReflectiveOperationException {
        if (model == null || depth > 8) return model;
        if (model instanceof WeightedBakedModel weighted) {
            BakedModel chosen = unwrapWeighted(weighted);
            return chosen == null ? model : resolveModelForPosition(state, chosen, pos, minecraft, depth + 1);
        }
        if (model instanceof MultiPartBakedModel multiPart && multiPartSelectors != null) {
            BitSet bits = multiPart.getSelectors(state);
            @SuppressWarnings("unchecked")
            List<Pair<Predicate<BlockState>, BakedModel>> list =
                    (List<Pair<Predicate<BlockState>, BakedModel>>) multiPartSelectors.get(multiPart);
            if (bits == null || list == null) return model;
            List<BakedModel> parts = new ArrayList<>();
            boolean changed = false;
            for (int i = bits.nextSetBit(0); i >= 0 && i < list.size(); i = bits.nextSetBit(i + 1)) {
                BakedModel originalPart = list.get(i).getRight();
                BakedModel resolvedPart = resolveModelForPosition(state, originalPart, pos, minecraft, depth + 1);
                if (resolvedPart != null) {
                    parts.add(resolvedPart);
                    if (resolvedPart != originalPart) changed = true;
                }
            }
            if (!changed || parts.isEmpty()) return model;
            return parts.size() == 1 ? parts.get(0) : new CompositeBakedModel(List.copyOf(parts), multiPart);
        }
        if (modelClass != null && modelClass.isInstance(model)) {
            Object selected = (pos != null && minecraft != null && minecraft.level != null)
                    ? selectModel.invoke(model, state, pos)
                    : denseModel.get(model);
            if (selected instanceof BakedModel next && next != model) {
                return resolveModelForPosition(state, next, pos, minecraft, depth + 1);
            }
            return model;
        }
        if (plantModelClass != null && plantModelClass.isInstance(model) && selectPlantModel != null) {
            if (pos != null && minecraft != null && minecraft.level != null) {
                Object selected = selectPlantModel.invoke(model, state, pos);
                if (selected instanceof BakedModel next && next != model) {
                    return resolveModelForPosition(state, next, pos, minecraft, depth + 1);
                }
            }
            return model;
        }
        return model;
    }

    private static BakedModel resolveEmptyPartnerModel(BlockState state, BakedModel resolved, BlockPos pos, Minecraft minecraft)
            throws ReflectiveOperationException {
        if (resolved == null || minecraft == null || hasAnyQuads(resolved, state)) return resolved;
        PartnerInfo partner = findEmptyPartner(state);
        if (partner == null) return resolved;
        BakedModel partnerRaw = minecraft.getBlockRenderer().getBlockModel(partner.state);
        BakedModel partnerResolved = resolveModelForPosition(partner.state, partnerRaw, pos, minecraft);
        if (partnerResolved == null) return resolved;
        if (quadsOverflowY(partnerResolved, partner.state, partner.takeUpperHalf)) {
            return new ShiftedBakedModel(partnerResolved, partner.state, partner.takeUpperHalf ? -1.0F : 1.0F);
        }
        return resolved;
    }

    private static PartnerInfo findEmptyPartner(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            String propName = property.getName();
            if (!propName.equals("part") && !propName.equals("half")) continue;
            String current = propertyNameOf(property, state.getValue(property));
            String target;
            boolean takeUpperHalf;
            if ("upper".equals(current)) {
                target = "lower";
                takeUpperHalf = true;
            } else if ("lower".equals(current)) {
                target = "upper";
                takeUpperHalf = false;
            } else {
                continue;
            }
            for (Comparable<?> value : property.getPossibleValues()) {
                if (target.equals(propertyNameOf(property, value))) {
                    return new PartnerInfo(setPropertyValue(state, property, value), takeUpperHalf);
                }
            }
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String propertyNameOf(Property property, Comparable value) {
        return property.getName(value);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState setPropertyValue(BlockState state, Property property, Comparable value) {
        return state.setValue(property, value);
    }

    private static boolean hasAnyQuads(BakedModel model, BlockState state) {
        RandomSource random = RandomSource.create(42L);
        if (!model.getQuads(state, null, random).isEmpty()) return true;
        for (Direction direction : Direction.values()) {
            if (!model.getQuads(state, direction, random).isEmpty()) return true;
        }
        return false;
    }

    private static boolean quadsOverflowY(BakedModel model, BlockState state, boolean upper) {
        RandomSource random = RandomSource.create(42L);
        if (quadListOverflowsY(model.getQuads(state, null, random), upper)) return true;
        for (Direction direction : Direction.values()) {
            if (quadListOverflowsY(model.getQuads(state, direction, random), upper)) return true;
        }
        return false;
    }

    private static boolean quadListOverflowsY(List<BakedQuad> quads, boolean upper) {
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            if (stride < 6 || stride * 4 != vertices.length) continue;
            for (int v = 0; v < 4; v++) {
                float y = Float.intBitsToFloat(vertices[v * stride + 1]);
                if (upper ? y > 1.001F : y < -0.001F) return true;
            }
        }
        return false;
    }

    private record PartnerInfo(BlockState state, boolean takeUpperHalf) {}

    private static final class CompositeBakedModel implements BakedModel {
        private final List<BakedModel> parts;
        private final BakedModel template;

        private CompositeBakedModel(List<BakedModel> parts, BakedModel template) {
            this.parts = parts;
            this.template = template;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            List<BakedQuad> combined = new ArrayList<>();
            for (BakedModel part : parts) {
                List<BakedQuad> quads = part.getQuads(state, side, random);
                if (!quads.isEmpty()) combined.addAll(quads);
            }
            return combined;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return template.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return template.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return template.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return template.isCustomRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return template.getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return template.getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {
            return template.getOverrides();
        }

        @Override
        public boolean equals(Object other) {
            return this == other || (other instanceof CompositeBakedModel that && parts.equals(that.parts));
        }

        @Override
        public int hashCode() {
            return parts.hashCode();
        }
    }

    private static final class ShiftedBakedModel implements BakedModel {
        private final BakedModel delegate;
        private final BlockState delegateState;
        private final float yShift;

        private ShiftedBakedModel(BakedModel delegate, BlockState delegateState, float yShift) {
            this.delegate = delegate;
            this.delegateState = delegateState;
            this.yShift = yShift;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            List<BakedQuad> source = delegate.getQuads(delegateState, side, random);
            if (source.isEmpty()) return List.of();
            List<BakedQuad> shifted = new ArrayList<>(source.size());
            for (BakedQuad quad : source) {
                int[] vertices = quad.getVertices().clone();
                int stride = vertices.length / 4;
                if (stride >= 6 && stride * 4 == vertices.length) {
                    for (int v = 0; v < 4; v++) {
                        int index = v * stride + 1;
                        vertices[index] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[index]) + yShift);
                    }
                }
                shifted.add(new BakedQuad(
                        vertices,
                        quad.getTintIndex(),
                        quad.getDirection(),
                        quad.getSprite(),
                        quad.isShade(),
                        quad.hasAmbientOcclusion()
                ));
            }
            return shifted;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return delegate.useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return delegate.isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return delegate.usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return delegate.isCustomRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return delegate.getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return delegate.getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {
            return delegate.getOverrides();
        }

        @Override
        public boolean equals(Object other) {
            return this == other
                    || (other instanceof ShiftedBakedModel that
                            && Float.floatToIntBits(yShift) == Float.floatToIntBits(that.yShift)
                            && delegateState.equals(that.delegateState)
                            && delegate.equals(that.delegate));
        }

        @Override
        public int hashCode() {
            int result = delegate.hashCode();
            result = 31 * result + delegateState.hashCode();
            result = 31 * result + Float.floatToIntBits(yShift);
            return result;
        }
    }
    //?}

    public static Object scopedClimate() {
        Object value = CLIMATE.get();
        return value != null && TfcCompatConfig.enabled() ? value : null;
    }

    public static void snapshotHookInstalled() { snapshotHookInstalled = true; }

    public static long[] scopedCalendar() {
        long[] value = CALENDAR.get();
        return value != null && TfcCompatConfig.enabled() ? value : null;
    }

    public static void calendarHookInstalled() { calendarHookInstalled = true; }

    public static void capture(Object data) {
        if (!TfcCompatConfig.enabled() || CLIMATE.get() != null || !available()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.isSameThread()) return;
        try {
            float[] snapshot = new float[16];
            //? if forge {
            /*for (int i = 0; i < layers.length; i++) {
                Object layer = layers[i].get(data);
                if (layer == null) return;
                for (int j = 0; j < 4; j++) {
                    float value = ((Number) corners[j].invoke(layer)).floatValue();
                    if (!Float.isFinite(value)) return;
                    snapshot[(i == 0 ? 0 : 12) + j] = value;
                }
            }
            *///?} else {
            for (int i = 0; i < 4; i++) {
                Object layer = layers[i].get(data);
                if (layer == null) return;
                for (int j = 0; j < 4; j++) {
                    float value = ((Number) corners[j].invoke(layer)).floatValue();
                    if (!Float.isFinite(value)) return;
                    snapshot[i * 4 + j] = value;
                }
            }
            //?}
            ChunkPos position = (ChunkPos) chunkPosition.invoke(data);
            capture.invoke(null, minecraft.level, position.x, position.z, snapshot);
        } catch (ReflectiveOperationException | RuntimeException failure) { warn(failure); }
    }

    private static void warn(Throwable failure) {
        if (!warned) {
            warned = true;
            LOGGER.warn("TFC seasonal LoD adapter could not use the installed API; keeping existing appearances", failure);
        }
    }
}
