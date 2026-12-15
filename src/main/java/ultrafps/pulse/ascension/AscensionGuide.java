package ultrafps.pulse.ascension;

import static ultrafps.pulse.ascension.AscensionDefs.*;

/** Player-facing explanations and the first industry's purchase lessons. */
public final class AscensionGuide {
    private AscensionGuide() {}
    public static final int[][] LESSONS = {{0,1},{1,1},{2,1},{0,2},{1,2},{3,1}};
    public static final String[] PLACES={"Dirt Patch","Stone Quarry","Coal Mine","Copper Works","Iron Foundry","Gold Vault","Redstone Lab","Diamond Cavern","Emerald Market","Nether Forge"};

    public static boolean tutorialNeeded(AscensionState s) {
        return s.highestMaterial == 0 && !s.unlocked[1] && s.everResets[0].lt(1);
    }
    public static int lesson(AscensionState s) {
        for (int i=0;i<LESSONS.length;i++)
            if (s.levels[0][LESSONS[i][0]] < LESSONS[i][1]) return i;
        return LESSONS.length;
    }
    public static boolean foundationComplete(AscensionState s) {
        return !tutorialNeeded(s) || lesson(s) == LESSONS.length;
    }
    public static String lessonText(int i) {
        return switch(i) {
            case 0 -> "Dirt earns itself. Buy Better Soil to make it earn faster.";
            case 1 -> "Follow the lit path to Root Patch. Its bonus stacks with Better Soil.";
            case 2 -> "Packed Earth rewards the Dirt upgrades you already bought.";
            case 3 -> "Return to Better Soil and buy level 2. Earlier nodes stay useful.";
            case 4 -> "Buy Root Patch level 2 to strengthen your income again.";
            case 5 -> "Build a Worm Farm. Your lifetime Dirt milestones help it grow.";
            default -> "Your foundation is ready. Save up Dirt, then discover Stone.";
        };
    }
    public static String description(int r,int u) {
        String resource=RES[r], previous=RES[Math.max(0,r-1)];
        return switch(u) {
            case 0 -> "Base bonus: +25% "+resource+" production per level.";
            case 1 -> "Base bonus: +20% production per level. Stacks with your other upgrades.";
            case 2 -> r==7 ? "Faster Redstone production helps you grow more Diamonds." : "Each "+previous+" upgrade level adds a bonus to "+resource+" production.";
            case 3 -> "Base bonus: +12% production per "+previous+" milestone, per level.";
            case 4 -> "Keep a bigger "+previous+" stockpile to boost "+resource+". The bonus grows more slowly at high amounts.";
            case 5 -> "Every 10 "+previous+" upgrade levels adds +20% production per level.";
            case 6 -> "+0.4% production for every Rebirth, per level.";
            case 7 -> "Each Diamond upgrade level adds +20% production per level.";
            case 8 -> "Each material milestone adds +6% production per level.";
            case 9 -> "Upgrade prices grow more slowly. Makes later purchases easier to afford.";
            case 10 -> "Makes this material's production upgrades stronger.";
            case 11 -> "Amplifies your combined upgrade bonus. Bigger industries benefit more.";
            case 12 -> "Lets production grow 100 times further per level before the late-game slowdown.";
            case 13 -> "Keep more production after reaching the late-game slowdown.";
            case 14 -> "Get 10% more from trading per level. Trade with the button above the map.";
            case 15 -> "Automatically buys affordable upgrades for this material while Auto is on.";
            case 16 -> "Keep some "+resource+" when resetting. More levels increase the amount kept.";
            case 17 -> "Makes your reset bonuses 0.5% stronger per level.";
            case 18 -> "Lifetime "+resource+" earnings improve your final production. A special late-game effect.";
            default -> r==0 ? "Dirt milestones make your Dirt-to-Stone trades better." : "Boosts all earlier materials, based on this material's milestones.";
        };
    }
    public static String why(int r,int u) {
        return switch(u) {
            case 0,1 -> "A steady boost. Buying it again is useful, even after opening the next node.";
            case 2,5 -> "Buying earlier upgrades also improves this bonus.";
            case 3,8 -> "Milestones come from lifetime earnings. Spending resources does not remove them.";
            case 4 -> "You can build up a stockpile before buying it. Spending that stockpile lowers its bonus.";
            case 6 -> "A later-game route: it starts helping after your first Rebirth.";
            case 7 -> "A later-game route: Diamond upgrades make it stronger.";
            case 9 -> "A useful setup purchase before buying several expensive levels.";
            case 10 -> "Best once you already own several production upgrades.";
            case 11 -> "Special math: it boosts the bonus you built, rather than just adding a flat percentage.";
            case 12,13 -> "A later-game purchase. It helps when the production breakdown shows a slowdown.";
            case 14 -> "Trading spends 10% of the selected material and gives the next material.";
            case 15 -> "Switch Auto on above the map, then let this material handle its own purchases.";
            case 16 -> "A reset recovery upgrade. It keeps resources, rather than adding production.";
            case 17 -> "Buy once reset bonuses make up a useful part of your production.";
            case 18 -> "Special math: lifetime earnings strengthen a final exponent. The formula is optional.";
            default -> r==0 ? "Use it with Soil Exchange when you want to trade Dirt for Stone." : "Open an earlier material to see the extra production this provides.";
        };
    }
    public static boolean special(int u) { return u==4 || u==11 || u==18; }
    public static String resetDescription(int u) {
        return switch(u) {
            case 0 -> "+50% to all material production per level.";
            case 1 -> "Keep your discovered materials when you reset.";
            case 2 -> "Rebirth bonuses become 20% stronger per level.";
            case 3 -> "Prestige bonuses become 20% stronger per level.";
            case 4 -> "Amplify final production. A special bonus for large industries.";
            case 5 -> "Pay less for ordinary upgrades.";
            case 6 -> "Spend less to discover new materials.";
            case 7 -> "Earn more while away, and store more hours of offline progress.";
            case 8 -> "Keep the first two levels of every resource upgrade per level.";
            case 9 -> "Unlock automatic purchasing for all materials.";
            case 10 -> "Get 25% more from resource trades per level.";
            case 11 -> "Reduce the late-game production slowdown.";
            case 12 -> "Strengthen the effects of your ordinary upgrades.";
            case 13 -> "Unlock automatic resets, one layer at a time.";
            default -> "Push the slowdown further away and preserve one lower-layer reset count.";
        };
    }
}
