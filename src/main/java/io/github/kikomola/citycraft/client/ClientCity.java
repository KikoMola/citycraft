package io.github.kikomola.citycraft.client;

import java.util.Collection;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Accounts;
import io.github.kikomola.citycraft.core.Building;
import io.github.kikomola.citycraft.core.Calendar;
import io.github.kikomola.citycraft.core.City;
import io.github.kikomola.citycraft.core.Coverage;
import io.github.kikomola.citycraft.core.CitySetup;
import io.github.kikomola.citycraft.core.Demand;
import io.github.kikomola.citycraft.core.Feat;
import io.github.kikomola.citycraft.core.FirstStep;
import io.github.kikomola.citycraft.core.Freight;
import io.github.kikomola.citycraft.core.Hitch;
import io.github.kikomola.citycraft.core.Landscape;
import io.github.kikomola.citycraft.core.Land;
import io.github.kikomola.citycraft.core.Milestone;
import io.github.kikomola.citycraft.core.Metro;
import io.github.kikomola.citycraft.core.Rail;
import io.github.kikomola.citycraft.core.RoadNetwork;
import io.github.kikomola.citycraft.core.Service;
import io.github.kikomola.citycraft.core.Span;
import io.github.kikomola.citycraft.core.Speed;
import io.github.kikomola.citycraft.core.Stall;
import io.github.kikomola.citycraft.core.Terrain;
import io.github.kikomola.citycraft.core.Trade;
import io.github.kikomola.citycraft.core.Traffic;
import io.github.kikomola.citycraft.core.Utilities;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que sabe este cliente de la ciudad en la que esta. Solo pide cosas al servidor y dibuja lo que le cuenta. */
public final class ClientCity {
    /** Lo que se celebra cada objetivo, en milisegundos. */
    private static final long PARTY = 12_000;
    @Nullable
    private static ClientCity current;

    private final CitySetup setup;
    private final Terrain terrain;
    private final CityCamera camera;
    private final FarLand farLand;
    private final RoadMarks marks;
    private final UtilityScenery scenery;
    private final TrafficScenery people;
    private final BlockLand blocks;
    private final Sites sites;
    private final UtilityTool utilityTool;
    private final RoadTool roadTool;
    private final JunctionTool junctionTool;
    private final ZoneTool zoneTool;
    private final DistrictTool districtTool;
    private final BusTool busTool;
    private final TramTool tramTool;
    private final TransitTool transitTool;
    private final MetroTool metroTool;
    private final TrainTool trainTool;
    private final BoatTool boatTool;
    private final PlaneTool planeTool;
    private final LandTool landTool;
    private SunLight sun;
    private final Soundscape sounds;
    private City city;
    private Landscape landscape;
    private Demand demand;
    private Accounts accounts;
    private Trade trade;
    private List<Freight.Gate> gates = List.of();
    private Land land;
    /** Lo que ha contado el servidor y aun no se ha atendido, y lo que se esta calculando para lo primero. */
    private final Deque<CustomPacketPayload> inbox = new ArrayDeque<>();
    @Nullable
    private CompletableFuture<Outlook> outlook;
    private Speed speed;
    /** A que velocidad se vuelve al quitar la pausa. */
    private Speed pace = Speed.NORMAL;
    @Nullable
    private Tool tool;
    private boolean showHelp;
    private boolean showBudget;
    private boolean showSun;
    private boolean showGoals;
    private boolean showSound;
    /** Lo que se acaba de alcanzar, y hasta cuando se celebra. */
    @Nullable
    private Milestone reached;
    private long party;
    /** Los logros recien conseguidos, que se celebran de uno en uno, y hasta cuando el primero. */
    private final Deque<Feat> won = new ArrayDeque<>();
    private long wonParty;
    private boolean showFeats;
    /** Lo que toca hacer, de que ciudad salio y las carreteras con las que se fundo. */
    @Nullable
    private FirstStep step;
    @Nullable
    private City stepCity;
    @Nullable
    private RoadNetwork start;
    @Nullable
    private Hitch hitch;
    @Nullable
    private City hitchCity;
    @Nullable
    private Stall stall;
    @Nullable
    private Utilities stallFor;
    private long stallTurn = -1;
    /** La vista que se ensena, o {@code null}, y la que se ensenara al volver a abrirlas. */
    @Nullable
    private View view;
    private View lastView = View.TRAFFIC;
    @Nullable
    private HeatLayer heat;

    private ClientCity(Payloads.Welcome welcome) {
        setup = welcome.setup();
        terrain = new Terrain(setup.map(), setup.seed());
        city = welcome.city();
        speed = welcome.speed();
        Outlook ready = Outlook.of(terrain, city);
        landscape = ready.landscape;
        land = ready.land;
        camera = new CityCamera(landscape);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            camera.restore(player.getEyePosition(), player.getYRot(), player.getXRot());
        }
        farLand = new FarLand(this);
        marks = new RoadMarks(this);
        scenery = new UtilityScenery(this);
        people = new TrafficScenery(this);
        sites = new Sites(this);
        blocks = new BlockLand(this);
        utilityTool = new UtilityTool(this);
        roadTool = new RoadTool(this);
        junctionTool = new JunctionTool(this);
        zoneTool = new ZoneTool(this);
        districtTool = new DistrictTool(this);
        busTool = new BusTool(this);
        tramTool = new TramTool(this);
        transitTool = new TransitTool(this);
        metroTool = new MetroTool(this);
        trainTool = new TrainTool(this);
        boatTool = new BoatTool(this);
        planeTool = new PlaneTool(this);
        landTool = new LandTool(this);
        sun = new SunLight(this);
        sounds = new Soundscape(this);
        count(null);
    }

    @Nullable
    public static ClientCity current() {
        return current;
    }

    static void receive(CustomPacketPayload message) {
        if (message instanceof Payloads.Welcome welcome) {
            clear();
            current = new ClientCity(welcome);
        } else if (current != null) {
            current.inbox.add(message);
            current.read();
        }
    }

    /** Lo que mas tarda en salir de una ciudad: se calcula aparte, para que el juego no se pare cada vez que crece algo. */
    private record Outlook(City city, Landscape landscape, Land land) {
        static Outlook of(Terrain terrain, City city) {
            Landscape landscape = new Landscape(terrain, city);
            return new Outlook(city, landscape, Land.of(city, landscape.coverage()));
        }
    }

    /**
     * Atiende lo que ha contado el servidor, en su orden. Lo que cambia la ciudad de verdad espera a que este calculado como
     * queda, y lo que venga detras, tambien. Se llama en cada fotograma.
     */
    void read() {
        while (!inbox.isEmpty()) {
            if (outlook == null) {
                City then = after(inbox.peek());
                if (then.roads() == city.roads() && then.utilities() == city.utilities() && landscape.fits(then) && land.fits(then, landscape.coverage())) {
                    apply(inbox.poll(), then, null);
                    continue;
                }
                outlook = CompletableFuture.supplyAsync(() -> Outlook.of(terrain, then));
            }
            if (!outlook.isDone()) {
                return;
            }
            Outlook ready = outlook.join();
            outlook = null;
            apply(inbox.poll(), ready.city, ready);
        }
    }

    /** Como queda la ciudad con lo que cuenta un mensaje. */
    private City after(CustomPacketPayload message) {
        return switch (message) {
            case Payloads.Pulse pulse -> city.with(pulse.step(), pulse.money(), pulse.population(), pulse.budget()).withJam(pulse.jam());
            case Payloads.RoadChange change -> city.with(city.roads().apply(change.patch()), city.utilities());
            case Payloads.UtilityChange change -> city.with(city.roads(), city.utilities().apply(change.patch()));
            case Payloads.SlowChange change -> city.withFill(change.fill()).withStudies(change.studies()).withFires(change.fires());
            case Payloads.IndustryChange change -> city.with(change.industry());
            case Payloads.TransitChange change -> city.with(change.transit());
            case Payloads.StationChange change -> city.withStations(change.stations());
            case Payloads.LineChange change -> city.withLines(change.lines());
            case Payloads.DistrictChange change -> city.with(city.districts().apply(change.patch(), change.all()));
            case Payloads.ZoneChange change -> city.with(city.zones().apply(change.patch()));
            default -> city;
        };
    }

    /** @param ready lo que habia que calcular, o {@code null} si vale lo de antes */
    private void apply(CustomPacketPayload message, City then, @Nullable Outlook ready) {
        if (message instanceof Payloads.Pulse pulse) {
            Milestone before = city.budget().milestone();
            Set<Feat> feats = city.budget().feats().done();
            city = then;
            look(ready);
            speed = pulse.speed();
            celebrate(before, pulse.budget().milestone());
            pulse.budget().feats().done().stream().filter(feat -> !feats.contains(feat)).sorted().forEach(current::celebrate);
        } else if (message instanceof Payloads.RoadChange change) {
            change(then, ready);
            sound(!change.patch().removed().isEmpty());
        } else if (message instanceof Payloads.UtilityChange change) {
            Utilities before = city.utilities();
            Utilities now = then.utilities();
            change(then, ready);
            if (!change.ordered()) {
                sounds.built(now.buildings().stream().filter(building -> building.kind().zone != null && before.building(building.key()) == null).toList());
            }
            if (change.ordered()) {
                sound(now.buildings().size() < before.buildings().size() || now.spans().size() < before.spans().size()
                        || now.pipes().size() < before.pipes().size());
            }
        } else if (message instanceof Payloads.SlowChange change) {
            city = then;
            look(ready);
        } else if (message instanceof Payloads.IndustryChange change) {
            city = then;
            count(ready);
        } else if (message instanceof Payloads.TransitChange change) {
            boolean dearer = !change.transit().fares().equals(city.transit().fares()) || !change.transit().metro().equals(city.metro()) || !change.transit().rail().equals(city.rail()) || !change.transit().boats().equals(city.boats());
            Metro before = city.metro();
            Rail trains = city.rail();
            city = then;
            count(ready);
            if (dearer) {
                people.hurry();
            }
            Rail running = change.transit().rail();
            if (running.lines().size() != trains.lines().size()) {
                sound(running.lines().size() < trains.lines().size());
            }
            Metro now = change.transit().metro();
            if (!now.equals(before)) {
                sound(now.tracks().size() < before.tracks().size() || now.stations().size() < before.stations().size() || now.lines().size() < before.lines().size());
            }
        } else if (message instanceof Payloads.StationChange change) {
            boolean less = change.stations().size() < city.stations().size();
            city = then;
            count(ready);
            people.hurry();
            sound(less);
        } else if (message instanceof Payloads.LineChange change) {
            boolean less = change.lines().size() < city.lines().size();
            city = then;
            count(ready);
            people.hurry();
            sound(less);
        } else if (message instanceof Payloads.DistrictChange change) {
            city = then;
            count(ready);
            scenery.refreshDistricts(change.patch().stream().map(packed -> packed >>> 4).toList());
            if (!change.patch().isEmpty()) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WOOL_PLACE, 0.9F, 0.7F));
            }
        } else if (message instanceof Payloads.ZoneChange change) {
            city = then;
            scenery.refreshZones(change.patch().stream().map(packed -> packed >>> 3).toList());
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GRASS_PLACE, 0.9F, 0.7F));
        }
    }

    static void clear() {
        if (current != null) {
            current.farLand.close();
            current.blocks.close();
            current.marks.close();
            current.scenery.close();
            current.people.close();
            current.closeHeat();
            current.sun.close();
            current = null;
        }
    }

    /** Cambia lo construido y pone al dia todo lo que se dibuja alrededor. */
    private void change(City then, @Nullable Outlook ready) {
        Landscape before = landscape;
        city = then;
        count(ready);
        if (ready == null) {
            return; // no ha cambiado nada
        }
        RoadNetwork roads = city.roads();
        Utilities utilities = city.utilities();
        if (!before.network().parcels().equals(roads.parcels())) {
            sun.close(); // lo que alumbra crece con el terreno
            sun = new SunLight(this);
        }
        Set<Long> regions = new HashSet<>();
        before.network().changed(roads).forEach(road -> regions.addAll(Landscape.regions(road)));
        if (regions.isEmpty() && before.utilities() == utilities) {
            // Solo se ha decidido algo en un cruce: cambia lo pintado en el suelo.
            before.network().crossedAnew(roads).forEach(node -> roads.at(node).forEach(road -> regions.addAll(Landscape.regions(road))));
            marks.rebuild(regions);
            return;
        }
        different(before.utilities().buildings(), utilities.buildings()).forEach(building -> regions.addAll(Landscape.regions(building)));
        for (Span span : different(before.utilities().spans(), utilities.spans())) {
            regions.addAll(Landscape.regions(span.from()));
            regions.addAll(Landscape.regions(span.to()));
        }
        // Las farolas que se encienden o se apagan.
        for (int cell : different(before.power().served(), landscape.power().served())) {
            roads.at(cell).forEach(road -> regions.addAll(Landscape.regions(road)));
        }
        // Las fuentes que se llenan o se secan.
        for (int place : different(before.water().served(), landscape.water().served())) {
            Building building = utilities.building(place);
            if (building != null) {
                regions.addAll(Landscape.regions(building));
            }
        }
        sites.change(before.utilities(), utilities);
        blocks.rebuild(regions);
        sun.rebuild(regions);
        farLand.rebuild(regions);
        marks.rebuild(regions);
        scenery.rebuild(regions);
    }

    /** Pone al dia las cifras y, si con ellas cambia lo que se ve o a quien se atiende, tambien eso. */
    private void look(@Nullable Outlook ready) {
        Landscape before = landscape;
        count(ready);
        for (int key : city.fill().keySet()) {
            Building building = city.utilities().building(key);
            if (building != null && before.stage(building) != landscape.stage(building)) {
                blocks.rebuild(Landscape.regions(building));
                sun.rebuild(Landscape.regions(building));
                farLand.rebuild(Landscape.regions(building));
            }
        }
    }

    /** Lo que se deduce de la ciudad y no viaja. */
    private void count(@Nullable Outlook ready) {
        if (ready != null) {
            landscape = ready.landscape;
            land = ready.land;
            camera.setLandscape(landscape);
        }
        Coverage coverage = landscape.coverage();
        demand = Demand.of(city, coverage);
        accounts = Accounts.of(city, land);
        trade = Trade.of(city, coverage);
        gates = Freight.gates(city);
        people.refresh();
    }

    private void celebrate(Feat feat) {
        won.add(feat);
        if (won.size() == 1) {
            wonParty = Util.getMillis() + PARTY;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2F, 0.8F));
    }

    /** El logro que se celebra, o {@code null}. Los puestos van delante. */
    @Nullable
    public Feat won() {
        if (won.isEmpty() || reached() != null) {
            wonParty = Math.max(wonParty, Util.getMillis() + PARTY);
            return null;
        }
        if (Util.getMillis() > wonParty) {
            stopParty();
        }
        return won.peek();
    }

    private void celebrate(Milestone before, Milestone now) {
        if (now.compareTo(before) > 0) {
            reached = now;
            party = Util.getMillis() + PARTY;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 0.8F));
        }
    }

    /** Lo que toca hacer en una ciudad recien fundada, o {@code null} si no hace falta decirlo. */
    @Nullable
    public FirstStep firstStep() {
        if (!SunOptions.GUIDE.get()) {
            return null;
        }
        if (stepCity != city) {
            stepCity = city;
            start = start == null && city.budget().milestone() == Milestone.HAMLET ? City.found(terrain).roads() : start;
            step = start == null ? null : FirstStep.of(city, landscape, start);
        }
        return step;
    }

    /** Lo que impide que llegue el primer vecino, si hace falta decirlo, o {@code null}. */
    @Nullable
    public Hitch hitch() {
        if (hitchCity != city) {
            hitchCity = city;
            hitch = Hitch.of(city, landscape);
        }
        // Los primeros pasos ya dicen lo que falta por poner, pero no lo que esta puesto y no funciona.
        boolean told = firstStep() != null && !showHelp && view == null && hitch != Hitch.STOPPED && hitch != Hitch.APART && hitch != Hitch.NO_WATER;
        return told ? null : hitch;
    }

    /** Lo que piden y no puede crecer aunque haya zona, o {@code null}. Se mira una vez por turno, que cuesta. */
    @Nullable
    public Stall stall() {
        long now = city.step() / Calendar.STEPS_PER_TURN;
        if (stallTurn != now || stallFor != city.utilities()) {
            stallTurn = now;
            stallFor = city.utilities();
            stall = city.population() == 0 ? null : Stall.of(city, landscape, demand);
        }
        return firstStep() != null && !showHelp && view == null ? null : stall;
    }

    /** Lo que se esta celebrando, o {@code null}. */
    @Nullable
    public Milestone reached() {
        return Util.getMillis() < party ? reached : null;
    }

    public void stopParty() {
        if (reached() == null) {
            won.poll();
            wonParty = Util.getMillis() + PARTY;
        }
        party = 0;
    }

    private void sound(boolean demolished) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                demolished ? SoundEvents.DEEPSLATE_TILES_BREAK : SoundEvents.DEEPSLATE_TILES_PLACE, 0.8F, 0.6F));
    }

    /** Lo que esta en una de las dos colecciones y no en la otra. */
    private static <T> Set<T> different(Collection<T> before, Collection<T> now) {
        Set<T> all = new HashSet<>(before);
        Set<T> common = new HashSet<>(now);
        common.retainAll(all);
        all.addAll(now);
        all.removeAll(common);
        return all;
    }

    public CitySetup setup() {
        return setup;
    }

    public Terrain terrain() {
        return terrain;
    }

    public CityCamera camera() {
        return camera;
    }

    /** El terreno con todo lo construido. */
    public Landscape landscape() {
        return landscape;
    }

    FarLand farLand() {
        return farLand;
    }

    RoadMarks marks() {
        return marks;
    }

    TrafficScenery people() {
        return people;
    }

    /** De que color se pinta una calle segun lo llena que va. */
    public static int trafficColor(double full) {
        return TrafficScenery.color(full, 1) & 0xFFFFFF;
    }

    public Traffic traffic() {
        return people == null ? Traffic.NONE : people.traffic(); // al empezar se pintan las vias antes de que haya nadie
    }

    UtilityScenery scenery() {
        return scenery;
    }

    public UtilityTool utilityTool() {
        return utilityTool;
    }

    BlockLand blocks() {
        return blocks;
    }

    /** Lo que se esta levantando. */
    public Sites sites() {
        return sites;
    }

    /** El sol y las luces. */
    public SunLight sun() {
        return sun;
    }

    public TramTool tramTool() {
        return tramTool;
    }

    public LandTool landTool() {
        return landTool;
    }

    public PlaneTool planeTool() {
        return planeTool;
    }

    public BoatTool boatTool() {
        return boatTool;
    }

    public TrainTool trainTool() {
        return trainTool;
    }

    public MetroTool metroTool() {
        return metroTool;
    }

    public TransitTool transitTool() {
        return transitTool;
    }

    public BusTool busTool() {
        return busTool;
    }

    public DistrictTool districtTool() {
        return districtTool;
    }

    public ZoneTool zoneTool() {
        return zoneTool;
    }

    public Accounts accounts() {
        return accounts;
    }

    /** Lo que se mueve de cada mercancia. */
    /** Las terminales de mercancias abiertas. */
    public List<Freight.Gate> gates() {
        return gates;
    }

    public Trade trade() {
        return trade;
    }

    /** Lo que pide la ciudad de cada zona. */
    public Demand demand() {
        return demand;
    }

    public JunctionTool junctionTool() {
        return junctionTool;
    }

    public RoadTool roadTool() {
        return roadTool;
    }

    public City city() {
        return city;
    }

    public Speed speed() {
        return speed;
    }

    public void setSpeed(Speed wanted) {
        if (wanted != Speed.PAUSED) {
            pace = wanted;
        }
        PacketDistributor.sendToServer(new Payloads.SetSpeed(wanted));
    }

    public void togglePause() {
        setSpeed(speed == Speed.PAUSED ? pace : Speed.PAUSED);
    }

    @Nullable
    public Tool tool() {
        return tool;
    }

    /** Coge una herramienta, o la suelta si ya se tenia. */
    public void toggleTool(Tool wanted) {
        roadTool.cancel();
        utilityTool.cancel();
        zoneTool.cancel();
        districtTool.cancel();
        busTool.drop();
        tool = tool == wanted ? null : wanted;
        camera.overview(tool == Tool.LAND);
        showHelp &= tool == null; // se pisaria con el panel de la herramienta
    }

    public void dropTool() {
        roadTool.cancel();
        utilityTool.cancel();
        zoneTool.cancel();
        districtTool.cancel();
        busTool.drop();
        tool = null;
        camera.overview(false);
    }

    public boolean showHelp() {
        return showHelp;
    }

    public void toggleHelp() {
        showHelp = !showHelp;
        showBudget = false;
        showSun = false;
        showGoals = false;
        showSound = false;
    }

    @Nullable
    public View view() {
        return view;
    }

    public void setView(View wanted) {
        view = lastView = wanted;
    }

    /** Abre las vistas por la ultima que se miro, o las cierra. */
    public void toggleViews() {
        view = view == null ? lastView : null;
    }

    /** Si hay que ensenar lo que tiene el terreno, aunque no se haya pedido: al decidir a que se dedica un barrio. */
    public boolean showsDeposits() {
        return districtTool.isSpecialising();
    }

    /** Si se ve lo que hay bajo tierra: con su vista, o al trazar un tunel. */
    boolean showsUnderground() {
        return view == View.UNDERGROUND && tool() != Tool.SERVICES || tool() == Tool.ROADS && roadTool.digs() || metroTool.isOpen();
    }

    /** La capa de una vista de celdas. @param only si solo se quiere uno de sus servicios */
    HeatLayer heat(View wanted, @Nullable Service only) {
        List<Service> services = only == null ? wanted.services : List.of(only);
        if (heat == null || heat.view() != wanted || !heat.services().equals(services)) {
            closeHeat();
            heat = new HeatLayer(this, wanted, services);
        }
        return heat;
    }

    private void closeHeat() {
        if (heat != null) {
            heat.close();
            heat = null;
        }
    }

    public Land land() {
        return land;
    }

    /** De que color se pinta un dato, de 0 a 1 de lo que ensena la leyenda. */
    public static int viewColor(View view, double part) {
        return 0xFF000000 | (view == View.TRAFFIC ? trafficColor(1.2 * part) : HeatLayer.color(view, Math.max(2, 100 * part)));
    }

    public boolean showBudget() {
        return showBudget;
    }

    public void toggleBudget() {
        showBudget = !showBudget;
        showHelp = false;
        showSun = false;
        showGoals = false;
        showSound = false;
    }

    /** Cierra el panel que haya abierto a la derecha. */
    public void closeSide() {
        showBudget = false;
        showSun = false;
        showGoals = false;
        showSound = false;
    }

    /** Si estan abiertos los objetivos. */
    public boolean showGoals() {
        return showGoals;
    }

    /** Si los objetivos estan abiertos por los logros, y no por los puestos. */
    public boolean showFeats() {
        return showFeats;
    }

    public void setShowFeats(boolean wanted) {
        showFeats = wanted;
    }

    public void toggleGoals() {
        showGoals = !showGoals;
        showSound = false;
        showBudget = false;
        showSun = false;
        showHelp = false;
    }

    Soundscape sounds() {
        return sounds;
    }

    public boolean showSound() {
        return showSound;
    }

    public void toggleSound() {
        showSound = !showSound;
        showGoals = false;
        showBudget = false;
        showSun = false;
        showHelp = false;
    }

    /** Si esta abierto el menu del sol. */
    public boolean showSun() {
        return showSun;
    }

    public void toggleSun() {
        showSun = !showSun;
        showBudget = false;
        showHelp = false;
        showGoals = false;
        showSound = false;
    }
}
