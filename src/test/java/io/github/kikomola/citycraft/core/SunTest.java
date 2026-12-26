package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class SunTest {
    private static final int SIDE = 64;

    /** Un llano a 10 con una torre de 4 por 4 y altura 40 en el centro. */
    private static float[] tower() {
        float[] heights = new float[SIDE * SIDE];
        Arrays.fill(heights, 10);
        for (int x = 30; x < 34; x++) {
            for (int z = 30; z < 34; z++) {
                heights[z * SIDE + x] = 40;
            }
        }
        return heights;
    }

    private static boolean dark(float[] shade, int x, int z) {
        return shade[z * SIDE + x] > 10.5;
    }

    @Test
    void theSunGoesFromEastToWest() {
        assertTrue(Sun.atHour(7).x() > 0.8);
        assertTrue(Sun.atHour(17).x() < -0.8);
        Sun noon = Sun.atHour(12);
        assertTrue(noon.z() > 0.4 && Math.abs(noon.x()) < 1e-6 && noon.y() > 0.8, "al mediodia, al sur y alto");
        assertEquals(0, noon.night());
        assertEquals(1, Sun.atHour(0).night());
        for (double hour = 0; hour < 24; hour += 0.25) {
            Sun sun = Sun.atHour(hour);
            assertEquals(1, Math.sqrt(sun.x() * sun.x() + sun.y() * sun.y() + sun.z() * sun.z()), 1e-6);
            assertTrue(sun.y() > 0, "lo que alumbra siempre esta arriba");
        }
    }

    /** Con el sol al sur, la sombra cae al norte, y es mas larga cuanto mas bajo este. */
    @Test
    void shadowsFallAwayFromTheSun() {
        float[] south = Sun.at(180, 45).shade(tower(), SIDE);
        assertTrue(dark(south, 32, 26) && dark(south, 32, 8), "hasta 30 bloques al norte");
        assertTrue(!dark(south, 32, 36) && !dark(south, 20, 26) && !dark(south, 44, 26));
        float[] low = Sun.at(90, 20).shade(tower(), SIDE);
        assertTrue(dark(low, 2, 32), "por la manana llega lejos hacia el oeste");
        assertTrue(!dark(low, 36, 32));
        float[] high = Sun.at(180, 70).shade(tower(), SIDE);
        assertTrue(dark(high, 32, 24) && !dark(high, 32, 14));
        for (double azimuth = 0; azimuth < 360; azimuth += 15) {
            float[] shade = Sun.at(azimuth, 45).shade(tower(), SIDE);
            int x = (int) Math.round(31.5 - Math.sin(Math.toRadians(azimuth)) * 15);
            int z = (int) Math.round(31.5 + Math.cos(Math.toRadians(azimuth)) * 15);
            assertTrue(dark(shade, x, z), "a " + azimuth + " grados");
            assertTrue(!dark(shade, 63 - x, 63 - z), "a " + azimuth + " grados, por delante");
        }
    }
}
