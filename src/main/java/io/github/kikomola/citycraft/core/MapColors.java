package io.github.kikomola.citycraft.core;

/** El color de cada punto del terreno visto desde arriba, para la vista previa y para lo que queda lejos. */
public final class MapColors {
    /** @param depth agua a partir de la que ya no se ve el fondo, en bloques */
    private record Palette(int grass, int highGrass, int woods, int sand, int rock, int shallow, int deep, double depth) {
    }

    /** Vivos, para leer bien un mapa pequeno. */
    private static final Palette MAP = new Palette(0x6F9A45, 0x7F9256, 0x3F6B2C, 0xDBD0A0, 0x7D7D7D, 0x5FA6C4, 0x2F62A0, 9);
    /** Los que dan los propios bloques, medidos en el juego. */
    private static final Palette BLOCKS = new Palette(0x4F6730, 0x4F6730, 0x3A5A26, 0xCDC193, 0x757575, 0x57859A, 0x255573, 13);

    private MapColors() {
    }

    /** El color de los bloques, para lo que se ve tan lejos que no se dibujan. */
    public static int blocks(Terrain terrain, int x, int z) {
        return of(BLOCKS, terrain, x, z);
    }

    /** Lo mismo, con lo que se haya construido. */
    public static int blocks(Landscape landscape, int x, int z) {
        Landscape.Column column = landscape.column(x, z);
        Landscape.Paving paving = column.over() == null ? column.paving() : column.over().paving();
        if (paving == Landscape.Paving.ASPHALT) {
            return 0x484849;
        }
        if (paving == Landscape.Paving.TRAM) {
            return 0x848786;
        }
        if (paving == Landscape.Paving.BUS) {
            return 0x45070A;
        }
        if (paving == Landscape.Paving.PARKING) {
            return 0x7D7D7D;
        }
        if (paving == Landscape.Paving.SIDEWALK) {
            return 0x9E9E9E;
        }
        if (paving == Landscape.Paving.BIKE) {
            return 0xB0593F;
        }
        if (paving == Landscape.Paving.DIRT) {
            return 0x947A41;
        }
        if (paving == Landscape.Paving.RAIL) {
            return 0x6E6A66;
        }
        if (paving == Landscape.Paving.PLAZA) {
            return 0x9A6C57;
        }
        if (paving == Landscape.Paving.WALL) {
            return 0x5E7F86;
        }
        if (paving == Landscape.Paving.LOT) {
            return 0x807D7A;
        }
        return paving != null || column.ground() != landscape.terrain().groundY(x, z) ? BLOCKS.grass : blocks(landscape.terrain(), x, z);
    }

    private static int of(Palette palette, Terrain terrain, int x, int z) {
        int y = terrain.groundY(x, z);
        return switch (terrain.surface(x, z)) {
            case SEABED -> blend(Noise.smooth(0, palette.depth, Terrain.WATER_Y - y), palette.shallow, palette.deep);
            case SAND -> palette.sand;
            case ROCK -> palette.rock;
            case GRASS -> blend(terrain.forest(x, z) * 0.8, blend(Noise.smooth(68, 92, y), palette.grass, palette.highGrass), palette.woods);
        };
    }

    /** Para un mapa, con el relieve sombreado, con la luz desde arriba a la izquierda. @param reach con que separacion se mide */
    public static int shaded(Terrain terrain, int x, int z, int reach) {
        int color = of(MAP, terrain, x, z);
        if (terrain.isWater(x, z)) {
            return color;
        }
        double slope = terrain.groundY(x + reach, z) + terrain.groundY(x, z + reach)
                - terrain.groundY(x - reach, z) - terrain.groundY(x, z - reach);
        return scale(color, Math.clamp(1 - slope / (4.0 * reach) * 0.9, 0.55, 1.25));
    }

    public static int blend(double t, int from, int to) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= (int) Math.round(Noise.lerp(t, from >> shift & 0xFF, to >> shift & 0xFF)) << shift;
        }
        return result;
    }

    public static int scale(int color, double factor) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= Math.min(255, (int) Math.round((color >> shift & 0xFF) * factor)) << shift;
        }
        return result;
    }
}
