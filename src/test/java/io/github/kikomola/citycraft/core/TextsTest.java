package io.github.kikomola.citycraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/** Todo lo que se ve esta escrito, y en los dos idiomas. */
class TextsTest {
    private static final Map<String, String> SPANISH = texts("es_es");
    private static final Map<String, String> ENGLISH = texts("en_us");

    /** Los archivos llevan un texto por linea, asi que basta con leerlas. */
    private static Map<String, String> texts(String language) {
        try (InputStream file = TextsTest.class.getResourceAsStream("/assets/citycraft/lang/" + language + ".json")) {
            Map<String, String> all = new HashMap<>();
            Matcher line = Pattern.compile("(?m)^ *\"([^\"]+)\": \"(.*)\",?$").matcher(new String(file.readAllBytes(), StandardCharsets.UTF_8));
            while (line.find()) {
                all.put(line.group(1), line.group(2));
            }
            return all;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void bothLanguagesSayTheSame() {
        assertEquals(new TreeSet<>(SPANISH.keySet()), new TreeSet<>(ENGLISH.keySet()));
        for (String key : SPANISH.keySet()) {
            assertEquals(blanks(SPANISH.get(key)), blanks(ENGLISH.get(key)), key);
        }
    }

    /** Los huecos de un texto, en cualquier orden. */
    private static List<String> blanks(String text) {
        return Pattern.compile("%(\\d\\$)?s").matcher(text).results().map(result -> result.group()).sorted().toList();
    }

    @Test
    void everyValueHasItsText() {
        List<String> keys = new ArrayList<>();
        for (MapKind kind : MapKind.values()) {
            keys.addAll(List.of("map." + kind.id(), "map." + kind.id() + ".desc"));
        }
        for (Feat feat : Feat.values()) {
            keys.addAll(List.of("feat." + feat.id(), "feat." + feat.id() + ".goal"));
        }
        for (Speed speed : Speed.values()) {
            keys.add("speed." + speed.id());
        }
        for (RoadType type : RoadType.values()) {
            keys.addAll(List.of("road." + type.id(), "road." + type.id() + ".desc"));
        }
        for (RoadDraft.Problem problem : RoadDraft.Problem.values()) {
            keys.add("problem." + problem.id());
        }
        for (BuildingDraft.Problem problem : BuildingDraft.Problem.values()) {
            keys.add("problem." + problem.id());
        }
        for (LineDraft.Problem problem : LineDraft.Problem.values()) {
            keys.add("problem." + problem.id());
        }
        for (PipeDraft.Problem problem : PipeDraft.Problem.values()) {
            keys.add("problem." + problem.id());
        }
        for (BuildingKind kind : BuildingKind.values()) {
            keys.add("build." + kind.id());
            if (kind.zone == null) {
                keys.add("build." + kind.id() + ".desc");
            }
        }
        for (Hitch hitch : Hitch.values()) {
            keys.add("hitch." + hitch.id());
        }
        for (Good good : Good.values()) {
            keys.add("good." + good.id());
        }
        for (Branch branch : Branch.values()) {
            keys.add("branch." + branch.id());
        }
        for (Resource resource : Resource.values()) {
            keys.add("resource." + resource.id());
        }
        for (RoadType.Extra extra : RoadType.Extra.values()) {
            keys.add("road.extra." + extra.id());
        }
        for (Service service : Service.values()) {
            keys.addAll(List.of("services." + service.group.id(), "services." + service.id() + ".missing", "services." + service.id() + ".all",
                    "building.no_" + service.id()));
            if (service.patience > 0) {
                keys.add("warning." + service.id());
            }
        }
        for (Zone zone : Zone.values()) {
            keys.addAll(List.of("zone." + zone.id(), "zone." + zone.id() + ".desc", "demand." + zone.group.name().toLowerCase(Locale.ROOT)));
        }
        for (District.Rule rule : District.Rule.values()) {
            keys.addAll(List.of("district." + rule.id(), "district." + rule.id() + ".desc"));
        }
        for (FirstStep step : FirstStep.values()) {
            keys.addAll(List.of("guide." + step.id(), "guide." + step.id() + ".desc"));
        }
        for (BuildingKind kind : BuildingKind.values()) {
            if (kind.store() > 0) {
                keys.add("warning." + kind.service.id() + ".filling");
            }
        }
        for (Milestone milestone : Milestone.values()) {
            keys.addAll(List.of("milestone." + milestone.id(), "milestone." + milestone.id() + ".reached"));
        }
        for (int month = 1; month <= Calendar.MONTHS_PER_YEAR; month++) {
            keys.add("month." + month);
        }
        assertEquals(List.of(), keys.stream().filter(key -> !SPANISH.containsKey("citycraft." + key)).toList());
    }
}
