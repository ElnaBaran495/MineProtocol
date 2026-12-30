package com.Baran.MineProtocol.weapon;

import com.Baran.MineProtocol.imagine.ImagineAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

// アビリティプラグの種類。値は G1〜G4（スキル系は G1〜G3）、cost は G1・G2 で使うソケットの数（G3以上はどれも2）
public enum PlugType {
    // 単体ステータス系（記念品交換所）
    SEIMEI("seimei", 1, 0xFF5C6C, stat(() -> Attributes.MAX_HEALTH, false, 2, 4, 8, 12)),
    KIAI("kiai", 1, 0x7FD36B, stat(ImagineAttributes.HUNGER_REDUCTION::get, true, 0.10D, 0.15D, 0.30D, 0.45D)),
    YUMO("yumo", 1, 0xFF8A2A, stat(() -> Attributes.ATTACK_DAMAGE, false, 1, 2, 4, 6)),
    FUKUTSU("fukutsu", 1, 0x4C8DFF, stat(() -> Attributes.ARMOR, false, 1, 2, 4, 6)),

    // 複合ステータス系（虎の巻）
    HAGANE("hagane", 2, 0xB58CFF, hp(), armor()),
    SEIZON("seizon", 2, 0xFF9EC4, hp(), heal()),
    SHISHI("shishi", 2, 0xFFC93C, hp(), attack()),
    SENSHI("senshi", 2, 0xE04FA0, attack(), armor()),
    SHUGOSHA("shugosha", 2, 0x3CD6C4, armor(), heal()),
    // 片方が大きく上がり、もう片方が下がるもの
    KEISEN("keisen", 1, 0xC23B4E, stat(() -> Attributes.MAX_HEALTH, false, 4, 6, 14, 18), attackDown()),
    KAKAN("kakan", 1, 0xFF5A1F, attackUp(), stat(() -> Attributes.MAX_HEALTH, false, -2, -4, -6, -8)),
    MOSHIN("moshin", 1, 0xD9A21B, attackUp(), stat(() -> Attributes.ARMOR, false, -2, -4, -6, -8)),
    TEPPEKI("teppeki", 1, 0x6F86A8, stat(() -> Attributes.ARMOR, false, 2, 3, 7, 9), attackDown()),
    PARAMEDIC("paramedic", 1, 0x8CEBB0, stat(ImagineAttributes.HEAL_BONUS::get, true, 0.20D, 0.30D, 0.60D, 0.80D), attackDown()),

    // スキル系（クエストの報酬だけ）。強撃は威力、短縮はクールタイム
    SHIELD_CHARGE("shield_charge", WeaponKind.SWORD, 0, true),
    CRESCENT_LIGHT("crescent_light", WeaponKind.SWORD, 1, true),
    RAMPART("rampart", WeaponKind.SWORD, 2, false),
    BIND_SLASH("bind_slash", WeaponKind.SWORD, 3, true),
    STORM_RUSH("storm_rush", WeaponKind.AXE, 0, true),
    DRAIN_SPIRAL("drain_spiral", WeaponKind.AXE, 1, true),
    WAR_CRY("war_cry", WeaponKind.AXE, 2, false),
    DESPERADO("desperado", WeaponKind.AXE, 3, true),
    STRIKE_ARROW("strike_arrow", WeaponKind.BOW, 0, true),
    LETHAL_SHOWER("lethal_shower", WeaponKind.BOW, 1, true),
    SHOCK_WAVE("shock_wave", WeaponKind.BOW, 2, true),
    TWIN_FLASH("twin_flash", WeaponKind.BOW, 3, false),
    LIGHTNING("lightning", WeaponKind.STAFF, 0, true),
    CONCENTRATE("concentrate", WeaponKind.STAFF, 1, false),
    ICICLE("icicle", WeaponKind.STAFF, 2, true),
    BLIZZARD("blizzard", WeaponKind.STAFF, 3, true),
    STRIKE_FALL("strike_fall", WeaponKind.HAMMER, 0, true),
    ROCK_BODY("rock_body", WeaponKind.HAMMER, 1, false),
    DUST_VORTEX("dust_vortex", WeaponKind.HAMMER, 2, true),
    GRAVITY_DRIVE("gravity_drive", WeaponKind.HAMMER, 3, false),
    RAPID_SPEAR("rapid_spear", WeaponKind.SPEAR, 0, true),
    UPPER_DANCE("upper_dance", WeaponKind.SPEAR, 1, true),
    GRAND_PILE("grand_pile", WeaponKind.SPEAR, 2, true),
    STAB_IMPACT("stab_impact", WeaponKind.SPEAR, 3, false),
    BREAKDOWN("breakdown", WeaponKind.GUITAR, 0, true),
    AUDIO_AGGRESS("audio_aggress", WeaponKind.GUITAR, 1, true),
    REVERB_HEAL("reverb_heal", WeaponKind.GUITAR, 2, false),
    BRAVE_NOTE("brave_note", WeaponKind.GUITAR, 3, false),
    // どの武器にも着けられ、スキル全部に効く（記念品交換所）。1つだけに効くものより弱い
    ALL_POWER("all_power", null, PlugType.ALL, true),
    ALL_SUPPORT("all_support", null, PlugType.ALL, false);

    // スキル全部に効くプラグの、skill の値
    public static final int ALL = -2;

    public static final int MAX_GRADE = 4;
    private static final double[] POWER = {0.15D, 0.20D, 0.45D}, COOLDOWN = {0.10D, 0.15D, 0.30D};
    private static final double[] ALL_POWERS = {0.08D, 0.12D, 0.25D}, ALL_COOLDOWNS = {0.06D, 0.10D, 0.20D};

    public enum Group { SINGLE, COMPOSITE, SKILL }

    public record Stat(Supplier<Attribute> attribute, boolean percent, double[] values) {
        public double value(int grade) {
            return values[Math.max(1, Math.min(grade, MAX_GRADE)) - 1];
        }
    }

    public final String id;
    private final int cost;
    public final int color;
    public final List<Stat> stats;
    public final Group group;
    public final int maxGrade;
    // スキル系だけが使う。kind は着けられる武器種（null ならどれでも）、skill は 0〜3、power が true なら強撃、false なら短縮
    public final WeaponKind kind;
    public final int skill;
    public final boolean power;

    PlugType(String id, int cost, int color, Stat... stats) {
        this.id = id;
        this.cost = cost;
        this.color = color;
        this.stats = List.of(stats);
        this.group = stats.length == 1 ? Group.SINGLE : Group.COMPOSITE;
        this.maxGrade = 4;
        this.kind = null;
        this.skill = -1;
        this.power = false;
    }

    PlugType(String id, WeaponKind kind, int skill, boolean power) {
        this.id = id;
        this.cost = 1;
        this.color = skill == ALL ? power ? 0xFF8A5C : 0x8FE0FF : power ? 0xE8483C : 0x35B7F0;
        this.stats = List.of();
        this.group = Group.SKILL;
        this.maxGrade = 3;
        this.kind = kind;
        this.skill = skill;
        this.power = power;
    }

    // 使うソケットの数。G3以上は必ず2つ使う
    public int cost(int grade) {
        return grade >= 3 ? 2 : cost;
    }

    public static List<PlugType> of(Group group) {
        return Arrays.stream(values()).filter(t -> t.group == group).toList();
    }

    // スキル系の値。0.15 なら、強撃は威力+15%、短縮はクールタイム-15%
    public double skillValue(int grade) {
        return group != Group.SKILL ? 0.0D : (skill == ALL ? power ? ALL_POWERS : ALL_COOLDOWNS : power ? POWER : COOLDOWN)[Math.max(1, Math.min(grade, maxGrade)) - 1];
    }

    private static Stat stat(Supplier<Attribute> attribute, boolean percent, double... values) {
        return new Stat(attribute, percent, values);
    }

    private static Stat hp() {
        return stat(() -> Attributes.MAX_HEALTH, false, 2, 4, 6, 8);
    }

    private static Stat attack() {
        return stat(() -> Attributes.ATTACK_DAMAGE, false, 1, 2, 3, 4);
    }

    private static Stat armor() {
        return stat(() -> Attributes.ARMOR, false, 1, 2, 3, 4);
    }

    private static Stat heal() {
        return stat(ImagineAttributes.HEAL_BONUS::get, true, 0.10D, 0.15D, 0.20D, 0.30D);
    }

    private static Stat attackUp() {
        return stat(() -> Attributes.ATTACK_DAMAGE, false, 2, 3, 7, 9);
    }

    private static Stat attackDown() {
        return stat(() -> Attributes.ATTACK_DAMAGE, false, -1, -1, -2, -2);
    }

    // 「+2 最大体力」のような文
    public static Component describe(Stat stat, int grade) {
        double v = stat.value(grade);
        String number = stat.percent() ? Math.round(v * 100) + "%" : String.valueOf((int) v);
        return Component.literal((v < 0 ? "" : "+") + number + " ").append(Component.translatable(stat.attribute().get().getDescriptionId()));
    }

    public static AttributeModifier.Operation operation() {
        return AttributeModifier.Operation.ADDITION;
    }

    public static PlugType byId(String id) {
        for (PlugType t : values()) if (t.id.equals(id)) return t;
        return null;
    }
}
