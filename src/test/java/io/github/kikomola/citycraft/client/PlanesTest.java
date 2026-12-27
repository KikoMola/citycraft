package io.github.kikomola.citycraft.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.github.kikomola.citycraft.core.Budget;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.RoadOrder;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Utilities;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Los aviones que se ven, sin dibujarlos. */
class PlanesTest {
    /** Un aeropuerto en el primer sitio que haya, con su calle delante. */
    private static City city(Terrain terrain, BuildingKind kind, int facing) {
        City empty = new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, 0, new Budget(9, 9, 9, 9, null, 0, 0, 5_000, false, false));
        int width = facing % 2 == 0 ? kind.width : kind.depth;
        int depth = facing % 2 == 0 ? kind.depth : kind.width;
        for (int x = 2; x + width < Grid.HOME - 2; x += 2) {
            for (int z = 2; z + depth < Grid.HOME - 2; z += 2) {
                RoadOrder order = switch (facing) {
                    case 0 -> new RoadOrder(RoadType.STREET, x, z - 1, x + 6, z - 1, false, false, false);
                    case 1 -> new RoadOrder(RoadType.STREET, x + width, z, x + width, z + 6, false, false, false);
                    case 2 -> new RoadOrder(RoadType.STREET, x, z + depth, x + 6, z + depth, false, false, false);
                    default -> new RoadOrder(RoadType.STREET, x - 1, z, x - 1, z + 6, false, false, false);
                };
                City street = empty.build(terrain, order);
                City built = street.place(terrain, kind, x, z, facing);
                if (street != empty && built != street) {
                    return built;
                }
            }
        }
        throw new AssertionError("no cabe");
    }

    @Test
    void planesLandAndTakeOffWithoutTouching() {
        Terrain terrain = new Terrain(MapKind.PLAINS, 1);
        for (BuildingKind kind : List.of(BuildingKind.AIRFIELD, BuildingKind.AIRPORT)) {
            for (int facing = 0; facing < 4; facing++) {
                City city = city(terrain, kind, facing);
                // Con un poco de todo alrededor, y cosas altas.
                for (BuildingKind other : BuildingKind.values()) {
                    for (int x = 1; x < Grid.HOME && other.zone == null && !other.isTransport(); x += 7) {
                        city = city.place(terrain, other, x, (x * 5 + other.ordinal() * 3) % 90, 0);
                    }
                }
                double floor = city.utilities().buildings().stream().filter(building -> building.kind() == kind).findFirst().orElseThrow().level() + 1;
                Planes planes = new Planes();
                planes.deploy(city, terrain, key -> false);
                double highest = 0;
                int trips = 0;
                int seen = planes.places().size();
                Vec3[] before = {};
                double step = 0.05;
                for (int i = 0; i < 12 * 60 * 20; i++) {
                    planes.move(step);
                    List<Vec3> now = planes.places();
                    for (int one = 0; one < now.size(); one++) {
                        highest = Math.max(highest, now.get(one).y);
                        assertTrue(now.get(one).y >= floor - 1e-6, "bajo tierra " + now.get(one));
                        if (now.size() == before.length) {
                            assertTrue(now.get(one).distanceTo(before[one]) < 60 * step, kind + " da un salto " + before[one] + " " + now.get(one));
                        }
                        for (int other = one + 1; other < now.size(); other++) {
                            assertTrue(now.get(one).distanceTo(now.get(other)) > 15, kind + " se tocan " + now.get(one) + " " + now.get(other));
                        }
                    }
                    trips += now.size() != seen ? 1 : 0;
                    seen = now.size();
                    before = now.toArray(Vec3[]::new);
                }
                assertTrue(highest > floor + 80, "" + highest);
                assertTrue(trips >= 8, kind + " idas y venidas " + trips);
            }
        }
    }
}
