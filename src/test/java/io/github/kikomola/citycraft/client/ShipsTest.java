package io.github.kikomola.citycraft.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import io.github.kikomola.citycraft.core.Boats;
import io.github.kikomola.citycraft.core.Budget;
import io.github.kikomola.citycraft.core.BuildingDraft;
import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.MapKind;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Utilities;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Los barcos que se ven, sin dibujarlos. */
class ShipsTest {
    /** Coloca en un mapa unos cuantos de una clase, separados y en la misma agua. */
    private static City place(Terrain terrain, City empty, BuildingKind kind, int count, List<Integer> keys) {
        for (int from = 6; from < Grid.HOME; from += 5) {
            City city = empty;
            List<Vec3> found = new ArrayList<>();
            keys.clear();
            for (int x = from; x < Grid.HOME && found.size() < count; x += 5) {
                for (int z = 6; z < Grid.HOME && found.size() < count; z += 5) {
                    BuildingDraft draft = BuildingDraft.ashore(terrain, city, kind, Grid.center(x), Grid.center(z));
                    Vec3 at = new Vec3(draft.building().centerX(), 0, draft.building().centerZ());
                    if (draft.problem() != null || found.stream().anyMatch(other -> other.distanceTo(at) < 130)) {
                        continue;
                    }
                    City next = city.place(terrain, kind, draft.building().x(), draft.building().z(), draft.building().facing());
                    if (kind == BuildingKind.CARGO_PORT || keys.isEmpty() || Boats.plot(terrain, next.utilities(), List.of(keys.getFirst(), draft.building().key())) != null) {
                        found.add(at);
                        keys.add(draft.building().key());
                        city = next;
                    }
                }
            }
            if (found.size() == count) {
                return city;
            }
        }
        throw new AssertionError("no hay sitio");
    }

    @Test
    void shipsStayAfloatAndKeepMoving() {
        for (MapKind kind : MapKind.values()) {
            Terrain terrain = new Terrain(kind, 1);
            City city = new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, 0, new Budget(9, 9, 9, 9, null, 0, 0, 2_000, false, false));
            List<Integer> piers = new ArrayList<>();
            city = place(terrain, city, BuildingKind.FERRY_PIER, 3, piers);
            city = city.addFerryLine(terrain, new Metro.Line(piers, "", -1, 3));
            city = place(terrain, city, BuildingKind.CARGO_PORT, 2, new ArrayList<>());
            assertEquals(1, city.boats().lines().size());
            assertEquals(5, city.boats().ports().size());
            Ships ships = new Ships();
            ships.deploy(city, terrain);
            int count = ships.places().size();
            assertTrue(count >= 5, kind + " " + count);
            Vec3[] seen = ships.places().toArray(Vec3[]::new);
            double[] still = new double[count];
            double longest = 0;
            int touching = 0;
            int aground = 0;
            double step = 0.05;
            for (int i = 0; i < 15 * 60 * 20; i++) {
                ships.move(step);
                List<Vec3> now = ships.places();
                for (int ship = 0; ship < count; ship++) {
                    still[ship] = now.get(ship).distanceTo(seen[ship]) < 0.005 ? still[ship] + step : 0;
                    longest = Math.max(longest, still[ship]);
                    aground += terrain.isWater((int) Math.floor(now.get(ship).x), (int) Math.floor(now.get(ship).z)) ? 0 : 1;
                    for (int other = ship + 1; other < count; other++) {
                        touching += now.get(ship).distanceTo(now.get(other)) < 4 ? 1 : 0;
                    }
                }
                seen = now.toArray(Vec3[]::new);
            }
            assertTrue(longest < 100, kind + " uno ha estado parado " + longest);
            assertEquals(0, aground, kind + " en tierra");
            assertTrue(touching * step < 20, kind + " se han pisado " + touching * step + " segundos de 900");
            assertTrue(Boats.SHIP > Boats.BARGE);
        }
    }
}
