import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;

/**
 * Zeichnet die 32x32-Texturen, fuer die es nur Platzhalter gab.
 * Aufruf: java tools/TextureArtGen.java src/main/resources/assets/schedulemc
 */
public class TextureArtGen {
    static Path assets;
    static BufferedImage img;

    public static void main(String[] args) throws Exception {
        assets = Path.of(args[0]);
        juices();
        cars();
        seeds();
        lamps();
        racks();
        barrels();
        tables();
        parts();
        tools();
        blocks();
        plants();
        garden();
        smokePuff();
        machines();
        npcSkins();
    }

    // ── NPC-Skins (64x64, Aufteilung eines Spieler-Skins) ─────────

    /** Die vier Seiten eines Koerperteils: rechts, vorn, links, hinten nebeneinander. */
    static void limb(int u, int v, int width, int depth, int height, int rgb) {
        rect(u + depth, v, width, depth, shade(rgb, 18));
        rect(u + depth + width, v, width, depth, shade(rgb, -35));
        rect(u, v + depth, depth, height, shade(rgb, -14));
        rect(u + depth, v + depth, width, height, rgb);
        rect(u + depth + width, v + depth, depth, height, shade(rgb, -14));
        rect(u + depth * 2 + width, v + depth, width, height, shade(rgb, -24));
    }

    static void npcSkin(boolean police, String name) throws Exception {
        img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        int skin = 0xD9A57A, hair = police ? 0x1C2746 : 0x4A2E1A;
        int shirt = police ? 0x233A70 : 0x3E7A52, legs = police ? 0x1A2038 : 0x3B4A66, shoes = 0x1E1A18;
        // Kopf: Gesicht, darueber Haare bzw. Muetze
        limb(0, 0, 8, 8, 8, skin);
        rect(8, 0, 8, 8, hair);
        rect(0, 8, 32, police ? 3 : 2, hair);
        rect(24, 8, 8, police ? 4 : 6, hair);
        if (police) {
            rect(8, 10, 8, 1, 0x0E1220);
            rect(11, 8, 2, 2, 0xF2C14E);
        }
        rect(9, 12, 2, 1, 0xFFFFFF);
        rect(13, 12, 2, 1, 0xFFFFFF);
        px(10, 12, 0x2A3A55);
        px(13, 12, 0x2A3A55);
        rect(11, 14, 2, 1, 0x9A6248);
        // Rumpf
        limb(16, 16, 8, 4, 12, shirt);
        rect(20, 30, 8, 2, police ? 0x14161C : 0x5E3A1C);
        rect(23, 30, 2, 2, 0xC9A24A);
        rect(23, 20, 2, 2, skin);
        if (police) {
            rect(21, 22, 2, 2, 0xF2C14E);
            rect(24, 22, 1, 8, 0x14161C);
        } else {
            rect(24, 22, 1, 8, shade(shirt, -30));
        }
        // Arme: kurzer bzw. langer Aermel, Hand in Hautfarbe
        limb(40, 16, 4, 4, 12, shirt);
        rect(40, police ? 29 : 25, 16, police ? 3 : 7, skin);
        rect(48, 16, 4, 4, shade(skin, -35));
        // Beine mit Schuhen
        limb(0, 16, 4, 4, 12, legs);
        rect(0, 29, 16, 3, shoes);
        rect(8, 16, 4, 4, shoes);
        ImageIO.write(img, "png", new File(assets.resolve("textures/entity/npc/" + name + ".png").toString()));
    }

    static void npcSkins() throws Exception {
        npcSkin(false, "default");
        npcSkin(true, "police");
    }

    // ── Geldautomat, Aufzug, Industrieboden ───────────────────────

    static void machines() throws Exception {
        // Atlas des Geldautomaten aus vier Kacheln zu 16x16: oben Front mit Bildschirm | Front mit Geldfach,
        // unten Gehaeuseblech | Leuchtschild
        start();
        int body = 0x2C3550;
        box(0, 0, 16, 16, body);
        box(2, 1, 12, 8, 0x12261C);
        rect(4, 3, 6, 1, 0x7CF08C);
        rect(4, 5, 8, 1, 0x4FBF66);
        rect(4, 7, 4, 1, 0x4FBF66);
        for (int x = 3; x < 11; x += 3) for (int y = 10; y < 15; y += 2) rect(x, y, 2, 1, 0xD8DCE2);
        rect(12, 10, 2, 1, 0xD8433A);
        rect(12, 12, 2, 1, 0xF2C14E);
        rect(12, 14, 2, 1, 0x6BE06B);
        box(16, 0, 16, 16, body);
        box(19, 3, 10, 3, 0x0E1018);
        rect(21, 4, 6, 1, 0x5C9A58);
        box(19, 8, 10, 4, 0x8A8E96);
        rect(21, 9, 6, 1, 0x1A1C22);
        rect(17, 14, 14, 1, 0xF2C14E);
        box(0, 16, 16, 16, body);
        rect(2, 19, 12, 1, shade(body, -18));
        rect(2, 28, 12, 1, shade(body, -18));
        for (int[] rivet : new int[][]{{2, 18}, {13, 18}, {2, 29}, {13, 29}}) px(rivet[0], rivet[1], 0x8A8E96);
        box(16, 16, 16, 16, 0x2E7D46);
        line(24, 19, 24, 28, 0xFFFFFF);
        rect(21, 20, 7, 2, 0xFFFFFF);
        rect(21, 20, 2, 5, 0xFFFFFF);
        rect(21, 23, 7, 2, 0xFFFFFF);
        rect(26, 23, 2, 5, 0xFFFFFF);
        rect(21, 26, 7, 2, 0xFFFFFF);
        block("atm");

        // Aufzug: Stahltuer mit Pfeilen auf und ab
        start();
        box(0, 0, 32, 32, 0x8E939C);
        box(3, 3, 26, 26, 0x6E727A);
        rect(15, 4, 2, 24, 0x454A54);
        for (int i = 0; i < 5; i++) {
            rect(9 - i, 8 + i, 2 + i * 2, 1, 0x6BE06B);
            rect(21 - i, 23 - i, 2 + i * 2, 1, 0xF2A23A);
        }
        rect(8, 13, 4, 8, 0x6BE06B);
        rect(20, 11, 4, 8, 0xF2A23A);
        block("elevator");

        // Industrieboden: Riffelblech
        start();
        box(0, 0, 32, 32, 0x7C818A);
        for (int cx = 0; cx < 4; cx++) {
            for (int cy = 0; cy < 4; cy++) {
                int x = cx * 8 + 1, y = cy * 8 + 1;
                boolean flip = (cx + cy) % 2 == 0;
                for (int i = 0; i < 5; i++) {
                    int px = flip ? x + i : x + 4 - i;
                    px(px, y + i, 0xC4C8D0);
                    px(px, y + i + 1, 0x50545C);
                }
            }
        }
        block("industrial_floor");
    }

    // ── Rauchwolke der Rauchgranate ───────────────────────────────

    /** Wolkige Kugeln mit ausgefranstem Rand; Deckkraft nur ganz oder gar nicht (opake Partikel). */
    static void smokePuff() throws Exception {
        start();
        double[][] lobes = {{16, 17, 10.5}, {10, 13, 7}, {22, 12, 7.5}, {23, 21, 6.5}, {10, 22, 6.5}, {16, 9, 7}};
        java.util.Random random = new java.util.Random(7);
        for (double[] l : lobes) {
            for (int x = 0; x < 32; x++) {
                for (int y = 0; y < 32; y++) {
                    double dx = x + 0.5 - l[0], dy = y + 0.5 - l[1];
                    double d = Math.sqrt(dx * dx + dy * dy) / l[2];
                    if (d > 1.0 || (d > 0.82 && random.nextInt(3) == 0)) continue;
                    int tone = (int) (225 - (dx + dy) * 4.5 - d * d * 35) + random.nextInt(4) * 9 - 14;
                    tone = Math.max(135, Math.min(255, tone));
                    px(x, y, tone << 16 | tone << 8 | tone);
                }
            }
        }
        ImageIO.write(img, "png", new File(assets.resolve("textures/particle/grenade_smoke_puff.png").toString()));
    }

    // ── Setzlinge, Kaffeekirsche, Mohnkapseln ─────────────────────

    static void plants() throws Exception {
        String[] names = {"arabica_seedling", "excelsa_seedling", "liberica_seedling", "robusta_seedling",
                "chardonnay_grape_seedling", "merlot_grape_seedling", "pinot_noir_grape_seedling", "riesling_grape_seedling"};
        int[] fruit = {0xC73A34, 0x8E2A55, 0xE8852A, 0x8A1C1C, 0xE4D35A, 0x6A3A9C, 0xA81F55, 0xA9D04A};
        for (int i = 0; i < names.length; i++) {
            boolean vine = names[i].contains("grape");
            start();
            box(9, 25, 14, 4, 0x6E4520);
            line(16, 25, 16, 9, vine ? 0x6B4A22 : 0x4E7A2A);
            line(15, 25, 15, 14, vine ? 0x5A3A18 : 0x3E6A22);
            int leaf = 0x4E9A34;
            double[][] leaves = vine
                    ? new double[][]{{11, 19, 3.4}, {21, 15, 3.4}, {12, 11, 3}, {18, 8, 3}}
                    : new double[][]{{11, 21, 2.8}, {21, 19, 2.8}, {11, 14, 2.6}, {20, 12, 2.6}, {16, 7, 2.6}};
            for (double[] l : leaves) {
                disc(l[0], l[1], l[2], leaf);
                line(16, (int) l[1] + 2, (int) l[0], (int) l[1], 0x2F6A20);
            }
            if (vine) {
                for (int[] b : new int[][]{{20, 20}, {22, 21}, {21, 23}}) disc(b[0], b[1], 1.6, fruit[i]);
            } else {
                disc(20.5, 24, 1.8, fruit[i]);
                disc(12, 23.5, 1.8, fruit[i]);
            }
            outline();
            item(names[i]);
        }
        // Robusta-Kirsche: dunkelrot statt Cyan
        start();
        disc(12, 20, 7, 0x9A1F1F);
        disc(21, 18, 6, 0xB02A22);
        line(12, 13, 17, 6, 0x4E7A2A);
        line(21, 12, 17, 6, 0x4E7A2A);
        disc(21, 6, 3, 0x4E9A34);
        px(10, 17, 0xF0A8A0);
        px(19, 15, 0xF0A8A0);
        outline();
        item("robusta_cherry");
        // Mohnkapseln mit Krone
        String[] pods = {"afghan_poppy_pod", "indian_poppy_pod", "turkish_poppy_pod"};
        int[] tone = {0x6E9A5A, 0x86B06A, 0x5E8A70};
        int[] mark = {0xC73A34, 0xE8E0EC, 0xC45AB0};
        for (int i = 0; i < 3; i++) {
            start();
            line(16, 31, 16, 22, 0x4E7A3A);
            disc(16, 15, 8.5, tone[i]);
            for (int x = 11; x <= 21; x += 5) line(x, 9, x + (16 - x) / 3, 22, shade(tone[i], -28));
            box(10, 4, 13, 3, mark[i]);
            for (int x = 10; x < 23; x += 3) rect(x, 2, 2, 2, mark[i]);
            disc(12.5, 12, 1.5, shade(tone[i], 70));
            outline();
            item(pods[i]);
        }
    }

    // ── Garten und Verpackung ─────────────────────────────────────

    static void sack(int cloth, int band, int pips, int size, String name) throws Exception {
        start();
        int w = 14 + size * 4, h = 16 + size * 4;
        int x = 16 - w / 2, y = 30 - h;
        box(x, y + 3, w, h - 3, cloth);
        box(x + 3, y, w - 6, 4, shade(cloth, -20));
        rect(x + 2, y + 3, w - 4, 2, 0x5E3A1C);
        box(x + 2, y + h / 2 - 1, w - 4, 8, band);
        for (int k = 0; k < pips; k++) rect(16 - pips * 2 + 1 + k * 4, y + h / 2 + 2, 2, 2, 0xF2C14E);
        outline();
        item(name);
    }

    static void garden() throws Exception {
        String[] size = {"small", "medium", "large"};
        for (int i = 0; i < 3; i++) {
            sack(0xB09A6A, 0x6E4520, i + 1, i, "soil_bag_" + size[i]);
            sack(0x8A6236, 0x4E7A2A, i + 1, i, "manure_bag_" + size[i]);
        }
        // Giesskanne
        start();
        box(11, 13, 15, 15, 0x3E8A4A);
        rect(11, 17, 15, 2, 0x2E6A3A);
        line(10, 25, 3, 13, 0x3E8A4A);
        line(11, 25, 4, 12, 0x3E8A4A);
        line(10, 22, 4, 13, 0x2E6A3A);
        rect(1, 9, 5, 3, 0x9CA0AA);
        line(13, 12, 16, 7, 0x8A8E96);
        line(16, 7, 22, 7, 0x8A8E96);
        line(22, 7, 25, 12, 0x8A8E96);
        line(26, 15, 30, 18, 0x3E8A4A);
        line(30, 18, 30, 23, 0x3E8A4A);
        line(30, 23, 26, 25, 0x3E8A4A);
        outline();
        item("watering_can");
        // Verpackungskarton
        start();
        box(5, 13, 22, 16, 0xC99A5A);
        box(3, 9, 12, 5, 0xD9AC6C);
        box(17, 9, 12, 5, 0xB8884A);
        rect(14, 13, 4, 16, 0xE8D29A);
        rect(8, 22, 5, 4, 0xEDE3C8);
        outline();
        item("packaging_box");
        // Starterbatterie mit Polen
        start();
        box(4, 11, 24, 18, 0x2E3138);
        box(4, 11, 24, 4, 0x4A4E56);
        box(7, 7, 4, 4, 0xC73A34);
        box(21, 7, 4, 4, 0x8A8E96);
        box(7, 17, 18, 8, 0xF2C14E);
        rect(9, 20, 5, 2, 0x26262A);
        rect(18, 20, 5, 2, 0x26262A);
        rect(19, 19, 2, 4, 0x26262A);
        outline();
        item("starter_battery");
    }

    // ── Zeichenhilfen ─────────────────────────────────────────────

    static void start() {
        img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
    }

    static void px(int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) img.setRGB(x, y, 0xFF000000 | rgb);
    }

    static void rect(int x, int y, int w, int h, int rgb) {
        for (int i = x; i < x + w; i++) for (int j = y; j < y + h; j++) px(i, j, rgb);
    }

    /** Rechteck mit Licht oben links und Schatten unten rechts. */
    static void box(int x, int y, int w, int h, int rgb) {
        rect(x, y, w, h, rgb);
        rect(x, y, w, 1, shade(rgb, 40));
        rect(x, y, 1, h, shade(rgb, 25));
        rect(x, y + h - 1, w, 1, shade(rgb, -45));
        rect(x + w - 1, y, 1, h, shade(rgb, -30));
    }

    static void disc(double cx, double cy, double r, int rgb) {
        for (int x = 0; x < 32; x++) {
            for (int y = 0; y < 32; y++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy;
                if (dx * dx + dy * dy <= r * r) px(x, y, shade(rgb, (int) (-(dx + dy) * 30 / r)));
            }
        }
    }

    static void line(int x0, int y0, int x1, int y1, int rgb) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i++) {
            px(x0 + (x1 - x0) * i / Math.max(1, n), y0 + (y1 - y0) * i / Math.max(1, n), rgb);
        }
    }

    static int shade(int rgb, int d) {
        int r = Math.max(0, Math.min(255, ((rgb >> 16) & 255) + d));
        int g = Math.max(0, Math.min(255, ((rgb >> 8) & 255) + d));
        int b = Math.max(0, Math.min(255, (rgb & 255) + d));
        return r << 16 | g << 8 | b;
    }

    /** Dunkle Umrandung um alles Gezeichnete, wie bei den vorhandenen Symbolen. */
    static void outline() {
        BufferedImage copy = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 32; x++) {
            for (int y = 0; y < 32; y++) {
                copy.setRGB(x, y, img.getRGB(x, y));
                if ((img.getRGB(x, y) >>> 24) != 0) continue;
                boolean edge = false;
                if (x > 0 && (img.getRGB(x - 1, y) >>> 24) != 0) edge = true;
                if (x < 31 && (img.getRGB(x + 1, y) >>> 24) != 0) edge = true;
                if (y > 0 && (img.getRGB(x, y - 1) >>> 24) != 0) edge = true;
                if (y < 31 && (img.getRGB(x, y + 1) >>> 24) != 0) edge = true;
                if (edge) copy.setRGB(x, y, 0xFF1D1410);
            }
        }
        img = copy;
    }

    static void item(String name) throws Exception {
        ImageIO.write(img, "png", new File(assets.resolve("textures/item/" + name + ".png").toString()));
    }

    static void block(String name) throws Exception {
        ImageIO.write(img, "png", new File(assets.resolve("textures/block/" + name + ".png").toString()));
    }

    // ── Saefte, Maischen, junger Wein ─────────────────────────────

    static void juices() throws Exception {
        String[] names = {"chardonnay", "merlot", "pinot_noir", "riesling"};
        int[] liquid = {0xD9B94A, 0x6E1E4A, 0xA81F33, 0xB8C45A};
        for (int i = 0; i < 4; i++) {
            // Saft: Glasflasche mit Saft und Traubenetikett
            start();
            rect(13, 2, 6, 3, 0x8A6236);
            box(13, 5, 6, 5, 0xBFD6DA);
            box(8, 10, 16, 19, 0xBFD6DA);
            box(9, 13, 14, 15, liquid[i]);
            rect(10, 11, 2, 15, 0xEAF6F8);
            box(12, 17, 9, 8, 0xEDE3C8);
            disc(15.5, 20, 2, liquid[i]);
            disc(18.5, 20, 2, liquid[i]);
            disc(17, 22.5, 2, liquid[i]);
            line(17, 18, 19, 17, 0x3E7A2A);
            outline();
            item(names[i] + "_juice");

            // Maische: Holzbottich voll zerdrueckter Trauben
            start();
            box(5, 14, 22, 15, 0x8A5A2E);
            for (int x = 8; x < 27; x += 4) rect(x, 15, 1, 13, 0x5E3A1C);
            rect(5, 17, 22, 2, 0x6E6E72);
            rect(5, 25, 22, 2, 0x6E6E72);
            box(4, 11, 24, 4, 0x9C6A38);
            rect(6, 9, 20, 4, liquid[i]);
            int[][] berries = {{8, 9}, {12, 7}, {16, 9}, {20, 7}, {23, 9}, {14, 11}, {19, 11}};
            for (int[] b : berries) disc(b[0] + 0.5, b[1] + 0.5, 2.3, shade(liquid[i], 18));
            line(17, 6, 20, 3, 0x6B4A22);
            disc(22, 4, 2.2, 0x4E8A2E);
            outline();
            item(names[i] + "_mash");
        }
        // Junger Wein: offene Karaffe mit truebem Rot
        start();
        box(12, 3, 8, 3, 0xBFD6DA);
        box(13, 6, 6, 8, 0xBFD6DA);
        disc(16, 21, 10, 0xBFD6DA);
        disc(16, 22, 8.5, 0xA93355);
        rect(9, 16, 14, 3, 0xBFD6DA);
        rect(10, 19, 12, 1, 0xD9728A);
        rect(11, 19, 2, 7, 0xE79BAE);
        px(18, 24, 0xD9728A);
        px(20, 22, 0xD9728A);
        px(14, 26, 0xD9728A);
        outline();
        item("young_wine");

        // Molke: Krug mit blassgelber Fluessigkeit
        start();
        box(9, 8, 13, 21, 0xC9D8DC);
        box(10, 12, 11, 16, 0xEDE7B0);
        rect(8, 7, 15, 2, 0xB7C7CB);
        line(22, 12, 26, 14, 0xB7C7CB);
        line(26, 14, 26, 22, 0xB7C7CB);
        line(26, 22, 22, 24, 0xB7C7CB);
        rect(11, 13, 2, 13, 0xFBF7D8);
        disc(16, 16, 1.5, 0xFFFDF0);
        disc(18, 22, 1.2, 0xFFFDF0);
        outline();
        item("whey");
    }

    // ── Fahrzeuge (Seitenansicht) ─────────────────────────────────

    static void wheel(int cx, int cy, double r) {
        disc(cx, cy, r, 0x202024);
        disc(cx, cy, r - 1.8, 0xB8BCC4);
        px(cx, cy, 0x50545C);
        px(cx - 1, cy - 1, 0x50545C);
    }

    static void cars() throws Exception {
        int body = 0xD8DCE2, glass = 0x5FA8D8;
        // Limousine: lange Motorhaube, Stufenheck
        start();
        box(2, 17, 28, 7, body);
        box(9, 11, 13, 6, body);
        rect(11, 12, 4, 5, glass);
        rect(16, 12, 4, 5, glass);
        line(8, 16, 10, 12, body);
        line(23, 16, 21, 12, body);
        rect(28, 18, 2, 2, 0xFFE27A);
        rect(2, 18, 2, 2, 0xD8433A);
        line(15, 17, 15, 22, shade(body, -50));
        wheel(8, 24, 4.2);
        wheel(24, 24, 4.2);
        outline();
        item("limousine");
        // SUV: hoch, kantig, Dachgepaecktraeger
        start();
        box(3, 16, 26, 8, body);
        box(3, 9, 19, 7, body);
        rect(5, 11, 5, 5, glass);
        rect(11, 11, 5, 5, glass);
        rect(17, 11, 4, 5, glass);
        line(22, 9, 27, 15, body);
        line(22, 10, 26, 15, body);
        rect(5, 7, 15, 1, 0x4A4E56);
        px(7, 8, 0x4A4E56);
        px(17, 8, 0x4A4E56);
        rect(27, 17, 2, 2, 0xFFE27A);
        rect(3, 17, 1, 3, 0xD8433A);
        wheel(9, 24, 4.8);
        wheel(23, 24, 4.8);
        outline();
        item("suv");
        // Sportwagen: flach mit Spoiler
        start();
        box(2, 18, 28, 6, 0xD8DCE2);
        line(9, 17, 14, 13, body);
        rect(14, 13, 6, 1, body);
        line(20, 13, 26, 17, body);
        for (int i = 0; i < 4; i++) rect(14 - i, 14 + i, 7 + i * 2, 1, glass);
        rect(2, 13, 5, 2, body);
        rect(3, 15, 1, 3, 0x4A4E56);
        rect(5, 15, 1, 3, 0x4A4E56);
        rect(28, 19, 2, 2, 0xFFE27A);
        rect(2, 19, 2, 2, 0xD8433A);
        rect(3, 21, 26, 1, 0x2E3138);
        wheel(8, 24, 4);
        wheel(24, 24, 4);
        outline();
        item("sports_car");
        // LKW: Kabine und Ladeflaeche
        start();
        box(2, 8, 18, 15, 0xC8CCD4);
        for (int x = 5; x < 19; x += 4) rect(x, 9, 1, 13, 0x9CA0AA);
        box(21, 12, 9, 11, body);
        rect(23, 14, 6, 4, glass);
        rect(29, 20, 2, 2, 0xFFE27A);
        rect(2, 22, 28, 2, 0x4A4E56);
        wheel(7, 25, 3.8);
        wheel(14, 25, 3.8);
        wheel(25, 25, 3.8);
        outline();
        item("truck");
        // Transporter: kastenfoermig mit Schiebetuer
        start();
        box(3, 9, 22, 15, body);
        line(25, 10, 29, 17, body);
        box(25, 16, 5, 8, body);
        rect(21, 11, 4, 6, glass);
        rect(25, 14, 2, 3, glass);
        rect(5, 11, 6, 6, glass);
        line(13, 10, 13, 23, shade(body, -55));
        line(20, 10, 20, 23, shade(body, -55));
        rect(14, 17, 2, 1, 0x4A4E56);
        rect(29, 19, 1, 2, 0xFFE27A);
        rect(3, 19, 1, 3, 0xD8433A);
        wheel(9, 24, 4.2);
        wheel(23, 24, 4.2);
        outline();
        item("van");
    }

    // ── Mohnsamen ─────────────────────────────────────────────────

    static void seeds() throws Exception {
        String[] names = {"afghan_poppy_seeds", "indian_poppy_seeds", "turkish_poppy_seeds"};
        int[] color = {0xC73A34, 0x9B3FC4, 0xE0A81F};
        for (int i = 0; i < 3; i++) {
            start();
            box(8, 5, 17, 23, 0xE6D5AE);
            for (int x = 8; x < 25; x += 3) px(x, 4, 0xC9B488);
            box(8, 8, 17, 4, color[i]);
            disc(16.5, 18, 5, color[i]);
            disc(16.5, 18, 2, 0x2A1F1A);
            for (int k = 0; k < 5; k++) px(13 + k * 2, 25 - (k % 2), 0x2A1F1A);
            outline();
            // verstreute Samen vor der Tuete
            px(5, 27, 0x3A2A20);
            px(7, 29, 0x3A2A20);
            px(27, 28, 0x3A2A20);
            px(25, 30, 0x3A2A20);
            item(names[i]);
        }
    }

    // ── Klimalampen und Wachstumslampen ───────────────────────────

    static void lamp(int width, int glow, int pips, String name) throws Exception {
        start();
        int x = 16 - width / 2;
        rect(15, 2, 2, 7, 0x6E727A);
        box(12, 2, 8, 2, 0x8A8E96);
        box(x, 9, width, 8, 0x454A54);
        box(x + 2, 15, width - 4, 4, glow);
        for (int k = x + 3; k < x + width - 3; k += 3) px(k, 16, 0xFFFFFF);
        for (int k = 0; k < pips; k++) rect(x + 2 + k * 3, 11, 2, 2, 0xF2C14E);
        outline();
        for (int k = x + 1; k < x + width - 1; k += 4) {
            line(k + 2, 21, k, 28, glow);
        }
        item(name);
    }

    static void lamps() throws Exception {
        lamp(16, 0x8FD0FF, 1, "climate_lamp_small");
        lamp(22, 0x8FD0FF, 2, "climate_lamp_medium");
        lamp(28, 0x8FD0FF, 3, "climate_lamp_large");
        lamp(18, 0x6BE06B, 1, "basic_grow_light_slab");
        lamp(22, 0x5A8CFF, 2, "advanced_grow_light_slab");
        lamp(26, 0xC06BFF, 3, "premium_grow_light_slab");
    }

    // ── Trockengestelle ───────────────────────────────────────────

    static void rack(int count, String name) throws Exception {
        start();
        box(2, 5, 28, 3, 0x9C6A38);
        box(3, 8, 2, 22, 0x8A5A2E);
        box(27, 8, 2, 22, 0x8A5A2E);
        rect(5, 24, 22, 2, 0x7A4E26);
        for (int i = 0; i < count; i++) {
            int cx = 16 - (count - 1) * 3 + i * 6;
            line(cx, 8, cx, 10, 0x6B4A22);
            int leaf = i % 2 == 0 ? 0xA9822F : 0x8C9A35;
            disc(cx, 14, 2.6, leaf);
            disc(cx, 17, 2.2, leaf);
            line(cx, 11, cx, 20, 0x5E4A1E);
        }
        outline();
        item(name);
    }

    static void racks() throws Exception {
        rack(2, "small_drying_rack");
        rack(3, "medium_drying_rack");
        rack(4, "big_drying_rack");
        rack(3, "drying_rack");
    }

    // ── Faesser ───────────────────────────────────────────────────

    static void barrelIcon(int halfWidth, int pips, String name) throws Exception {
        start();
        for (int y = 5; y < 29; y++) {
            double bulge = Math.sin((y - 5) / 23.0 * Math.PI);
            int w = halfWidth - 2 + (int) Math.round(bulge * 2);
            for (int x = 16 - w; x < 16 + w; x++) {
                int plank = (x - 16 + w) % 4 == 0 ? -30 : 0;
                px(x, y, shade(0x8A5A2E, plank - (x - 16) * 3));
            }
        }
        rect(16 - halfWidth, 9, halfWidth * 2, 2, 0x70737A);
        rect(16 - halfWidth, 23, halfWidth * 2, 2, 0x70737A);
        disc(16, 17, 2.5, 0x4A3018);
        rect(15, 18, 2, 4, 0xC9A24A);
        for (int k = 0; k < pips; k++) rect(16 - pips * 2 + 1 + k * 4, 12, 2, 2, 0xF2C14E);
        outline();
        item(name);
    }

    static void barrelBlock(int pips, String name) throws Exception {
        start();
        for (int x = 0; x < 32; x++) {
            int tone = (x % 6 == 0) ? -38 : ((x / 6) % 2 == 0 ? 6 : -6);
            for (int y = 0; y < 32; y++) px(x, y, shade(0x8A5A2E, tone + ((x * 7 + y * 3) % 11 == 0 ? -10 : 0)));
        }
        for (int y : new int[]{3, 25}) {
            box(0, y, 32, 4, 0x6E727A);
            for (int x = 3; x < 32; x += 8) px(x, y + 2, 0xD8DCE2);
        }
        disc(16, 15, 5, 0x5E3A1C);
        disc(16, 15, 3, 0x3A2412);
        box(14, 18, 4, 5, 0xC9A24A);
        rect(13, 17, 6, 2, 0xE0BC60);
        for (int k = 0; k < pips; k++) rect(16 - pips * 2 + 1 + k * 4, 9, 2, 2, 0xF2C14E);
        block(name);
    }

    static void barrels() throws Exception {
        barrelIcon(9, 1, "small_fermentation_barrel");
        barrelIcon(11, 2, "medium_fermentation_barrel");
        barrelIcon(13, 3, "big_fermentation_barrel");
        barrelBlock(1, "small_fermentation_barrel");
        barrelBlock(2, "medium_fermentation_barrel");
        barrelBlock(3, "big_fermentation_barrel");
    }

    // ── Verpackungstische ─────────────────────────────────────────

    static void table(int boxes, String name) throws Exception {
        start();
        box(2, 17, 28, 4, 0xB07C42);
        box(4, 21, 3, 9, 0x7A4E26);
        box(25, 21, 3, 9, 0x7A4E26);
        rect(7, 25, 18, 2, 0x8A5A2E);
        // Waage
        box(4, 14, 8, 3, 0x9CA0AA);
        rect(6, 11, 4, 3, 0x2A3A30);
        px(7, 12, 0x6BE06B);
        for (int i = 0; i < boxes; i++) {
            int x = 14 + i * 5;
            int y = i == 1 ? 9 : 11;
            box(x, y, 5, 17 - y, 0xC99A5A);
            rect(x + 2, y, 1, 17 - y, 0xE8CC8C);
        }
        outline();
        item(name);
    }

    static void tables() throws Exception {
        table(1, "small_packaging_table");
        table(2, "medium_packaging_table");
        table(3, "large_packaging_table");
    }

    // ── Teile und Ware ────────────────────────────────────────────

    static void parts() throws Exception {
        // Reifen mit Felge
        start();
        disc(16, 16, 13, 0x26262A);
        disc(16, 16, 8, 0x3A3A40);
        disc(16, 16, 6.5, 0xC4C8D0);
        for (int k = 0; k < 5; k++) {
            double a = k * Math.PI * 2 / 5 - Math.PI / 2;
            line(16, 16, 16 + (int) (Math.cos(a) * 5), 16 + (int) (Math.sin(a) * 5), 0x6E727A);
        }
        disc(16, 16, 2, 0x8A8E96);
        for (int k = 0; k < 16; k++) {
            double a = k * Math.PI / 8;
            px(16 + (int) (Math.cos(a) * 11), 16 + (int) (Math.sin(a) * 11), 0x101014);
        }
        outline();
        item("standard_tire");
        // Stossstange
        start();
        for (int x = 2; x < 30; x++) {
            int y = 14 + (int) Math.round(Math.pow((x - 16) / 14.0, 4) * -5);
            rect(x, y, 1, 6, shade(0x9CA0AA, (x % 9 == 0) ? -20 : 0));
            px(x, y, 0xE6E9EF);
            px(x, y + 5, 0x5C606A);
        }
        box(7, 18, 4, 3, 0xF2C14E);
        box(21, 18, 4, 3, 0xF2C14E);
        outline();
        item("standard_front_fender");
        // Vakuumbeutel
        start();
        box(6, 7, 20, 21, 0xC8CAD8);
        rect(6, 7, 20, 2, 0x9498AC);
        rect(8, 5, 16, 2, 0xD8DAE6);
        disc(16, 19, 7, 0x6E8A3E);
        disc(13, 17, 3, 0x7E9A4A);
        disc(19, 21, 3, 0x5E7A32);
        line(8, 11, 12, 25, 0xEEF0FA);
        line(23, 10, 25, 20, 0xEEF0FA);
        outline();
        item("vacuum_seal");
        // Verpackter Tabak: Beutel mit Blattetikett
        start();
        box(7, 8, 18, 21, 0x8A5A2E);
        rect(9, 5, 14, 3, 0x6E4520);
        box(10, 13, 12, 11, 0xE6D5AE);
        disc(16, 18, 4, 0x6E8A2E);
        line(12, 22, 20, 14, 0x3E5A18);
        outline();
        item("packaged_tobacco");
        // Roestblech
        start();
        box(3, 13, 26, 13, 0x8A8E96);
        box(5, 15, 22, 9, 0x5C606A);
        int[][] beans = {{8, 17}, {12, 20}, {15, 17}, {19, 19}, {23, 17}, {10, 21}, {22, 21}, {17, 22}};
        for (int[] b : beans) {
            disc(b[0], b[1], 2.2, 0x7A4420);
            px(b[0], b[1], 0x3E200C);
        }
        rect(1, 16, 2, 5, 0x6E727A);
        rect(29, 16, 2, 5, 0x6E727A);
        outline();
        item("roasting_tray");
        // Bargeld: Banknotenbuendel
        start();
        for (int i = 2; i >= 0; i--) {
            box(3 + i * 2, 12 - i * 3, 22, 13, shade(0x5C9A58, -i * 14));
        }
        rect(12, 12, 5, 13, 0xE8E0C0);
        disc(8, 18, 2.6, 0xBFE0B0);
        disc(21, 18, 2.6, 0xBFE0B0);
        line(14, 15, 14, 21, 0x2E5A2A);
        px(13, 16, 0x2E5A2A);
        px(15, 20, 0x2E5A2A);
        outline();
        item("cash");
        // Lager: Halle mit Rolltor
        start();
        for (int i = 0; i < 8; i++) rect(16 - i * 2, 4 + i, i * 4, 1, 0x8A3A2E);
        box(3, 12, 26, 17, 0xB8BCC4);
        box(9, 17, 14, 12, 0x6E727A);
        for (int y = 19; y < 28; y += 2) rect(10, y, 12, 1, 0x50545C);
        box(5, 15, 3, 3, 0x5FA8D8);
        box(24, 15, 3, 3, 0x5FA8D8);
        outline();
        item("warehouse");
    }

    // ── Werkzeuge ─────────────────────────────────────────────────

    static void attachment(int color, int shots, String name) throws Exception {
        start();
        box(4, 12, 24, 10, 0x3A3E46);
        box(7, 9, 12, 3, 0x50545C);
        rect(28, 14, 2, 6, 0x6E727A);
        rect(2, 15, 2, 4, 0x6E727A);
        box(6, 22, 6, 5, 0x2E3138);
        rect(5, 14, 22, 2, color);
        for (int k = 0; k < shots; k++) {
            box(15 + k * 4 - (shots - 1) * 2, 3, 2, 5, 0xD9A83C);
            px(15 + k * 4 - (shots - 1) * 2, 2, 0xE8C46A);
        }
        outline();
        item(name);
    }

    static void tools() throws Exception {
        attachment(0x5FA8D8, 1, "upgrade_single_precision");
        attachment(0xF2A23A, 3, "upgrade_burst");
        attachment(0xD8433A, 5, "upgrade_auto");
        // Wegstab: Stab mit blauem Kristall
        start();
        line(8, 28, 21, 13, 0x8A5A2E);
        line(9, 28, 22, 13, 0x6E4520);
        for (int i = 0; i < 5; i++) rect(21 - i / 2 + (i > 2 ? 1 : 0), 4 + i * 2, 3 + Math.min(i, 4 - i), 2, 0x6FD0EA);
        disc(23, 9, 4, 0x6FD0EA);
        px(22, 7, 0xFFFFFF);
        outline();
        item("path_staff");
        // Grundstuecks-Auswahlwerkzeug: Messstab mit Eckmarken
        start();
        line(9, 26, 23, 12, 0xC9A24A);
        line(10, 26, 24, 12, 0xA8842E);
        disc(24, 10, 3, 0x6BE06B);
        rect(4, 4, 7, 2, 0x6BE06B);
        rect(4, 4, 2, 7, 0x6BE06B);
        rect(21, 26, 7, 2, 0x6BE06B);
        rect(26, 21, 2, 7, 0x6BE06B);
        outline();
        item("plot_selection_tool");
        // Grundstuecks-Info: Schild mit i
        start();
        box(5, 3, 22, 18, 0x3FAE55);
        box(14, 21, 4, 9, 0x8A5A2E);
        rect(14, 6, 4, 3, 0xFFFFFF);
        rect(14, 11, 4, 7, 0xFFFFFF);
        rect(12, 11, 2, 2, 0xFFFFFF);
        rect(12, 16, 8, 2, 0xFFFFFF);
        outline();
        item("plot_info_block");
        // NPC-Erschaffer: Stab mit Figur
        start();
        line(5, 28, 17, 16, 0x8A8E96);
        line(6, 28, 18, 16, 0x6E727A);
        disc(22, 7, 4, 0xE8B48A);
        rect(19, 3, 7, 2, 0x5E3A1C);
        px(20, 7, 0x2A1F1A);
        px(23, 7, 0x2A1F1A);
        box(18, 11, 9, 8, 0x3A7AC8);
        rect(27, 12, 2, 5, 0x3A7AC8);
        rect(16, 12, 2, 5, 0x3A7AC8);
        outline();
        item("spawn_tool");
        // Schluesselbund
        start();
        for (int k = 0; k < 32; k++) {
            double a = k * Math.PI / 16;
            px(12 + (int) Math.round(Math.cos(a) * 6), 9 + (int) Math.round(Math.sin(a) * 6), 0xB8BCC4);
        }
        int[] tone = {0xD9A83C, 0xC4C8D0, 0x6FB0E8};
        int[][] ends = {{8, 27}, {18, 29}, {27, 22}};
        for (int i = 0; i < 3; i++) {
            line(14, 14, ends[i][0], ends[i][1], tone[i]);
            line(15, 14, ends[i][0] + 1, ends[i][1], tone[i]);
            rect(ends[i][0] - 2, ends[i][1] - 3, 2, 2, tone[i]);
            disc(14 + i, 15, 2.4, tone[i]);
        }
        outline();
        item("key_ring");
    }

    // ── Bloecke ───────────────────────────────────────────────────

    static void blocks() throws Exception {
        // Lager: Rolltor zwischen Wellblech
        start();
        rect(0, 0, 32, 32, 0x8E939C);
        for (int x = 0; x < 32; x += 4) rect(x, 0, 1, 32, 0x767B84);
        box(0, 0, 32, 4, 0x8A3A2E);
        box(5, 9, 22, 23, 0x6E727A);
        for (int y = 12; y < 31; y += 3) {
            rect(6, y, 20, 1, 0x50545C);
            rect(6, y + 1, 20, 1, 0x84888F);
        }
        rect(13, 29, 6, 2, 0xF2C14E);
        box(12, 5, 8, 3, 0xF2C14E);
        block("warehouse");
        // Werkstatt: Lochwand mit Werkzeug
        start();
        rect(0, 0, 32, 32, 0x9C7A4A);
        for (int x = 2; x < 32; x += 4) for (int y = 2; y < 24; y += 4) px(x, y, 0x5E4626);
        box(0, 24, 32, 8, 0x6E4520);
        box(2, 26, 12, 4, 0xC73A34);
        box(18, 26, 12, 4, 0x3A6AA8);
        // Schraubenschluessel
        line(5, 6, 5, 18, 0xD8DCE2);
        line(6, 6, 6, 18, 0xB8BCC4);
        disc(6, 5, 3, 0xD8DCE2);
        rect(5, 2, 2, 3, 0x9C7A4A);
        // Hammer
        box(12, 5, 9, 4, 0x6E727A);
        box(15, 9, 3, 11, 0x8A5A2E);
        // Saege
        box(23, 5, 3, 5, 0xC73A34);
        for (int i = 0; i < 12; i++) {
            rect(23, 10 + i, 6 - i / 3, 1, 0xC4C8D0);
            if (i % 2 == 0) px(29 - i / 3, 10 + i, 0xC4C8D0);
        }
        block("workshop");
        // Zapfsaeule
        start();
        rect(0, 0, 32, 32, 0xB8BCC4);
        box(0, 0, 32, 6, 0xC73A34);
        box(6, 9, 20, 9, 0x2A3A30);
        for (int x = 9; x < 23; x += 4) rect(x, 12, 2, 3, 0x6BE06B);
        box(6, 20, 8, 3, 0x6E727A);
        box(18, 20, 8, 3, 0x6E727A);
        line(27, 10, 30, 14, 0x26262A);
        line(30, 14, 30, 27, 0x26262A);
        line(30, 27, 26, 29, 0x26262A);
        box(0, 28, 32, 4, 0x50545C);
        block("fuel_station");
        start();
        rect(0, 0, 32, 32, 0xC73A34);
        box(2, 2, 28, 28, 0xB8342E);
        box(9, 12, 14, 8, 0xFFE27A);
        block("fuel_station_top");
        // Wachstumslampen: Metallrahmen mit Leuchtroehren (untere Haelfte = Seitenflaeche der Stufe)
        growLight(0x6BE06B, 1, "basic_grow_light_slab");
        growLight(0x5A8CFF, 2, "advanced_grow_light_slab");
        growLight(0xC06BFF, 3, "premium_grow_light_slab");
        // Grundstuecks-Info: gruene Tafel im Holzrahmen
        start();
        box(0, 0, 32, 32, 0x8A5A2E);
        box(3, 3, 26, 26, 0x3FAE55);
        rect(14, 7, 4, 4, 0xFFFFFF);
        rect(14, 13, 4, 11, 0xFFFFFF);
        rect(11, 13, 3, 2, 0xFFFFFF);
        rect(11, 23, 10, 2, 0xFFFFFF);
        for (int[] nail : new int[][]{{1, 1}, {30, 1}, {1, 30}, {30, 30}}) px(nail[0], nail[1], 0xD8DCE2);
        block("plot_info_block");
    }

    static void growLight(int glow, int pips, String name) throws Exception {
        start();
        box(0, 0, 32, 32, 0x454A54);
        for (int y : new int[]{4, 10, 20, 26}) {
            box(3, y, 26, 4, glow);
            rect(5, y + 1, 22, 1, shade(glow, 90));
        }
        for (int k = 0; k < pips; k++) rect(13 + k * 4 - (pips - 1) * 2, 16, 3, 2, 0xF2C14E);
        block(name);
    }
}
