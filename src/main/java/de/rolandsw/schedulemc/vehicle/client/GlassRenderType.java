package de.rolandsw.schedulemc.vehicle.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/** Durchscheinendes Glas, das keine Tiefe schreibt. Sonst wären Mitfahrer hinter der Scheibe unsichtbar. */
public abstract class GlassRenderType extends RenderType {
    private static final Function<ResourceLocation, RenderType> GLASS = Util.memoize(texture -> create("schedulemc_vehicle_glass",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, true,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    private GlassRenderType(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean a, boolean b, Runnable on, Runnable off) {
        super(name, format, mode, size, a, b, on, off);
    }

    public static RenderType glass(ResourceLocation texture) {
        return GLASS.apply(texture);
    }
}
