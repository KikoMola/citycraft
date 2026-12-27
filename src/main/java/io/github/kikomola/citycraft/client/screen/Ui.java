package io.github.kikomola.citycraft.client.screen;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import io.github.kikomola.citycraft.client.MapTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Paleta y piezas de dibujo comunes a todas las pantallas. */
final class Ui {
    static final int PANEL = 0xEB18212D;
    static final int RAISED = 0xFF263445;
    static final int HOVER = 0xFF34485F;
    static final int LINE = 0xFF40546B;
    static final int ACCENT = 0xFF49B3E8;
    static final int TEXT = 0xFFF1F5F9;
    static final int MUTED = 0xFF9DAEC2;
    static final int MONEY = 0xFF7BE08B;
    static final int BAD = 0xFFF4826F;
    static final int DARK = 0xFF0E151E;

    private Ui() {
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    /** Un rectangulo con las esquinas matadas. */
    static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int line) {
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.fill(x + 1, y, x + w - 1, y + 1, line);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, line);
        g.fill(x, y + 1, x + 1, y + h - 1, line);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, line);
    }

    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        box(g, x, y, w, h, PANEL, LINE);
    }

    static void heading(GuiGraphics g, Component text, int x, int y) {
        g.drawString(font(), text, x, y, ACCENT, false);
    }

    /** El texto, recortado con puntos suspensivos si no cabe. */
    static Component fit(Component text, int w) {
        if (font().width(text) <= w) {
            return text;
        }
        return Component.literal(font().plainSubstrByWidth(text.getString(), w - font().width("…")) + "…");
    }

    /** Parrafo ajustado al ancho. @return la Y siguiente */
    static int paragraph(GuiGraphics g, Component text, int x, int y, int w, int color) {
        List<FormattedCharSequence> lines = font().split(text, w);
        for (FormattedCharSequence line : lines) {
            g.drawString(font(), line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    static void scaled(GuiGraphics g, Component text, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font(), text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** El mapa ampliado y oscurecido, de fondo. */
    static void backdrop(GuiGraphics g, MapTexture map, int width, int height) {
        int size = Math.max(width, height);
        map.draw(g, (width - size) / 2, (height - size) / 2, size);
        g.fillGradient(0, 0, width, height, 0xB80E151E, 0xE00E151E);
    }

    static final int ICON = 9;

    /** Un dibujo hecho a mano, un caracter por pixel. */
    static void icon(GuiGraphics g, String[] rows, int x, int y, int color) {
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                if (rows[row].charAt(col) == '#') {
                    g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
                }
            }
        }
    }

    static final String[] PEOPLE = {" ##      ", "####  ## ", "#### ####", " ##  ####", "      ## ", "######   ", "#########", "#########"};
    static final String[] MENU = {"#########", "#########", "         ", "         ", "#########", "#########", "         ", "#########", "#########"};
    static final String[] HELP = {" ####### ", "##     ##", "##     ##", "     ### ", "    ##   ", "    ##   ", "         ", "    ##   ", "    ##   "};
    static final String[] DICE = {"#########", "#       #", "# ##    #", "# ##    #", "#       #", "#    ## #", "#    ## #", "#       #", "#########"};
    static final String[] BOLT = {"     ####", "    #### ", "    ###  ", "   ####  ", "   ###   ", "  ####   ", "  #######", " ####### ", " ####### ", "    ###  ", "   ###   ", "   ##    ", "  ##     ", "  #      "};
    static final String[] STRAIGHT = {"        #", "       # ", "      #  ", "     #   ", "    #    ", "   #     ", "  #      ", " #       ", "#        "};
    static final String[] CORNER = {"#########", "#        ", "#        ", "#        ", "#        ", "#        ", "#        ", "#        ", "#        "};
    static final String[] TOWER = {
            "    ####    ", "  ########  ", " ########## ", " ########## ", " ########## ", " ########## ", "  ########  ", "   #    #   ",
            "   # ## #   ", "   #    #   ", "  #  ##  #  ", "  #      #  ", "  #      #  "};
    static final String[] PUMP = {
            "     ##     ", "    ####    ", "   ######   ", "  ########  ", "  ########  ", "  ########  ", "   ######   ", "            ",
            "     ##     ", "    ####    ", "   ######   ", "     ##     "};
    static final String[] DRAIN = {
            "     ##     ", "     ##     ", "   ######   ", "    ####    ", "     ##     ", "            ", "############", "#          #",
            "#  ##  ##  #", "# #  ##  # #", "#          #", "############"};
    static final String[] FOUNTAIN = {
            "   ##  ##     ", "  #  ##  #    ", " #   ##   #   ", " #   ##   #   ", "     ##       ", "     ##       ", "     ##       ", "############  ",
            " ##########   ", "  ########    ", "     ##       ", "   ######     "};
    static final String[] PIPE = {"##        ##", "############", "############", "############", "############", "##        ##", "##        ##"};
    static final String[] TURBINE = {
            "      #       ", "      #       ", "      ##      ", "      ##      ", "      ##      ", "     ####     ", "    #####     ",
            "  ###  ####   ", "###    # #### ", "#      #    ##", "       #      ", "       #      ", "       #      ", "      ###     "};
    static final String[] PYLON = {
            "     ##     ", "############", "#    ##    #", "     ##     ", "  ########  ", "  #  ##  #  ", "     ##     ", "     ##     ",
            "     ##     ", "    ####    ", "    #  #    ", "   ##  ##   ", "   #    #   ", "  ##    ##  "};
    static final String[] HOUSE = {
            "     ##     ", "    ####    ", "   ######   ", "  ########  ", " ########## ", "############", "  ########  ", "  ##  ####  ",
            "  ##  ####  ", "  ##  ####  "};
    static final String[] FLATS = {
            "##########", "# ## ## ##", "##########", "# ## ## ##", "##########", "# ## ## ##", "##########", "# ## ## ##", "##########", "# ## ## ##",
            "##########", "####  ####", "####  ####"};
    static final String[] SHOP = {
            "############", "## ## ## ## ", " ## ## ## ##", "############", "#          #", "#  ####    #", "#  ####  ###", "#  ####  # #", "#        # #",
            "############"};
    static final String[] OFFICES = {
            "    #     ", "    #     ", " ######## ", " # ## # # ", " ######## ", " # ## # # ", " ######## ", " # ## # # ", " ######## ", " # ## # # ",
            "##########", "##      ##", "##########"};
    static final String[] FACTORY = {
            "          ## ", "          ## ", "#   #   # ## ", "##  ##  ####", "### ### ####", "############", "############", "# ## ## ## #", "############",
            "############"};
    static final String[] GLASS = {"###########", " #       # ", "  #######  ", "   #####   ", "    ###    ", "     #     ", "     #     ", "     #     ", "     #     ", "   #####   "};
    static final String[] WHEEL = {
            "    ####    ", "  ## ## ##  ", " #   ##   # ", " ##  ##  ## ", "#  ## # #  #", "#####  #####", "#####  #####", "#  # ## #  #", " ## #  # ## ", " # ##  ## # ",
            "  ########  ", "   #    #   ", "  ##    ##  "};
    static final String[] PAINTING = {"     #     ", "    # #    ", "   #   #   ", "###########", "#         #", "# ##    # #", "# ##   ## #", "#   # ### #", "#  ###### #", "#         #", "###########"};
    static final String[] TEMPLE = {"     ##     ", "   ######   ", " ########## ", "############", "            ", " ## ## ## ##", " ## ## ## ##", " ## ## ## ##", " ## ## ## ##", "            ", "############", "############"};
    static final String[] BRIEFCASE = {"    ####    ", "    #  #    ", "############", "############", "############", "#####  #####", "            ", "#####  #####", "############", "############"};
    static final String[] BIN = {"    ###    ", "###########", "###########", "           ", " ######### ", " # # # # # ", " # # # # # ", " # # # # # ", " # # # # # ", " ######### ", "  #######  "};
    static final String[] BADGE = {"##  ###  ##", "###########", "###########", "##### #####", "####   ####", "###     ###", "####   ####", " ###   ### ", "  #######  ", "   #####   ", "     #     "};
    static final String[] HEADQUARTERS = {"     ##     ", "     ####   ", "     ##     ", " ########## ", " #  #  #  # ", " ########## ", " #  #  #  # ", " ########## ", "############", "##  #  #  ##", "##  #  #  ##", "############"};
    static final String[] BARS = {"############", "############", " ## ## ## ##", " ## ## ## ##", " ## ## ## ##", "############", " ## ## ## ##", " ## ## ## ##", " ## ## ## ##", "############"};
    static final String[] MEDICAL = {"   #####   ", "   #####   ", "   #####   ", "###########", "###########", "###########", "###########", "###########", "   #####   ", "   #####   ", "   #####   "};
    static final String[] HEALTH_CENTRE = {"     ##     ", "   ######   ", "     ##     ", "############", "############", "# ## ## ## #", "############", "# ##    ## #", "####    ####", "####    ####"};
    static final String[] HOSPITAL = {"    #  #    ", "    ####    ", "    #  #    ", "  ########  ", "  ########  ", "  ###  ###  ", "  #      #  ", "  ###  ###  ", "############", "# ######## #", "#####  #####", "#####  #####"};
    static final String[] TOMB = {"   #####   ", "  #######  ", "  ### ###  ", "  #     #  ", "  ### ###  ", "  ### ###  ", "  ### ###  ", "  #######  ", "  #######  ", " ######### ", "###########"};
    static final String[] URN = {"  ####  ", "   ##   ", " ###### ", "########", "########", "########", "########", " ###### ", "  ####  ", "   ##   ", " ###### "};
    static final String[] CAP = {"       #       ", "     #####     ", "   #########   ", " ############# ", "###############", " ############# ", "   #########  #", "   ## ### ##  #", "   #########  #", "    #######  ##", "             ##"};
    static final String[] BLOCKS = {"    ####    ", "    #  #    ", "    #  #    ", "    ####    ", "            ", "#####  #####", "#   #  #####", "# # #  #####", "#   #  #####", "#####  #####"};
    static final String[] PENCIL = {"        ## ", "       ####", "      # ###", "     ### # ", "    #####  ", "   #####   ", "  #####    ", " #####     ", " ###       ", " ##        ", "##         "};
    static final String[] BOOK = {" ####  #### ", "############", "#    ##    #", "# ## ## ## #", "#    ##    #", "# ## ## ## #", "#    ##    #", "############", " ####  #### "};
    static final String[] TRAM = {"     #     ", "   #####   ", "    # #    ", " ######### ", " #       # ", " #       # ", " ######### ", " ######### ", " ## ### ## ", " ######### ", "  ##   ##  "};
    static final String[] TRACK = {"  #     #  ", "###########", "  #     #  ", "  #     #  ", "###########", "  #     #  ", "  #     #  ", "###########", "  #     #  ", "  #     #  ", "###########"};
    static final String[] TRACK_SIDE = {"###     # #", "# #     # #", "###    ####", "#       # #", "#       # #", "       ####", "        # #", "        # #", "       ####", "        # #", "        # #"};
    static final String[] TRAM_END = {"#          ", "#   ###### ", "#  ########", "#  #  ##  #", "#  #  ##  #", "#  ########", "#  ########", "#   ##  ## ", "#          ", "###########"};
    static final String[] TRAM_STOP = {"  #######  ", " ######### ", " #   #   # ", " #   #   # ", " ######### ", " ######### ", "  ##   ##  ", "           ", "###########"};
    static final String[] HELMET = {"    ###    ", "   #####   ", "  ### ###  ", "  ##   ##  ", " ### # ### ", " ########  ", " ######### ", "###########", "###########"};
    static final String[] HYDRANT = {"   ###   ", "  #####  ", "  #####  ", "   ###   ", "  #####  ", "#########", "#########", "  #####  ", "   ###   ", "   ###   ", "  #####  ", " ####### "};
    static final String[] ENGINES = {"         ## ", "########### ", "        ####", "############", "########  ##", "########  ##", "############", "############", " ##     ## ", " ##     ## "};
    static final String[] TREE = {"    ###    ", "  #######  ", " ######### ", " ######### ", "###########", " ######### ", "  #######  ", "     #     ", "     #     ", "    ###    "};
    static final String[] SWING = {" ######### ", "##  # #  ##", "##  # #  ##", "#   # #   #", "#   # #   #", "#  #####  #", "#         #", "#         #", "#         #"};
    static final String[] BALL = {"   #####   ", "  #  #  #  ", " #  ###  # ", "#  #####  #", "# ####### #", "##  ###  ##", "#   ###   #", " # #   # # ", "  ##   ##  ", "   #####   "};
    static final String[] SQUARE = {"     ##     ", "    ####    ", "     ##     ", "     ##     ", "     ##     ", "  ########  ", "            ", "## ## ## ## ", " ## ## ## ##", "## ## ## ## "};
    static final String[] ROSE = {"   ####   ", "  ######  ", " ## ## ## ", " ### #### ", "  ######  ", "   ####   ", "    ##    ", " ## ##    ", "  ####    ", "    ## ## ", "    ####  ", "    ##    "};
    static final String[] PAW = {"   ## ##   ", "   ## ##   ", "##  # #  ##", "##       ##", "   #####   ", "  #######  ", " ######### ", " ######### ", "  ### ###  "};
    static final String[] BOAT = {"     #      ", "     ##     ", "     ###    ", "     ####   ", "     #####  ", "     #      ", "############", " ########## ", "  ########  ", "            ", " ##  ##  ## "};
    static final String[] GREENHOUSE = {"    ####    ", "  ##    ##  ", " #  #  #  # ", "#   #  #   #", "############", "#   #  #   #", "#   #  #   #", "############", "#   #  #   #", "#   #  #   #", "############"};
    static final String[] PAGODA = {"     ##     ", "   ######   ", " ########## ", "    ####    ", "    #  #    ", "  ########  ", "############", "   ######   ", "   #    #   ", "   #    #   ", "############"};
    static final String[] HOOP = {"###########", "#         #", "#  #####  #", "#  #   #  #", "#  #   #  #", "####   ####", "  #######  ", "   # # #   ", "    ###    ", "   # # #   "};
    static final String[] RACKET = {"   ####    ", "  # ## #   ", " # #### #  ", " ## ## ##  ", " # #### #  ", "  # ## #   ", "   ####  ##", "    ##   ##", "    ##     ", "    ##     ", "    ##     "};
    static final String[] SKATE = {"            ", "#          #", "##        ##", " ########## ", "  ########  ", "            ", "  ##    ##  ", " ####  #### ", " ####  #### ", "  ##    ##  "};
    static final String[] MOUNTAIN = {"      #     ", "     ###    ", "     # ##   ", "    #   ##  ", "  # ##  ##  ", " #####   ## ", "###  ##   # ", "##    #   ##", "#    ##    #", "############"};
    static final String[] SWIM = {"        ##  ", "   ###  ##  ", "  ## ##     ", " ##   ##    ", "       ##   ", "            ", " ##  ##  ## ", "#  ##  ##  #", "            ", " ##  ##  ## ", "#  ##  ##  #"};
    static final String[] DUMBBELL = {" ##      ## ", " ##      ## ", "###      ###", "############", "############", "###      ###", " ##      ## ", " ##      ## "};
    static final String[] STADIUM = {"#          #", "##        ##", "############", "# ######## #", "#  ######  #", "##        ##", "# ######## #", "#  # ## #  #", "############", " ########## "};
    static final String[] STATUE = {"     ##    ", "     ##    ", "   ######  ", "  # #### # ", "    ####   ", "    #  #   ", "    #  #   ", "  #######  ", "  #######  ", " ######### ", "###########"};
    static final String[] OBELISK = {"    ##    ", "   ####   ", "   ####   ", "   ####   ", "   ####   ", "   ####   ", "   ####   ", "  ######  ", "  ######  ", " ######## ", "##########"};
    static final String[] CLOCK = {"   #####   ", "  #     #  ", " #   #   # ", "#    #    #", "#    #    #", "#    ###  #", "#         #", " #       # ", "  #     #  ", "   #####   "};
    static final String[] MILL = {"#       #  ", " #     #   ", "  # # #    ", "   ###     ", "  #####    ", " # ### #   ", "#  ###  #  ", "  #####    ", "  ## ##    ", "  ## ##    ", " #######   "};
    static final String[] LIGHTHOUSE = {"     ##     ", "#   ####   #", " ## #  # ## ", "    #  #    ", " ## #### ## ", "#   ####   #", "    #  #    ", "   ######   ", "   #    #   ", "   ######   ", "  ########  ", "############"};
    static final String[] ARCH = {"############", "############", " ########## ", " ########## ", " ###    ### ", " ##      ## ", " ##      ## ", " ##      ## ", " ##      ## ", " ##      ## ", "############"};
    static final String[] CASTLE = {"# #      # #", "###      ###", "### #### ###", "############", "############", "## ###### ##", "############", "#####  #####", "####    ####", "####    ####"};
    static final String[] COLOSSUS = {"    ##   #  ", "   ####  #  ", "    ##   #  ", "  ########  ", " # #### ##  ", " # ####  #  ", " # ####  #  ", "   ####  #  ", "   #  #  #  ", "   #  #     ", "  ########  ", " ########## "};
    static final String[] STAR = {"     #     ", "     #     ", "    ###    ", "    ###    ", "###########", " ######### ", "  #######  ", "   #####   ", "  #######  ", " ###   ### ", " ##     ## "};
    static final String[] HELIX = {" ##    ## ", "  ##  ##  ", "   ####   ", "    ##    ", "   ####   ", "  ######  ", " ##    ## ", " ######## ", " ##    ## ", "  ######  ", "   ####   ", "    ##    "};
    static final String[] TORCH = {"    #     ", "   ##  #  ", "   ### #  ", "  ######  ", "  ######  ", "   ####   ", " ######## ", "  ######  ", "   ####   ", "    ##    ", "    ##    ", "    ##    "};
    static final String[] DOME = {"     ##     ", "     ##     ", "   ######   ", "  ########  ", " ########## ", "            ", "############", " ## ## ## ##", " ## ## ## ##", " ## ## ## ##", "############", "############"};
    static final String[] WATCH = {"    ##    ", "    ##    ", "  ######  ", " ######## ", "## #  # ##", " ######## ", "   ####   ", "    ##    ", "    ##    ", "   ####   ", "  ##  ##  ", " ##    ## "};
    static final String[] SCALES = {"     ##     ", "     ##     ", "############", " #   ##   # ", "###  ##  ###", "# #  ##  # #", "############", "###  ##  ###", "     ##     ", "     ##     ", "   ######   ", "  ########  "};
    static final String[] HALL = {"    ####    ", "  ##    ##  ", " #  #  #  # ", "#   #  #   #", "#  ##  ##  #", "############", "# ## ## ## #", "# ## ## ## #", "############"};
    static final String[] CRYSTAL = {"     ##     ", "    #  #    ", "  ########  ", "  # #  # #  ", " ########## ", " # # ## # # ", "############", "# # #  # # #", "# # #  # # #", "############"};
    static final String[] ANCIENT = {"   ## ###   ", "  ########  ", " ########## ", "############", "############", " #### ##### ", "  ## ## ##  ", "     ##     ", "     ##     ", "    ####    ", "   ##  ##   ", " ##      ## "};
    static final String[] FERRIS = {"    ####    ", "  ## ## ##  ", " #   ##   # ", " ##  ##  ## ", "#  # ## #  #", "############", "#  # ## #  #", " ##  ##  ## ", " #  ####  # ", "  ########  ", "   ##  ##   ", "  ##    ##  "};
    static final String[] SUN = {"     #     ", " #   #   # ", "  #     #  ", "    ###    ", "   #####   ", "## ##### ##", "   #####   ", "    ###    ", "  #     #  ", " #   #   # ", "     #     "};
    static final String[] HEAP = {"     ##     ", "    ####    ", "   ## ###   ", "   ######   ", "  ### ####  ", " ######## # ", " ## ####### ", "############", "############"};
    static final String[] RECYCLE = {"    ###      ", "   ## ##  #  ", "  ##   ####  ", "  #    ####  ", "             ", " ##       ## ", "####      ## ", " ##  #   ##  ", " ## ######   ", "  #######    ", "    ##       ", "     #       "};
    static final String[] FLAME = {"     #     ", "    ##     ", "    ###    ", "   ####    ", "  ######   ", " ###  ###  ", " ##    ### ", "##  #   ## ", "##  ##  ## ", " ##### ##  ", "  ######   "};
    static final String[] SERVICES = {"      #      ", "      ###    ", "      ###    ", "      #      ", "   #######   ", "  #########  ", " ########### ", "  # # # # #  ", "  # # # # #  ", "  # # # # #  ", " ########### ", "#############"};
    static final String[] MINUS = {"       ", "       ", "       ", "#######", "       ", "       ", "       "};
    static final String[] PLUS = {"   #   ", "   #   ", "   #   ", "#######", "   #   ", "   #   ", "   #   "};
    static final String[] EYE = {"   #####   ", " ##     ## ", "#   ###   #", "#  #####  #", "#   ###   #", " ##     ## ", "   #####   "};
    static final String[] SMOKE = {"      ##    ", "    ######  ", "   ######## ", "  ##########", "   ######## ", "  ######    ", " ########   ", " #######    ", "  ####      ", "   ##       ", "   ##       "};
    static final String[] DROP = {"   ##   ", "   ##   ", "  ####  ", "  ####  ", " ###### ", "########", "########", "########", " ###### ", "  ####  "};
    static final String[] CAR = {"  ######  ", " ##    ## ", "##      ##", "##########", "# ###### #", "##########", " ##    ## ", " ##    ## "};
    static final String[] SOUND = {"    #    ", "   ##  # ", "  ###   #", "##### # #", "##### # #", "##### # #", "  ###   #", "   ##  # ", "    #    "};
    static final String[] OVERPASS = {"             ", "    #####    ", "  #########  ", " ###     ### ", "##         ##", "#    # #    #", "     # #     ", "     # #     ", "     # #     "};
    static final String[] UPGRADE = {"     #     ", "    ###    ", "   #####   ", "  #######  ", "    ###    ", "    ###    ", "    ###    ", "           ", "###########", "#  ## ##  #", "###########"};
    static final String[] BIKE = {"   ##   ##   ", "    #    #   ", "    ######   ", "    ##  ##   ", " ### # # ### ", "#   ## ##   #", "#   ### #   #", "#   #   #   #", " ###     ### "};
    static final String[] WALLS = {"## ## ## ##", "## ## ## ##", "## ## ## ##", "## ## ## ##", "###########", "           ", "###########", "           ", "##  ###  ##", "           ", "###########"};
    static final String[] TUNNEL = {"    #####    ", "  #########  ", " ###     ### ", " ##       ## ", "##         ##", "##    #    ##", "##         ##", "##    #    ##", "##   ###   ##"};
    static final String[] JUNCTION = {"    ###    ", "    # #    ", "    # #    ", "##### #####", "#    #    #", "#   ###   #", "#    #    #", "##### #####", "    # #    ", "    # #    ", "    ###    "};
    static final String[] AUTO = {"    ###    ", "   ## ##   ", "  ##   ##  ", "  ##   ##  ", "  #######  ", "  #######  ", "  ##   ##  ", "  ##   ##  ", "  ##   ##  "};
    static final String[] LIGHTS = {" ##### ", " #   # ", " # # # ", " #   # ", " # # # ", " #   # ", " # # # ", " #   # ", " ##### ", "   #   ", "   #   "};
    static final String[] SIGN = {"###########", "##       ##", " ##     ## ", "  ##   ##  ", "   ## ##   ", "    ###    ", "     #     ", "     #     ", "     #     "};
    static final String[] FAVOUR_YIELD = {"  #    ###########", " ###   ##       ##", "#####   ##     ## ", "  #      ##   ##  ", "  #       ## ##   ", "  #        ###    ", "  #         #     ", "  #         #     ", "  #         #     "};
    static final String[] FAVOUR_STOP = {"  #       #####   ", " ###     #######  ", "#####   ######### ", "  #     #       # ", "  #     #       # ", "  #     ######### ", "  #      #######  ", "  #       #####   ", "  #         #     "};
    static final String[] LANES = {"  #     #  ", " ###   ### ", "#####  ### ", "  #     #  ", "  #     ## ", "  #     # #", "  #     #  ", "  #     #  ", "  #     #  "};
    static final String[] LANES_APART = {"       #       ", "  #   ###   #  ", " ##  #####  ## ", "#####  #  #####", " ##  # # #  ## ", "  #  # # #  #  ", "     # # #     ", "     # # #     ", "     # # #     "};
    static final String[] DIAMOND = {"      ##      ", "     ####     ", "    # ## #    ", "   #  ##  #   ", "  #   ##   #  ", "##############", "##############", "  #   ##   #  ", "   #  ##  #   ", "    # ## #    ", "     ####     ", "      ##      "};
    static final String[] TRUMPET = {"    ##        ", "    ##        ", "   ####       ", "  # ## #      ", " #  ##  #     ", " #  ##   #    ", "##############", "##############", " #  ##   #    ", " #  ##  #     ", "  # ## #      ", "   ####       ", "    ##        "};
    static final String[] CLOVER = {"      ##      ", "  ### ## ###  ", " #   #### #  #", " #    ##  #  #", "  ### ## ###  ", "##############", "##############", "  ### ## ###  ", " #   #### #  #", " #    ##  #  #", "  ### ## ###  ", "      ##      "};
    static final String[] LIST = {"##  #######", "##  #######", "           ", "           ", "##  #######", "##  #######", "           ", "           ", "##  #######", "##  #######"};
    static final String[] METRO = {"  #######  ", " ######### ", "##       ##", "#         #", "#         #", "##       ##", "###########", "## ##### ##", "###########", "  ##   ##  ", " ##     ## "};
    static final String[] TRAIN = {"  #######  ", " #  ###  # ", " #  ###  # ", " #  ###  # ", " ######### ", " ## ### ## ", " ######### ", "  #######  ", "  ##   ##  ", " ######### ", "##       ##"};
    static final String[] FERRY = {"    ###    ", "    # #    ", "  #######  ", "  # # # #  ", "  #######  ", "###########", " ######### ", "  #######  ", "           ", "## ### ## #"};
    static final String[] PLANE = {"     #     ", "    ###    ", "    ###    ", "   #####   ", " ######### ", "###########", "##  ###  ##", "    ###    ", "   #####   ", "  ## # ##  "};
    static final String[] PROPELLER = {"   #####   ", "     #     ", "###########", "###########", "    ###    ", "    ###    ", "     #     ", "   #####   ", "   #####   "};
    static final String[] PIER = {"  #      ", "  ####   ", "  ####   ", "  #      ", "  #      ", "  #      ", "#########", " #  #  # ", " #  #  # ", "## ### ##"};
    static final String[] PORT = {"#######  #", "#  #  # # ", "#   #  #  ", "#    # #  ", "#      #  ", "### ## #  ", "### ## #  ", "       #  ", "## ### ###", "## ### ###"};
    static final String[] CARGO = {"####  #### ", "####  #### ", "####  #### ", "           ", "### ### ###", "### ### ###", "### ### ###", "           ", "###########", " ##     ## "};
    static final String[] TERMINAL = {"     #     ", "    ###    ", "   ## ##   ", "   #####   ", "###########", "# # ### # #", "# # ### # #", "####   ####", "####   ####", "###########"};
    static final String[] METRO_LINE = {" ###       ", "#   #      ", "#   ####   ", "#   #   #  ", " ###    #  ", "        #  ", "       ### ", "      #   #", "      #   #", "      #   #", "       ### "};
    static final String[] PLAIN = {"#       #", "#   #   #", "#   #   #", "#       #", "#       #", "#   #   #", "#   #   #", "#       #", "#       #"};
    static final String[] PARKING = {"###########", "#         #", "#  ####   #", "#  #   #  #", "#  #   #  #", "#  ####   #", "#  #      #", "#  #      #", "#  #      #", "#         #", "###########"};
    static final String[] BUS = {" ######### ", "###########", "#   # #   #", "#   # #   #", "#   # #   #", "###########", "###########", "#  #####  #", "###########", " ##     ## ", " ##     ## "};
    static final String[] CROSS = {"##     ##", "###   ###", " ### ### ", "  #####  ", "   ###   ", "  #####  ", " ### ### ", "###   ###", "##     ##"};
    static final String[] PAUSE = {"###  ###", "###  ###", "###  ###", "###  ###", "###  ###", "###  ###", "###  ###"};
    private static final String[] PLAY = {"#   ", "##  ", "### ", "####", "### ", "##  ", "#   "};

    /** Tantos triangulos como velocidad. */
    static void play(GuiGraphics g, int count, int centerX, int y, int color) {
        int x = centerX - (count * 5 - 1) / 2;
        for (int i = 0; i < count; i++) {
            icon(g, PLAY, x + i * 5, y, color);
        }
    }

    /** Una cifra con los separadores del idioma del juego. */
    static String number(long value) {
        return NumberFormat.getIntegerInstance(locale()).format(value);
    }

    /** Con un decimal. */
    static String decimal(double value) {
        return decimal(value, 1);
    }

    static String decimal(double value, int digits) {
        NumberFormat format = NumberFormat.getNumberInstance(locale());
        format.setMaximumFractionDigits(digits);
        format.setMinimumFractionDigits(digits);
        return format.format(value);
    }

    private static Locale locale() {
        return Locale.forLanguageTag(Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-'));
    }
}
