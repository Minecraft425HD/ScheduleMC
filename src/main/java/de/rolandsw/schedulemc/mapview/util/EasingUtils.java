package de.rolandsw.schedulemc.mapview.util;

import net.minecraft.util.Mth;

public class EasingUtils {

    public static float easeOutExpo(float startValue, float finalValue, float elapsedTime, float totalTime) {
        float timeFactor = elapsedTime / totalTime;
        double easeFactor = timeFactor == 1.0 ? 1.0 : (1.0 - Math.pow(2.0, -10.0 * timeFactor));

        return Mth.lerp((float) easeFactor, startValue, finalValue);
    }

}