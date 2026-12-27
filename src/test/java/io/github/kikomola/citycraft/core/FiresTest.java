package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class FiresTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 20;
    private static final int Z = 30;
    private static final Building FACTORY = new Building(BuildingKind.FACTORY, X + 10, Z - 2, 70, 2, false);

    /** Una fila de fabricas pegadas. */
    private static City row(int peak) {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.STREET, X, Z, X + 40, Z, false));
        Utilities all = city.utilities().with(FACTORY);
        for (int i = 1; i < 8; i++) {
            all = all.with(new Building(BuildingKind.FACTORY, X + 10 + 3 * i, Z - 2, 70, 2, false));
        }
        return city.with(city.roads(), all).with(0, 0, 0, Budget.START.turn(0, peak));
    }

    private static Coverage coverage(City city) {
        Set<Integer> all = new HashSet<>();
        city.utilities().buildings().forEach(building -> all.add(building.key()));
        return Coverage.of(city.roads(), city.utilities(), new PowerStatus(Set.of(), Set.of(), all, 0, 0, 0, 0, Set.of(), Map.of()), new WaterStatus(all, 0, 0, 0, 0, 0, 0, 0, Map.of()), Set.of(), city.needs());
    }

    private static City after(City city, int days) {
        for (int i = 0; i < days; i++) {
            for (int step = 0; step < Calendar.STEPS_PER_TURN; step++) {
                city = city.next();
            }
            city = Fires.turn(city, coverage(city));
        }
        return city;
    }

    @Test
    void townsDoNotBurn() {
        City town = row(Service.FIRE.from - 1);
        assertSame(town, Fires.turn(town, coverage(town)));
        assertTrue(after(town, 3_000).fires().isEmpty());
    }

    @Test
    void withoutFirefightersTheBuildingIsLost() {
        City city = after(row(300).withFires(Map.of(FACTORY.key(), 0)), Fires.BURNT + 1);
        assertEquals(null, city.utilities().building(FACTORY.key()));
        assertFalse(city.fires().containsKey(FACTORY.key()));
    }

    @Test
    void withThemItIsOnlyAScare() {
        City city = row(300);
        city = city.with(city.roads(), city.utilities().with(new Building(BuildingKind.FIRE_STATION, X + 4, Z - 2, 70, 2, false)));
        City later = after(city.withFires(Map.of(FACTORY.key(), 0)), Fires.PUT_OUT);
        assertFalse(later.fires().containsKey(FACTORY.key()));
        assertEquals(city.utilities(), later.utilities());
    }

    /** Pocos: en un ano, y sin bomberos, no se pierde ni la cuarta parte de una hilera de fabricas. */
    @Test
    void firesAreRare() {
        int lost = 0;
        for (int start = 0; start < 10; start++) {
            City city = row(300).with(start * 1_000_000L, 0, 0, Budget.START.turn(0, 300));
            lost += 8 - after(city, 360).utilities().buildings().size();
        }
        assertTrue(lost > 0 && lost < 20, "se pierden " + lost + " de 80");
    }
}
