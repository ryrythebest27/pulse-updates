package ultrafps.pulse.ascension;
import java.util.*;
public final class AscensionDefs {
 public static final String[] RES={"Dirt","Stone","Coal","Copper","Iron","Gold","Redstone","Diamond","Emerald","Netherite"};
 public static final int[] COLORS={0xffac8261,0xffa3b0bb,0xff8291a6,0xffe39a69,0xffc8d9e8,0xffffd36e,0xffff6475,0xff70ddf8,0xff53e7b0,0xffb6a3d7};
 public static final String[] LAYERS={"Rebirth","Prestige","Ascension","Reincarnation","Awakening","Transcendence"};
 public static final String[] MONEY={"Rebirth shards","Prestige points","Ascension points","Soul fragments","Awakened essence","Transcendent cores"};
 public static final int UPGRADES=20,RESET_UPGRADES=15;
 public static double[] GATES={0,400,800,1600,6500,17000,50000,45000,9.2E17,1.7E11};
 public static double REBIRTH_GOAL=1.2E11;
 public static double[] RESET_CHARGE={0,2.88328615469776E49,1.1869006948615501E50,4.4699290340156506E50,2.46371546763112E51,1.7809222115776E52};
 public static final int[] RESET_NEEDS={0,1,1,1,1,1};
 public static final String[] BRANCHES={"Extraction","Resonance","Engineering","Permanence"};
 public static final String[][] NAMES={
 {"Better Soil","Root Patch","Packed Earth","Worm Farm","Compost Beds","Stone Supports","Seasonal Return","Diamond Aeration","Living Strata","Terrace Planning","Humus Catalyst","Deep Roots","Rich Deposits","Erosion Control","Soil Exchange","Earthworks","Seed Bank","Renewal Rites","Ancient Soil","Foundation Network"},
 {"Quarry Faces","Stonecutting","Earthen Architecture","Geological Record","Coal Bracing","Copper Chisels","Returning Masons","Gemstone Lenses","Fault Mapping","Quarry Logistics","Chisel Tempering","Pressure Crystals","Deep Quarries","Fault Stabilizers","Masonry Exchange","Quarry Drones","Stone Vaults","Quarry Legacy","Lithic Compression","Load-Bearing Worlds"},
 {"Charcoal Beds","Coking Ovens","Stone Furnacework","Carbon Archive","Pressure Chambers","Copper Flues","Ashen Return","Diamond Seeds","Seam Survey","Smelter Layout","Catalytic Carbon","Crystal Pressure","Deep Seams","Clean Combustion","Fuel Exchange","Furnace Drones","Coal Bunkers","Ember Legacy","Carbon Singularity","Thermal Network"},
 {"Copper Veins","Annealing","Carbon Conductors","Quarry Induction","Coal Capacitors","Iron Coils","Returning Current","Diamond Contacts","Circuit Survey","Wire Drawing","Catalytic Flux","Induction Field","Deep Conductors","Resistance Control","Current Exchange","Circuit Drones","Charged Vaults","Galvanic Legacy","Copper Lattice","Conductive Network"},
 {"Iron Veins","Blast Furnaces","Copper Framework","Industrial Record","Flux Chambers","Golden Bearings","Returning Steel","Diamond Dies","Foundry Survey","Rolling Mills","Alloy Catalysts","Structural Power","Deep Foundries","Stress Relief","Alloy Exchange","Forge Drones","Iron Reserves","Forged Legacy","Steel Lattice","Industrial Network"},
 {"Gold Veins","Refinement","Iron Assayers","Royal Archive","Golden Capacitors","Redstone Crucibles","Royal Rebirth","Diamond Mint","Treasury Survey","Mint Logistics","Alchemical Flux","Sovereign Power","Deep Treasuries","Inflation Control","Bullion Exchange","Mint Drones","Royal Reserves","Gilded Legacy","Golden Ratio","Economic Network"},
 {"Redstone Dust","Repeater Banks","Golden Circuits","Logic Archive","Signal Capacitors","Diamond Gates","Returning Signal","Diamond Oscillators","Logic Survey","Circuit Packing","Signal Catalysts","Clock Exponent","Deep Redstone","Signal Attenuation","Signal Exchange","Logic Drones","Battery Vaults","Logical Legacy","Recursive Circuit","Resonance Network"},
 {"Diamond Facets","Crystal Growth","Redstone Resonance","Crystal Archive","Carbon Synthesis","Emerald Optics","Returning Light","Diamond Resonance","Prismatic Survey","Facet Planning","Optical Catalyst","Prismatic Power","Deep Crystals","Refraction Control","Crystal Exchange","Crystal Drones","Gem Vaults","Prismatic Legacy","Crystal Singularity","Prismatic Network"},
 {"Emerald Veins","Merchant Guilds","Diamond Commerce","Trade Archive","Golden Credit","Netherite Tools","Returning Traders","Diamond Dividends","Market Survey","Trade Routes","Merchant Catalyst","Emerald Power","Deep Markets","Market Liquidity","Trade Exchange","Merchant Drones","Emerald Reserves","Merchant Legacy","Emerald Singularity","Ascendant Network"},
 {"Ancient Debris","Nether Forges","Emerald Investment","Ancient Archive","Soul Chambers","Diamond Reinforcement","Returning Souls","Diamond Crucibles","Ancient Survey","Forge Logistics","Ancient Catalyst","Nether Power","Deep Debris","Soul Stabilizers","Ancient Exchange","Ancient Drones","Ancient Vaults","Ancient Legacy","Nether Singularity","Eternal Network"}};
 public static final String[] RESET_NAMES={"Momentum","Inheritance","Rebirth Amplifier","Prestige Amplifier","Stratum Exponent","Efficient Memory","Swift Discovery","Patient Industry","Eternal Blueprints","Mechanical Memory","Soul Exchange","Softcap Mastery","Council of Upgrades","Reset Navigator","Infinite Horizon"};
 public static String branch(int u){return BRANCHES[u/5];}
 public static int required(int u){return u%5==0?-1:u-1;}
 public static String resetFormula(int u){return switch(u){case 0->"x(1 + 0.5L) to all production";case 1->"Keep resource discoveries at L >= 1";case 2->"Rebirth strength x(1 + 0.2L)";case 3->"Prestige strength x(1 + 0.2L)";case 4->"+0.002L to the final production exponent";case 5->"Resource costs / (1 + 0.2L)";case 6->"Discovery costs / (1 + 0.3L)";case 7->"Offline: min(100%,75%+2%L); storage min(24h,8h+L h)";case 8->"Preserve first 2L levels of ordinary upgrades";case 9->"Unlock automatic resource purchases";case 10->"Conversion yield x(1 + 0.25L)";case 11->"Softcap power + 0.01L (cap 0.98)";case 12->"All ordinary effects x(1 + 0.05L)";case 13->"Unlock previous-layer reset automation";default->"Softcap start + 3L decades; preserve one lower reset milestone";};}
 private AscensionDefs(){}
}







