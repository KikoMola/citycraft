package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class TourismTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int X = 50;
    private static final int Z = 40;

    /** Una calle que sale del mapa, con una central al lado, y al otro lado lo que haya que ver. */
    private static City city(boolean train, BuildingKind... sights) {
        City city = new City(0, 10_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).with(0, 10_000_000, 1_000, Budget.START.turn(0, 5_000));
        city = city.build(PLAINS, new RoadOrder(RoadType.RAIL, X, Z, Grid.HOME - 1, Z, false));
        int station = Road.node(X + 5, Z);
        if (train) {
            city = city.addRailStation(PLAINS, station, new Rail.Station(Rail.Kind.TERMINAL, 1));
            assertEquals(1, city.rail().regionals(city.roads()).size());
        }
        int level = city.roads().level(station);
        List<Road> street = new ArrayList<>();
        Map<Integer, Integer> levels = new HashMap<>();
        for (int x = X; x < Grid.MAX + 20; x++) {
            street.add(Road.between(Road.node(x, Z + 4), Road.node(x + 1, Z + 4), RoadType.STREET));
            levels.put(Road.node(x, Z + 4), level);
            levels.put(Road.node(x + 1, Z + 4), level);
        }
        Utilities utilities = city.utilities();
        int x = X + 16;
        for (BuildingKind sight : sights) {
            utilities = utilities.with(new Building(sight, x, Z + 5, level));
            x += sight.width + 1;
        }
        return new City(0, 1_000_000, 0, city.roads().with(street, levels), utilities).with(city.transit()).with(0, 1_000_000, 0, Budget.START.turn(0, 5_000)).fare(Transit.Mode.TRAIN, 100);
    }

    @Test
    void peopleComeToSeeThings() {
        assertEquals(0, Traffic.of(city(true, BuildingKind.HOUSE)).visitors());
        Traffic road = Traffic.of(city(false, BuildingKind.CASTLE));
        assertEquals(Tourism.appeal(city(false, BuildingKind.CASTLE)) * Tourism.BY_ROAD / 100, road.visitors(), 1);
        assertTrue(road.trips() > 0, "vienen en coche");
        Traffic train = Traffic.of(city(true, BuildingKind.CASTLE));
        assertTrue(train.visitors() > road.visitors() * 2, train.visitors() + " " + road.visitors());
        assertTrue(train.trainRiders().getFirst() > 0);
        assertTrue(train.income() > 0, "pagan el billete");
        assertTrue(Traffic.of(city(true, BuildingKind.CASTLE, BuildingKind.COLOSSUS)).visitors() > 2 * train.visitors());
    }

    /** Con mucho que ver no se llena la autopista de coches: por ella solo vienen los que caben. */
    @Test
    void theHighwayIsNotFlooded() {
        BuildingKind[] wonders = {BuildingKind.OLYMPIC_STADIUM, BuildingKind.GREAT_WHEEL, BuildingKind.SOLAR_CROWN};
        Traffic road = Traffic.of(city(false, wonders));
        int most = RoadType.STREET.capacity(true) * Tourism.ROAD_MOST / 100;
        assertTrue(Tourism.appeal(city(false, wonders)) * Tourism.BY_ROAD / 100 > most);
        assertEquals(most, road.visitors(), 1);
        assertTrue(Traffic.of(city(true, wonders)).visitors() > road.visitors() * 2, "en tren vienen mas");
    }

    /** Lo que gastan llega a las cuentas, y se reparten segun lo que atrae cada cosa. */
    @Test
    void theySpendMoney() {
        City city = city(true, BuildingKind.CASTLE, BuildingKind.STATUE);
        City counted = city.with(Traffic.of(city));
        int visitors = counted.transit().visitors();
        assertTrue(visitors > 0);
        assertEquals((long) visitors * Tourism.SPENDING, Accounts.of(counted).visitors());
        assertEquals(Accounts.of(counted).balance() - Accounts.of(counted).tickets() - Accounts.of(counted).visitors(), Accounts.of(city).balance());
        Building castle = city.utilities().buildings().stream().filter(building -> building.kind() == BuildingKind.CASTLE).findFirst().orElseThrow();
        Building statue = city.utilities().buildings().stream().filter(building -> building.kind() == BuildingKind.STATUE).findFirst().orElseThrow();
        assertTrue(Tourism.visiting(city, castle, visitors) > 5 * Tourism.visiting(city, statue, visitors));
        assertTrue(Tourism.visiting(city, castle, visitors) + Tourism.visiting(city, statue, visitors) <= visitors);
    }

    /** Un tren lleno no trae a mas. */
    @Test
    void trainsFillUp() {
        BuildingKind[] many = new BuildingKind[6];
        java.util.Arrays.fill(many, BuildingKind.COLOSSUS);
        Traffic traffic = Traffic.of(city(true, many));
        assertEquals(Traffic.REGIONALS * Rail.ROOM, traffic.trainRiders().getFirst());
        assertTrue(traffic.visitors() < Tourism.appeal(city(true, many)));
    }
}
