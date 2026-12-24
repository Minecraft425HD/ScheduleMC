import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * Erzeugt die Waffen: je ein 3D-Modell fuer die Hand, ein 32x32-Symbol (Seitenansicht desselben Modells)
 * und die gemeinsame 32x32-Materialtextur.
 * Aufruf: java tools/WeaponModelGen.java src/main/resources/assets/schedulemc
 *
 * Koordinaten je Teil sind relativ zum Griff (Modellmitte): x nach rechts, y nach oben,
 * z nach hinten (die Muendung zeigt nach -z). Einheit: 1/16 Block.
 */
public class WeaponModelGen {

    // Materialien: 4x4 Felder zu je 8x8 Pixeln
    static final int GUNMETAL = 0, STEEL = 1, BRIGHT = 2, POLYMER = 3, WOOD = 4, DARKWOOD = 5, BRASS = 6,
            OLIVE = 7, DARKOLIVE = 8, LENS = 9, LEATHER = 10, GREY = 11, ORANGE = 12, YELLOW = 13, PLASTIC = 14,
            RED = 15;

    static final int[] COLORS = {
            0x34373d, 0x62676f, 0xc2c7ce, 0x222327, 0x94602f, 0x62401f, 0xcfa52a,
            0x56652e, 0x3a4520, 0x3f9be0, 0x4a3324, 0x8d949b, 0xe56a12, 0xe6c81e, 0x41454c,
            0xa81c1c};

    record Box(int material, double x0, double y0, double z0, double x1, double y1, double z1) {
    }

    enum Kind { PISTOL, LONG_GUN, MELEE, GRENADE }

    record Weapon(String name, Kind kind, List<Box> boxes) {
    }

    static List<Box> parts;

    static void box(int material, double x0, double y0, double z0, double x1, double y1, double z1) {
        parts.add(new Box(material, x0, y0, z0, x1, y1, z1));
    }

    /** Symmetrisch zur Mittelebene: halbe Breite w. */
    static void bar(int material, double w, double y0, double y1, double z0, double z1) {
        box(material, -w, y0, z0, w, y1, z1);
    }

    static void triggerGroup(double front) {
        bar(GUNMETAL, 0.3, -1.0, -0.6, front, -0.6);
        bar(GUNMETAL, 0.3, -0.6, 1.0, front, front + 0.4);
        bar(STEEL, 0.25, -0.3, 1.0, front + 1.2, front + 1.6);
    }

    static void pistol() {
        bar(STEEL, 1.0, 1.4, 3.4, -6.5, 1.8);      // Schlitten
        bar(GUNMETAL, 1.05, 2.0, 2.8, -0.6, 0.6);  // Auswurffenster
        bar(POLYMER, 0.9, 0.5, 1.4, -5.6, 1.6);    // Rahmen
        bar(POLYMER, 0.95, -1.2, 0.5, -0.8, 1.6);  // Griff oben
        bar(PLASTIC, 1.0, -3.0, -1.2, -0.3, 2.1);  // Griff unten
        bar(GUNMETAL, 1.0, -3.6, -3.0, -0.4, 2.2); // Magazinboden
        bar(GUNMETAL, 0.55, 1.9, 2.9, -7.1, -6.5); // Muendung
        bar(GUNMETAL, 0.3, 3.4, 4.0, -6.0, -5.4);  // Korn
        bar(GUNMETAL, 0.6, 3.4, 4.0, 0.7, 1.5);    // Kimme
        bar(GUNMETAL, 0.4, 2.2, 3.6, 1.8, 2.4);    // Hahn
        triggerGroup(-2.9);
    }

    static void revolver() {
        bar(BRIGHT, 0.6, 2.2, 3.4, -8.0, -2.4);    // Lauf
        bar(STEEL, 0.4, 1.4, 2.2, -7.6, -2.4);     // Laufschiene
        bar(STEEL, 1.5, 0.8, 3.4, -2.4, 0.6);      // Trommel
        bar(GUNMETAL, 1.55, 1.7, 2.3, -2.0, 0.2);  // Kannelierung
        bar(STEEL, 0.9, 0.3, 3.4, 0.6, 1.9);       // Rahmen
        bar(STEEL, 0.6, 3.4, 3.9, -2.4, 1.9);      // Bruecke
        bar(WOOD, 1.0, -1.0, 0.8, 0.0, 2.2);       // Griff
        bar(WOOD, 1.05, -3.2, -1.0, 0.6, 3.0);
        bar(DARKWOOD, 1.1, -3.8, -3.2, 0.8, 3.2);
        bar(GUNMETAL, 0.3, 3.4, 4.2, -7.8, -7.0);  // Korn
        bar(GUNMETAL, 0.4, 2.6, 4.2, 1.9, 2.5);    // Hahn
        triggerGroup(-2.4);
    }

    static void ak47() {
        bar(GUNMETAL, 1.2, 1.0, 3.4, -6.0, 4.0);   // Gehaeuse
        bar(STEEL, 1.0, 3.4, 4.0, -4.0, 3.6);      // Deckel
        bar(WOOD, 1.3, 0.8, 2.8, -11.0, -6.0);     // Handschutz
        bar(WOOD, 0.9, 2.8, 3.9, -10.0, -6.0);     // Gasrohrverkleidung
        bar(STEEL, 0.5, 2.0, 3.0, -16.0, -11.0);   // Lauf
        bar(STEEL, 0.4, 3.0, 3.7, -13.0, -10.0);   // Gasrohr
        bar(GUNMETAL, 0.4, 3.0, 5.2, -14.8, -14.0); // Korn
        bar(GUNMETAL, 0.75, 1.8, 3.2, -17.2, -16.0); // Muendungsbremse
        bar(GUNMETAL, 0.5, 4.0, 4.8, -5.0, -4.0);  // Kimme
        bar(GUNMETAL, 0.8, -1.5, 1.0, -5.0, -2.6); // Magazin, gebogen
        bar(GUNMETAL, 0.8, -3.4, -1.5, -5.9, -3.4);
        bar(POLYMER, 0.8, -5.0, -3.4, -7.0, -4.4);
        bar(DARKWOOD, 0.9, -1.0, 1.0, -0.2, 1.8);  // Pistolengriff
        bar(DARKWOOD, 0.9, -2.8, -1.0, 0.4, 2.4);
        bar(WOOD, 0.9, 0.8, 3.0, 4.0, 7.0);        // Schaft
        bar(WOOD, 1.0, 0.2, 2.9, 7.0, 10.0);
        bar(GUNMETAL, 1.05, 0.0, 3.0, 10.0, 10.6);
        triggerGroup(-2.4);
    }

    static void mp5() {
        bar(POLYMER, 1.15, 1.0, 3.8, -6.0, 3.0);   // Gehaeuse
        bar(GUNMETAL, 0.8, 3.8, 4.3, -7.0, 2.0);
        bar(PLASTIC, 1.3, 0.7, 2.7, -10.0, -5.0);  // Handschutz
        bar(STEEL, 0.5, 2.0, 3.0, -12.4, -10.0);   // Lauf
        bar(GUNMETAL, 0.8, 4.0, 5.4, -10.0, -9.0); // Ringkorn
        bar(GUNMETAL, 0.8, 4.3, 5.2, 0.8, 2.2);    // Diopter
        bar(GUNMETAL, 0.7, -2.0, 1.0, -4.8, -2.6); // Magazin, gebogen
        bar(GUNMETAL, 0.7, -4.0, -2.0, -5.5, -3.3);
        bar(STEEL, 0.75, -4.6, -4.0, -5.8, -3.4);
        bar(POLYMER, 0.95, -1.0, 1.0, 0.0, 1.9);   // Griff
        bar(PLASTIC, 1.0, -3.0, -1.0, 0.4, 2.4);
        box(STEEL, -1.0, 2.6, 3.0, -0.6, 3.2, 8.0); // Schulterstuetze
        box(STEEL, 0.6, 2.6, 3.0, 1.0, 3.2, 8.0);
        bar(POLYMER, 1.1, 0.2, 3.6, 8.0, 9.2);
        triggerGroup(-2.3);
    }

    static void shotgun() {
        bar(GUNMETAL, 1.15, 0.9, 3.5, -3.0, 3.0);  // Gehaeuse
        bar(STEEL, 0.65, 2.3, 3.5, -17.0, -3.0);   // Lauf
        bar(GUNMETAL, 0.6, 1.0, 2.2, -14.5, -3.0); // Roehrenmagazin
        bar(WOOD, 1.3, 0.5, 2.3, -11.5, -6.5);     // Pumpgriff
        bar(DARKWOOD, 1.35, 0.9, 1.3, -10.8, -7.2);
        bar(BRASS, 0.3, 3.5, 4.0, -16.6, -16.0);   // Korn
        bar(RED, 1.2, 1.6, 2.6, -0.8, 1.0);        // Patronenfenster
        bar(WOOD, 0.9, -1.6, 1.5, 1.0, 3.6);       // Griffstueck
        bar(WOOD, 0.9, -0.4, 2.8, 3.6, 8.0);       // Schaft
        bar(WOOD, 1.0, -1.6, 2.6, 8.0, 11.0);
        bar(POLYMER, 1.05, -1.8, 2.7, 11.0, 11.8);
        triggerGroup(-2.2);
    }

    static void sniper() {
        bar(GUNMETAL, 1.0, 1.0, 3.2, -4.0, 4.0);   // Gehaeuse
        bar(STEEL, 0.45, 1.9, 2.8, -18.0, -4.0);   // Lauf
        bar(GUNMETAL, 0.85, 1.6, 3.1, -19.8, -18.0); // Muendungsbremse
        bar(OLIVE, 1.15, 0.6, 2.0, -10.5, -3.0);   // Vorderschaft
        bar(POLYMER, 0.75, 4.1, 5.5, -6.0, 3.0);   // Zielfernrohr
        bar(POLYMER, 1.1, 3.8, 5.9, -8.0, -6.0);
        bar(LENS, 0.8, 4.1, 5.6, -8.2, -8.0);
        bar(POLYMER, 0.95, 3.9, 5.7, 3.0, 4.4);
        bar(LENS, 0.6, 4.2, 5.4, 4.4, 4.6);
        bar(GUNMETAL, 0.4, 3.2, 4.1, -3.4, -2.4);  // Montage
        bar(GUNMETAL, 0.4, 3.2, 4.1, 1.2, 2.2);
        box(BRIGHT, 1.0, 1.9, 1.6, 2.4, 2.6, 2.3); // Kammerstengel
        box(STEEL, -1.4, 0.0, -10.0, -0.8, 0.8, -5.0); // Zweibein, angeklappt
        box(STEEL, 0.8, 0.0, -10.0, 1.4, 0.8, -5.0);
        bar(GUNMETAL, 0.7, -1.0, 1.0, -2.6, -0.2); // Magazin
        bar(DARKOLIVE, 0.9, -1.0, 1.0, 0.4, 2.2);  // Pistolengriff
        bar(DARKOLIVE, 0.9, -2.8, -1.0, 1.0, 2.8);
        bar(OLIVE, 0.9, 0.8, 3.0, 4.0, 9.0);       // Schaft
        bar(DARKOLIVE, 0.7, 3.0, 3.8, 5.0, 8.2);   // Wangenauflage
        bar(POLYMER, 1.05, -1.2, 3.2, 9.0, 10.6);
        triggerGroup(-2.0);
    }

    static void combatKnife() {
        bar(LEATHER, 0.65, -2.0, 1.5, -0.8, 0.8);
        bar(POLYMER, 0.7, -1.2, -0.8, -0.85, 0.85);
        bar(POLYMER, 0.7, 0.2, 0.6, -0.85, 0.85);
        bar(STEEL, 0.75, -2.7, -2.0, -0.9, 0.9);
        bar(GUNMETAL, 0.7, 1.5, 2.2, -1.7, 1.5);
        bar(BRIGHT, 0.25, 2.2, 8.0, -1.1, 0.8);
        bar(STEEL, 0.3, 2.2, 7.4, 0.3, 0.8);
        bar(BRIGHT, 0.25, 8.0, 9.0, -0.5, 0.8);
        bar(BRIGHT, 0.25, 9.0, 9.8, 0.1, 0.8);
    }

    static void machete() {
        bar(DARKWOOD, 0.65, -3.0, 1.5, -0.8, 0.8);
        bar(BRASS, 0.7, -2.2, -1.6, -0.3, 0.3);
        bar(BRASS, 0.7, 0.0, 0.6, -0.3, 0.3);
        bar(GUNMETAL, 0.7, 1.5, 2.1, -1.3, 1.1);
        bar(BRIGHT, 0.25, 2.1, 7.0, -1.2, 0.8);
        bar(BRIGHT, 0.25, 7.0, 12.0, -2.0, 0.8);
        bar(STEEL, 0.3, 2.1, 12.0, 0.2, 0.8);
        bar(BRIGHT, 0.25, 12.0, 13.0, -1.2, 0.8);
        bar(BRIGHT, 0.25, 13.0, 13.7, -0.4, 0.8);
    }

    static void baseballBat() {
        bar(DARKWOOD, 0.9, -4.0, -3.3, -0.9, 0.9);
        bar(LEATHER, 0.6, -3.3, 1.0, -0.6, 0.6);
        bar(GREY, 0.65, -1.6, -1.2, -0.65, 0.65);
        bar(WOOD, 0.75, 1.0, 5.0, -0.75, 0.75);
        bar(WOOD, 1.0, 5.0, 8.5, -1.0, 1.0);
        bar(WOOD, 1.25, 8.5, 12.5, -1.25, 1.25);
        bar(DARKWOOD, 0.9, 12.5, 13.2, -0.9, 0.9);
    }

    static void grenade(int body, int band) {
        bar(body, 1.7, -2.6, 1.8, -1.7, 1.7);
        bar(band, 1.8, -0.8, 0.2, -1.8, 1.8);
        bar(GUNMETAL, 1.4, -3.1, -2.6, -1.4, 1.4);
        bar(STEEL, 1.0, 1.8, 2.8, -1.0, 1.0);
        bar(GUNMETAL, 0.45, -0.4, 3.2, 1.7, 2.3);   // Buegel
        bar(GUNMETAL, 0.45, 2.8, 3.3, -0.4, 1.7);
        box(BRIGHT, -1.8, 2.4, -0.3, -0.9, 3.8, 0.3); // Sicherungsring
    }

    static void fragGrenade() {
        bar(OLIVE, 1.9, -2.0, 1.2, -1.9, 1.9);
        bar(OLIVE, 1.4, -2.8, -2.0, -1.4, 1.4);
        bar(OLIVE, 1.4, 1.2, 2.0, -1.4, 1.4);
        bar(DARKOLIVE, 2.0, -0.9, -0.5, -2.0, 2.0);
        bar(DARKOLIVE, 2.0, 0.3, 0.6, -2.0, 2.0);
        bar(DARKOLIVE, 0.3, -2.0, 1.2, -2.0, 2.0);
        bar(STEEL, 0.9, 2.0, 2.8, -0.9, 0.9);
        bar(GUNMETAL, 0.45, -0.2, 3.2, 1.9, 2.4);
        bar(GUNMETAL, 0.45, 2.8, 3.3, -0.4, 1.9);
        box(BRIGHT, -1.7, 2.4, -0.3, -0.8, 3.8, 0.3);
    }

    static Weapon build(String name, Kind kind, Runnable shape) {
        parts = new ArrayList<>();
        shape.run();
        return new Weapon(name, kind, List.copyOf(parts));
    }

    // ───────────────────────── Texturen ─────────────────────────

    static int shade(int color, double factor) {
        int r = (int) Math.max(0, Math.min(255, ((color >> 16) & 0xFF) * factor));
        int g = (int) Math.max(0, Math.min(255, ((color >> 8) & 0xFF) * factor));
        int b = (int) Math.max(0, Math.min(255, (color & 0xFF) * factor));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static BufferedImage materials() {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(7);
        for (int m = 0; m < COLORS.length; m++) {
            boolean wood = m == WOOD || m == DARKWOOD;
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    double f = 0.96 + random.nextDouble() * 0.08;
                    if (y == 0) f *= 1.22;
                    else if (y == 7 || x == 7) f *= 0.82;
                    if (wood && (y == 2 || y == 5)) f *= x % 5 == 3 ? 1.0 : 0.82;
                    if (m == LEATHER && (x + y) % 3 == 0) f *= 0.8;
                    if (m == LENS && x + y < 5) f *= 1.35;
                    img.setRGB((m % 4) * 8 + x, (m / 4) * 8 + y, shade(COLORS[m], f));
                }
            }
        }
        return img;
    }

    /** Seitenansicht des Modells als 32x32-Symbol, lange Waffen und Klingen diagonal. */
    static BufferedImage icon(Weapon weapon) {
        boolean upright = weapon.kind == Kind.GRENADE;
        boolean diagonal = weapon.kind == Kind.LONG_GUN || weapon.kind == Kind.MELEE;
        double angle = diagonal ? Math.PI / 4 : 0;
        // Melee-Klingen zeigen im Modell nach oben, Schusswaffen nach -z
        boolean bladeUp = weapon.kind == Kind.MELEE;
        double minU = 1e9, maxU = -1e9, minV = 1e9, maxV = -1e9;
        for (Box b : weapon.boxes) {
            for (double z : new double[] {b.z0, b.z1}) {
                for (double y : new double[] {b.y0, b.y1}) {
                    double[] p = project(z, y, angle, bladeUp, upright);
                    minU = Math.min(minU, p[0]);
                    maxU = Math.max(maxU, p[0]);
                    minV = Math.min(minV, p[1]);
                    maxV = Math.max(maxV, p[1]);
                }
            }
        }
        double scale = Math.min(30.0 / (maxU - minU), 30.0 / (maxV - minV));
        if (upright) scale = Math.min(scale, 4.0);
        double cu = (minU + maxU) / 2, cv = (minV + maxV) / 2;
        int[][] pixel = new int[32][32];
        for (int py = 0; py < 32; py++) {
            for (int px = 0; px < 32; px++) {
                int hits = 0;
                Box best = null;
                for (double sy = 0.25; sy < 1; sy += 0.5) {
                    for (double sx = 0.25; sx < 1; sx += 0.5) {
                        double u = (px + sx - 16) / scale + cu;
                        double v = (16 - py - sy) / scale + cv;
                        Box box = at(weapon, u, v, angle, bladeUp, upright);
                        if (box != null) {
                            hits++;
                            if (best == null || box.x1 > best.x1) best = box;
                        }
                    }
                }
                if (hits >= 2) pixel[py][px] = COLORS[best.material] | 0xFF000000;
            }
        }
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (pixel[y][x] != 0) {
                    double f = 1.0;
                    if (y == 0 || pixel[y - 1][x] == 0) f = 1.3;
                    else if (y == 31 || pixel[y + 1][x] == 0) f = 0.75;
                    else if (pixel[y - 1][x] != pixel[y][x]) f = 1.12;
                    img.setRGB(x, y, shade(pixel[y][x], f));
                } else if (filled(pixel, x - 1, y) || filled(pixel, x + 1, y)
                        || filled(pixel, x, y - 1) || filled(pixel, x, y + 1)) {
                    img.setRGB(x, y, 0xFF101114); // Umriss
                }
            }
        }
        return img;
    }

    static boolean filled(int[][] pixel, int x, int y) {
        return x >= 0 && x < 32 && y >= 0 && y < 32 && pixel[y][x] != 0;
    }

    static double[] project(double z, double y, double angle, boolean bladeUp, boolean upright) {
        double u = bladeUp ? y : -z;
        double v = bladeUp ? z : y;
        if (upright) {
            u = -z;
            v = y;
        }
        return new double[] {u * Math.cos(angle) - v * Math.sin(angle), u * Math.sin(angle) + v * Math.cos(angle)};
    }

    static Box at(Weapon weapon, double pu, double pv, double angle, boolean bladeUp, boolean upright) {
        double u = pu * Math.cos(angle) + pv * Math.sin(angle);
        double v = -pu * Math.sin(angle) + pv * Math.cos(angle);
        double y = bladeUp ? u : v;
        double z = bladeUp ? v : -u;
        Box best = null;
        for (Box b : weapon.boxes) {
            if (z >= b.z0 && z <= b.z1 && y >= b.y0 && y <= b.y1 && (best == null || b.x1 > best.x1)) {
                best = b;
            }
        }
        return best;
    }

    // ───────────────────────── Modelle ─────────────────────────

    static String num(double value) {
        String s = String.format(Locale.ROOT, "%.3f", value);
        s = s.replaceAll("0+$", "");
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }

    static String face(int material, double w, double h) {
        int col = (material % 4) * 4, row = (material / 4) * 4;
        double du = Math.max(0.5, Math.min(4, w)), dv = Math.max(0.5, Math.min(4, h));
        return "{\"uv\": [" + col + ", " + row + ", " + num(col + du) + ", " + num(row + dv) + "], \"texture\": \"#m\"}";
    }

    static String transform(double rx, double ry, double rz, double tx, double ty, double tz, double s) {
        return "{\"rotation\": [" + num(rx) + ", " + num(ry) + ", " + num(rz) + "], \"translation\": [" + num(tx)
                + ", " + num(ty) + ", " + num(tz) + "], \"scale\": [" + num(s) + ", " + num(s) + ", " + num(s) + "]}";
    }

    static String heldModel(Weapon w) {
        StringBuilder json = new StringBuilder("{\n  \"textures\": {\"m\": \"schedulemc:item/weapon_materials\", "
                + "\"particle\": \"schedulemc:item/weapon_materials\"},\n  \"elements\": [\n");
        for (int i = 0; i < w.boxes.size(); i++) {
            Box b = w.boxes.get(i);
            double dx = b.x1 - b.x0, dy = b.y1 - b.y0, dz = b.z1 - b.z0;
            json.append("    {\"from\": [").append(num(8 + b.x0)).append(", ").append(num(8 + b.y0)).append(", ")
                    .append(num(8 + b.z0)).append("], \"to\": [").append(num(8 + b.x1)).append(", ")
                    .append(num(8 + b.y1)).append(", ").append(num(8 + b.z1)).append("], \"faces\": {")
                    .append("\"north\": ").append(face(b.material, dx, dy))
                    .append(", \"south\": ").append(face(b.material, dx, dy))
                    .append(", \"east\": ").append(face(b.material, dz, dy))
                    .append(", \"west\": ").append(face(b.material, dz, dy))
                    .append(", \"up\": ").append(face(b.material, dx, dz))
                    .append(", \"down\": ").append(face(b.material, dx, dz))
                    .append("}}").append(i + 1 < w.boxes.size() ? ",\n" : "\n");
        }
        String third;
        String first;
        switch (w.kind) {
            case PISTOL -> {
                third = transform(0, 0, 0, 0, -1.5, 1.0, 0.8);
                first = transform(0, 3, 0, -0.5, 3.0, -0.5, 0.8);
            }
            case LONG_GUN -> {
                third = transform(0, 0, 0, 0, -1.5, 1.0, 0.85);
                first = transform(0, 6, 0, -3.0, 2.4, -1.0, 0.75);
            }
            case MELEE -> {
                third = transform(35, 0, 0, 0, -1.5, -1.5, 0.85);
                first = transform(-25, 0, 8, -0.5, 2.0, 0.0, 0.75);
            }
            default -> {
                third = transform(0, 0, 0, 0, 1.0, -2.0, 0.8);
                first = transform(0, -20, 0, -0.5, 3.0, 0.0, 0.7);
            }
        }
        json.append("  ],\n  \"display\": {\n    \"thirdperson_righthand\": ").append(third)
                .append(",\n    \"firstperson_righthand\": ").append(first).append("\n  }\n}\n");
        return json.toString();
    }

    static String itemModel(String name) {
        String flat = "{\"parent\": \"minecraft:item/generated\", \"textures\": {\"layer0\": \"schedulemc:item/" + name + "\"}}";
        return "{\n  \"parent\": \"forge:item/default\",\n  \"loader\": \"forge:separate_transforms\",\n"
                + "  \"base\": {\"parent\": \"schedulemc:item/" + name + "_held\"},\n  \"perspectives\": {\n"
                + "    \"gui\": " + flat + ",\n    \"ground\": " + flat + ",\n    \"fixed\": " + flat + "\n  }\n}\n";
    }

    public static void main(String[] args) throws Exception {
        List<Weapon> weapons = List.of(
                build("pistol", Kind.PISTOL, WeaponModelGen::pistol),
                build("revolver", Kind.PISTOL, WeaponModelGen::revolver),
                build("ak47", Kind.LONG_GUN, WeaponModelGen::ak47),
                build("mp5", Kind.LONG_GUN, WeaponModelGen::mp5),
                build("shotgun", Kind.LONG_GUN, WeaponModelGen::shotgun),
                build("sniper", Kind.LONG_GUN, WeaponModelGen::sniper),
                build("combat_knife", Kind.MELEE, WeaponModelGen::combatKnife),
                build("machete", Kind.MELEE, WeaponModelGen::machete),
                build("baseball_bat", Kind.MELEE, WeaponModelGen::baseballBat),
                build("frag_grenade", Kind.GRENADE, WeaponModelGen::fragGrenade),
                build("smoke_grenade", Kind.GRENADE, () -> grenade(GREY, ORANGE)),
                build("flash_grenade", Kind.GRENADE, () -> grenade(GREY, YELLOW)));
        File assets = new File(args[0]);
        File textures = new File(assets, "textures/item");
        File models = new File(assets, "models/item");
        ImageIO.write(materials(), "png", new File(textures, "weapon_materials.png"));
        for (Weapon weapon : weapons) {
            ImageIO.write(icon(weapon), "png", new File(textures, weapon.name + ".png"));
            Files.writeString(new File(models, weapon.name + "_held.json").toPath(), heldModel(weapon), StandardCharsets.UTF_8);
            Files.writeString(new File(models, weapon.name + ".json").toPath(), itemModel(weapon.name), StandardCharsets.UTF_8);
        }
        System.out.println(weapons.size() + " weapons written");
    }
}
