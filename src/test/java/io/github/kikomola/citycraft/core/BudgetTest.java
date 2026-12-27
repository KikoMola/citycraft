package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class BudgetTest {
    private static final Terrain PLAINS = new Terrain(MapKind.PLAINS, 1);
    private static final int DAY = Calendar.STEPS_PER_DAY;

    /** Una ciudad que solo gasta: una central y su calle. */
    private static City spender(long money, int peak) {
        City city = new City(0, 1_000_000, 0, RoadNetwork.EMPTY, Utilities.EMPTY).build(PLAINS, new RoadOrder(RoadType.STREET, 30, 30, 40, 30, false))
                .place(PLAINS, BuildingKind.COAL, 32, 31);
        return city.with(0, money, 0, new Budget(9, 9, 9, 9, null, 0, 0, peak, false, false));
    }

    private static City later(City city, int days) {
        return new Simulation(PLAINS).advance(city, days * DAY);
    }

    @Test
    void aDayCostsWhatItSays() {
        City city = spender(50_000, 0);
        assertEquals(-(BuildingKind.COAL.upkeep + 10 * RoadType.STREET.cost / 40), Accounts.of(city).balance());
        assertEquals(50_000 + Accounts.of(city).balance(), later(city, 1).money());
    }

    @Test
    void turnsAddUpToTheDay() {
        for (int loss : new int[] {0, 1, 29, 31, 1000, 1007}) {
            Accounts accounts = new Accounts(0, 0, 0, 0, loss, 0, 0, 0, 0, 0, 0, 0, 0, 0);
            long sum = 0;
            for (int turn = 1; turn <= Calendar.TURNS_PER_DAY; turn++) {
                sum += accounts.now(turn);
            }
            assertEquals(-loss, sum);
        }
    }

    @Test
    void loansArePaidBack() {
        City poor = spender(20_000, 0);
        assertSame(poor, poor.borrow(Loan.LARGE), "a un pueblo no le dan el grande");
        City city = poor.borrow(Loan.SMALL);
        assertEquals(30_000, city.money());
        assertSame(city, city.borrow(Loan.SMALL));
        City done = later(city, Loan.SMALL.days);
        assertNull(done.budget().loan());
        assertEquals(later(poor, Loan.SMALL.days).money() + Loan.SMALL.amount - (long) Loan.SMALL.payment * Loan.SMALL.days, done.money());
        City early = city.repay();
        assertNull(early.budget().loan());
        assertEquals(20_000, early.money());
        assertTrue(Loan.SMALL.payment * Loan.SMALL.days > Loan.SMALL.amount);
        for (Loan loan : Loan.values()) {
            assertTrue(loan.payment * loan.days > loan.amount * 1.05, loan.id());
        }
    }

    @Test
    void onlyAGrownCityGoesBroke() {
        City town = later(spender(0, Budget.GROWN - 1), 48);
        assertFalse(town.budget().broke());
        assertEquals(-Budget.TOWN_DEBT, town.money());
        assertTrue(later(spender(0, Budget.GROWN), 10).budget().daysLeft() > 0);
        City city = later(spender(0, Budget.GROWN), 14);
        assertTrue(city.budget().broke());
        assertSame(city, later(city, 1), "una ciudad quebrada se queda parada");
    }

    @Test
    void redNumbersAreForgottenOnceOut() {
        City city = later(spender(0, Budget.GROWN), 6);
        assertTrue(city.budget().redTurns() > 0);
        assertEquals(0, later(city.with(city.step(), 50_000, 0, city.budget()), 1).budget().redTurns());
    }

    @Test
    void taxesChangeDemand() {
        City city = new City(0, 0, 0, RoadNetwork.EMPTY, Utilities.EMPTY);
        assertTrue(Demand.of(city.tax(Zone.Group.HOMES, 20)).homes() < Demand.of(city).homes());
        assertTrue(Demand.of(city.tax(Zone.Group.HOMES, 0)).homes() > Demand.of(city).homes());
        assertSame(city, city.tax(Zone.Group.HOMES, 21));
        assertSame(city, city.tax(Zone.Group.HOMES, -1));
        assertEquals(0, Demand.of(city.tax(Zone.Group.SHOPS, 0)).shops());
    }

    /** Una ciudad bien llevada gana dinero, y ahogada a impuestos pierde vecinos. */
    @Test
    void aWorkingCityMakesMoney() {
        City city = new Simulation(PLAINS).advance(ZoneTest.zoned(), 24 * DAY);
        assertTrue(Accounts.of(city).balance() > 0, Accounts.of(city).toString());
        City squeezed = new Simulation(PLAINS).advance(city.tax(Zone.Group.HOMES, 20), 6 * DAY);
        assertTrue(squeezed.population() < city.population() / 2);
    }

    /** En creativo no hay cuentas: todo abierto, la caja siempre llena y sin quiebra ni prestamos. */
    @Test
    void creativeCitiesNeverRunOut() {
        City city = City.found(PLAINS, true);
        assertEquals(Budget.ENDLESS, city.money());
        assertTrue(Arrays.stream(Milestone.values()).allMatch(city.budget()::reached));
        assertEquals(Milestone.HAMLET, city.budget().milestone());
        City grown = city.with(city.step(), -5_000, 900, city.budget().turn(-5_000, 900));
        assertEquals(Budget.ENDLESS, grown.money());
        assertEquals(Milestone.CITY, grown.budget().milestone());
        for (int i = 0; i < 50 * Calendar.TURNS_PER_DAY; i++) {
            grown = grown.with(grown.step(), -5_000, 900, grown.budget().turn(-5_000, 900));
        }
        assertFalse(grown.budget().broke() || grown.budget().isGrown());
        assertSame(grown, grown.borrow(Loan.values()[0]));
        assertTrue(new Simulation(PLAINS).advance(grown.with(grown.step(), 0, 900, grown.budget().tax(Zone.Group.HOMES, 3)), 200).budget().creative());
    }
}
