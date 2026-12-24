import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * Erzeugt 16x16-Blocktexturen fuer alles, was noch eine einfarbige Platzhalter-Textur hat.
 * Aufruf: java tools/TextureGen.java src/main/resources/assets/schedulemc/textures/block
 * Gestaltete Texturen (mehr als fuenf Farben) bleiben unangetastet.
 */
public class TextureGen {

    static BufferedImage img;
    static Random random;

    public static void main(String[] args) throws Exception {
        int written = 0;
        for (File file : new File(args[0]).listFiles((d, n) -> n.endsWith(".png"))) {
            String name = file.getName().replace(".png", "");
            BufferedImage old = ImageIO.read(file);
            if (name.startsWith("diesel") || old.getWidth() != 16 || old.getHeight() != 16 || colors(old) > 5) continue;
            img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            random = new Random(name.replaceAll("^(small|medium|large|big)_", "").hashCode());
            if (name.contains("_plant_stage")) plant(name);
            else if (name.endsWith("_plant") || name.equals("grapevine")) bush(name);
            else machine(name, dominant(old));
            ImageIO.write(img, "png", file);
            written++;
        }
        System.out.println(written + " textures written");
    }

    static int colors(BufferedImage image) {
        Set<Integer> set = new HashSet<>();
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) set.add(image.getRGB(x, y));
        return set.size();
    }

    static int dominant(BufferedImage image) {
        return image.getRGB(8, 8) | 0xFF000000;
    }

    // ───────────────────────── Zeichenhilfen ─────────────────────────

    static void px(int x, int y, int color) {
        if (x >= 0 && x < 16 && y >= 0 && y < 16) img.setRGB(x, y, color | 0xFF000000);
    }

    static void rect(int x0, int y0, int x1, int y1, int color) {
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) px(x, y, color);
    }

    static int shade(int color, double factor) {
        int r = (int) Math.max(0, Math.min(255, ((color >> 16) & 0xFF) * factor));
        int g = (int) Math.max(0, Math.min(255, ((color >> 8) & 0xFF) * factor));
        int b = (int) Math.max(0, Math.min(255, (color & 0xFF) * factor));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static void noise(int x0, int y0, int x1, int y1, int color, double spread) {
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) px(x, y, shade(color, 1 - spread / 2 + random.nextDouble() * spread));
    }

    static void frame(int color) {
        for (int i = 0; i < 16; i++) {
            px(i, 0, shade(color, 1.25));
            px(0, i, shade(color, 1.12));
            px(i, 15, shade(color, 0.55));
            px(15, i, shade(color, 0.68));
        }
    }

    static void rivet(int x, int y, int color) {
        px(x, y, shade(color, 1.45));
        px(x + 1, y + 1, shade(color, 0.6));
    }

    // ───────────────────────── Maschinen ─────────────────────────

    static void machine(String name, int base) {
        boolean dull = Math.abs(((base >> 16) & 0xFF) - (base & 0xFF)) < 8;
        if (name.contains("barrel")) barrel(name.contains("aging") ? 0x8B5A2F : name.contains("honey") ? 0xA8772F : 0x7A4A2A);
        else if (name.contains("beehive") || name.equals("apiary")) hive(base);
        else if (name.startsWith("climate_lamp")) lamp(name);
        else if (name.equals("cash_block")) cash();
        else if (name.contains("cave")) cave();
        else if (name.contains("cabinet") || name.contains("display_case")) cabinet(dull ? 0x6E4A2C : base);
        else if (name.contains("jar")) jar();
        else if (name.contains("kettle") || name.contains("cooker") || name.contains("mash_tun") || name.contains("vat"))
            kettle(name.contains("vat") ? (name.contains("curdling") ? 0xB9B2A2 : 0x5E7480) : dull ? 0x8A8F96 : base);
        else if (name.contains("tank") || name.contains("crystallizer") || name.contains("distillation")
                || name.contains("refinery")) tank(dull ? 0x848C95 : base, name);
        else if (name.contains("press")) press(dull ? 0x6F737A : base);
        else if (name.contains("chamber") || name.contains("oven") || name.contains("roaster") || name.contains("dryer")
                || name.contains("tunnel") || name.contains("roasting")) oven(dull ? 0x70747A : base, name);
        else if (name.contains("table")) table(base);
        else station(dull ? 0x6D7178 : base, name);
        sizeMark(name);
    }

    static void sizeMark(String name) {
        int dots = name.startsWith("small_") ? 1 : name.startsWith("medium_") ? 2
                : name.startsWith("large_") || name.startsWith("big_") ? 3 : 0;
        for (int i = 0; i < dots; i++) rect(2 + i * 3, 13, 3 + i * 3, 13, 0xF2C45A);
    }

    static void barrel(int wood) {
        for (int x = 0; x < 16; x++) {
            double stave = x % 4 == 0 ? 0.7 : x % 4 == 2 ? 1.08 : 1.0;
            for (int y = 0; y < 16; y++) px(x, y, shade(wood, stave * (0.94 + random.nextDouble() * 0.12)));
        }
        for (int y : new int[]{2, 11}) {
            rect(0, y, 15, y + 1, 0x54585E);
            rect(0, y, 15, y, 0x7A8089);
            rivet(3, y, 0x7A8089);
            rivet(12, y, 0x7A8089);
        }
        rect(7, 7, 8, 8, 0x3A2413);
        px(7, 9, 0xC9A24A);
        frame(wood);
    }

    static void hive(int base) {
        noise(0, 0, 15, 15, base, 0.14);
        for (int y : new int[]{0, 5, 10}) rect(0, y, 15, y, shade(base, 0.62));
        rect(5, 12, 10, 12, 0x2E1F10);
        rect(4, 13, 11, 13, shade(base, 1.2));
        px(3, 7, 0xF4C430);
        px(4, 7, 0x2A2A2A);
        px(11, 3, 0xF4C430);
        px(12, 3, 0x2A2A2A);
        frame(base);
    }

    static void lamp(String name) {
        int glow = name.endsWith("cold") ? 0x9FD4FF : name.endsWith("warm") ? 0xFFB55A : 0x5B6068;
        noise(0, 0, 15, 15, 0x3A3E45, 0.08);
        rect(2, 2, 13, 13, shade(glow, 0.7));
        rect(3, 3, 12, 12, glow);
        for (int i = 3; i <= 12; i += 3) {
            rect(i, 3, i, 12, shade(glow, 0.82));
            rect(3, i, 12, i, shade(glow, 0.82));
        }
        rect(5, 5, 6, 6, shade(glow, 1.35));
        int count = name.contains("large") ? 3 : name.contains("medium") ? 2 : 1;
        for (int i = 0; i < count; i++) px(2 + i * 2, 14, 0xF2C45A);
        frame(0x3A3E45);
    }

    static void cash() {
        noise(0, 0, 15, 15, 0x4E8A55, 0.10);
        for (int y = 0; y < 16; y += 4) {
            rect(0, y, 15, y, 0x2F5C36);
            rect(1, y + 1, 14, y + 1, 0x79B57E);
        }
        rect(6, 0, 9, 15, 0xE7E1CC);
        rect(6, 0, 6, 15, 0xC4BDA6);
        for (int y = 2; y < 16; y += 4) px(8, y, 0x4E8A55);
        frame(0x4E8A55);
    }

    static void cave() {
        noise(0, 0, 15, 15, 0x77706A, 0.30);
        rect(4, 6, 11, 15, 0x2A2320);
        rect(5, 4, 10, 5, 0x2A2320);
        rect(3, 7, 3, 15, 0x9A928A);
        rect(12, 7, 12, 15, 0x9A928A);
        rect(5, 3, 10, 3, 0x9A928A);
        rect(5, 10, 10, 10, 0x6B4A2C);
        rect(6, 8, 7, 9, 0xD8B45A);
        rect(8, 8, 9, 9, 0xC9A04A);
        frame(0x77706A);
    }

    static void cabinet(int wood) {
        noise(0, 0, 15, 15, wood, 0.12);
        rect(2, 2, 7, 13, 0x8FB4C4);
        rect(9, 2, 13, 13, 0x8FB4C4);
        for (int y : new int[]{5, 9}) rect(2, y, 13, y, shade(wood, 0.7));
        rect(3, 3, 4, 4, 0xD9EEF5);
        rect(10, 3, 10, 4, 0xD9EEF5);
        px(7, 8, 0xE8C96A);
        px(9, 8, 0xE8C96A);
        frame(wood);
    }

    static void jar() {
        noise(0, 0, 15, 15, 0x4A4E55, 0.08);
        rect(5, 2, 10, 3, 0xB78A4A);
        rect(3, 4, 12, 13, 0x9CC3CF);
        rect(4, 7, 11, 12, 0x5C7F3A);
        noise(4, 7, 11, 12, 0x6B8F45, 0.5);
        rect(4, 5, 4, 11, 0xE4F4F8);
        frame(0x4A4E55);
    }

    static void kettle(int metal) {
        noise(0, 0, 15, 15, metal, 0.08);
        rect(0, 1, 15, 2, shade(metal, 1.3));
        rect(0, 3, 15, 3, shade(metal, 0.65));
        for (int x = 3; x < 6; x++) rect(x, 4, x, 14, shade(metal, x == 4 ? 1.35 : 1.18));
        for (int x = 2; x < 16; x += 4) rivet(x, 5, metal);
        rect(9, 7, 13, 11, shade(metal, 0.55));
        rect(10, 8, 12, 10, 0xEDEBE4);
        px(11, 9, 0xC8402E);
        px(12, 8, 0xC8402E);
        rect(0, 14, 15, 15, shade(metal, 0.5));
        frame(metal);
    }

    static void tank(int metal, String name) {
        for (int x = 0; x < 16; x++) {
            double curve = 0.72 + 0.55 * Math.sin((x + 0.5) / 16.0 * Math.PI);
            for (int y = 0; y < 16; y++) px(x, y, shade(metal, curve * (0.96 + random.nextDouble() * 0.08)));
        }
        rect(0, 3, 15, 3, shade(metal, 0.6));
        rect(0, 12, 15, 12, shade(metal, 0.6));
        int liquid = name.contains("water") ? 0x4A90D9 : name.contains("wine") || name.contains("beer") ? 0xC98A2E
                : name.contains("distillation") ? 0x7FD0C0 : 0x9DB13F;
        rect(10, 4, 12, 11, 0x2F3338);
        rect(11, 7, 11, 11, liquid);
        px(11, 6, shade(liquid, 1.3));
        rect(3, 6, 5, 8, shade(metal, 0.55));
        px(4, 7, 0xC8402E);
        frame(metal);
    }

    static void press(int body) {
        noise(0, 0, 15, 15, shade(body, 0.75), 0.10);
        rect(1, 1, 3, 14, body);
        rect(12, 1, 14, 14, body);
        rect(1, 1, 14, 3, shade(body, 1.15));
        rect(7, 3, 8, 8, 0xC9CDD3);
        for (int y = 4; y <= 8; y += 2) rect(7, y, 8, y, 0x8A9099);
        rect(4, 8, 11, 9, 0xAEB3BB);
        rect(4, 10, 11, 11, shade(body, 0.45));
        rect(3, 12, 12, 14, shade(body, 1.05));
        rivet(2, 2, body);
        rivet(12, 2, body);
        frame(body);
    }

    static void oven(int body, String name) {
        noise(0, 0, 15, 15, body, 0.10);
        rect(2, 2, 13, 4, shade(body, 0.6));
        px(4, 3, 0x66E07A);
        px(7, 3, 0xF2C45A);
        rect(10, 3, 11, 3, 0xEDEBE4);
        rect(2, 6, 13, 13, shade(body, 0.55));
        int glow = name.contains("cooling") ? 0x8ECBFF : name.contains("aging") || name.contains("chamber")
                ? 0x8B5A2F : 0xE8812E;
        rect(4, 8, 11, 11, shade(glow, 0.75));
        noise(5, 9, 10, 10, glow, 0.35);
        rect(4, 7, 11, 7, 0xC9CDD3);
        frame(body);
    }

    static void table(int base) {
        int wood = 0xA47A48;
        noise(0, 0, 15, 15, wood, 0.12);
        for (int x = 0; x < 16; x += 5) rect(x, 0, x, 15, shade(wood, 0.72));
        rect(2, 2, 7, 7, shade(base, 1.2));
        rect(2, 4, 7, 4, 0xC9B27A);
        rect(9, 3, 13, 6, 0xEDEBE4);
        rect(10, 4, 12, 4, 0x8A9099);
        rect(3, 10, 6, 11, 0x8A9099);
        rect(9, 9, 13, 11, 0x6B4A2C);
        frame(wood);
    }

    static void station(int body, String name) {
        noise(0, 0, 15, 15, body, 0.10);
        rect(1, 1, 14, 6, shade(body, 0.62));
        rect(2, 2, 8, 5, 0x22343A);
        for (int i = 0; i < 3; i++) rect(3, 2 + i + (i > 0 ? i - 1 : 0), 4 + random.nextInt(4), 2 + i, 0x63D8B4);
        px(10, 2, 0x66E07A);
        px(12, 2, 0xF2C45A);
        px(10, 4, 0xE4604E);
        px(12, 4, 0x6AA8FF);
        rect(2, 9, 13, 14, shade(body, 0.8));
        if (name.contains("grinder") || name.contains("mill") || name.contains("crush") || name.contains("winnow")) {
            rect(4, 8, 11, 9, 0xC9CDD3);
            rect(5, 10, 10, 10, 0xAEB3BB);
            rect(6, 11, 9, 11, 0x8A9099);
            rect(6, 13, 9, 14, 0x6B4A2C);
        } else if (name.contains("bottl")) {
            for (int x = 3; x <= 11; x += 4) {
                rect(x, 11, x + 1, 14, 0x3E7C4A);
                rect(x, 9, x, 10, 0x9CD0A8);
            }
        } else if (name.contains("packag") || name.contains("wrapp")) {
            rect(3, 10, 8, 14, 0xC49A5E);
            rect(5, 10, 6, 14, 0xE7D9B0);
            rect(10, 11, 13, 14, 0xD9C28E);
        } else {
            rect(3, 10, 12, 10, 0xC9CDD3);
            for (int x = 4; x <= 11; x += 2) rect(x, 11, x, 13, shade(body, 0.55));
            rect(6, 8, 9, 8, 0x8A9099);
        }
        frame(body);
    }

    // ───────────────────────── Pflanzen ─────────────────────────

    static int leafColor(String name) {
        if (name.startsWith("burley")) return 0x6F9A3A;
        if (name.startsWith("oriental")) return 0x8BAF52;
        if (name.startsWith("havana")) return 0x4E7F35;
        if (name.startsWith("virginia")) return 0x5E9C3E;
        if (name.startsWith("cannabis_indica")) return 0x2F6B33;
        if (name.startsWith("cannabis_sativa")) return 0x55A03C;
        if (name.startsWith("cannabis_autoflower")) return 0x7BA83C;
        if (name.startsWith("cannabis")) return 0x3F8A3A;
        if (name.startsWith("colombian")) return 0x3C8C4A;
        if (name.startsWith("bolivian")) return 0x58964E;
        if (name.startsWith("afghan")) return 0x6E9C6A;
        if (name.startsWith("indian")) return 0x739E58;
        return 0x5F9470;
    }

    static void leaf(int x, int y, int dir, int length, int color, boolean broad) {
        for (int i = 1; i <= length; i++) {
            int lx = x + dir * i;
            int ly = y - (broad ? (i > length / 2 ? 0 : 1) : i / 2);
            px(lx, ly, shade(color, i % 2 == 0 ? 1.12 : 0.95));
            if (broad && i < length) {
                px(lx, ly + 1, shade(color, 0.82));
                if (i > 1 && i < length - 1) px(lx, ly - 1, shade(color, 1.2));
            }
        }
    }

    static void plant(String name) {
        boolean upper = name.endsWith("_top");
        int stage = Integer.parseInt(name.replaceAll(".*_stage(\\d).*", "$1"));
        int green = leafColor(name);
        int stem = shade(green, 0.7);
        boolean tobacco = name.startsWith("virginia") || name.startsWith("burley") || name.startsWith("oriental")
                || name.startsWith("havana");
        boolean cannabis = name.startsWith("cannabis");
        boolean poppy = name.contains("poppy");
        // Untere Haelfte waechst bis Stufe 3 auf volle Hoehe, die obere ab Stufe 4
        int height = upper ? (stage < 4 ? 0 : 5 + (stage - 4) * 3) : Math.min(16, 4 + stage * 4);
        if (height == 0) return;
        int top = 16 - height;
        rect(7, top + (upper ? 1 : 0), 8, 15, stem);
        int reach = Math.min(6, 2 + stage);
        for (int y = 14; y > top; y -= 3) {
            int length = Math.max(2, reach - (upper ? (15 - y) / 4 : 0));
            if (cannabis) {
                // gefingerte Blaetter
                for (int dir : new int[]{-1, 1}) {
                    int x = dir < 0 ? 7 : 8;
                    leaf(x, y, dir, length, green, false);
                    for (int i = 2; i <= length; i += 2) {
                        px(x + dir * i, y - i / 2 - 1, shade(green, 1.2));
                        px(x + dir * i, y - i / 2 + 1, shade(green, 0.8));
                    }
                }
            } else {
                leaf(7, y, -1, length, green, tobacco);
                leaf(8, y - 1, 1, length, green, tobacco);
                if (name.contains("coca")) {
                    px(7 - length, y - 1, 0xB53B2E);
                    px(8 + length, y - 3, stage >= 6 ? 0xD14A38 : green);
                }
            }
        }
        if (poppy && upper) {
            int petal = name.startsWith("afghan") ? 0xD6362F : name.startsWith("indian") ? 0xECE7F2 : 0xC75BA8;
            if (stage >= 6) {
                rect(5, top, 10, top + 2, petal);
                rect(6, top - 1, 9, top - 1, shade(petal, 1.15));
                rect(7, top + 1, 8, top + 2, 0x2C2233);
            } else {
                rect(6, top, 9, top + 3, shade(green, 1.15));
                rect(7, top, 8, top, shade(petal, 0.9));
            }
        } else if (cannabis && upper && stage >= 5) {
            int bud = 0xA8C46A;
            rect(6, top, 9, top + 3, bud);
            noise(6, top, 9, top + 3, bud, 0.35);
            px(6, top + 1, 0xD9893A);
            px(9, top + 2, 0xD9893A);
            if (stage >= 7) rect(7, top - 1, 8, top - 1, shade(bud, 1.2));
        } else if (tobacco && upper && stage >= 7) {
            px(6, top, 0xE89BB8);
            px(7, top, 0xF4C2D4);
            px(9, top, 0xE89BB8);
            px(8, top + 1, 0xF4C2D4);
        }
    }

    /** Volle Bloecke (Kaffee, Wein): dichtes Laub mit Fruechten. */
    static void bush(String name) {
        int green = name.equals("grapevine") ? 0x4F8A34 : name.startsWith("arabica") ? 0x2E7038
                : name.startsWith("robusta") ? 0x3D7A2C : name.startsWith("liberica") ? 0x2F6B4A : 0x4A8034;
        noise(0, 0, 15, 15, shade(green, 0.55), 0.25);
        for (int i = 0; i < 26; i++) {
            int x = random.nextInt(15);
            int y = random.nextInt(15);
            int tone = shade(green, 0.9 + random.nextDouble() * 0.45);
            rect(x, y, x + 1, y, tone);
            px(x + 1, y + 1, shade(tone, 0.85));
        }
        int fruit = name.equals("grapevine") ? 0x6E3D9A : name.startsWith("robusta") ? 0xC6432F
                : name.startsWith("liberica") ? 0xE0902E : name.startsWith("excelsa") ? 0x9C2F4A : 0xD0382E;
        for (int i = 0; i < 6; i++) {
            int x = 1 + random.nextInt(12);
            int y = 1 + random.nextInt(11);
            if (name.equals("grapevine")) {
                rect(x, y, x + 2, y, fruit);
                rect(x, y + 1, x + 1, y + 1, shade(fruit, 1.2));
                px(x + 1, y + 2, shade(fruit, 0.85));
            } else {
                rect(x, y, x + 1, y, fruit);
                px(x, y + 1, shade(fruit, 0.75));
            }
        }
    }
}
