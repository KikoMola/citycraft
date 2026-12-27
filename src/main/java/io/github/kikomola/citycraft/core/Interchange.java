package io.github.kikomola.citycraft.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

/** Los enlaces de autopista ya hechos. Se colocan de una vez, pero son carreteras como las demas. */
public enum Interchange {
    /** Una calle que pasa por encima, con cuatro rampas. */
    DIAMOND(
            new Piece(RoadType.HIGHWAY, false, 0, -6, 0, 6),
            new Piece(RoadType.STREET, true, -8, 0, 8, 0),
            new Piece(RoadType.RAMP, false, 0, 4, 4, 0),
            new Piece(RoadType.RAMP, false, 4, 0, 0, -4),
            new Piece(RoadType.RAMP, false, 0, -4, -4, 0),
            new Piece(RoadType.RAMP, false, -4, 0, 0, 4)),
    /** Otra autopista que acaba en esta: pasa por encima para no cortar a nadie. */
    TRUMPET(
            new Piece(RoadType.HIGHWAY, false, 0, -9, 0, 9),
            new Piece(RoadType.HIGHWAY, true, -3, 0, 10, 0),
            new Piece(RoadType.RAMP, false, 0, 7, 7, 0),
            new Piece(RoadType.RAMP, false, 7, 0, 0, -7),
            new Piece(RoadType.RAMP, false, 0, -6, -4, -2, -4, -1, -3, 0),
            new Piece(RoadType.RAMP, false, -3, 0, -4, 1, -4, 2, 0, 6)),
    /** Dos autopistas que se cruzan. A la izquierda se va dando la vuelta por un lazo a la derecha. */
    CLOVER(clover());

    /**
     * Una de sus carreteras.
     *
     * @param corners las esquinas por las que pasa, en celdas desde el centro: x, z, x, z...
     */
    record Piece(RoadType type, boolean over, int... corners) {
        /** Las celdas por las que va, con el enlace girado unos cuartos de vuelta. */
        List<Integer> path(int x, int z, int turn) {
            List<Integer> path = new ArrayList<>();
            for (int i = 0; i + 3 < corners.length; i += 2) {
                int steps = Math.max(Math.abs(corners[i + 2] - corners[i]), Math.abs(corners[i + 3] - corners[i + 1]));
                for (int step = i == 0 ? 0 : 1; step <= steps; step++) {
                    int cx = corners[i] + (corners[i + 2] - corners[i]) * step / steps;
                    int cz = corners[i + 1] + (corners[i + 3] - corners[i + 1]) * step / steps;
                    path.add(switch (turn & 3) {
                        case 0 -> Road.node(x + cx, z + cz);
                        case 1 -> Road.node(x - cz, z + cx);
                        case 2 -> Road.node(x - cx, z - cz);
                        default -> Road.node(x + cz, z - cx);
                    });
                }
            }
            return path;
        }
    }

    private static final int LOOP = 11;

    private static Piece[] clover() {
        List<Piece> pieces = new ArrayList<>();
        pieces.add(new Piece(RoadType.HIGHWAY, false, 0, -LOOP - 2, 0, LOOP + 2));
        pieces.add(new Piece(RoadType.HIGHWAY, true, -LOOP - 2, 0, LOOP + 2, 0));
        // Los lazos salen de una autopista y suben a la otra, o bajan de ella. Los del noreste y el suroeste salen de la de abajo.
        for (int side = -1; side <= 1; side += 2) {
            pieces.add(new Piece(RoadType.RAMP, false, 0, -2 * side, 2 * side, -4 * side, 4 * side, -4 * side, 5 * side, -3 * side, 5 * side, -2 * side, 3 * side, 0));
            pieces.add(new Piece(RoadType.RAMP, false, 3 * side, 0, 5 * side, 2 * side, 5 * side, 3 * side, 4 * side, 4 * side, 2 * side, 4 * side, 0, 2 * side));
        }
        for (int side = -1; side <= 1; side += 2) {
            pieces.add(new Piece(RoadType.RAMP, false, LOOP * side, 0, 0, -LOOP * side));
            pieces.add(new Piece(RoadType.RAMP, false, 0, LOOP * side, LOOP * side, 0));
        }
        return pieces.toArray(Piece[]::new);
    }

    private final List<Piece> pieces;

    Interchange(Piece... pieces) {
        this.pieces = List.of(pieces);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** El giro mas parecido al que se pide con el que encaja en la autopista que ya pasa por ahi, si pasa alguna. */
    public static int fit(RoadNetwork network, int x, int z, int turn) {
        Road highway = network.at(Road.node(x, z)).stream().filter(road -> road.type().base == RoadType.HIGHWAY && !road.isDiagonal()).findFirst().orElse(null);
        // Sin girar, la autopista principal va de norte a sur.
        return highway == null || (highway.direction() == 2) == (turn % 2 == 0) ? turn : (turn + 1) % 4;
    }

    /**
     * Un enlace sin poner todavia.
     *
     * @param city   la ciudad con lo que se ha podido hacer
     * @param levels la altura de cada nodo de sus carreteras
     */
    public record Draft(Interchange kind, List<Road> roads, Map<Integer, Integer> levels, City city, long cost, @Nullable RoadDraft.Problem problem) {
    }

    public Draft at(Terrain terrain, City city, int x, int z, int turn) {
        City trial = city.with(city.step(), Long.MAX_VALUE / 4, city.population(), city.budget());
        List<Road> roads = new ArrayList<>();
        Map<Integer, Integer> levels = new HashMap<>();
        RoadDraft.Problem problem = null;
        long cost = 0;
        for (Piece piece : pieces) {
            RoadDraft draft = RoadDraft.along(terrain, trial, piece.type, piece.path(x, z, turn), piece.over, false);
            if (draft.problem() == null && draft.roads().isEmpty()) {
                continue; // esa autopista ya esta
            }
            problem = problem == null ? draft.problem() : problem;
            cost += draft.cost();
            roads.addAll(draft.roads());
            levels.putAll(draft.levels());
            if (draft.problem() == RoadDraft.Problem.OUTSIDE) {
                break;
            }
            trial = trial.with(trial.roads().with(draft.roads(), draft.levels()), trial.utilities());
        }
        return new Draft(this, roads, levels, trial.with(city.step(), city.money() - cost, city.population(), city.budget()), cost,
                problem != null ? problem : cost > city.money() ? RoadDraft.Problem.MONEY : null);
    }
}
