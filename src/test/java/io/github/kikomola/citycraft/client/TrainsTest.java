package io.github.kikomola.citycraft.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.github.kikomola.citycraft.core.Budget;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadOrder;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Utilities;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Los trenes que se ven, sin dibujarlos. */
class TrainsTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int Z = 40;

    private static City track(City city, int x, int z, int toX, int toZ) {
        return city.build(PLAINS, new RoadOrder(RoadType.RAIL, x, z, toX, toZ, false, false, false));
    }

    /** Una via de lado a lado del mapa con un ramal, y dos lineas que la comparten con los trenes de fuera. */
    private static City busy() {
        City city = new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, 0, new Budget(9, 9, 9, 9, null, 0, 0, 2_000, false, false));
        city = track(track(track(city, 0, Z, Grid.HOME - 1, Z), 50, Z, 58, Z + 8), 58, Z + 8, 74, Z + 8);
        int[] stops = new int[4];
        for (int i = 0; i < 4; i++) {
            // En el primer sitio llano que haya desde ahi.
            for (int x = new int[] {10, 30, 80, 64}[i]; city.rail().stations().size() == i; x++) {
                stops[i] = Road.node(x, i == 3 ? Z + 8 : Z);
                city = city.addRailStation(PLAINS, stops[i], new Rail.Station(i == 1 ? Rail.Kind.TERMINAL : Rail.Kind.HALT, i == 3 ? 1 : -1));
            }
        }
        city = city.addRailLine(new Metro.Line(List.of(stops[0], stops[1], stops[2]), "", -1, 4));
        city = city.addRailLine(new Metro.Line(List.of(stops[0], stops[1], stops[3]), "", -1, 2));
        for (int x = 58; city.rail().stations().size() == 4; x++) {
            city = city.addRailStation(PLAINS, Road.node(x, Z), new Rail.Station(Rail.Kind.CARGO, -1));
        }
        assertEquals(1, city.rail().freights(city.roads()).size());
        assertEquals(2, city.rail().lines().size());
        assertEquals(2, city.rail().regionals(city.roads()).size());
        return city;
    }

    @Test
    void trainsNeitherStopForeverNorRunThroughEachOther() {
        Trains trains = new Trains();
        trains.deploy(busy());
        int count = trains.cars().size();
        assertTrue(count >= 6, "" + count);
        Vec3[] seen = trains.cars().stream().map(List::getFirst).toArray(Vec3[]::new);
        double[] still = new double[count];
        double longest = 0;
        int touching = 0;
        double step = 0.05;
        for (int i = 0; i < 20 * 60 * 20; i++) {
            trains.move(step);
            List<List<Vec3>> cars = trains.cars();
            for (int train = 0; train < count; train++) {
                Vec3 now = cars.get(train).getFirst();
                still[train] = now.distanceTo(seen[train]) < 0.01 ? still[train] + step : 0;
                seen[train] = now;
                longest = Math.max(longest, still[train]);
                for (int other = train + 1; other < count; other++) {
                    int against = other;
                    touching += cars.get(train).stream().anyMatch(car -> cars.get(against).stream().anyMatch(there -> there.distanceTo(car) < 2.5)) ? 1 : 0;
                }
            }
        }
        assertTrue(longest < 90, "uno ha estado parado " + longest);
        assertTrue(touching * step < 6, "se han pisado " + touching * step + " segundos de 1.200");
    }
}
