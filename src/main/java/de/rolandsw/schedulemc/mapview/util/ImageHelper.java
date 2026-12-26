package de.rolandsw.schedulemc.mapview.util;

import de.rolandsw.schedulemc.mapview.MapViewConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public class ImageHelper {

    public static BufferedImage createBufferedImageFromIdentifier(ResourceLocation Identifier) {
        try {
            AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(Identifier);
            BufferedImage image = null;
            if (texture instanceof DynamicTexture dynamicTexture) {
                image = bufferedImageFromNativeImage(dynamicTexture.getPixels());
            }
            return image;
        } catch (Exception var5) {
            return null;
        }
    }

    public static NativeImage nativeImageFromBufferedImage(BufferedImage image) {
        if (image == null) {
            MapViewConstants.getLogger().warn("Cannot convert null BufferedImage to NativeImage");
            return null;
        }
        int width = image.getWidth();
        int height = image.getHeight();
        NativeImage nativeImage = new NativeImage(width, height, false);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int argb = image.getRGB(x, y);
                nativeImage.setPixelRGBA(x, y, argb);
            }
        }
        return nativeImage;
    }

    public static BufferedImage bufferedImageFromNativeImage(NativeImage image) {
        if (image.format() != Format.RGBA) {
            throw new IllegalStateException("invalid format. expected RGBA, got " + image.format() + "!");
        }
        int width = image.getWidth();
        int height = image.getHeight();
        BufferedImage bufferedImage = new BufferedImage(width, height, BufferedImage.TYPE_4BYTE_ABGR);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int argb = image.getPixelRGBA(x, y);
                bufferedImage.setRGB(x, y, argb);
            }
        }
        return bufferedImage;
    }

    public static BufferedImage blankImage(ResourceLocation Identifier, int w, int h) {
        return blankImage(Identifier, w, h, 64, 32);
    }

    public static BufferedImage blankImage(ResourceLocation Identifier, int w, int h, int imageWidth, int imageHeight) {
        return blankImage(Identifier, w, h, imageWidth, imageHeight, 0, 0, 0, 0);
    }

    public static BufferedImage blankImage(ResourceLocation Identifier, int w, int h, int r, int g, int b, int a) {
        return blankImage(Identifier, w, h, 64, 32, r, g, b, a);
    }

    public static BufferedImage blankImage(ResourceLocation Identifier, int w, int h, int imageWidth, int imageHeight, int r, int g, int b, int a) {
        try (InputStream is = MapViewConstants.getMinecraft().getResourceManager().getResource(Identifier).orElseThrow().open()) {
            BufferedImage mobSkin = ImageIO.read(is);
            BufferedImage temp = new BufferedImage(w * mobSkin.getWidth() / imageWidth, h * mobSkin.getWidth() / imageWidth, 6);
            Graphics2D g2 = temp.createGraphics();
            g2.setColor(new Color(r, g, b, a));
            g2.fillRect(0, 0, temp.getWidth(), temp.getHeight());
            g2.dispose();
            return temp;
        } catch (Exception var13) {
            MapViewConstants.getLogger().error("Failed getting mob: " + Identifier.toString() + " - " + var13.getLocalizedMessage(), var13);
            return null;
        }
    }

    public static BufferedImage blankImage(BufferedImage mobSkin, int w, int h) {
        return blankImage(mobSkin, w, h, 64, 32);
    }

    public static BufferedImage blankImage(BufferedImage mobSkin, int w, int h, int imageWidth, int imageHeight) {
        return blankImage(mobSkin, w, h, imageWidth, imageHeight, 0, 0, 0, 0);
    }

    public static BufferedImage blankImage(BufferedImage mobSkin, int w, int h, int r, int g, int b, int a) {
        return blankImage(mobSkin, w, h, 64, 32, r, g, b, a);
    }

    public static BufferedImage blankImage(BufferedImage mobSkin, int w, int h, int imageWidth, int imageHeight, int r, int g, int b, int a) {
        BufferedImage temp = new BufferedImage(w * mobSkin.getWidth() / imageWidth, h * mobSkin.getWidth() / imageWidth, 6);
        Graphics2D g2 = temp.createGraphics();
        g2.setColor(new Color(r, g, b, a));
        g2.fillRect(0, 0, temp.getWidth(), temp.getHeight());
        g2.dispose();
        return temp;
    }

    public static BufferedImage loadImage(ResourceLocation Identifier, int x, int y, int w, int h) {
        return loadImage(Identifier, x, y, w, h, 64, 32);
    }

    public static BufferedImage loadImage(ResourceLocation Identifier, int x, int y, int w, int h, int imageWidth, int imageHeight) {
        BufferedImage mobSkin = createBufferedImageFromIdentifier(Identifier);
        if (mobSkin != null) {
            return loadImage(mobSkin, x, y, w, h, imageWidth, imageHeight);
        } else {
            MapViewConstants.getLogger().warn("Failed getting image: " + Identifier.toString());
            return null;
        }
    }

    public static BufferedImage loadImage(BufferedImage mobSkin, int x, int y, int w, int h) {
        return loadImage(mobSkin, x, y, w, h, 64, 32);
    }

    public static BufferedImage loadImage(BufferedImage mobSkin, int x, int y, int w, int h, int imageWidth, int imageHeight) {
        float scale = ((float) mobSkin.getWidth() / imageWidth);
        int scaledW = Math.max(1, (int) (w * scale));
        int scaledH = Math.max(1, (int) (h * scale));
        int scaledX = Math.min(mobSkin.getWidth() - scaledW, (int) (x * scale));
        int scaledY = Math.min(mobSkin.getHeight() - scaledH, (int) (y * scale));
        return mobSkin.getSubimage(scaledX, scaledY, scaledW, scaledH);
    }

    public static BufferedImage addImages(BufferedImage base, BufferedImage overlay, float x, float y, int baseWidth, int baseHeight) {
        int scale = base.getWidth() / baseWidth;
        Graphics gfx = base.getGraphics();
        gfx.drawImage(overlay, (int) (x * scale), (int) (y * scale), null);
        gfx.dispose();
        return base;
    }

    public static BufferedImage scaleImage(BufferedImage image, float scaleBy) {
        if (scaleBy == 1.0F) {
            return image;
        } else {
            int type = image.getType();
            if (type == BufferedImage.TYPE_BYTE_INDEXED) {
                type = BufferedImage.TYPE_4BYTE_ABGR;
            }

            int newWidth = Math.max(1, (int) (image.getWidth() * scaleBy));
            int newHeight = Math.max(1, (int) (image.getHeight() * scaleBy));
            BufferedImage tmp = new BufferedImage(newWidth, newHeight, type);
            Graphics2D g2 = tmp.createGraphics();
            g2.drawImage(image, 0, 0, newWidth, newHeight, null);
            g2.dispose();
            return tmp;
        }
    }

    public static BufferedImage scaleImage(BufferedImage image, float xScaleBy, float yScaleBy) {
        if (xScaleBy == 1.0F && yScaleBy == 1.0F) {
            return image;
        } else {
            int type = image.getType();
            if (type == BufferedImage.TYPE_BYTE_INDEXED) {
                type = BufferedImage.TYPE_4BYTE_ABGR;
            }

            int newWidth = Math.max(1, (int) (image.getWidth() * xScaleBy));
            int newHeight = Math.max(1, (int) (image.getHeight() * yScaleBy));
            BufferedImage tmp = new BufferedImage(newWidth, newHeight, type);
            Graphics2D g2 = tmp.createGraphics();
            g2.drawImage(image, 0, 0, newWidth, newHeight, null);
            g2.dispose();
            return tmp;
        }
    }

    public static BufferedImage pad(BufferedImage base) {
        int dim = Math.max(base.getWidth(), base.getHeight());
        int outlineWidth = 3;
        int size = dim + outlineWidth * 2;
        BufferedImage frame = new BufferedImage(size, size, base.getType());
        Graphics gfx = frame.getGraphics();
        gfx.drawImage(base, (size - base.getWidth()) / 2, (size - base.getHeight()) / 2, base.getWidth(), base.getHeight(), null);
        gfx.dispose();
        return frame;
    }

    public static BufferedImage fillOutline(BufferedImage image, boolean outline, int passes) {
        return fillOutline(image, outline, false, 0.0F, 0.0F, passes);
    }

    public static BufferedImage fillOutline(BufferedImage image, boolean outline, boolean armor, float intendedWidth, float intendedHeight, int passes) {
        BufferedImage result = image;
        if (outline) {
            for (int t = 0; t < passes; ++t) {
                result = fillOutline(result, true, armor, intendedWidth, intendedHeight);
            }
        }

        return fillOutline(result, false, armor, intendedWidth, intendedHeight);
    }

    private static BufferedImage fillOutline(BufferedImage image, boolean solid, boolean armor, float intendedWidth, float intendedHeight) {
        float armorOutlineFractionHorizontal = intendedWidth / 2.0F - 1.0F;
        float armorOutlineFractionVertical = intendedHeight / 2.0F - 1.0F;
        BufferedImage temp = new BufferedImage(image.getWidth(), image.getHeight(), image.getType());
        Graphics gfx = temp.getGraphics();
        gfx.drawImage(image, 0, 0, null);
        gfx.dispose();
        int imageWidth = image.getWidth();
        int imageHeight = image.getHeight();

        for (int t = 0; t < image.getWidth(); ++t) {
            for (int s = 0; s < image.getHeight(); ++s) {
                int color = image.getRGB(t, s);
                if ((color >> 24 & 0xFF) == 0) {
                    int newColor = sampleNonTransparentNeighborPixel(t, s, image);
                    if (newColor != -420) {
                        if (solid) {
                            if (armor && !(t <= (imageWidth / 2f) - armorOutlineFractionHorizontal) && !(t >= (imageWidth / 2f) + armorOutlineFractionHorizontal - 1.0F) && !(s <= (imageHeight / 2f) - armorOutlineFractionVertical) && !(s >= (imageHeight / 2f) + armorOutlineFractionVertical - 1.0F)) {
                                newColor = 0;
                            } else {
                                newColor = -16777216;
                            }
                        } else {
                            int red = newColor >> 16 & 0xFF;
                            int green = newColor >> 8 & 0xFF;
                            int blue = newColor & 0xFF;
                            newColor = (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
                        }

                        temp.setRGB(t, s, newColor);
                    }
                }
            }
        }

        return temp;
    }

    private static int sampleNonTransparentNeighborPixel(int x, int y, BufferedImage image) {
        if (x > 0) {
            int color = image.getRGB(x - 1, y);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x < image.getWidth() - 1) {
            int color = image.getRGB(x + 1, y);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (y > 0) {
            int color = image.getRGB(x, y - 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (y < image.getHeight() - 1) {
            int color = image.getRGB(x, y + 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x > 0 && y > 0) {
            int color = image.getRGB(x - 1, y - 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x > 0 && y < image.getHeight() - 1) {
            int color = image.getRGB(x - 1, y + 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x < image.getWidth() - 1 && y > 0) {
            int color = image.getRGB(x + 1, y - 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x < image.getWidth() - 1 && y < image.getHeight() - 1) {
            int color = image.getRGB(x + 1, y + 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        return -420;
    }

    public static NativeImage fillOutline(NativeImage image, boolean outline, int passes) {
        return fillOutline(image, outline, false, 0.0F, 0.0F, passes);
    }

    public static NativeImage fillOutline(NativeImage image, boolean outline, boolean armor, float intendedWidth, float intendedHeight, int passes) {
        NativeImage result = image;
        if (outline) {
            for (int t = 0; t < passes; ++t) {
                result = fillOutline(result, true, armor, intendedWidth, intendedHeight);
            }
        }

        return fillOutline(result, false, armor, intendedWidth, intendedHeight);
    }

    private static NativeImage fillOutline(NativeImage image, boolean solid, boolean armor, float intendedWidth, float intendedHeight) {
        float armorOutlineFractionHorizontal = intendedWidth / 2.0F - 1.0F;
        float armorOutlineFractionVertical = intendedHeight / 2.0F - 1.0F;
        NativeImage temp = new NativeImage(image.getWidth(), image.getHeight(), false);
        temp.copyFrom(image);
        int imageWidth = image.getWidth();
        int imageHeight = image.getHeight();

        for (int t = 0; t < image.getWidth(); ++t) {
            for (int s = 0; s < image.getHeight(); ++s) {
                int color = temp.getPixelRGBA(t, s);
                if ((color >> 24 & 0xFF) == 0) {
                    int newColor = sampleNonTransparentNeighborPixel(t, s, temp);
                    if (newColor != -420) {
                        if (solid) {
                            if (armor && !(t <= (imageWidth / 2f) - armorOutlineFractionHorizontal) && !(t >= (imageWidth / 2f) + armorOutlineFractionHorizontal - 1.0F) && !(s <= (imageHeight / 2f) - armorOutlineFractionVertical) && !(s >= (imageHeight / 2f) + armorOutlineFractionVertical - 1.0F)) {
                                newColor = 0;
                            } else {
                                newColor = -16777216;
                            }
                        } else {
                            int red = newColor >> 16 & 0xFF;
                            int green = newColor >> 8 & 0xFF;
                            int blue = newColor & 0xFF;
                            newColor = (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
                        }

                        image.setPixelRGBA(t, s, newColor);
                    }
                }
            }
        }
        temp.close();
        return image;
    }

    private static int sampleNonTransparentNeighborPixel(int x, int y, NativeImage image) {
        if (x > 0) {
            int color = image.getPixelRGBA(x - 1, y);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x < image.getWidth() - 1) {
            int color = image.getPixelRGBA(x + 1, y);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (y > 0) {
            int color = image.getPixelRGBA(x, y - 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (y < image.getHeight() - 1) {
            int color = image.getPixelRGBA(x, y + 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x > 0 && y > 0) {
            int color = image.getPixelRGBA(x - 1, y - 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x > 0 && y < image.getHeight() - 1) {
            int color = image.getPixelRGBA(x - 1, y + 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x < image.getWidth() - 1 && y > 0) {
            int color = image.getPixelRGBA(x + 1, y - 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        if (x < image.getWidth() - 1 && y < image.getHeight() - 1) {
            int color = image.getPixelRGBA(x + 1, y + 1);
            if ((color >> 24 & 0xFF) > 50) {
                return color;
            }
        }

        return -420;
    }

    public static BufferedImage trim(BufferedImage image) {
        int left = -1;
        int right = image.getWidth();
        int top = -1;
        int bottom = image.getHeight();
        boolean foundColor = false;
        int color;

        while (!foundColor && left < right - 1) {
            ++left;

            for (int t = 0; t < image.getHeight(); ++t) {
                color = image.getRGB(left, t);
                if (color >> 24 != 0) {
                    foundColor = true;
                }
            }
        }

        foundColor = false;

        while (!foundColor && right > left) {
            --right;

            for (int t = 0; t < image.getHeight(); ++t) {
                color = image.getRGB(right, t);
                if (color >> 24 != 0) {
                    foundColor = true;
                }
            }
        }

        foundColor = false;

        while (!foundColor && top < bottom - 1) {
            ++top;

            for (int t = 0; t < image.getWidth(); ++t) {
                color = image.getRGB(t, top);
                if (color >> 24 != 0) {
                    foundColor = true;
                }
            }
        }

        foundColor = false;

        while (!foundColor && bottom > top) {
            --bottom;

            for (int t = 0; t < image.getWidth(); ++t) {
                color = image.getRGB(t, bottom);
                if (color >> 24 != 0) {
                    foundColor = true;
                }
            }
        }

        return image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }

    public static BufferedImage colorify(BufferedImage image, float r, float g, float b) {
        BufferedImage temp = new BufferedImage(image.getWidth(), image.getHeight(), 3);
        Graphics2D gfx = temp.createGraphics();
        gfx.drawImage(image, 0, 0, null);
        gfx.dispose();

        for (int x = 0; x < temp.getWidth(); ++x) {
            for (int y = 0; y < temp.getHeight(); ++y) {
                int ax = temp.getColorModel().getAlpha(temp.getRaster().getDataElements(x, y, null));
                int rx = temp.getColorModel().getRed(temp.getRaster().getDataElements(x, y, null));
                int gx = temp.getColorModel().getGreen(temp.getRaster().getDataElements(x, y, null));
                int bx = temp.getColorModel().getBlue(temp.getRaster().getDataElements(x, y, null));
                rx = (int) (rx * r);
                gx = (int) (gx * g);
                bx = (int) (bx * b);
                temp.setRGB(x, y, ax << 24 | rx << 16 | gx << 8 | bx);
            }
        }

        return temp;
    }

    public static BufferedImage colorify(BufferedImage image, int r, int g, int b) {
        return colorify(image, r / 255.0F, g / 255.0F, b / 255.0F);
    }

    public static BufferedImage colorify(BufferedImage image, int rgb) {
        return colorify(image, rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF);
    }

}
