package io.github.kikomola.citycraft.game;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.BuildingKind;
import io.github.kikomola.citycraft.core.BusLine;
import io.github.kikomola.citycraft.core.Calendar;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.Crossing;
import io.github.kikomola.citycraft.core.District;
import io.github.kikomola.citycraft.core.Good;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Interchange;
import io.github.kikomola.citycraft.core.Loan;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.RoadOrder;
import io.github.kikomola.citycraft.core.RoadType;
import io.github.kikomola.citycraft.core.RoadUpgrade;
import io.github.kikomola.citycraft.core.Simulation;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Transit;
import io.github.kikomola.citycraft.core.Utilities;
import io.github.kikomola.citycraft.core.Zone;
import io.github.kikomola.citycraft.network.Payloads;
import io.github.kikomola.citycraft.world.CityChunkGenerator;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** La ciudad en marcha en el servidor. Se guarda junto al mundo. */
public final class CityGame extends SavedData {
    private static final String FILE = "citycraft_city";

    private final CitySetup setup;
    private final Terrain terrain;
    private final Simulation simulation;
    private City city;
    /** Al volver a una ciudad se empieza siempre en pausa. */
    private Speed speed = Speed.PAUSED;
    /** Si se acaba de fundar. */
    private boolean fresh;

    private CityGame(CitySetup setup, Terrain terrain, City city) {
        this.setup = setup;
        this.terrain = terrain;
        this.simulation = new Simulation(terrain);
        this.city = city;
    }

    /** La ciudad de este servidor, o {@code null} si su mundo no es de este mod. */
    @Nullable
    public static CityGame get(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (!(level.getChunkSource().getGenerator() instanceof CityChunkGenerator generator)) {
            return null;
        }
        CitySetup setup = generator.setup();
        Terrain terrain = generator.terrain();
        return level.getDataStorage().computeIfAbsent(new Factory<>(() -> found(setup, terrain), (tag, registries) -> load(setup, terrain, tag)), FILE);
    }

    private static CityGame found(CitySetup setup, Terrain terrain) {
        CityGame game = new CityGame(setup, terrain, City.found(terrain, setup.creative()));
        game.fresh = true;
        game.setDirty();
        return game;
    }

    private static CityGame load(CitySetup setup, Terrain terrain, CompoundTag tag) {
        City city = GameCodecs.CITY.parse(NbtOps.INSTANCE, tag.get("city")).getOrThrow();
        if (!tag.getCompound("city").contains("network")) {
            // Las ciudades de antes de las carreteras no tenian autopista.
            city = city.with(City.found(terrain).roads(), Utilities.EMPTY);
        }
        return new CityGame(setup, terrain, city);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("city", GameCodecs.CITY.encodeStart(NbtOps.INSTANCE, city).getOrThrow());
        return tag;
    }

    boolean isFresh() {
        return fresh;
    }

    public CitySetup setup() {
        return setup;
    }

    public City city() {
        return city;
    }

    public Speed speed() {
        return speed;
    }

    /** @return si ha cambiado */
    boolean setSpeed(Speed wanted) {
        if (city.budget().broke()) {
            return false;
        }
        boolean changed = speed != wanted;
        speed = wanted;
        return changed;
    }

    /** @return si se ha podido construir */
    boolean build(RoadOrder order) {
        return change(city.build(terrain, order));
    }

    boolean interchange(Interchange kind, int x, int z, int turn) {
        return Grid.contains(x, z) && change(city.interchange(terrain, kind, x, z, turn));
    }

    boolean cross(List<Integer> crossing) {
        City next = city;
        for (Map.Entry<Integer, Crossing> entry : Crossing.unpack(crossing).entrySet()) {
            next = next.cross(entry.getKey(), entry.getValue());
        }
        return change(next);
    }

    boolean upgrade(RoadUpgrade.Order order) {
        return change(city.upgrade(terrain, order));
    }

    boolean roundabout(RoadType type, int x, int z) {
        return change(city.roundabout(terrain, type, x, z));
    }

    /** @return si se ha podido comprar la casilla */
    boolean buy(int parcel) {
        return change(city.buy(terrain, parcel));
    }

    /** @return si se ha podido demoler */
    boolean demolish(int road) {
        return change(city.demolish(road));
    }

    boolean place(BuildingKind kind, int x, int z, int facing) {
        return change(city.place(terrain, kind, x, z, facing));
    }

    boolean wire(int from, int to) {
        return change(city.wire(terrain, from, to));
    }

    boolean pipe(int from, int to) {
        return change(city.pipe(from, to));
    }

    /** @param zone {@code null} para quitarla */
    boolean paint(@Nullable Zone zone, int from, int to) {
        return change(city.paint(terrain, zone, from, to));
    }

    boolean paintDistrict(int id, int from, int to) {
        return change(city.paintDistrict(id, from, to));
    }

    boolean setDistrict(int id, District district) {
        return change(city.setDistrict(id, district));
    }

    boolean removeDistrict(int id) {
        return change(city.removeDistrict(id));
    }

    boolean tax(Zone.Group group, int percent) {
        return Zone.Group.TAXED.contains(group) && change(city.tax(group, percent));
    }

    /** @param loan {@code null} para acabar de pagar el que haya */
    boolean bank(@Nullable Loan loan) {
        return change(loan == null ? city.repay() : city.borrow(loan));
    }

    boolean fare(Transit.Mode mode, int fare) {
        return change(city.fare(mode, fare));
    }

    boolean changeLine(Transit.Mode mode, int index, String name, int color, int vehicles) {
        return change(switch (mode) {
            case BUS -> city.changeLine(index, name.strip(), color, vehicles);
            case METRO -> city.changeMetroLine(index, name.strip(), color, vehicles);
            case TRAIN -> city.changeRailLine(index, name.strip(), color, vehicles);
            case FERRY -> city.changeFerryLine(index, name.strip(), color, vehicles);
            case TRAM -> city;
        });
    }

    private City addRailStation(Rail.Kind kind, List<Integer> cells) {
        return cells.size() < 2 ? city : city.addRailStation(terrain, cells.get(0), new Rail.Station(kind, cells.get(1) > 0 ? 1 : -1));
    }

    boolean transitWork(int what, List<Integer> cells) {
        if (cells.isEmpty()) {
            return false;
        }
        return change(switch (what) {
            case Payloads.TransitWork.TUNNEL -> cells.size() < 2 ? city : city.digMetro(cells.get(0), cells.get(1));
            case Payloads.TransitWork.STATION -> city.addMetroStation(cells.getFirst());
            case Payloads.TransitWork.REMOVE -> city.removeMetro(cells.getFirst());
            case Payloads.TransitWork.LINE -> city.addMetroLine(new Metro.Line(cells));
            case Payloads.TransitWork.REMOVE_LINE -> city.removeMetroLine(cells.getFirst());
            case Payloads.TransitWork.RAIL_HALT -> addRailStation(Rail.Kind.HALT, cells);
            case Payloads.TransitWork.RAIL_TERMINAL -> addRailStation(Rail.Kind.TERMINAL, cells);
            case Payloads.TransitWork.RAIL_CARGO -> addRailStation(Rail.Kind.CARGO, cells);
            case Payloads.TransitWork.RAIL_LINE -> city.addRailLine(new Metro.Line(cells));
            case Payloads.TransitWork.FERRY_LINE -> city.addFerryLine(terrain, new Metro.Line(cells));
            case Payloads.TransitWork.REMOVE_FERRY_LINE -> city.removeFerryLine(cells.getFirst());
            case Payloads.TransitWork.REMOVE_RAIL_LINE -> city.removeRailLine(cells.getFirst());
            default -> city;
        });
    }

    boolean addLine(BusLine line) {
        return change(city.addLine(line));
    }

    boolean removeLine(int index) {
        return change(city.removeLine(index));
    }

    /** @param end si es un final de linea */
    boolean addStation(int node, boolean end) {
        return change(city.addStation(node, end));
    }

    boolean removeStation(int node) {
        return change(city.removeStation(node));
    }

    boolean plan(Good good, int amount) {
        return change(city.plan(good, amount));
    }

    boolean clear(int cell) {
        return change(city.clear(cell));
    }

    private boolean change(City next) {
        boolean changed = next != city && !city.budget().broke();
        if (changed) {
            city = next;
            setDirty();
        }
        return changed;
    }

    /** Avanza lo que toca en un tick. @return si hay algo nuevo que contar a quien mira */
    boolean tick() {
        if (speed == Speed.PAUSED) {
            return false;
        }
        City before = city;
        city = simulation.advance(city, speed.stepsPerTick);
        simulation.prepare(city);
        setDirty();
        if (city.budget().broke()) {
            speed = Speed.PAUSED;
        }
        return Calendar.turns(before.step()) != Calendar.turns(city.step()) || before.money() != city.money()
                || before.population() != city.population();
    }
}
