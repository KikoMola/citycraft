package io.github.kikomola.citycraft.client;

import java.util.Locale;

/** Que parte del transporte se tiene abierta. */
public final class TransitTool {
    /** Las pestanas, en su orden. */
    public enum Page {
        BUS, TRAM, METRO, TRAIN, FERRY, PLANE, LINES;

        public String key() {
            return "citycraft.transit." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final ClientCity city;
    private Page page = Page.BUS;

    TransitTool(ClientCity city) {
        this.city = city;
    }

    public Page page() {
        return page;
    }

    /** Si se esta con el transporte y en una de sus pestanas. */
    public boolean isOpen(Page wanted) {
        return page == wanted && city.tool() == Tool.TRANSPORT;
    }

    public void setPage(Page wanted) {
        page = wanted;
        city.busTool().drop();
        city.metroTool().drop();
        city.trainTool().drop();
        city.boatTool().drop();
    }
}
