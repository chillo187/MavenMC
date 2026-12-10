package net.mavenmc.healthbar.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;
import net.mavenmc.healthbar.bar.BarType;
import net.mavenmc.healthbar.bar.BossColor;
import net.mavenmc.healthbar.bar.BossStyle;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.bar.NameColor;
import net.mavenmc.healthbar.bar.NumberFont;

/**
 * Client settings of True HealthBar, stored in {@code config/true_healthbar.json}. Defaults follow the owner's
 * decisions 2026-12-07 (spec section 11): crosshair target plus recently damaged mobs within 24 blocks; hostile,
 * passive and own pets on, players off; health as {@code 14 / 20}; type 1 like the reference.
 *
 * @param enabled        health bars are drawn
 * @param barType        look of the bar
 * @param scale          size in percent
 * @param offsetX        shift to the side in bar pixels
 * @param offsetY        shift up (positive) or down in bar pixels
 * @param range          how far bars are drawn and how far the crosshair looks for its target (blocks)
 * @param showHovered    show the bar of the entity in the crosshair
 * @param showDamaged    show bars of entities damaged in the last {@link #DAMAGED_SECONDS} seconds
 * @param showAggressive show bars of mobs that are attacking someone
 * @param showAlways     show all bars within range (ignores the three conditions above)
 * @param hostile        hostile mobs get a bar
 * @param passive        passive mobs get a bar
 * @param pets           own tamed animals get a bar
 * @param players        other players get a bar
 * @param self           the own player gets a bar (third person)
 * @param healthText     health as text
 * @param showName       name above the bar
 * @param showBar        the bar itself (off = only text and name)
 * @param drain          the lost part fades out behind the bar
 * @param blacklist      entity ids that never get a bar, separated by commas
 * @param damageNumbers  numbers rise from entities that lose health (spec 13.3)
 * @param playerDamage   numbers also for damage the own player takes
 * @param colorSmall     colour of small hits (below 2), {@code #RRGGBB}
 * @param colorMedium    colour of hits around 8
 * @param colorLarge     colour of big hits (16 and more)
 * @param numbersOwn     numbers for damage the own player deals (melee while attacking, own projectiles)
 * @param numbersOthers  numbers for all other damage (other players, mobs, fire, falling …)
 * @param healingSelf    green numbers when the own player heals
 * @param healingOthers  green numbers when other entities heal
 * @param colorHeal      colour of healing numbers
 * @param numberScale    size of the numbers in percent
 * @param bossScale      size of the boss bars in percent
 * @param bossOffsetY    boss bars moved down (positive) in GUI pixels
 * @param bossText       health text on the boss bar
 * @param bossName       boss name above the bar
 * @param bossStyle      look of the boss bars (vanilla, EEEAB frames, own frames)
 * @param bossHead       head of the boss in the middle of its bar
 * @param bossColor      colour of the boss bars (AUTO = the vanilla colour of each bar)
 * @param bossNameColor  colour of the boss name (AUTO = the colour of the style)
 * @param miniBoss       strong mobs without a boss bar get one while you fight them (HB5)
 * @param miniBossList   entity ids of those mini-bosses, separated by commas
 * @param numberFont     font of the damage numbers (vanilla, blocky, impact)
 * @param numberDecimals damage numbers with one decimal ("4.5") or whole numbers ("5")
 */
public record HealthBarConfig(boolean enabled, BarType barType, int scale, int offsetX, int offsetY, int range,
                              boolean showHovered, boolean showDamaged, boolean showAggressive, boolean showAlways,
                              boolean hostile, boolean passive, boolean pets, boolean players, boolean self,
                              HealthText.Mode healthText, boolean showName, boolean showBar, boolean drain,
                              String blacklist, boolean damageNumbers, boolean playerDamage, String colorSmall,
                              String colorMedium, String colorLarge, boolean numbersOwn, boolean numbersOthers,
                              boolean healingSelf, boolean healingOthers, String colorHeal, int numberScale,
                              int bossScale, int bossOffsetY, HealthText.Mode bossText, boolean bossName,
                              BossStyle bossStyle, boolean bossHead, BossColor bossColor, NameColor bossNameColor,
                              boolean miniBoss, String miniBossList, NumberFont numberFont,
                              boolean numberDecimals) {
    public static final String MOD_ID = "true_healthbar";
    public static final int DAMAGED_SECONDS = 10;
    public static final int MIN_SCALE = 25;
    public static final int MAX_SCALE = 300;
    public static final int MIN_RANGE = 4;
    public static final int MAX_RANGE = 128;
    public static final int MAX_OFFSET = 64;
    public static final int MIN_NUMBER_SCALE = 50;
    public static final int MAX_NUMBER_SCALE = 300;
    public static final int MIN_BOSS_SCALE = 50;
    public static final int MAX_BOSS_SCALE = 200;
    public static final int MIN_BOSS_OFFSET = -10;
    public static final int MAX_BOSS_OFFSET = 200;

    /**
     * Bosses use their boss bar (owner decision B1); the True Weapons training dummy keeps its own numbers (Q11).
     */
    public static final String DEFAULT_BLACKLIST = "minecraft:ender_dragon, minecraft:wither, true_weapons:training_dummy";

    public static final HealthBarConfig DEFAULTS = new HealthBarConfig(true, BarType.TYPE_1, 100, 0, 0, 24,
            true, true, false, false, true, true, true, false, false, HealthText.Mode.VALUE, true, true, true,
            DEFAULT_BLACKLIST, true, false, "#FFAA00", "#FF0000", "#AA0000", true, false, false, false, "#55FF55", 100,
            100, 0, HealthText.Mode.NONE, true, BossStyle.VANILLA, false, BossColor.AUTO,
            NameColor.AUTO, false, "minecraft:warden, minecraft:elder_guardian, minecraft:ravager",
            NumberFont.VANILLA, true);

    /** First half of the fields (a codec group takes at most 16 fields; the JSON stays flat). */
    private record Look(boolean enabled, BarType barType, int scale, int offsetX, int offsetY, HealthText.Mode healthText,
                        boolean showName, boolean showBar, boolean drain, int range) {
    }

    /** Second half of the fields. */
    private record Rules(boolean showHovered, boolean showDamaged, boolean showAggressive, boolean showAlways,
                         boolean hostile, boolean passive, boolean pets, boolean players, boolean self, String blacklist) {
    }

    /** Damage number fields (third group). */
    private record Numbers(boolean damageNumbers, boolean playerDamage, String colorSmall, String colorMedium,
                           String colorLarge, boolean numbersOwn, boolean numbersOthers, boolean healingSelf,
                           boolean healingOthers, String colorHeal, int numberScale, NumberFont numberFont,
                           boolean numberDecimals) {
    }

    private static final Codec<String> COLOR = Codec.STRING.validate(s -> DamageColors.parse(s) >= 0
            ? com.mojang.serialization.DataResult.success(s)
            : com.mojang.serialization.DataResult.error(() -> "not a colour #RRGGBB: " + s));

    /** Number font by name; the removed "outline" font loads as Impact, unknown names as Vanilla. */
    private static final Codec<NumberFont> FONT_CODEC = Codec.STRING.xmap(name -> {
        for (NumberFont font : NumberFont.values()) {
            if (font.name().equalsIgnoreCase(name)) {
                return font;
            }
        }
        return "outline".equalsIgnoreCase(name) ? NumberFont.IMPACT : NumberFont.VANILLA;
    }, font -> font.name().toLowerCase(java.util.Locale.ROOT));

    private static final MapCodec<Numbers> NUMBERS = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "damageNumbers", DEFAULTS.damageNumbers()).forGetter(Numbers::damageNumbers),
            ConfigField.of(Codec.BOOL, "playerDamage", DEFAULTS.playerDamage()).forGetter(Numbers::playerDamage),
            ConfigField.of(COLOR, "colorSmall", DEFAULTS.colorSmall()).forGetter(Numbers::colorSmall),
            ConfigField.of(COLOR, "colorMedium", DEFAULTS.colorMedium()).forGetter(Numbers::colorMedium),
            ConfigField.of(COLOR, "colorLarge", DEFAULTS.colorLarge()).forGetter(Numbers::colorLarge),
            ConfigField.of(Codec.BOOL, "numbersOwn", DEFAULTS.numbersOwn()).forGetter(Numbers::numbersOwn),
            ConfigField.of(Codec.BOOL, "numbersOthers", DEFAULTS.numbersOthers()).forGetter(Numbers::numbersOthers),
            ConfigField.of(Codec.BOOL, "healingSelf", DEFAULTS.healingSelf()).forGetter(Numbers::healingSelf),
            ConfigField.of(Codec.BOOL, "healingOthers", DEFAULTS.healingOthers()).forGetter(Numbers::healingOthers),
            ConfigField.of(COLOR, "colorHeal", DEFAULTS.colorHeal()).forGetter(Numbers::colorHeal),
            ConfigField.of(Codec.intRange(MIN_NUMBER_SCALE, MAX_NUMBER_SCALE), "numberScale", DEFAULTS.numberScale()).forGetter(Numbers::numberScale),
            ConfigField.of(FONT_CODEC, "numberFont", DEFAULTS.numberFont()).forGetter(Numbers::numberFont),
            ConfigField.of(Codec.BOOL, "numberDecimals", DEFAULTS.numberDecimals()).forGetter(Numbers::numberDecimals)
    ).apply(instance, Numbers::new));

    /** Boss bar fields (fourth group). */
    /**
     * Boss style by name; styles removed in HB3d/HB3f fall back (soulfire → inferno, others → vanilla) so an old config
     * file does not fail to load.
     */
    /** Bar type by name; the removed type 15 (HB3e: now the health text "40x" of types 8/9) loads as type 8. */
    private static final Codec<BarType> BAR_TYPE_CODEC = Codec.STRING.xmap(name -> {
        for (BarType type : BarType.values()) {
            if (type.name().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return "type_15".equalsIgnoreCase(name) ? BarType.TYPE_8 : DEFAULTS.barType();
    }, type -> type.name().toLowerCase(java.util.Locale.ROOT));

    private static final Codec<BossStyle> STYLE_CODEC = Codec.STRING.xmap(name -> {
        for (BossStyle style : BossStyle.values()) {
            if (style.name().equalsIgnoreCase(name)) {
                return style;
            }
        }
        return "soulfire".equalsIgnoreCase(name) ? BossStyle.INFERNO : BossStyle.VANILLA;
    }, style -> style.name().toLowerCase(java.util.Locale.ROOT));

    private record Boss(int bossScale, int bossOffsetY, HealthText.Mode bossText, boolean bossName, BossStyle bossStyle,
                        boolean bossHead, BossColor bossColor, NameColor bossNameColor, boolean miniBoss,
                        String miniBossList) {
    }

    private static final MapCodec<Boss> BOSS = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.intRange(MIN_BOSS_SCALE, MAX_BOSS_SCALE), "bossScale", DEFAULTS.bossScale()).forGetter(Boss::bossScale),
            ConfigField.of(Codec.intRange(MIN_BOSS_OFFSET, MAX_BOSS_OFFSET), "bossOffsetY", DEFAULTS.bossOffsetY()).forGetter(Boss::bossOffsetY),
            ConfigField.of(ConfigField.enumCodec(HealthText.Mode.class), "bossText", DEFAULTS.bossText()).forGetter(Boss::bossText),
            ConfigField.of(Codec.BOOL, "bossName", DEFAULTS.bossName()).forGetter(Boss::bossName),
            ConfigField.of(STYLE_CODEC, "bossStyle", DEFAULTS.bossStyle()).forGetter(Boss::bossStyle),
            ConfigField.of(Codec.BOOL, "bossHead", DEFAULTS.bossHead()).forGetter(Boss::bossHead),
            ConfigField.of(ConfigField.enumCodec(BossColor.class), "bossColor", DEFAULTS.bossColor()).forGetter(Boss::bossColor),
            ConfigField.of(ConfigField.enumCodec(NameColor.class), "bossNameColor", DEFAULTS.bossNameColor()).forGetter(Boss::bossNameColor),
            ConfigField.of(Codec.BOOL, "miniBoss", DEFAULTS.miniBoss()).forGetter(Boss::miniBoss),
            ConfigField.of(Codec.string(0, 1024), "miniBossList", DEFAULTS.miniBossList()).forGetter(Boss::miniBossList)
    ).apply(instance, Boss::new));

    private static final MapCodec<Look> LOOK = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "enabled", DEFAULTS.enabled()).forGetter(Look::enabled),
            ConfigField.of(BAR_TYPE_CODEC, "barType", DEFAULTS.barType()).forGetter(Look::barType),
            ConfigField.of(Codec.intRange(MIN_SCALE, MAX_SCALE), "scale", DEFAULTS.scale()).forGetter(Look::scale),
            ConfigField.of(Codec.intRange(-MAX_OFFSET, MAX_OFFSET), "offsetX", DEFAULTS.offsetX()).forGetter(Look::offsetX),
            ConfigField.of(Codec.intRange(-MAX_OFFSET, MAX_OFFSET), "offsetY", DEFAULTS.offsetY()).forGetter(Look::offsetY),
            ConfigField.of(ConfigField.enumCodec(HealthText.Mode.class), "healthText", DEFAULTS.healthText()).forGetter(Look::healthText),
            ConfigField.of(Codec.BOOL, "showName", DEFAULTS.showName()).forGetter(Look::showName),
            ConfigField.of(Codec.BOOL, "showBar", DEFAULTS.showBar()).forGetter(Look::showBar),
            ConfigField.of(Codec.BOOL, "drain", DEFAULTS.drain()).forGetter(Look::drain),
            ConfigField.of(Codec.intRange(MIN_RANGE, MAX_RANGE), "range", DEFAULTS.range()).forGetter(Look::range)
    ).apply(instance, Look::new));

    private static final MapCodec<Rules> RULES = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "showHovered", DEFAULTS.showHovered()).forGetter(Rules::showHovered),
            ConfigField.of(Codec.BOOL, "showDamaged", DEFAULTS.showDamaged()).forGetter(Rules::showDamaged),
            ConfigField.of(Codec.BOOL, "showAggressive", DEFAULTS.showAggressive()).forGetter(Rules::showAggressive),
            ConfigField.of(Codec.BOOL, "showAlways", DEFAULTS.showAlways()).forGetter(Rules::showAlways),
            ConfigField.of(Codec.BOOL, "hostile", DEFAULTS.hostile()).forGetter(Rules::hostile),
            ConfigField.of(Codec.BOOL, "passive", DEFAULTS.passive()).forGetter(Rules::passive),
            ConfigField.of(Codec.BOOL, "pets", DEFAULTS.pets()).forGetter(Rules::pets),
            ConfigField.of(Codec.BOOL, "players", DEFAULTS.players()).forGetter(Rules::players),
            ConfigField.of(Codec.BOOL, "self", DEFAULTS.self()).forGetter(Rules::self),
            ConfigField.of(Codec.string(0, 1024), "blacklist", DEFAULTS.blacklist()).forGetter(Rules::blacklist)
    ).apply(instance, Rules::new));

    public static final Codec<HealthBarConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            LOOK.forGetter(c -> new Look(c.enabled, c.barType, c.scale, c.offsetX, c.offsetY, c.healthText, c.showName,
                    c.showBar, c.drain, c.range)),
            RULES.forGetter(c -> new Rules(c.showHovered, c.showDamaged, c.showAggressive, c.showAlways, c.hostile,
                    c.passive, c.pets, c.players, c.self, c.blacklist)),
            NUMBERS.forGetter(c -> new Numbers(c.damageNumbers, c.playerDamage, c.colorSmall, c.colorMedium, c.colorLarge,
                    c.numbersOwn, c.numbersOthers, c.healingSelf, c.healingOthers, c.colorHeal, c.numberScale,
                    c.numberFont, c.numberDecimals)),
            BOSS.forGetter(c -> new Boss(c.bossScale, c.bossOffsetY, c.bossText, c.bossName, c.bossStyle,
                    c.bossHead, c.bossColor, c.bossNameColor, c.miniBoss,
                    c.miniBossList))
    ).apply(instance, (l, r, n, x) -> new HealthBarConfig(l.enabled(), l.barType(), l.scale(), l.offsetX(), l.offsetY(),
            l.range(), r.showHovered(), r.showDamaged(), r.showAggressive(), r.showAlways(), r.hostile(), r.passive(),
            r.pets(), r.players(), r.self(), l.healthText(), l.showName(), l.showBar(), l.drain(), r.blacklist(),
            n.damageNumbers(), n.playerDamage(), n.colorSmall(), n.colorMedium(), n.colorLarge(), n.numbersOwn(),
            n.numbersOthers(), n.healingSelf(), n.healingOthers(), n.colorHeal(), n.numberScale(), x.bossScale(),
            x.bossOffsetY(), x.bossText(), x.bossName(), x.bossStyle(), x.bossHead(), x.bossColor(),
            x.bossNameColor(), x.miniBoss(), x.miniBossList(), n.numberFont(), n.numberDecimals())));

    public static final ConfigSpec<HealthBarConfig> SPEC = new ConfigSpec<>(MOD_ID, 1, CODEC, DEFAULTS, List.of());

    /** Opens the quick settings screen (key H); set by the client entrypoint (this class has no client access). */
    private static volatile Runnable screenOpener = () -> {
    };

    public static void setScreenOpener(Runnable opener) {
        screenOpener = opener;
    }

    public static final SettingsSchema<HealthBarConfig> SETTINGS = SettingsSchema.builder(HealthBarConfig.class)
            .category("general")
            .action("openScreen", () -> screenOpener.run())
            .toggle("enabled", HealthBarConfig::enabled, (c, v) -> c.with(b -> b.enabled = v))
            .choice("barType", BarType.class, HealthBarConfig::barType, (c, v) -> c.with(b -> b.barType = v))
            .intRange("scale", MIN_SCALE, MAX_SCALE, HealthBarConfig::scale, (c, v) -> c.with(b -> b.scale = v))
            .intRange("offsetX", -MAX_OFFSET, MAX_OFFSET, HealthBarConfig::offsetX, (c, v) -> c.with(b -> b.offsetX = v))
            .intRange("offsetY", -MAX_OFFSET, MAX_OFFSET, HealthBarConfig::offsetY, (c, v) -> c.with(b -> b.offsetY = v))
            .category("show")
            .intRange("range", MIN_RANGE, MAX_RANGE, HealthBarConfig::range, (c, v) -> c.with(b -> b.range = v))
            .toggle("showHovered", HealthBarConfig::showHovered, (c, v) -> c.with(b -> b.showHovered = v))
            .toggle("showDamaged", HealthBarConfig::showDamaged, (c, v) -> c.with(b -> b.showDamaged = v))
            .toggle("showAggressive", HealthBarConfig::showAggressive, (c, v) -> c.with(b -> b.showAggressive = v))
            .toggle("showAlways", HealthBarConfig::showAlways, (c, v) -> c.with(b -> b.showAlways = v))
            .category("who")
            .toggle("hostile", HealthBarConfig::hostile, (c, v) -> c.with(b -> b.hostile = v))
            .toggle("passive", HealthBarConfig::passive, (c, v) -> c.with(b -> b.passive = v))
            .toggle("pets", HealthBarConfig::pets, (c, v) -> c.with(b -> b.pets = v))
            .toggle("players", HealthBarConfig::players, (c, v) -> c.with(b -> b.players = v))
            .toggle("self", HealthBarConfig::self, (c, v) -> c.with(b -> b.self = v))
            .text("blacklist", 1024, HealthBarConfig::blacklist, (c, v) -> c.with(b -> b.blacklist = v))
            .category("content")
            .choice("healthText", HealthText.Mode.class, HealthBarConfig::healthText, (c, v) -> c.with(b -> b.healthText = v))
            .toggle("showName", HealthBarConfig::showName, (c, v) -> c.with(b -> b.showName = v))
            .toggle("showBar", HealthBarConfig::showBar, (c, v) -> c.with(b -> b.showBar = v))
            .toggle("drain", HealthBarConfig::drain, (c, v) -> c.with(b -> b.drain = v))
            .category("numbers")
            .toggle("damageNumbers", HealthBarConfig::damageNumbers, (c, v) -> c.with(b -> b.damageNumbers = v))
            .toggle("numbersOwn", HealthBarConfig::numbersOwn, (c, v) -> c.with(b -> b.numbersOwn = v))
            .toggle("numbersOthers", HealthBarConfig::numbersOthers, (c, v) -> c.with(b -> b.numbersOthers = v))
            .toggle("playerDamage", HealthBarConfig::playerDamage, (c, v) -> c.with(b -> b.playerDamage = v))
            .toggle("healingSelf", HealthBarConfig::healingSelf, (c, v) -> c.with(b -> b.healingSelf = v))
            .toggle("healingOthers", HealthBarConfig::healingOthers, (c, v) -> c.with(b -> b.healingOthers = v))
            .intRange("numberScale", MIN_NUMBER_SCALE, MAX_NUMBER_SCALE, HealthBarConfig::numberScale, (c, v) -> c.with(b -> b.numberScale = v))
            .choice("numberFont", NumberFont.class, HealthBarConfig::numberFont, (c, v) -> c.with(b -> b.numberFont = v))
            .toggle("numberDecimals", HealthBarConfig::numberDecimals, (c, v) -> c.with(b -> b.numberDecimals = v))
            .text("colorSmall", 7, HealthBarConfig::colorSmall, (c, v) -> c.with(b -> b.colorSmall = v))
            .text("colorMedium", 7, HealthBarConfig::colorMedium, (c, v) -> c.with(b -> b.colorMedium = v))
            .text("colorLarge", 7, HealthBarConfig::colorLarge, (c, v) -> c.with(b -> b.colorLarge = v))
            .text("colorHeal", 7, HealthBarConfig::colorHeal, (c, v) -> c.with(b -> b.colorHeal = v))
            .category("boss")
            .intRange("bossScale", MIN_BOSS_SCALE, MAX_BOSS_SCALE, HealthBarConfig::bossScale, (c, v) -> c.with(b -> b.bossScale = v))
            .intRange("bossOffsetY", MIN_BOSS_OFFSET, MAX_BOSS_OFFSET, HealthBarConfig::bossOffsetY, (c, v) -> c.with(b -> b.bossOffsetY = v))
            .choice("bossText", HealthText.Mode.class, HealthBarConfig::bossText, (c, v) -> c.with(b -> b.bossText = v))
            .toggle("bossName", HealthBarConfig::bossName, (c, v) -> c.with(b -> b.bossName = v))
            .choice("bossStyle", BossStyle.class, HealthBarConfig::bossStyle, (c, v) -> c.with(b -> b.bossStyle = v))
            .toggle("bossHead", HealthBarConfig::bossHead, (c, v) -> c.with(b -> b.bossHead = v))
            .choice("bossNameColor", NameColor.class, HealthBarConfig::bossNameColor, (c, v) -> c.with(b -> b.bossNameColor = v))
            .choice("bossColor", BossColor.class, HealthBarConfig::bossColor, (c, v) -> c.with(b -> b.bossColor = v))
            .toggle("miniBoss", HealthBarConfig::miniBoss, (c, v) -> c.with(b -> b.miniBoss = v))
            .text("miniBossList", 1024, HealthBarConfig::miniBossList, (c, v) -> c.with(b -> b.miniBossList = v))
            .build();

    /** Entity ids of the block list, trimmed and in lower case. */
    public Set<String> blacklistIds() {
        return ids(blacklist);
    }

    /** Entity ids of the mini-boss list, trimmed and in lower case. */
    public Set<String> miniBossIds() {
        return ids(miniBossList);
    }

    private static Set<String> ids(String list) {
        return Arrays.stream(list.split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .map(s -> s.contains(":") ? s : "minecraft:" + s)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Mutable copy for changing single fields. */
    public static final class Builder {
        public boolean enabled;
        public BarType barType;
        public int scale;
        public int offsetX;
        public int offsetY;
        public int range;
        public boolean showHovered;
        public boolean showDamaged;
        public boolean showAggressive;
        public boolean showAlways;
        public boolean hostile;
        public boolean passive;
        public boolean pets;
        public boolean players;
        public boolean self;
        public HealthText.Mode healthText;
        public boolean showName;
        public boolean showBar;
        public boolean drain;
        public String blacklist;
        public boolean damageNumbers;
        public boolean playerDamage;
        public String colorSmall;
        public String colorMedium;
        public String colorLarge;
        public boolean numbersOwn;
        public boolean numbersOthers;
        public boolean healingSelf;
        public boolean healingOthers;
        public String colorHeal;
        public int numberScale;
        public int bossScale;
        public int bossOffsetY;
        public HealthText.Mode bossText;
        public boolean bossName;
        public BossStyle bossStyle;
        public boolean bossHead;
        public BossColor bossColor;
        public NameColor bossNameColor;
        public boolean miniBoss;
        public String miniBossList;
        public NumberFont numberFont;
        public boolean numberDecimals;

        Builder(HealthBarConfig c) {
            enabled = c.enabled;
            barType = c.barType;
            scale = c.scale;
            offsetX = c.offsetX;
            offsetY = c.offsetY;
            range = c.range;
            showHovered = c.showHovered;
            showDamaged = c.showDamaged;
            showAggressive = c.showAggressive;
            showAlways = c.showAlways;
            hostile = c.hostile;
            passive = c.passive;
            pets = c.pets;
            players = c.players;
            self = c.self;
            healthText = c.healthText;
            showName = c.showName;
            showBar = c.showBar;
            drain = c.drain;
            blacklist = c.blacklist;
            damageNumbers = c.damageNumbers;
            playerDamage = c.playerDamage;
            colorSmall = c.colorSmall;
            colorMedium = c.colorMedium;
            colorLarge = c.colorLarge;
            numbersOwn = c.numbersOwn;
            numbersOthers = c.numbersOthers;
            healingSelf = c.healingSelf;
            healingOthers = c.healingOthers;
            colorHeal = c.colorHeal;
            numberScale = c.numberScale;
            bossScale = c.bossScale;
            bossOffsetY = c.bossOffsetY;
            bossText = c.bossText;
            bossName = c.bossName;
            bossStyle = c.bossStyle;
            bossHead = c.bossHead;
            bossColor = c.bossColor;
            bossNameColor = c.bossNameColor;
            miniBoss = c.miniBoss;
            miniBossList = c.miniBossList;
            numberFont = c.numberFont;
            numberDecimals = c.numberDecimals;
        }

        HealthBarConfig build() {
            return new HealthBarConfig(enabled, barType, Math.clamp(scale, MIN_SCALE, MAX_SCALE),
                    Math.clamp(offsetX, -MAX_OFFSET, MAX_OFFSET), Math.clamp(offsetY, -MAX_OFFSET, MAX_OFFSET),
                    Math.clamp(range, MIN_RANGE, MAX_RANGE), showHovered, showDamaged, showAggressive, showAlways,
                    hostile, passive, pets, players, self, healthText, showName, showBar, drain, blacklist,
                    damageNumbers, playerDamage, color(colorSmall, DEFAULTS.colorSmall),
                    color(colorMedium, DEFAULTS.colorMedium), color(colorLarge, DEFAULTS.colorLarge), numbersOwn,
                    numbersOthers, healingSelf, healingOthers, color(colorHeal, DEFAULTS.colorHeal),
                    Math.clamp(numberScale, MIN_NUMBER_SCALE, MAX_NUMBER_SCALE),
                    Math.clamp(bossScale, MIN_BOSS_SCALE, MAX_BOSS_SCALE),
                    Math.clamp(bossOffsetY, MIN_BOSS_OFFSET, MAX_BOSS_OFFSET), bossText, bossName,
                    bossStyle == null ? DEFAULTS.bossStyle : bossStyle, bossHead,
                    bossColor == null ? DEFAULTS.bossColor : bossColor,
                    bossNameColor == null ? DEFAULTS.bossNameColor : bossNameColor, miniBoss,
                    miniBossList == null ? DEFAULTS.miniBossList : miniBossList,
                    numberFont == null ? DEFAULTS.numberFont : numberFont, numberDecimals);
        }

        /** A typed colour that is not {@code #RRGGBB} keeps the default. */
        private static String color(String value, String fallback) {
            return value != null && DamageColors.parse(value) >= 0 ? value.trim().toUpperCase(Locale.ROOT) : fallback;
        }
    }

    /** Copy with the boss bar settings back to the defaults, the rest unchanged. */
    public HealthBarConfig resetBoss() {
        HealthBarConfig d = DEFAULTS;
        return with(b -> {
            b.bossScale = d.bossScale;
            b.bossOffsetY = d.bossOffsetY;
            b.bossText = d.bossText;
            b.bossName = d.bossName;
            b.bossStyle = d.bossStyle;
            b.bossHead = d.bossHead;
            b.bossColor = d.bossColor;
            b.bossNameColor = d.bossNameColor;
            b.miniBoss = d.miniBoss;
            b.miniBossList = d.miniBossList;
        });
    }

    /** Copy with the health bar settings back to the defaults, damage numbers and boss bars unchanged. */
    public HealthBarConfig resetBars() {
        HealthBarConfig d = DEFAULTS;
        return d.with(b -> {
            b.bossScale = bossScale;
            b.bossOffsetY = bossOffsetY;
            b.bossText = bossText;
            b.bossName = bossName;
            b.bossStyle = bossStyle;
            b.bossHead = bossHead;
            b.bossColor = bossColor;
            b.bossNameColor = bossNameColor;
            b.miniBoss = miniBoss;
            b.miniBossList = miniBossList;
            b.damageNumbers = damageNumbers;
            b.playerDamage = playerDamage;
            b.colorSmall = colorSmall;
            b.colorMedium = colorMedium;
            b.colorLarge = colorLarge;
            b.numbersOwn = numbersOwn;
            b.numbersOthers = numbersOthers;
            b.healingSelf = healingSelf;
            b.healingOthers = healingOthers;
            b.colorHeal = colorHeal;
            b.numberScale = numberScale;
        });
    }

    /** Copy with the damage number settings back to the defaults, health bars unchanged. */
    public HealthBarConfig resetNumbers() {
        HealthBarConfig d = DEFAULTS;
        return with(b -> {
            b.damageNumbers = d.damageNumbers;
            b.playerDamage = d.playerDamage;
            b.colorSmall = d.colorSmall;
            b.colorMedium = d.colorMedium;
            b.colorLarge = d.colorLarge;
            b.numbersOwn = d.numbersOwn;
            b.numbersOthers = d.numbersOthers;
            b.healingSelf = d.healingSelf;
            b.healingOthers = d.healingOthers;
            b.colorHeal = d.colorHeal;
            b.numberScale = d.numberScale;
            b.numberFont = d.numberFont;
            b.numberDecimals = d.numberDecimals;
        });
    }

    /** Copy with some fields changed. */
    public HealthBarConfig with(java.util.function.Consumer<Builder> change) {
        Builder builder = new Builder(this);
        change.accept(builder);
        return builder.build();
    }
}
