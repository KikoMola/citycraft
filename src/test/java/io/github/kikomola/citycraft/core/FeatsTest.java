package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import io.github.kikomola.citycraft.game.GameCodecs;

class FeatsTest {
    private static final int LEVEL = 64;

    private static City city(int population, Building... buildings) {
        Utilities utilities = Utilities.EMPTY;
        for (Building building : buildings) {
            utilities = utilities.with(building);
        }
        return new City(0, 0, population, RoadNetwork.EMPTY, utilities);
    }

    private static City pass(City before, City city, int turns) {
        City now = city;
        for (int i = 0; i < turns; i++) {
            now = now.with(now.step(), 0, now.population(), now.budget().with(Feats.turn(before, now, Coverage.NONE, Land.of(now), null, 5)));
        }
        return now;
    }

    @Test
    void visitorsAddUp() {
        City city = city(0).with(Transit.FREE.with(0, 1_000));
        City later = pass(city, city, 10 * Calendar.TURNS_PER_DAY);
        assertEquals(10_000, later.budget().feats().count(Feat.VISITORS));
        assertFalse(later.budget().feats().has(Feat.VISITORS));
        City last = pass(city, city, 51 * Calendar.TURNS_PER_DAY);
        assertTrue(last.budget().feats().has(Feat.VISITORS));
        assertEquals(1, last.budget().feats().part(Feat.VISITORS));
        assertTrue(last.budget().feats().progress().isEmpty());
        // Una vez conseguido, ya no se pierde, aunque no venga nadie mas.
        assertTrue(pass(city, last.with(Transit.FREE), 30).budget().feats().has(Feat.VISITORS));
    }

    /** Los dias seguidos empiezan de cero al fallar, y no cuentan en un pueblo. */
    @Test
    void streaksStartOver() {
        City clean = city(Feats.FROM);
        assertEquals(0, pass(clean, city(Feats.FROM - 1), 100).budget().feats().count(Feat.CLEAN));
        City half = pass(clean, clean, 30 * Calendar.TURNS_PER_DAY);
        assertEquals(30, half.budget().feats().count(Feat.CLEAN));
        City dirty = pass(half, half.with(half.roads(), Utilities.EMPTY.with(new Building(BuildingKind.COAL, 5, 5, LEVEL))), 1);
        assertEquals(0, dirty.budget().feats().count(Feat.CLEAN));
        assertTrue(pass(half, half, 30 * Calendar.TURNS_PER_DAY).budget().feats().has(Feat.CLEAN));
    }

    @Test
    void onlyFiresPutOutCount() {
        Building saved = new Building(BuildingKind.HOUSE, 5, 5, LEVEL);
        Building lost = new Building(BuildingKind.HOUSE, 15, 5, LEVEL);
        City before = city(0, saved, lost).withFires(Map.of(saved.key(), 3, lost.key(), 13));
        assertEquals(1, pass(before, city(0, saved), 1).budget().feats().count(Feat.FIRES));
        assertEquals(0, pass(before, before, 1).budget().feats().count(Feat.FIRES));
    }

    /** Sin el estadio, falta siempre uno. */
    @Test
    void sportsNeedTheStadium() {
        Building[] courts = new Building[Feat.SPORTS.goal];
        for (int i = 0; i < courts.length; i++) {
            courts[i] = new Building(BuildingKind.BASKETBALL, 4 * i, 5, LEVEL);
        }
        City city = pass(city(0), city(0, courts), 1);
        assertEquals(Feat.SPORTS.goal - 1, city.budget().feats().count(Feat.SPORTS));
        courts[0] = new Building(BuildingKind.STADIUM, 0, 20, LEVEL);
        assertTrue(pass(city(0), city(0, courts), 1).budget().feats().has(Feat.SPORTS));
    }

    @Test
    void theyAreSaved() {
        Map<Feat, Integer> progress = new HashMap<>(Map.of(Feat.BURIALS, 12_345, Feat.SPORTS, 3));
        City city = city(0).with(0, 0, 0, Budget.START.with(new Feats(progress, Set.of(Feat.RIDERS, Feat.CLEAN))));
        City read = GameCodecs.CITY.parse(JsonOps.INSTANCE, GameCodecs.CITY.encodeStart(JsonOps.INSTANCE, city).getOrThrow()).getOrThrow();
        assertEquals(city.budget(), read.budget());
        assertEquals(Feat.RIDERS.goal, read.budget().feats().count(Feat.RIDERS));
        assertEquals(List.of(), Feats.NONE.done().stream().toList());
    }

    /** Lo que cambia es siempre poco: si nada avanza, son los mismos. */
    @Test
    void nothingChangesInAnEmptyPlace() {
        City city = city(0);
        assertSame(city.budget().feats(), Feats.turn(city, city, Coverage.NONE, Land.of(city), null, 5));
    }
}
