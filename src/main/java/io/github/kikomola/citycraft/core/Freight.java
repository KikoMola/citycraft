package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Por donde entran y salen las mercancias de la ciudad sin pasar por la autopista. No se guarda: sale de lo construido. */
public final class Freight {
    /** Lo que lleva un camion, en centesimas de unidad: un empleo hace una y gasta otra al dia, y cien mueven cuarenta camiones. */
    public static final int LOAD = 500;

    /** Como llega lo de fuera, de lo mas barato a lo mas caro. */
    public enum Way {
        SHIP(108), TRAIN(115), ROAD(125);

        /** Lo que cuesta lo que se importa por aqui, en tanto por ciento de su precio. */
        public final int price;

        Way(int price) {
            this.price = price;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * Un sitio abierto: tiene calle y esta unido con el exterior por la via o por el agua.
     *
     * @param trucks los camiones que descarga al dia, como mucho
     */
    public record Gate(Way way, Building building, int trucks) {
    }

    private Freight() {
    }

    /** Los que funcionan, siempre en el mismo orden. */
    public static List<Gate> gates(City city) {
        List<Gate> gates = new ArrayList<>();
        for (Rail.Regional train : city.rail().freights(city.roads())) {
            Building building = city.rail().buildingOf(city, train.station());
            if (building != null && hasStreet(city, building)) {
                gates.add(new Gate(Way.TRAIN, building, Rail.CARGO));
            }
        }
        city.boats().ports().forEach((port, passage) -> {
            Building building = city.utilities().building(port);
            if (building != null && building.kind() == BuildingKind.CARGO_PORT && hasStreet(city, building)) {
                gates.add(new Gate(Way.SHIP, building, city.boats().takesShips(city.roads(), port) ? Boats.SHIP : Boats.BARGE));
            }
        });
        gates.sort(Comparator.comparing(Gate::way).thenComparingInt(gate -> gate.building().key()));
        return gates;
    }

    /** Si llegan los camiones a un edificio. */
    public static boolean hasStreet(City city, Building building) {
        return !Coverage.streets(city.roads(), building).isEmpty();
    }
}
