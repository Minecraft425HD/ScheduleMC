package de.rolandsw.schedulemc.mapview.textures;

import com.google.common.collect.Maps;
import de.rolandsw.schedulemc.mapview.MapViewConstants;
import de.rolandsw.schedulemc.mapview.util.ImageHelper;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public class TextureAtlas extends AbstractTexture {
    private final HashMap<Object, Sprite> mapRegisteredSprites;
    private final HashMap<Object, Sprite> mapUploadedSprites;
    private final String basePath;
    private final IIconCreator iconCreator;
    private final Sprite missingImage;
    private final Sprite failedImage;
    private Stitcher stitcher;
    private ResourceLocation resourceLocation;

    public TextureAtlas(String basePath, ResourceLocation resourceLocation) {
        this(basePath, resourceLocation, null);
    }

    public TextureAtlas(String basePath, ResourceLocation resourceLocation, IIconCreator iconCreator) {
        this.mapRegisteredSprites = Maps.newHashMap();
        this.mapUploadedSprites = Maps.newHashMap();
        this.missingImage = new Sprite("missingno", this);
        this.failedImage = new Sprite("notfound", this);
        this.basePath = basePath;
        this.iconCreator = iconCreator;
        this.resourceLocation = resourceLocation;
        Minecraft.getInstance().getTextureManager().register(resourceLocation, this);
    }

    public void setFilter(boolean linearFilter, boolean mipmap) {
        // linearFilter and mipmap fields removed (unused)
    }

    private void initMissingImage() {
        this.missingImage.setTextureData(new NativeImage(1, 1, true));
        this.failedImage.copyFrom(this.missingImage);
        this.failedImage.setTextureData(new NativeImage(1, 1, true));
    }

    public void load(ResourceManager manager) {
        if (this.iconCreator != null) {
            this.loadTextureAtlas(this.iconCreator);
        }

    }

    public void reset() {
        for (Sprite e : this.mapRegisteredSprites.values()) {
            e.setTextureData(null);
        }
        for (Sprite e : this.mapUploadedSprites.values()) {
            e.setTextureData(null);
        }
        this.mapRegisteredSprites.clear();
        this.mapUploadedSprites.clear();
        this.initMissingImage();
        
        int glMaxTextureSize = 16384; // Use reasonable default for 1.20.1
        this.stitcher = new Stitcher(glMaxTextureSize, glMaxTextureSize, 0);
    }

    public void loadTextureAtlas(IIconCreator iconCreator) {
        this.reset();
        iconCreator.addIcons(this);
        this.stitch();
    }

    public void stitch() {
        for (Map.Entry<Object, Sprite> entry : this.mapRegisteredSprites.entrySet()) {
            Sprite icon = entry.getValue();
            if (icon.getTextureData() != null) {
                this.stitcher.addSprite(icon);
            }
        }

        this.stitcher.doStitch();

        MapViewConstants.getLogger().info("Created: {}x{} {}-atlas", new Object[] { this.stitcher.getCurrentImageWidth(), this.stitcher.getCurrentImageHeight(), this.basePath });

        HashMap<Object, Sprite> tempMapRegisteredSprites = Maps.newHashMap(this.mapRegisteredSprites);
        for (Sprite icon : this.stitcher.getStitchSlots()) {
            Object iconName = icon.getIconName();
            tempMapRegisteredSprites.remove(iconName);
            this.mapUploadedSprites.put(iconName, icon);
            this.mapRegisteredSprites.remove(iconName);

            // Texture upload handled by Minecraft's texture system
        }

        for (Sprite icon : tempMapRegisteredSprites.values()) {
            if (icon.getTextureData() != null) {
                icon.copyFrom(this.missingImage);
                this.mapRegisteredSprites.remove(icon.getIconName());
            }
        }

        this.missingImage.initSprite(this.getHeight(), this.getWidth(), 0, 0);
        this.failedImage.initSprite(this.getHeight(), this.getWidth(), 0, 0);
        if (MapViewConstants.DEBUG) {
            saveDebugImage();
        }
    }

    public void saveDebugImage() {
    }

    public Sprite getAtlasSprite(Object name) {
        Sprite icon = this.mapUploadedSprites.get(name);
        if (icon == null) {
            icon = this.missingImage;
        }

        return icon;
    }

    public Sprite registerIconForBufferedImage(Object name, BufferedImage bufferedImage) {
        if (bufferedImage == null) {
            MapViewConstants.getLogger().warn("Cannot register icon for null BufferedImage: " + name);
            return null;
        }
        NativeImage img = ImageHelper.nativeImageFromBufferedImage(bufferedImage);
        return registerIconForBufferedImage(name, img);
    }

    public Sprite registerIconForBufferedImage(Object name, NativeImage bufferedImage) {
        if (name != null) {
            Sprite icon = this.mapRegisteredSprites.get(name);
            if (icon == null) {
                icon = Sprite.spriteFromString(name, this);
                icon.setTextureData(bufferedImage);
                this.mapRegisteredSprites.put(name, icon);
            }

            return icon;
        } else {
            throw new IllegalArgumentException("Name cannot be null!");
        }
    }

    public int getWidth() {
        return this.stitcher.getCurrentWidth();
    }

    public int getHeight() {
        return this.stitcher.getCurrentHeight();
    }

    public ResourceLocation getIdentifier() {
        return resourceLocation;
    }
}
