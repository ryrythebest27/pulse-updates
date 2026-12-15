/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.input.MouseButtonEvent
 *  net.minecraft.client.renderer.RenderPipelines
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.Identifier
 *  org.joml.Matrix3x2fStack
 *  ultrafps.pulse.Pulse
 *  ultrafps.pulse.Setting$Bool
 *  ultrafps.pulse.ascension.GroveCanvas
 *  ultrafps.pulse.chess.ChessClient
 *  ultrafps.pulse.chess.ChessMatch
 *  ultrafps.pulse.chess.ChessPosition
 *  ultrafps.pulse.chess.ChessScreen$Hit
 */
package ultrafps.pulse.chess;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.ascension.GroveCanvas;
import ultrafps.pulse.chess.ChessClient;
import ultrafps.pulse.chess.ChessMatch;
import ultrafps.pulse.chess.ChessPosition;


public final class ChessScreen
extends Screen {
    private record Hit(float x,float y,float w,float h,Runnable run){}
    private int botElo=800;private boolean botWhite=true;
    private final Screen parent;
    private final GroveCanvas c = new GroveCanvas();
    private final List<Hit> hits = new ArrayList<Hit>();
    private float scale;
    private float x;
    private float y;
    private float mx;
    private float my;
    private int page;
    private int selected = -1;
    private int promotionFrom = -1;
    private int promotionTo = -1;
    private int confirm;
    private int minutes = 5;
    private int increment = 0;
    private int dragFrom = -1;
    private int rightFrom = -1;
    private boolean dragged;
    private boolean flip;
    private boolean manualFlip;
    private boolean rated;
    private String color = "random";
    private String opponent = "";
    private double scroll;
    private final ArrayList<int[]> arrows = new ArrayList();
    private GuiGraphicsExtractor graphics;
    private static final int BG = -15394014;
    private static final int PANEL = -14669518;
    private static final int TEXT = -1119522;
    private static final int MUTED = -6246487;
    private static final int ACCENT = -2526079;
    private static final ChessPosition PREVIEW = new ChessPosition();

    public ChessScreen(Screen screen, int n) {
        super((Component)Component.literal((String)"Pulse Chess"));
        this.parent = screen;
        this.page = n;
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f) {
    }

    public void onClose() {
        if (this.promotionFrom >= 0) {
            this.promotionFrom = -1;
            return;
        }
        if (this.confirm != 0) {
            this.confirm = 0;
            return;
        }
        if (this.page != 0) {
            this.page = 0;
            return;
        }
        this.minecraft.gui.setScreen(this.parent);
    }

    private ChessPosition position() {
        return ChessClient.game == null ? PREVIEW : ChessClient.game.position();
    }

    private boolean flipped() {
        return this.manualFlip ? this.flip : ChessClient.game != null && !ChessClient.local && !ChessClient.game.whiteId.equals(ChessClient.me());
    }

    private float sx(int n) {
        return this.x + 38.0f + (float)((this.flipped() ? 7 - n % 8 : n % 8) * 72);
    }

    private float sy(int n) {
        return this.y + 110.0f + (float)((this.flipped() ? n / 8 : 7 - n / 8) * 72);
    }

    private int squareAt(float f, float f2) {
        int n = (int)Math.floor((f - this.x - 38.0f) / 72.0f);
        int n2 = (int)Math.floor((f2 - this.y - 110.0f) / 72.0f);
        if (n < 0 || n > 7 || n2 < 0 || n2 > 7) {
            return -1;
        }
        return (this.flipped() ? n2 : 7 - n2) * 8 + (this.flipped() ? 7 - n : n);
    }

    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor, int n, int n2, float f) {
        this.graphics = guiGraphicsExtractor;
        this.scale = Math.max(0.1f, Math.min((float)(this.width - 12) / 1120.0f, (float)(this.height - 12) / 760.0f));
        this.x = ((float)this.width / this.scale - 1120.0f) / 2.0f;
        this.y = ((float)this.height / this.scale - 760.0f) / 2.0f;
        this.mx = (float)n / this.scale;
        this.my = (float)n2 / this.scale;
        this.hits.clear();
        this.c.begin(guiGraphicsExtractor, this.width, this.height, this.scale);
        this.c.fill(this.x, this.y, 1120.0f, 760.0f, -15394014);
        this.c.outline(this.x, this.y, 1120.0f, 760.0f, 1.0f, -12826542);
        this.c.fill(this.x, this.y, 1120.0f, 3.0f, -2526079);
        this.c.text("pulse.", this.x + 27.0f, this.y + 21.0f, 1.65f, -2526079, true);
        this.c.text("CHESS", this.x + 116.0f, this.y + 28.0f, 1.0f, -1119522, true);
        String string = ChessClient.game == null ? "A quiet game. A familiar board." : (ChessClient.local ? "Local practice" : (ChessClient.game.rated ? "Rated \u2022 server Elo" : "Unrated")) + "  \u2022  " + ChessClient.game.minutes + " + " + ChessClient.game.increment;
        this.c.text(string, this.x + 203.0f, this.y + 29.0f, 0.88f, -6246487, false);
        this.button("Settings", this.x + 850.0f, this.y + 16.0f, 116.0f, 32.0f, () -> {
            this.page = this.page == 1 ? 0 : 1;
            this.scroll = 0.0;
        });
        this.button("Close", this.x + 982.0f, this.y + 16.0f, 110.0f, 32.0f, this::onClose);
        if (this.page == 1) {
            this.settings();
        } else if (this.page == 2) {
            this.leaderboard();
        } else if(this.page==4){botMenu();} else {
            this.board();
            if (this.page == 3 || ChessClient.game == null || ChessClient.invite != null) {
                this.lobby();
            } else {
                this.matchPanel();
            }
        }
        this.c.text(ChessScreen.shorten(ChessClient.status, 145), this.x + 28.0f, this.y + 738.0f, 0.72f, -6246487, false);
        if (this.promotionFrom >= 0) {
            this.promotion();
        }
        if (this.confirm != 0) {
            this.confirmation();
        }
        this.c.end();
    }

    private void board() {
        String string6;
        ChessMatch chessMatch=ChessClient.game;boolean bl=flipped();
        String string3=chessMatch==null?"Black":bl?chessMatch.whiteName:chessMatch.blackName;
        String string2=chessMatch==null?"White":bl?chessMatch.blackName:chessMatch.whiteName;
        int n2=chessMatch==null?1200:bl?chessMatch.whiteElo:chessMatch.blackElo;
        int n=chessMatch==null?1200:bl?chessMatch.blackElo:chessMatch.whiteElo;
        if (chessMatch != null && chessMatch.finished() && chessMatch.rated) {
            n2 += bl ? chessMatch.whiteDelta : chessMatch.blackDelta;
            n += bl ? chessMatch.blackDelta : chessMatch.whiteDelta;
        }
        this.c.text(string3, this.x + 41.0f, this.y + 78.0f, 1.16f, -1119522, true);
        this.c.text(" " + n2, this.x + 43.0f + this.c.width(string3, 1.16f, true), this.y + 81.0f, 0.82f, -6246487, false);
        this.c.text(string2, this.x + 41.0f, this.y + 706.0f, 1.16f, -1119522, true);
        this.c.text(" " + n, this.x + 43.0f + this.c.width(string2, 1.16f, true), this.y + 709.0f, 0.82f, -6246487, false);
        this.clock(bl, this.x + 489.0f, this.y + 68.0f);
        this.clock(!bl, this.x + 489.0f, this.y + 697.0f);
        this.c.fill(this.x + 42.0f, this.y + 115.0f, 576.0f, 576.0f, -16249583);
        int n5 = ChessClient.instance.boardTheme.v;
        int n6 = (new int[]{-1118510, -1188928, -1712683})[n5];
        int n7 = (new int[]{-9005482, -5932970, -6399644})[n5];
        ChessPosition chessPosition = this.position();
        HashSet<Integer> hashSet = new HashSet<Integer>();
        if (this.selected >= 0 && ChessClient.instance.legalDots.v && ChessClient.myTurn()) {
            for (ChessPosition.Move legalMove : chessPosition.legalMoves()) {
                if (legalMove.from() != this.selected) continue;
                hashSet.add(legalMove.to());
            }
        }
        string6 = chessMatch != null && !chessMatch.moves.isEmpty() ? (String)chessMatch.moves.getLast() : "";
        int n8 = string6.isEmpty() ? -1 : ChessPosition.parseSquare((String)string6.substring(0, 2));
        int n9 = string6.isEmpty() ? -1 : ChessPosition.parseSquare((String)string6.substring(2, 4));
        int n10 = 0;
        while (n10 < 64) {
            boolean bl2;
            char c;
            float f = this.sx(n10);
            float f2 = this.sy(n10);
            boolean bl3 = (n10 % 8 + n10 / 8) % 2 == 1;
            this.c.fill(f, f2, 72.0f, 72.0f, bl3 ? n6 : n7);
            if (n10 == n8 || n10 == n9) {
                this.c.fill(f, f2, 72.0f, 72.0f, 1719524974);
            }
            if (n10 == this.selected) {
                this.c.fill(f, f2, 72.0f, 72.0f, -1712273826);
            }
            if (!(ChessClient.premove.isEmpty() || n10 != ChessPosition.parseSquare((String)ChessClient.premove.substring(0, 2)) && n10 != ChessPosition.parseSquare((String)ChessClient.premove.substring(2, 4)))) {
                this.c.fill(f, f2, 72.0f, 72.0f, 2004388836);
            }
            if (Character.toLowerCase(c = chessPosition.at(n10)) == 'k' && chessPosition.inCheck(Character.isUpperCase(c))) {
                this.c.fill(f, f2, 72.0f, 72.0f, -1713876906);
            }
            if (hashSet.contains(n10)) {
                if (c == '.') {
                    this.circle(f + 36.0f, f2 + 36.0f, 9.0f, 1714504234);
                } else {
                    this.c.outline(f + 4.0f, f2 + 4.0f, 64.0f, 64.0f, 5.0f, 1999716906);
                }
            }
            boolean bl4 = bl2 = n10 == ChessClient.animTo && System.nanoTime() - ChessClient.animAt < 180000000L && ChessClient.animPiece != '.';
            if (!(c == '.' || this.dragged && this.dragFrom == n10 || bl2)) {
                this.piece(c, f + 3.0f, f2 + 1.0f, 66.0f);
            }
            if (ChessClient.instance.coordinates.v) {
                if (this.flipped() ? n10 % 8 == 7 : n10 % 8 == 0) {
                    this.c.text("" + (n10 / 8 + 1), f + 3.0f, f2 + 3.0f, 0.66f, bl3 ? n7 : n6, true);
                }
                if (this.flipped() ? n10 / 8 == 7 : n10 / 8 == 0) {
                    this.c.text("" + (char)(97 + n10 % 8), f + 61.0f, f2 + 58.0f, 0.66f, bl3 ? n7 : n6, true);
                }
            }
            ++n10;
        }
        if (ChessClient.animFrom >= 0 && System.nanoTime() - ChessClient.animAt < 180000000L) {
            float f = Math.min(1.0f, (float)(System.nanoTime() - ChessClient.animAt) / 1.8E8f);
            f = 1.0f - (1.0f - f) * (1.0f - f) * (1.0f - f);
            this.piece(ChessClient.animPiece, this.sx(ChessClient.animFrom) + (this.sx(ChessClient.animTo) - this.sx(ChessClient.animFrom)) * f + 3.0f, this.sy(ChessClient.animFrom) + (this.sy(ChessClient.animTo) - this.sy(ChessClient.animFrom)) * f + 1.0f, 66.0f);
        }
        for (int[] nArray : this.arrows) {
            this.arrow(nArray[0], nArray[1]);
        }
        if (this.dragged && this.dragFrom >= 0) {
            this.piece(chessPosition.at(this.dragFrom), this.mx - 33.0f, this.my - 33.0f, 66.0f);
        }
    }

    private void piece(char c, float f, float f2, float f3) {
        if (c == '.') {
            return;
        }
        String string = switch (Character.toLowerCase(c)) {
            case 'k' -> "king";
            case 'q' -> "queen";
            case 'r' -> "rook";
            case 'b' -> "bishop";
            case 'n' -> "knight";
            default -> "pawn";
        };
        this.c.sprite(Identifier.fromNamespaceAndPath("pulse", "textures/gui/sprites/chess/"+(Character.isUpperCase(c)?"white_":"black_")+string+".png"),f,f2,f3);
    }

    private void clock(boolean bl, float f, float f2) {
        boolean bl2;
        double d = ChessClient.game == null ? 300000.0 : ChessClient.clock((boolean)bl);
        boolean bl3 = bl2 = ChessClient.game != null && !ChessClient.game.finished() && !ChessClient.game.paused && this.position().white == bl;
        int n = d < 20000.0 ? -1733491 : (bl2 ? -1182754 : -6246487);
        this.c.fill(f, f2, 124.0f, 36.0f, bl2 ? -13351630 : -14669518);
        long l = (long)Math.ceil(d / 1000.0);
        Object object = l / 60L + ":" + String.format(Locale.ROOT, "%02d", l % 60L);
        if (d < 10000.0) {
            object = String.format(Locale.ROOT, "%.1f", d / 1000.0);
        }
        this.c.center((String)object, f + 62.0f, f2 + 7.0f, 1.38f, n, true);
    }

    private void lobby() {
        float f;
        Object object;
        float f2 = this.x + 654.0f;
        float f3 = this.y + 83.0f;
        this.c.text("Play a friend", f2, f3, 1.6f, -1119522, true);
        this.c.wrap("Choose an online phone friend on any server, or a player from your companion server. Friend games are unrated.", f2, f3 + 35.0f, 423.0f, 0.92f, -6246487, false, 2);
        if (ChessClient.invite != null) {
            JsonObject jsonObject = ChessClient.invite;
            this.c.fill(f2, f3 + 79.0f, 426.0f, 115.0f, -14669518);
            this.c.text(jsonObject.get("name").getAsString() + " challenged you", f2 + 14.0f, f3 + 95.0f, 1.0f, -1119522, true);
            this.c.text(jsonObject.get("minutes").getAsInt() + " + " + jsonObject.get("increment").getAsInt() + " \u2022 " + (jsonObject.get("rated").getAsBoolean() ? "Rated" : "Unrated"), f2 + 14.0f, f3 + 120.0f, 0.9f, -6246487, false);
            this.button("Accept", f2 + 14.0f, f3 + 151.0f, 190.0f, 28.0f, () -> ChessClient.respond((boolean)true));
            this.button("Decline", f2 + 216.0f, f3 + 151.0f, 190.0f, 28.0f, () -> ChessClient.respond((boolean)false));
            return;
        }
        this.c.text("TIME CONTROL", f2, f3 + 82.0f, 0.75f, -6246487, true);
        int[][] nArrayArray = new int[8][];
        int[] nArray = new int[2];
        nArray[0] = 1;
        nArrayArray[0] = nArray;
        int[] nArray2 = new int[2];
        nArray2[0] = 3;
        nArrayArray[1] = nArray2;
        nArrayArray[2] = new int[]{3, 2};
        int[] nArray3 = new int[2];
        nArray3[0] = 5;
        nArrayArray[3] = nArray3;
        nArrayArray[4] = new int[]{5, 3};
        int[] nArray4 = new int[2];
        nArray4[0] = 10;
        nArrayArray[5] = nArray4;
        nArrayArray[6] = new int[]{15, 10};
        int[] nArray5 = new int[2];
        nArray5[0] = 30;
        nArrayArray[7] = nArray5;
        int[][] nArrayArray2 = nArrayArray;
        int n = 0;
        while (n < 8) {
            int[] preset=nArrayArray2[n];
            float f4 = f2 + (float)(n % 4 * 108);
            f = f3 + 107.0f + (float)(n / 4 * 40);
            this.button(preset[0] + " + " + preset[1], f4, f, 100.0f, 31.0f, () -> this.setTimePreset(preset));
            if (this.minutes == preset[0] && this.increment == preset[1]) {
                this.c.fill(f4 + 5.0f, f + 29.0f, 90.0f, 2.0f, -2526079);
            }
            ++n;
        }
        this.button("\u2212", f2, f3 + 193.0f, 34.0f, 29.0f, () -> {
            this.minutes = Math.max(1, this.minutes - 1);
        });
        this.c.center(this.minutes + " min", f2 + 106.0f, f3 + 202.0f, 0.93f, -1119522, true);
        this.button("+", f2 + 177.0f, f3 + 193.0f, 34.0f, 29.0f, () -> {
            this.minutes = Math.min(180, this.minutes + 1);
        });
        this.button("\u2212", f2 + 221.0f, f3 + 193.0f, 34.0f, 29.0f, () -> {
            this.increment = Math.max(0, this.increment - 1);
        });
        this.c.center("+" + this.increment + " sec", f2 + 325.0f, f3 + 202.0f, 0.93f, -1119522, true);
        this.button("+", f2 + 392.0f, f3 + 193.0f, 34.0f, 29.0f, () -> {
            this.increment = Math.min(60, this.increment + 1);
        });
        this.button(this.rated ? "Rated \u2022 Elo changes" : "Unrated \u2022 no Elo change", f2, f3 + 239.0f, 256.0f, 33.0f, () -> {
            if(this.opponent.startsWith("friend:")){this.rated=false;ChessClient.status="Friend matches are unrated. Server players can play ranked Elo.";}else this.rated=!this.rated;
        });
        this.button("Color: " + this.color, f2 + 268.0f, f3 + 239.0f, 158.0f, 33.0f, () -> {
            String string = this.color = this.color.equals("random") ? "white" : (this.color.equals("white") ? "black" : "random");
        });
        this.c.text("ONLINE FRIENDS / SERVER PLAYERS", f2, f3 + 300.0f, 0.75f, -6246487, true);
        this.button("Refresh", f2 + 320.0f, f3 + 287.0f, 106.0f, 29.0f, ChessClient::lobby);
        this.c.clip(f2, f3 + 329.0f, 426.0f, 173.0f);
        n = 0;
        Iterator iterator = ChessClient.opponents.iterator();
        while (iterator.hasNext()) {
            JsonObject playerRow = (JsonObject)iterator.next();
            f = (float)((double)(f3 + 331.0f + (float)(n++ * 39)) - this.scroll);
            String string = playerRow.get("id").getAsString();
            boolean bl = playerRow.get("available").getAsBoolean();
            this.c.fill(f2, f, 426.0f, 35.0f, string.equals(this.opponent) ? -13088710 : -14669518);
            this.c.text(playerRow.get("name").getAsString(), f2 + 12.0f, f + 9.0f, 0.99f, bl ? -1119522 : -6246487, true);
            this.c.text(playerRow.has("friend")?"Friend • unrated":playerRow.get("elo").getAsInt() + " Elo" + (bl ? "" : " \u2022 busy"), f2 + 224.0f, f + 10.0f, 0.83f, -6246487, false);
            if (!(f >= f3 + 329.0f) || !(f + 35.0f <= f3 + 502.0f)) continue;
            this.hit(f2, f, 426.0f, 35.0f, () -> {
                if (bl) {
                    this.opponent = string;if(string.startsWith("friend:"))this.rated=false;
                }
            });
        }
        this.c.unclip();
        if (ChessClient.opponents.isEmpty()) {
            this.c.wrap(FriendChess.emptyMessage(), f2 + 9.0f, f3 + 347.0f, 405.0f, 0.92f, -6246487, false, 3);
        }
        this.button(ChessClient.sent == null ? "Send challenge" : "Cancel challenge", f2, f3 + 523.0f, 426.0f, 39.0f, () -> {
            if (ChessClient.sent != null) {
                ChessClient.send((String)"cancel", (JsonObject)new JsonObject());
            } else if (!this.opponent.isEmpty()) {
                ChessClient.challenge((String)this.opponent, (int)this.minutes, (int)this.increment, (boolean)this.rated, (String)this.color);
            } else {
                ChessClient.status = "Choose an available player first";
            }
        });
        this.button("Play vs Bot",f2,f3+577,205,31,()->this.page=4);this.button("Custom Positions",f2,f3+618,205,29,()->minecraft.gui.setScreen(new ChessAnalysisScreen(this,null)));
        this.button("View leaderboard", f2 + 220.0f, f3 + 577.0f, 206.0f, 31.0f, () -> {
            this.page = 2;
            ChessClient.send((String)"leaderboard", (JsonObject)new JsonObject());
        });
    }

    private void matchPanel() {
        ChessMatch chessMatch = ChessClient.game;
        float f = this.x + 654.0f;
        float f2 = this.y + 84.0f;
        this.c.text(chessMatch.finished() ? "Game finished" : (chessMatch.paused ? "Waiting for opponent" : (ChessClient.myTurn() ? "Your move" : "Opponent's move")), f, f2, 1.5f, chessMatch.finished() ? -2526079 : -1119522, true);
        String string = chessMatch.finished() ? chessMatch.result : (chessMatch.paused ? "Clock paused while the match reconnects." : (this.position().inCheck(this.position().white) ? "Check \u2022 your king needs protection" : (ChessClient.local ? "Local practice \u2022 play either side" : (FriendChess.active()?"Online friend match • unrated • moves checked by both clients.":"Moves and clocks are validated by the server."))));
        this.c.wrap(string, f, f2 + 38.0f, 426.0f, 0.93f, -6246487, false, 3);
        if (chessMatch.finished() && chessMatch.rated) {
            this.c.text("Elo  White " + ChessScreen.signed(chessMatch.whiteDelta) + "  \u2022  Black " + ChessScreen.signed(chessMatch.blackDelta), f, f2 + 83.0f, 0.91f, -2526079, true);
        }
        this.c.text("MOVES", f, f2 + 126.0f, 0.76f, -6246487, true);
        this.c.clip(f, f2 + 151.0f, 426.0f, 296.0f);
        int n = chessMatch.plyOffset;
        int n2 = 0;
        while (n2 < chessMatch.notation.size()) {
            float f3 = (float)((double)(f2 + 153.0f + (float)(n2 / 2 * 34)) - this.scroll);
            this.c.fill(f, f3, 426.0f, 31.0f, n2 / 2 % 2 == 0 ? -14669518 : -14998741);
            this.c.text((n + n2) / 2 + 1 + ".", f + 11.0f, f3 + 8.0f, 0.86f, -6246487, false);
            this.c.text((String)chessMatch.notation.get(n2), f + 78.0f, f3 + 7.0f, 1.0f, -1119522, true);
            if (n2 + 1 < chessMatch.notation.size()) {
                this.c.text((String)chessMatch.notation.get(n2 + 1), f + 242.0f, f3 + 7.0f, 1.0f, -1119522, true);
            }
            n2 += 2;
        }
        this.c.unclip();
        String string2 = ChessClient.me();
        if (!chessMatch.drawOffer.isEmpty() && !chessMatch.drawOffer.equals(string2)) {
            this.c.text("Draw offered", f, f2 + 469.0f, 1.0f, -2526079, true);
            this.button("Accept", f + 138.0f, f2 + 459.0f, 132.0f, 31.0f, () -> ChessClient.reply((String)"draw", (boolean)true));
            this.button("Decline", f + 284.0f, f2 + 459.0f, 142.0f, 31.0f, () -> ChessClient.reply((String)"draw", (boolean)false));
        } else if (!chessMatch.takebackOffer.isEmpty() && !chessMatch.takebackOffer.equals(string2)) {
            this.c.text("Takeback?", f, f2 + 469.0f, 1.0f, -2526079, true);
            this.button("Accept", f + 138.0f, f2 + 459.0f, 132.0f, 31.0f, () -> ChessClient.reply((String)"takeback", (boolean)true));
            this.button("Decline", f + 284.0f, f2 + 459.0f, 142.0f, 31.0f, () -> ChessClient.reply((String)"takeback", (boolean)false));
        } else {
            this.button(chessMatch.finished() ? "New challenge" : "Offer draw", f, f2 + 459.0f, 204.0f, 33.0f, () -> {
                if (chessMatch.finished()) {
                    this.page = 3;
                } else if (ChessClient.local) {
                    chessMatch.finish(0.5, "Draw by agreement");
                } else {
                    ChessClient.command((String)"draw");
                }
            });
            this.button(chessMatch.finished() ? "Rematch" : "Resign", f + 220.0f, f2 + 459.0f, 206.0f, 33.0f, () -> {
                if (chessMatch.finished()) {
                    if (ChessComputer.bot()) {
                        ChessComputer.start(chessMatch.botElo,chessMatch.humanWhite,chessMatch.minutes,chessMatch.increment);
                    } else if (ChessClient.local) {
                        ChessClient.startLocal();
                    } else {
                        ChessClient.command((String)"rematch");
                    }
                } else {
                    this.confirm = 1;
                }
            });
        }
        this.button("Flip board", f, f2 + 509.0f, 204.0f, 33.0f, () -> {
            this.flip = !this.flipped();
            this.manualFlip = true;
        });
        this.button("Copy PGN", f + 220.0f, f2 + 509.0f, 206.0f, 33.0f, ChessClient::copyPgn);
        if(chessMatch.finished()){button("Review game",f,f2+560,426,37,()->ChessClient.review());}else this.button("Takeback" + (chessMatch.rated ? " \u2022 unrated only" : ""), f, f2 + 560.0f, 204.0f, 31.0f, () -> {
            if (ChessClient.local) {
                chessMatch.takeback(chessMatch.position().white ? chessMatch.whiteId : chessMatch.blackId, (double)System.nanoTime() / 1000000.0);
            } else {
                ChessClient.command((String)"takeback");
            }
        });
        if(!chessMatch.finished())this.button("View leaderboard", f + 220.0f, f2 + 560.0f, 206.0f, 31.0f, () -> {
            this.page = 2;
            ChessClient.send((String)"leaderboard", (JsonObject)new JsonObject());
        });
        this.c.text(ChessClient.premove.isEmpty() ? "Right-drag to draw arrows \u2022 right-click clears premove" : "Premove queued \u2022 right-click to cancel", f, f2 + 618.0f, 0.77f, -6246487, false);
    }

    private void botMenu(){float a=x+48,b=y+89;c.text("Play vs Bot",a,b,1.8f,TEXT,true);c.wrap("Local Stockfish opponents. Strength labels are approximate; bot games never affect online Elo.",a,b+44,1000,1.05f,MUTED,false,3);
        int[] levels={100,200,400,600,800,1000,1200,1400,1600,1800,2000,2200,2400,2600,2800,3000,3100,3200};
        for(int i=0;i<levels.length;i++){int elo=levels[i];float px=a+i%6*172,py=b+124+i/6*65;button("~"+elo,px,py,151,45,()->botElo=elo);if(elo==botElo)c.fill(px+4,py+42,143,3,ACCENT);}
        button("-100",a,b+345,140,38,()->botElo=Math.max(100,botElo-100));c.text("Selected: ~"+botElo,a+174,b+356,1.3f,ACCENT,true);button("+100",a+385,b+345,140,38,()->botElo=Math.min(3200,botElo+100));button(botWhite?"You play White":"You play Black",a+570,b+345,435,38,()->botWhite=!botWhite);
        c.text("Uses lobby time control: "+minutes+" + "+increment,a,b+420,1.1f,TEXT,true);button("Start bot game",a,b+474,488,45,()->{ChessComputer.start(botElo,botWhite,minutes,increment);page=0;});button("Back",a+518,b+474,487,45,()->page=3);
        c.wrap("After the game, choose Review game for best moves and evaluation. Custom Positions has its own engine screen. No engine panel appears during a match.",a,b+555,1000,1.02f,MUTED,false,4);
    }
    private void settings() {
        float f = this.x + 46.0f;
        float f2 = this.y + 91.0f;
        this.c.text("Keep the board yours", f, f2, 1.8f, -1119522, true);
        this.c.text("Preferences save with the client. Elo and online matches save on the Paper server.", f, f2 + 43.0f, 0.94f, -6246487, false);
        this.button("Board: " + ChessClient.instance.boardTheme.current(), f, f2 + 102.0f, 484.0f, 42.0f, () -> {
            ChessClient.instance.boardTheme.cycle(1);
            Pulse.markDirty();
        });
        this.toggle("Coordinates", ChessClient.instance.coordinates, f + 510.0f, f2 + 102.0f);
        this.toggle("Legal move markers", ChessClient.instance.legalDots, f, f2 + 174.0f);
        this.toggle("Premoves", ChessClient.instance.premoves, f + 510.0f, f2 + 174.0f);
        this.toggle("Corner challenges", ChessClient.instance.invitations, f, f2 + 246.0f);
        this.toggle("Open accepted matches", ChessClient.instance.autoOpen, f + 510.0f, f2 + 246.0f);
        this.c.text("SHARED RANKINGS", f, f2 + 337.0f, 0.85f, -2526079, true);
        this.c.wrap("Rated games use server-owned Elo, starting at 1200. Unrated games never change it. Everyone connected to this same companion server sees the same leaderboard.", f, f2 + 371.0f, 955.0f, 1.0f, -6246487, false, 4);
        this.button("View leaderboard", f, f2 + 461.0f, 484.0f, 43.0f, () -> {
            this.page = 2;
            ChessClient.send((String)"leaderboard", (JsonObject)new JsonObject());
        });
        this.button("Back to board", f + 510.0f, f2 + 461.0f, 484.0f, 43.0f, () -> {
            int n = this.page = 0;
        });
        this.c.wrap("Challenge hotkeys can be changed in the Chess module customizer. Defaults: F6 accepts and F7 declines. Corner buttons are clickable when a menu or chat releases your cursor.", f, f2 + 546.0f, 990.0f, 0.91f, -6246487, false, 3);
    }

    private void toggle(String string, Setting.Bool bool, float f, float f2) {
        this.button(string + ": " + (bool.v ? "On" : "Off"), f, f2, 484.0f, 42.0f, () -> {
            bool.v = !bool.v;
            Pulse.markDirty();
            if (bool == ChessClient.instance.invitations) {
                ChessClient.lobby();
            }
        });
    }

    private void leaderboard() {
        float f = this.x + 48.0f;
        float f2 = this.y + 86.0f;
        this.c.text("Server chess leaderboard", f, f2, 1.8f, -1119522, true);
        this.c.text("Elo \u2022 rated games only \u2022 shared by this Paper server", f, f2 + 43.0f, 1.0f, -6246487, false);
        this.button("Refresh", this.x + 858.0f, f2 - 2.0f, 105.0f, 32.0f, () -> ChessClient.send((String)"leaderboard", (JsonObject)new JsonObject()));
        this.button("Back", this.x + 978.0f, f2 - 2.0f, 103.0f, 32.0f, () -> {
            int n = this.page = 1;
        });
        this.c.text("RANK", f + 13.0f, f2 + 100.0f, 0.8f, -6246487, true);
        this.c.text("PLAYER", f + 105.0f, f2 + 100.0f, 0.8f, -6246487, true);
        this.c.text("ELO", f + 625.0f, f2 + 100.0f, 0.8f, -2526079, true);
        this.c.text("W / D / L", f + 790.0f, f2 + 100.0f, 0.8f, -6246487, true);
        this.c.clip(f, f2 + 128.0f, 1035.0f, 476.0f);
        int n = 0;
        while (n < ChessClient.leaders.size()) {
            JsonObject jsonObject = (JsonObject)ChessClient.leaders.get(n);
            float f3 = (float)((double)(f2 + 130.0f + (float)(n * 43)) - this.scroll);
            this.c.fill(f, f3, 1035.0f, 39.0f, jsonObject.get("id").getAsString().equals(ChessClient.me()) ? -13351625 : -14669518);
            this.c.text("" + (n + 1), f + 15.0f, f3 + 12.0f, 1.0f, -1119522, true);
            this.c.text(jsonObject.get("name").getAsString(), f + 105.0f, f3 + 11.0f, 1.08f, -1119522, true);
            this.c.text("" + jsonObject.get("elo").getAsInt(), f + 625.0f, f3 + 11.0f, 1.1f, -2526079, true);
            this.c.text(jsonObject.get("wins").getAsInt() + " / " + jsonObject.get("draws").getAsInt() + " / " + jsonObject.get("losses").getAsInt(), f + 790.0f, f3 + 12.0f, 0.94f, -6246487, false);
            ++n;
        }
        this.c.unclip();
        if (ChessClient.leaders.isEmpty()) {
            this.c.wrap("No shared rankings received yet. Join a server with Pulse Companion 1.2.0, then refresh.", f + 18.0f, f2 + 181.0f, 995.0f, 1.0f, -6246487, false, 3);
        }
    }

    private void promotion() {
        this.hits.clear();
        this.c.layer();
        this.c.fill(this.x + 38.0f, this.y + 110.0f, 576.0f, 576.0f, -1156573152);
        float f = this.x + 65.0f;
        float f2 = this.y + 300.0f;
        this.c.fill(f, f2, 520.0f, 151.0f, -14669518);
        this.c.text("Choose your promotion", f + 22.0f, f2 + 18.0f, 1.3f, -1119522, true);
        boolean bl = Character.isUpperCase(this.position().at(this.promotionFrom));
        int n = 0;
        char[] cArray = new char[]{'q', 'r', 'b', 'n'};
        int n2 = cArray.length;
        int n3 = 0;
        while (n3 < n2) {
            char c = cArray[n3];
            float f3 = f + 32.0f + (float)(n++ * 120);
            this.piece(bl ? Character.toUpperCase(c) : c, f3, f2 + 55.0f, 75.0f);
            char c2 = c;
            this.hit(f3 - 8.0f, f2 + 48.0f, 94.0f, 91.0f, () -> {
                this.submit(this.promotionFrom, this.promotionTo, c2);
                this.promotionTo = -1;
                this.promotionFrom = -1;
            });
            ++n3;
        }
    }

    private void confirmation() {
        this.hits.clear();
        this.c.layer();
        this.c.fill(this.x, this.y, 1120.0f, 760.0f, -1207365351);
        float f = this.x + 310.0f;
        float f2 = this.y + 253.0f;
        this.c.fill(f, f2, 500.0f, 217.0f, -14669518);
        this.c.text("Resign this game?", f + 23.0f, f2 + 27.0f, 1.6f, -1119522, true);
        this.c.wrap("Your opponent wins. A rated match will update both Elo ratings.", f + 23.0f, f2 + 77.0f, 452.0f, 0.96f, -6246487, false, 3);
        this.button("Keep playing", f + 23.0f, f2 + 157.0f, 212.0f, 36.0f, () -> {
            int n = this.confirm = 0;
        });
        this.button("Resign", f + 255.0f, f2 + 157.0f, 222.0f, 36.0f, () -> {
            if (ChessClient.local) {
                ChessClient.game.finish((ChessComputer.bot()?ChessClient.game.humanWhite:this.position().white)?0:1, "Resigned");
            } else {
                ChessClient.command((String)"resign");
            }
            this.confirm = 0;
        });
    }

    private void submit(int n, int n2, char c) {
        String string = ChessPosition.square((int)n) + ChessPosition.square((int)n2) + (String)(c == '\u0000' ? "" : "" + c);
        if (!ChessClient.myTurn() && ChessClient.instance.premoves.v) {
            ChessClient.premove = string;
            this.selected = -1;
            return;
        }
        if (this.position().find(string) != null) {
            ChessClient.move((String)string);
            this.selected = -1;
            this.arrows.clear();
        } else {
            ChessClient.status = "Choose a highlighted legal move";
        }
    }

    private void attempt(int n, int n2) {
        if (n < 0 || n2 < 0 || n == n2) {
            return;
        }
        char c = this.position().at(n);
        if (Character.toLowerCase(c) == 'p' && (n2 / 8 == 0 || n2 / 8 == 7)) {
            this.promotionFrom = n;
            this.promotionTo = n2;
            return;
        }
        this.submit(n, n2, '\u0000');
    }

    private boolean own(char c) {
        return c != '.' && (ChessClient.local&&!ChessComputer.bot() || Character.isUpperCase(c) == ChessClient.myWhite());
    }

    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        this.mx = (float)mouseButtonEvent.x() / this.scale;
        this.my = (float)mouseButtonEvent.y() / this.scale;
        if (mouseButtonEvent.button() == 3) {
            ChessClient.premove = "";
            this.selected = -1;
            this.rightFrom = this.page == 0 ? this.squareAt(this.mx, this.my) : -1;
            return true;
        }
        if (mouseButtonEvent.button() != 1) {
            return false;
        }
        int n = this.hits.size() - 1;
        while (n >= 0) {
            Hit hit = this.hits.get(n);
            if (this.hover(hit.x, hit.y, hit.w, hit.h)) {
                hit.run.run();
                return true;
            }
            --n;
        }
        if (this.page != 0 || this.confirm != 0 || this.promotionFrom >= 0 || ChessClient.game == null || ChessClient.game.finished()) {
            return true;
        }
        n = this.squareAt(this.mx, this.my);
        if (n < 0) {
            return true;
        }
        this.arrows.clear();
        if (this.selected >= 0 && this.selected != n && !this.own(this.position().at(n))) {
            this.attempt(this.selected, n);
            return true;
        }
        if (this.own(this.position().at(n)) && (ChessClient.myTurn() || ChessClient.instance.premoves.v)) {
            this.selected = n;
            this.dragFrom = n;
            this.dragged = false;
        } else {
            this.selected = -1;
        }
        return true;
    }

    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double d, double d2) {
        this.mx = (float)mouseButtonEvent.x() / this.scale;
        this.my = (float)mouseButtonEvent.y() / this.scale;
        if (this.dragFrom >= 0 && Math.hypot(d, d2) > 0.0) {
            this.dragged = true;
        }
        return true;
    }

    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        this.mx = (float)mouseButtonEvent.x() / this.scale;
        this.my = (float)mouseButtonEvent.y() / this.scale;
        int n = this.squareAt(this.mx, this.my);
        if (mouseButtonEvent.button() == 3 && this.rightFrom >= 0 && n >= 0) {
            this.arrows.add(new int[]{this.rightFrom, n});
            this.rightFrom = -1;
        }
        if (mouseButtonEvent.button() == 1 && this.dragged && this.dragFrom >= 0) {
            this.attempt(this.dragFrom, n);
        }
        this.dragFrom = -1;
        this.dragged = false;
        return true;
    }

    public boolean mouseScrolled(double d, double d2, double d3, double d4) {
        this.scroll = Math.max(0.0, this.scroll - d4 * 37.0);
        return true;
    }

    private void arrow(int n, int n2) {
        float f = this.sx(n) + 36.0f;
        float f2 = this.sy(n) + 36.0f;
        float f3 = this.sx(n2) + 36.0f;
        float f4 = this.sy(n2) + 36.0f;
        if (n == n2) {
            this.c.outline(f - 27.0f, f2 - 27.0f, 54.0f, 54.0f, 5.0f, -1141917353);
            return;
        }
        float f5 = f3 - f;
        float f6 = f4 - f2;
        float f7 = (float)Math.hypot(f5, f6);
        float f8 = -f6 / f7 * 7.0f;
        float f9 = f5 / f7 * 7.0f;
        float f10 = f3 - f5 / f7 * 23.0f;
        float f11 = f4 - f6 / f7 * 23.0f;
        this.c.polygon(new float[]{f + f8, f - f8, f10 - f8, f10 + f8}, new float[]{f2 + f9, f2 - f9, f11 - f9, f11 + f9}, -1141917353);
        this.c.polygon(new float[]{f3, f10 + f8 * 2.3f, f10 - f8 * 2.3f}, new float[]{f4, f11 + f9 * 2.3f, f11 - f9 * 2.3f}, -571492009);
    }

    private void circle(float f, float f2, float f3, int n) {
        float f4 = -f3;
        while (f4 <= f3) {
            float f5 = (float)Math.sqrt(f3 * f3 - f4 * f4);
            this.c.fill(f - f5, f2 + f4, f5 * 2.0f, 1.0f, n);
            f4 += 1.0f;
        }
    }

    private static String signed(int n) {
        return n >= 0 ? "+" + n : "" + n;
    }

    private static String shorten(String string, int n) {
        return string.length() > n ? string.substring(0, n - 1) + "\u2026" : string;
    }

    private boolean hover(float f, float f2, float f3, float f4) {
        return this.mx >= f && this.mx < f + f3 && this.my >= f2 && this.my < f2 + f4;
    }

    private void hit(float f, float f2, float f3, float f4, Runnable runnable) {
        this.hits.add(new Hit(f, f2, f3, f4, runnable));
    }

    private void button(String string, float f, float f2, float f3, float f4, Runnable runnable) {
        boolean bl = this.hover(f, f2, f3, f4);
        this.c.fill(f, f2 + 3.0f, f3, f4, -15986153);
        this.c.fill(f, f2, f3, f4, bl ? -12364471 : -13615805);
        this.c.outline(f, f2, f3, f4, 1.0f, bl ? -2526079 : -12234150);
        float f5 = 0.92f;
        while (this.c.width(string, f5, true) > f3 - 14.0f && f5 > 0.63f) {
            f5 -= 0.03f;
        }
        this.c.center(string, f + f3 / 2.0f, f2 + (f4 - 12.0f * f5) / 2.0f, f5, -1119522, true);
        this.hit(f, f2, f3, f4, runnable);
    }

    private /* synthetic */ void setTimePreset(int[] nArray) {
        this.minutes = nArray[0];
        this.increment = nArray[1];
    }
}
