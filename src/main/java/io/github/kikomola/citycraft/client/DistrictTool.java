package io.github.kikomola.citycraft.client;

import java.util.List;

import javax.annotation.Nullable;

import io.github.kikomola.citycraft.core.Branch;
import io.github.kikomola.citycraft.core.District;
import io.github.kikomola.citycraft.core.Districts;
import io.github.kikomola.citycraft.core.Grid;
import io.github.kikomola.citycraft.core.Road;
import io.github.kikomola.citycraft.network.Payloads;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Los barrios: se pintan arrastrando, como las zonas. */
public final class DistrictTool {
    private static final int NOWHERE = -1;
    private static final int[] COLORS = {0xE8604C, 0x4C8DF5, 0xF2C230, 0x3FBF55, 0xB072E0, 0xF08A3C, 0x3CC9C0, 0xF07AB0, 0x9AA5B1, 0xB4D645, 0x8A5A3C, 0x2F5FA8};

    private final ClientCity city;
    /** Las pestanas que comparte con las zonas. */
    public enum Page {
        ZONES, RULES, BRANCHES
    }

    private Page page = Page.ZONES;
    /** El elegido, o {@link Districts#NONE} para quitar. */
    private int chosen;
    private int hover = NOWHERE;
    private int anchor = NOWHERE;

    DistrictTool(ClientCity city) {
        this.city = city;
    }

    /** El color de un barrio, sin transparencia. */
    public static int color(int id) {
        return id == Districts.NONE ? 0xFFFFFF : COLORS[id];
    }

    /** El nombre que tiene, o el que le toca por su numero. */
    public static Component name(int id, District district) {
        return district.name().isEmpty() ? Component.translatable("citycraft.district.name", id + 1) : Component.literal(district.name());
    }

    public boolean isOpen() {
        return page != Page.ZONES && city.tool() == Tool.ZONES;
    }

    /** Si se esta eligiendo a que se dedica su industria. */
    public boolean isSpecialising() {
        return isOpen() && page == Page.BRANCHES;
    }

    public Page page() {
        return page;
    }

    public void setPage(Page wanted) {
        cancel();
        page = wanted;
    }

    /** @param branch {@code null} para que haga de todo */
    public void specialise(@Nullable Branch branch) {
        if (district() != null && district().branch() != branch) {
            PacketDistributor.sendToServer(new Payloads.SetDistrict(chosen, district().specialised(branch)));
        }
    }

    public int chosen() {
        return chosen;
    }

    public void choose(int id) {
        cancel();
        chosen = id;
    }

    /** El barrio elegido, o {@code null} si aun no se ha pintado. */
    @Nullable
    public District district() {
        return city.city().districts().all().get(chosen);
    }

    public void toggle(District.Rule rule) {
        if (district() != null) {
            PacketDistributor.sendToServer(new Payloads.SetDistrict(chosen, district().toggle(rule)));
        }
    }

    public void rename(int id, String name) {
        District old = city.city().districts().all().get(id);
        if (old != null && !old.name().equals(name.strip())) {
            PacketDistributor.sendToServer(new Payloads.SetDistrict(id, old.named(name.strip())));
        }
    }

    public void remove() {
        PacketDistributor.sendToServer(new Payloads.RemoveDistrict(chosen));
    }

    public void hover(@Nullable Vec3 point) {
        hover = point == null ? NOWHERE : Road.node(Grid.cell(point.x), Grid.cell(point.z));
    }

    /** Las celdas del rectangulo, o la que hay bajo el raton. */
    List<Integer> marked() {
        return hover == NOWHERE ? List.of() : Districts.inside(anchor == NOWHERE ? hover : anchor, hover);
    }

    public void press() {
        anchor = hover;
    }

    public void release() {
        if (anchor != NOWHERE && hover != NOWHERE) {
            PacketDistributor.sendToServer(new Payloads.PaintDistrict(chosen, anchor, hover));
        }
        cancel();
    }

    /** Deja lo que este a medias. @return si lo habia */
    public boolean cancel() {
        boolean drawing = anchor != NOWHERE;
        anchor = NOWHERE;
        return drawing;
    }
}
