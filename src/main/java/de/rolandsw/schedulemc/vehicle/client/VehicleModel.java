package de.rolandsw.schedulemc.vehicle.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Entity-Modell aus Quadern mit eigener Textur je Fläche (das kann das normale Minecraft-Modell nicht).
 * Angaben in Pixeln (16 = 1 Block), Texturkoordinaten in Texturpixeln.
 */
public class VehicleModel {
    /** Texturausschnitt des Kennzeichenschilds; Flächen damit bekommen den Kennzeichentext. */
    private static final float PLATE_U0 = 0, PLATE_V0 = 20, PLATE_U1 = 20, PLATE_V1 = 26;
    /** Einzeilige Schilder etwas größer als im Modell, damit man sie aus der Verfolgerkamera lesen kann. */
    private static final double PLATE_GROWTH = 1.25;

    private final float texWidth, texHeight;
    private final Map<String, Bone> bones = new LinkedHashMap<>();
    private final List<Bone> roots = new ArrayList<>();
    private final List<Plate> plates = new ArrayList<>();

    public VehicleModel(float texWidth, float texHeight) {
        this.texWidth = texWidth;
        this.texHeight = texHeight;
    }

    /**
     * Schildfläche in Blöcken (Modellkoordinaten): Mitte, Schreibrichtung, Richtung nach unten, Blickrichtung
     * sowie Breite und Höhe.
     */
    public record Plate(Vec3 center, Vec3 right, Vec3 down, Vec3 normal, float width, float height) {}

    /** Legt einen Knochen mit Drehpunkt an. */
    public Bone bone(String name, String parent, float px, float py, float pz) {
        Bone b = new Bone(px / 16, py / 16, pz / 16);
        bones.put(name, b);
        (parent == null ? roots : bones.get(parent).children).add(b);
        return b;
    }

    /** Vorhandener Knochen oder ein leerer, wenn das Fahrzeug ihn nicht hat. */
    public Bone bone(String name) {
        return bones.getOrDefault(name, EMPTY);
    }

    private static final Bone EMPTY = new VehicleModel(1, 1).new Bone(0, 0, 0);

    public List<Plate> plates() {
        return plates;
    }

    public void render(PoseStack pose, VertexConsumer out, int light, int overlay, boolean glass) {
        for (Bone b : roots) b.render(pose, out, light, overlay, glass);
    }

    public class Bone {
        private final float px, py, pz;
        private final List<Bone> children = new ArrayList<>();
        private final List<Cube> cubes = new ArrayList<>();
        /** Drehung in Grad; erst um x (Rollen), dann um y (Lenken), dann um z. */
        public float rotX, rotY, rotZ;

        private Bone(float px, float py, float pz) {
            this.px = px;
            this.py = py;
            this.pz = pz;
        }

        public Cube box(float x0, float y0, float z0, float x1, float y1, float z1) {
            Cube c = new Cube(x0, y0, z0, x1, y1, z1);
            cubes.add(c);
            return c;
        }

        public void render(PoseStack pose, VertexConsumer out, int light, int overlay, boolean glass) {
            pose.pushPose();
            if (rotX != 0 || rotY != 0 || rotZ != 0) {
                pose.translate(px, py, pz);
                pose.mulPose(new Quaternionf().rotationZYX((float) Math.toRadians(rotZ), (float) Math.toRadians(rotY), (float) Math.toRadians(rotX)));
                pose.translate(-px, -py, -pz);
            }
            Matrix4f position = pose.last().pose();
            Matrix3f normal = pose.last().normal();
            Vector3f v = new Vector3f();
            for (Cube c : cubes) {
                if (c.glass != glass) continue;
                for (Face f : c.faces) {
                    normal.transform(f.nx, f.ny, f.nz, v);
                    float nx = v.x, ny = v.y, nz = v.z;
                    // Ecken sind im Uhrzeigersinn gespeichert, Vorderseiten brauchen die Gegenrichtung
                    for (int i = 3; i >= 0; i--) {
                        int k = i * 5;
                        position.transformPosition(f.d[k], f.d[k + 1], f.d[k + 2], v);
                        out.vertex(v.x, v.y, v.z, 1, 1, 1, 1, f.d[k + 3], f.d[k + 4], overlay, light, nx, ny, nz);
                    }
                }
            }
            for (Bone b : children) b.render(pose, out, light, overlay, glass);
            pose.popPose();
        }
    }

    private record Face(float[] d, float nx, float ny, float nz) {}

    public class Cube {
        private final float x0, y0, z0, x1, y1, z1;
        private final List<Face> faces = new ArrayList<>(6);
        private Matrix4f rotation;
        private boolean glass;

        private Cube(float x0, float y0, float z0, float x1, float y1, float z1) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
        }

        /** Drehung in Grad um den Punkt (ox, oy, oz); vor den Flächen aufrufen. */
        public Cube rotate(float rx, float ry, float rz, float ox, float oy, float oz) {
            rotation = new Matrix4f().translate(ox, oy, oz)
                    .rotateZYX((float) Math.toRadians(rz), (float) Math.toRadians(ry), (float) Math.toRadians(rx))
                    .translate(-ox, -oy, -oz);
            return this;
        }

        /** Durchscheinende Flächen, werden nach den festen gezeichnet. */
        public Cube glass() {
            glass = true;
            return this;
        }

        // Flächen: Norden (vorne), Süden (hinten), Osten (rechts), Westen (links), oben, unten – mit Texturausschnitt
        public Cube n(float u0, float v0, float u1, float v1) { return face(u0, v0, u1, v1, 0, 0, -1, x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0); }
        public Cube s(float u0, float v0, float u1, float v1) { return face(u0, v0, u1, v1, 0, 0, 1, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1); }
        public Cube e(float u0, float v0, float u1, float v1) { return face(u0, v0, u1, v1, 1, 0, 0, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1); }
        public Cube w(float u0, float v0, float u1, float v1) { return face(u0, v0, u1, v1, -1, 0, 0, x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0); }
        public Cube u(float u0, float v0, float u1, float v1) { return face(u0, v0, u1, v1, 0, 1, 0, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1); }
        public Cube d(float u0, float v0, float u1, float v1) { return face(u0, v0, u1, v1, 0, -1, 0, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0); }

        private Cube face(float u0, float v0, float u1, float v1, float nx, float ny, float nz, float... p) {
            float[] data = new float[20];
            float[] us = {u0, u1, u1, u0}, vs = {v0, v0, v1, v1};
            Vector3f e = new Vector3f();
            Vec3[] corners = new Vec3[4];
            for (int i = 0; i < 4; i++) {
                e.set(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
                if (rotation != null) rotation.transformPosition(e);
                data[i * 5] = e.x / 16;
                data[i * 5 + 1] = e.y / 16;
                data[i * 5 + 2] = e.z / 16;
                data[i * 5 + 3] = us[i] / texWidth;
                data[i * 5 + 4] = vs[i] / texHeight;
                corners[i] = new Vec3(data[i * 5], data[i * 5 + 1], data[i * 5 + 2]);
            }
            Vector3f n = new Vector3f(nx, ny, nz);
            if (rotation != null) rotation.transformDirection(n);
            faces.add(new Face(data, n.x, n.y, n.z));
            if (u0 == PLATE_U0 && v0 == PLATE_V0 && u1 == PLATE_U1 && v1 == PLATE_V1) {
                // Ecke 0 ist oben links im Texturausschnitt, Ecke 1 oben rechts, Ecke 3 unten links
                Vec3 center = corners[0].add(corners[2]).scale(0.5);
                double grow = corners[0].distanceTo(corners[1]) >= 2 * corners[0].distanceTo(corners[3]) ? PLATE_GROWTH : 1;
                for (int i = 0; i < 4; i++) {
                    corners[i] = center.add(corners[i].subtract(center).scale(grow));
                    data[i * 5] = (float) corners[i].x;
                    data[i * 5 + 1] = (float) corners[i].y;
                    data[i * 5 + 2] = (float) corners[i].z;
                }
                Vec3 right = corners[1].subtract(corners[0]), down = corners[3].subtract(corners[0]);
                plates.add(new Plate(center, right.normalize(), down.normalize(), new Vec3(n.x, n.y, n.z).normalize(),
                        (float) right.length(), (float) down.length()));
            }
            return this;
        }
    }
}
