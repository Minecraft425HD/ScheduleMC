import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Erzeugt alle Waffengeraeusche als Ogg-Vorbis (mono, 44,1 kHz) - synthetisiert, ohne fremde Aufnahmen.
 * Aufruf: java tools/WeaponSoundGen.java src/main/resources/assets/schedulemc/sounds/weapon
 */
public class WeaponSoundGen {
    static final int RATE = 44100;
    static Random random;

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        Files.createDirectories(out);

        // Schuesse: Knall (Rauschen), Druckschlag (tiefer Ton), Nachhall
        write(out, "shot_pistol", shot(0.55, 5200, 0.045, 190, 70, 0.9, 0.16), 0.9);
        write(out, "shot_revolver", shot(0.75, 4200, 0.06, 150, 50, 1.2, 0.24), 0.97);
        write(out, "shot_mp5", shot(0.38, 6000, 0.035, 210, 90, 0.7, 0.10), 0.82);
        write(out, "shot_ak47", shot(0.6, 4600, 0.055, 160, 55, 1.1, 0.18), 0.95);
        double[] shotgun = shot(1.1, 3000, 0.09, 110, 38, 1.5, 0.3);
        pump(shotgun, 0.55, 0.55);
        write(out, "shot_shotgun", shotgun, 0.99);
        double[] sniper = shot(1.7, 3800, 0.08, 130, 36, 1.4, 0.55);
        clack(sniper, 0.95, 0.35, 1500);
        clack(sniper, 1.15, 0.3, 2100);
        write(out, "shot_sniper", sniper, 0.99);
        double[] silenced = buffer(0.28);
        noise(silenced, 0, 0.12, 0.9, 500, 2600, 0.022);
        thump(silenced, 0, 120, 70, 0.5, 0.03);
        clack(silenced, 0.035, 0.25, 2600);
        write(out, "shot_silenced", silenced, 0.55);

        // Mechanik
        double[] empty = buffer(0.12);
        clack(empty, 0.005, 0.8, 2400);
        write(out, "empty_click", empty, 0.55);
        double[] mode = buffer(0.14);
        clack(mode, 0.005, 0.6, 3200);
        clack(mode, 0.055, 0.4, 1900);
        write(out, "mode_switch", mode, 0.5);
        double[] mount = buffer(0.45);
        noise(mount, 0.0, 0.18, 0.25, 900, 3500, 0.09);
        clack(mount, 0.2, 0.7, 1400);
        clack(mount, 0.3, 0.5, 2700);
        write(out, "mount", mount, 0.6);

        double[] pistolReload = buffer(0.85);
        magazine(pistolReload, 0.02, 0.34);
        slide(pistolReload, 0.58, 2300);
        write(out, "reload_pistol", pistolReload, 0.7);
        double[] rifleReload = buffer(1.2);
        magazine(rifleReload, 0.02, 0.52);
        slide(rifleReload, 0.85, 1500);
        write(out, "reload_rifle", rifleReload, 0.75);
        double[] shellReload = buffer(1.2);
        for (double t : new double[]{0.02, 0.3, 0.58}) {
            noise(shellReload, t, 0.09, 0.3, 600, 2500, 0.04);
            clack(shellReload, t + 0.09, 0.5, 900);
        }
        pump(shellReload, 0.82, 0.8);
        write(out, "reload_shotgun", shellReload, 0.75);
        double[] revolverReload = buffer(1.0);
        clack(revolverReload, 0.02, 0.6, 1800);
        for (int i = 0; i < 6; i++) clack(revolverReload, 0.2 + i * 0.07, 0.3, 2800 + i * 90);
        clack(revolverReload, 0.72, 0.8, 1300);
        write(out, "reload_revolver", revolverReload, 0.65);

        // Einschlaege
        for (int i = 1; i <= 3; i++) {
            double[] impact = buffer(0.25);
            noise(impact, 0, 0.1, 0.8, 800, 5000 + i * 700, 0.018);
            thump(impact, 0, 260 - i * 30, 90, 0.5, 0.025);
            ring(impact, 0.004, 1700 + i * 640, 0.18, 0.04);
            write(out, "impact_block_" + i, impact, 0.6);
        }
        double[] flesh = buffer(0.22);
        noise(flesh, 0, 0.1, 0.9, 120, 1100, 0.03);
        thump(flesh, 0, 140, 60, 0.9, 0.04);
        write(out, "impact_flesh", flesh, 0.7);

        // Granaten
        double[] toss = buffer(0.5);
        ring(toss, 0.0, 4200, 0.4, 0.03);
        clack(toss, 0.03, 0.6, 2500);
        whoosh(toss, 0.1, 0.35, 0.9, 500, 1800);
        write(out, "grenade_throw", toss, 0.6);
        double[] frag = buffer(2.4);
        noise(frag, 0, 0.3, 1.0, 40, 6000, 0.09);
        thump(frag, 0, 85, 25, 1.6, 0.35);
        noise(frag, 0.04, 2.3, 0.8, 30, 500, 0.6);
        for (int i = 0; i < 45; i++) {
            double t = 0.1 + Math.pow(random.nextDouble(), 1.6) * 1.5;
            noise(frag, t, 0.03, 0.35 * (1.7 - t), 900, 5000, 0.008);
        }
        write(out, "grenade_frag", saturate(frag, 1.7), 0.99);
        double[] flash = buffer(2.2);
        noise(flash, 0, 0.2, 1.3, 300, 9000, 0.04);
        thump(flash, 0, 200, 60, 0.9, 0.08);
        ring(flash, 0.03, 5300, 0.22, 0.8);
        ring(flash, 0.03, 6150, 0.14, 0.65);
        write(out, "grenade_flash", saturate(flash, 1.4), 0.95);
        double[] smoke = buffer(3.5);
        noise(smoke, 0, 0.1, 0.8, 200, 3000, 0.04);
        hiss(smoke, 0.05, 3.4, 0.55);
        write(out, "grenade_smoke", smoke, 0.65);

        // Nahkampf
        double[] bat = buffer(0.35);
        noise(bat, 0, 0.06, 0.6, 300, 2500, 0.012);
        thump(bat, 0, 230, 110, 1.0, 0.05);
        ring(bat, 0.002, 520, 0.45, 0.07);
        ring(bat, 0.002, 870, 0.25, 0.05);
        write(out, "hit_bat", bat, 0.85);
        double[] knife = buffer(0.25);
        whoosh(knife, 0, 0.09, 0.7, 1500, 6000);
        noise(knife, 0.05, 0.09, 0.8, 1500, 7000, 0.025);
        thump(knife, 0.06, 150, 80, 0.4, 0.03);
        write(out, "hit_knife", knife, 0.65);
        double[] machete = buffer(0.4);
        whoosh(machete, 0, 0.14, 0.7, 700, 3500);
        noise(machete, 0.09, 0.12, 0.9, 600, 5000, 0.035);
        thump(machete, 0.09, 170, 70, 0.8, 0.045);
        ring(machete, 0.09, 2900, 0.3, 0.1);
        ring(machete, 0.09, 4350, 0.18, 0.08);
        write(out, "hit_machete", machete, 0.8);
    }

    // ── Bausteine ─────────────────────────────────────────────────

    static double[] buffer(double seconds) {
        random = new Random(Double.doubleToLongBits(seconds) ^ 0x5CED01E);
        return new double[(int) (seconds * RATE)];
    }

    static double[] shot(double length, double brightness, double crack, double from, double to, double boom, double tail) {
        double[] b = buffer(length);
        noise(b, 0, 0.02, 1.4, 1200, 12000, 0.004);          // Peitschenknall
        noise(b, 0, length * 0.5, 1.0, 150, brightness, crack);
        thump(b, 0, from, to, boom, crack * 1.4);
        noise(b, 0.02, length - 0.02, 0.35, 80, 1400, tail);  // Nachhall
        return saturate(b, 2.2);
    }

    /** Rauschen zwischen zwei Grenzfrequenzen mit abklingender Lautstaerke. */
    static void noise(double[] b, double at, double length, double volume, double low, double high, double decay) {
        int start = (int) (at * RATE);
        double lp = 0, lp2 = 0, hp = 0;
        double a = 1 - Math.exp(-2 * Math.PI * high / RATE);
        double c = 1 - Math.exp(-2 * Math.PI * low / RATE);
        for (int i = 0; i < length * RATE && start + i < b.length; i++) {
            double white = random.nextDouble() * 2 - 1;
            lp += a * (white - lp);
            lp2 += a * (lp - lp2);
            hp += c * (lp2 - hp);
            b[start + i] += (lp2 - hp) * volume * Math.exp(-i / (decay * RATE)) * Math.min(1, i / 8.0);
        }
    }

    /** Tiefer Schlag, dessen Tonhoehe abfaellt. */
    static void thump(double[] b, double at, double from, double to, double volume, double decay) {
        int start = (int) (at * RATE);
        double phase = 0;
        for (int i = 0; start + i < b.length && i < decay * 8 * RATE; i++) {
            double f = to + (from - to) * Math.exp(-i / (decay * RATE));
            phase += 2 * Math.PI * f / RATE;
            b[start + i] += Math.sin(phase) * volume * Math.exp(-i / (decay * RATE)) * Math.min(1, i / 16.0);
        }
    }

    static void ring(double[] b, double at, double frequency, double volume, double decay) {
        int start = (int) (at * RATE);
        for (int i = 0; start + i < b.length && i < decay * 8 * RATE; i++) {
            b[start + i] += Math.sin(2 * Math.PI * frequency * i / RATE) * volume * Math.exp(-i / (decay * RATE));
        }
    }

    /** Kurzes metallisches Klacken. */
    static void clack(double[] b, double at, double volume, double pitch) {
        noise(b, at, 0.025, volume * 1.2, pitch * 0.6, pitch * 2.5, 0.004);
        ring(b, at, pitch, volume * 0.5, 0.008);
        ring(b, at, pitch * 1.61, volume * 0.3, 0.006);
    }

    static void magazine(double[] b, double out, double in) {
        clack(b, out, 0.7, 1500);
        noise(b, out + 0.03, 0.14, 0.2, 500, 2500, 0.08);
        noise(b, in - 0.1, 0.1, 0.22, 500, 2500, 0.07);
        clack(b, in, 0.9, 1000);
    }

    static void slide(double[] b, double at, double pitch) {
        noise(b, at, 0.09, 0.35, 900, 4000, 0.06);
        clack(b, at + 0.09, 0.8, pitch);
    }

    static void pump(double[] b, double at, double volume) {
        noise(b, at, 0.1, volume * 0.5, 500, 3000, 0.07);
        clack(b, at + 0.1, volume, 1100);
        noise(b, at + 0.17, 0.09, volume * 0.45, 600, 3500, 0.06);
        clack(b, at + 0.26, volume, 1500);
    }

    static void whoosh(double[] b, double at, double length, double volume, double from, double to) {
        int start = (int) (at * RATE);
        double lp = 0, hp = 0;
        int n = (int) (length * RATE);
        for (int i = 0; i < n && start + i < b.length; i++) {
            double x = i / (double) n;
            double f = from + (to - from) * x;
            lp += (1 - Math.exp(-2 * Math.PI * f * 1.4 / RATE)) * (random.nextDouble() * 2 - 1 - lp);
            hp += (1 - Math.exp(-2 * Math.PI * f * 0.5 / RATE)) * (lp - hp);
            b[start + i] += (lp - hp) * volume * Math.sin(Math.PI * x);
        }
    }

    static void hiss(double[] b, double at, double length, double volume) {
        int start = (int) (at * RATE);
        double last = 0, lp = 0;
        int n = (int) (length * RATE);
        for (int i = 0; i < n && start + i < b.length; i++) {
            double white = random.nextDouble() * 2 - 1;
            lp += 0.55 * (white - last - lp);
            last = white;
            double x = i / (double) n;
            double envelope = Math.min(1, x * 12) * Math.pow(1 - x, 0.8) * (0.85 + 0.15 * Math.sin(i / 900.0));
            b[start + i] += lp * volume * envelope;
        }
    }

    static double[] saturate(double[] b, double drive) {
        double peak = 1e-9;
        for (double v : b) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < b.length; i++) b[i] = Math.tanh(b[i] / peak * drive);
        return b;
    }

    static void write(Path folder, String name, double[] samples, double loudness) throws IOException {
        double peak = 1e-9;
        for (double v : samples) peak = Math.max(peak, Math.abs(v));
        int fade = RATE / 100;
        for (int i = 0; i < samples.length; i++) {
            samples[i] *= loudness / peak * Math.min(1, (samples.length - i) / (double) fade);
        }
        Files.write(folder.resolve(name + ".ogg"), Vorbis.encode(samples, RATE, name.hashCode()));
        System.out.printf("%-18s %.2f s%n", name, samples.length / (double) RATE);
    }

    // ── Minimaler Vorbis-I-Encoder ────────────────────────────────

    /**
     * Eine Blockgroesse (512), flacher Floor je Block als Verstaerkung, Residue mit 8 Bit je Koeffizient.
     * Groesser als ein optimierender Encoder, aber fuer kurze Effekte unerheblich.
     */
    static final class Vorbis {
        static final int N = 512;

        static byte[] encode(double[] x, int rate, int serial) throws IOException {
            Ogg ogg = new Ogg(serial);
            ogg.packet(identification(rate));
            ogg.page(0, 2);
            ogg.packet(comment());
            ogg.packet(setup());
            ogg.page(0, 0);

            double[] window = new double[N];
            for (int i = 0; i < N; i++) {
                double s = Math.sin(Math.PI * (i + 0.5) / N);
                window[i] = Math.sin(Math.PI / 2 * s * s);
            }
            double[][] basis = new double[N / 2][N];
            for (int k = 0; k < N / 2; k++) {
                for (int i = 0; i < N; i++) basis[k][i] = Math.cos(2 * Math.PI / N * (i + 0.5 + N / 4.0) * (k + 0.5));
            }

            int hop = N / 2;
            int packets = (x.length + hop - 1) / hop + 1;
            int inPage = 0;
            double[] block = new double[N];
            double[] spectrum = new double[N / 2];
            for (int p = 0; p < packets; p++) {
                int offset = (p - 1) * hop;
                for (int i = 0; i < N; i++) {
                    int at = offset + i;
                    block[i] = at >= 0 && at < x.length ? x[at] * window[i] : 0;
                }
                double max = 0;
                for (int k = 0; k < N / 2; k++) {
                    double sum = 0;
                    for (int i = 0; i < N; i++) sum += block[i] * basis[k][i];
                    spectrum[k] = sum * 4.0 / N;
                    max = Math.max(max, Math.abs(spectrum[k]));
                }
                ogg.packet(audio(spectrum, max));
                boolean last = p == packets - 1;
                if (++inPage == 40 || last) {
                    long granule = last ? x.length : (long) p * hop;
                    ogg.page(granule, last ? 4 : 0);
                    inPage = 0;
                }
            }
            return ogg.out.toByteArray();
        }

        /** Verstaerkung des Floors: Tabelle floor1_inverse_dB (geometrisch von 1,0649863e-07 bis 1). */
        static double floorValue(int y) {
            return 1.0649863e-07 * Math.exp(y * Math.log(1 / 1.0649863e-07) / 255.0);
        }

        static byte[] audio(double[] spectrum, double max) {
            Bits bits = new Bits();
            bits.put(0, 1); // Audiopaket
            if (max < 1e-6) {
                bits.put(0, 1); // Kanal stumm
                return bits.bytes();
            }
            int y = 0;
            while (y < 255 && floorValue(y) * 127 < max) y++;
            bits.put(1, 1);
            bits.put(y, 8);
            bits.put(y, 8);
            double gain = floorValue(y);
            for (int partition = 0; partition < N / 2 / 32; partition++) {
                bits.codeword(0, 1); // Klasse 0
                for (int i = 0; i < 32; i++) {
                    int q = (int) Math.round(spectrum[partition * 32 + i] / gain);
                    bits.codeword(Math.max(0, Math.min(255, q + 128)), 8);
                }
            }
            return bits.bytes();
        }

        static byte[] header(int type, Bits body) throws IOException {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(type);
            out.write("vorbis".getBytes(StandardCharsets.US_ASCII));
            out.write(body.bytes());
            return out.toByteArray();
        }

        static byte[] identification(int rate) throws IOException {
            Bits b = new Bits();
            b.put(0, 32);       // Version
            b.put(1, 8);        // Kanaele
            b.put(rate, 32);
            b.put(0, 32);
            b.put(rate * 8, 32); // Nennbitrate
            b.put(0, 32);
            b.put(9, 4);        // Blockgroessen 2^9
            b.put(9, 4);
            b.put(1, 1);
            return header(1, b);
        }

        static byte[] comment() throws IOException {
            Bits b = new Bits();
            byte[] vendor = "ScheduleMC".getBytes(StandardCharsets.US_ASCII);
            b.put(vendor.length, 32);
            for (byte c : vendor) b.put(c, 8);
            b.put(0, 32);
            b.put(1, 1);
            return header(3, b);
        }

        static byte[] setup() throws IOException {
            Bits b = new Bits();
            b.put(1, 8); // zwei Codebuecher
            // Buch 0: Klassenbuch mit zwei Eintraegen der Laenge 1
            codebook(b, 1, 2, 1);
            b.put(0, 4);
            // Buch 1: 256 Werte -128..127
            codebook(b, 1, 256, 8);
            b.put(1, 4);            // Tabellenart 1
            b.put(float32(-128), 32);
            b.put(float32(1), 32);
            b.put(7, 4);            // 8 Bit je Wert
            b.put(0, 1);
            for (int i = 0; i < 256; i++) b.put(i, 8);
            b.put(0, 6);            // eine Zeitbereichstransformation (ungenutzt)
            b.put(0, 16);
            b.put(0, 6);            // ein Floor
            b.put(1, 16);           // Typ 1
            b.put(0, 5);            // keine Partitionen: nur die zwei Endpunkte
            b.put(0, 2);            // Multiplikator 1
            b.put(8, 4);            // Bereich 256
            b.put(0, 6);            // ein Residue
            b.put(1, 16);           // Typ 1
            b.put(0, 24);
            b.put(N / 2, 24);
            b.put(31, 24);          // Partitionsgroesse 32
            b.put(1, 6);            // zwei Klassen
            b.put(0, 8);            // Klassenbuch
            b.put(1, 3);            // Klasse 0: nur Stufe 0
            b.put(0, 1);
            b.put(0, 3);            // Klasse 1: nichts
            b.put(0, 1);
            b.put(1, 8);            // Buch der Klasse 0
            b.put(0, 6);            // eine Zuordnung
            b.put(0, 16);
            b.put(0, 1);            // ein Submap
            b.put(0, 1);            // keine Kopplung
            b.put(0, 2);
            b.put(0, 8);            // Zeit
            b.put(0, 8);            // Floor
            b.put(0, 8);            // Residue
            b.put(0, 6);            // ein Modus
            b.put(0, 1);            // kurzer Block
            b.put(0, 16);
            b.put(0, 16);
            b.put(0, 8);
            b.put(1, 1);
            return header(5, b);
        }

        static void codebook(Bits b, int dimensions, int entries, int length) {
            b.put(0x564342, 24);
            b.put(dimensions, 16);
            b.put(entries, 24);
            b.put(0, 1); // nicht geordnet
            b.put(0, 1); // nicht duenn
            for (int i = 0; i < entries; i++) b.put(length - 1, 5);
        }

        static int float32(int value) {
            int sign = value < 0 ? 0x80000000 : 0;
            return sign | (788 << 21) | Math.abs(value);
        }
    }

    /** Bits werden bei Vorbis vom niedrigsten Bit an gepackt. */
    static final class Bits {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        int current;
        int used;

        void put(long value, int count) {
            for (int i = 0; i < count; i++) {
                current |= (int) ((value >>> i) & 1) << used;
                if (++used == 8) {
                    out.write(current);
                    current = 0;
                    used = 0;
                }
            }
        }

        /** Huffman-Woerter stehen mit dem hoechsten Bit zuerst im Strom. */
        void codeword(int word, int length) {
            for (int i = length - 1; i >= 0; i--) put((word >>> i) & 1, 1);
        }

        byte[] bytes() {
            if (used > 0) {
                out.write(current);
                current = 0;
                used = 0;
            }
            return out.toByteArray();
        }
    }

    static final class Ogg {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final int serial;
        int sequence;
        final List<byte[]> pending = new ArrayList<>();

        Ogg(int serial) {
            this.serial = serial;
        }

        void packet(byte[] data) {
            pending.add(data);
        }

        void page(long granule, int flags) throws IOException {
            ByteArrayOutputStream table = new ByteArrayOutputStream();
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            for (byte[] packet : pending) {
                int left = packet.length;
                while (left >= 255) {
                    table.write(255);
                    left -= 255;
                }
                table.write(left);
                data.write(packet);
            }
            pending.clear();
            if (table.size() > 255) throw new IllegalStateException("Seite zu gross");
            ByteArrayOutputStream page = new ByteArrayOutputStream();
            page.write("OggS".getBytes(StandardCharsets.US_ASCII));
            page.write(0);
            page.write(flags);
            little(page, granule, 8);
            little(page, serial, 4);
            little(page, sequence++, 4);
            little(page, 0, 4);
            page.write(table.size());
            page.write(table.toByteArray());
            page.write(data.toByteArray());
            byte[] bytes = page.toByteArray();
            int crc = 0;
            for (byte value : bytes) {
                crc ^= (value & 255) << 24;
                for (int i = 0; i < 8; i++) crc = (crc & 0x80000000) != 0 ? (crc << 1) ^ 0x04c11db7 : crc << 1;
            }
            for (int i = 0; i < 4; i++) bytes[22 + i] = (byte) (crc >>> (8 * i));
            out.write(bytes);
        }

        static void little(ByteArrayOutputStream o, long value, int count) {
            for (int i = 0; i < count; i++) o.write((int) (value >>> (8 * i)) & 255);
        }
    }
}
