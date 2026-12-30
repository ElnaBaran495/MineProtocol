package com.Baran.MineProtocol.weapon;

// 武器種。mult は攻撃力の倍率、speed は1秒間に振れる回数、skills は4つのスキルのID
public enum WeaponKind {
    SWORD("sword", 1.0D, 1.6D, "shield_charge", "crescent_light", "rampart", "bind_slash"),
    AXE("axe", 0.6D, 2.8D, "storm_rush", "drain_spiral", "war_cry", "desperado"),
    BOW("bow", 1.0D, 1.6D, "strike_arrow", "lethal_shower", "shock_wave", "twin_flash"),
    STAFF("staff", 0.8D, 1.2D, "lightning", "concentrate", "icicle", "blizzard"),
    HAMMER("hammer", 1.8D, 0.8D, "strike_fall", "rock_body", "dust_vortex", "gravity_drive"),
    SPEAR("spear", 0.9D, 1.5D, "rapid_spear", "upper_dance", "grand_pile", "stab_impact"),
    GUITAR("guitar", 0.9D, 1.6D, "breakdown", "audio_aggress", "reverb_heal", "brave_note");

    public final String id;
    public final double mult;
    public final double speed;
    public final String[] skills;
    // 追加スキル（最初の4つと同じで、最初から使える）。番号は EXTRA から（4は右クリック、5は必殺技がクールタイムに使っている）
    public static final int EXTRA = 6;
    public final String[] extras;

    WeaponKind(String id, double mult, double speed, String... skills) {
        this.id = id;
        this.mult = mult;
        this.speed = speed;
        this.skills = skills;
        this.extras = extras(id);
    }

    private static String[] extras(String id) {
        return switch (id) {
            case "sword" -> new String[]{"celest_pillar", "enhance_circle", "shield_dash", "sunrise_charge", "regeneration", "brow_beat", "taunt", "fortress", "hate_collect"};
            case "axe" -> new String[]{"fall_impact", "cross_blood", "brutal_blow", "burning_rush", "soul_ripper", "crimson_blow", "blood_axe", "lava_impact", "ignition"};
            case "bow" -> new String[]{"stampede_arrow", "hunter_spirit", "ground_break", "dust_force", "hypno_blast", "healing_arrow", "resonance_shot", "refresh_area", "sagittarius"};
            case "staff" -> new String[]{"fire_blast", "ice_shard", "flame_grenade", "thunder_mine", "blaze_blast", "thunder_sphere", "follow_bullet", "arc_bullet", "engram_upper"};
            case "hammer" -> new String[]{"hammer_throw", "boost_smash", "anchor_dive", "storm_wall", "grand_strike", "cure_cartridge", "heavy_snipe", "over_reload", "fast_draw"};
            case "spear" -> new String[]{"hunting_zone", "mark_trigger", "prepare_mode", "thrust_bolt", "cruel_thrust", "grand_spark", "rapid_spark", "tornado_spin", "resonance_spear"};
            case "guitar" -> new String[]{"bind_rock", "medical_chord", "routers_song", "stun_wave", "halcyon_note", "solid_gain", "spirit_charge", "calm_lullaby", "breaking_beat"};
            default -> new String[0];
        };
    }

    // スキルの番号（0〜3 は最初からキーに置いてあるもの、6〜 は追加スキル）とIDの変換
    public String skill(int index) {
        return index < skills.length ? skills[index] : extras[index - EXTRA];
    }

    // その番号のスキルがなければ false
    public boolean has(int index) {
        return index >= 0 && index < skills.length || index >= EXTRA && index < EXTRA + extras.length;
    }

    public int index(String skill) {
        for (int i = 0; i < EXTRA + extras.length; i++) if (has(i) && skill(i).equals(skill)) return i;
        return -1;
    }

    // ベーススキル（0：左クリック、1：右クリック）を強化するときのID
    public String base(int button) {
        return id + (button == 0 ? "_left" : "_right");
    }

    // 攻撃ではなく、自分や味方を助けるスキルか（「サポート短縮」のプラグが効くもの）
    public boolean support(int skill) {
        return switch (this) {
            case SWORD -> skill == 2 || skill == 7 || skill == 10 || skill == 12 || skill == 13;
            case AXE -> skill == 2 || skill == 12 || skill == 14;
            case BOW -> skill == 3 || skill == 7 || skill == 11 || skill == 13 || skill == 14;
            case STAFF -> skill == 1 || skill == 11 || skill == 12;
            case HAMMER -> skill == 1 || skill == 11 || skill == 13;
            case SPEAR -> skill == 6 || skill == 7 || skill == 8;
            case GUITAR -> skill == 2 || skill == 3 || skill == 7 || skill == 8 || skill == 10 || skill == 11 || skill == 12;
        };
    }

    // 必殺技のID
    public String ult() {
        return switch (this) {
            case SWORD -> "glitter_mode";
            case AXE -> "vortex_impact";
            case BOW -> "mortal_gravity";
            case STAFF -> "meteor_inferno";
            case HAMMER -> "grand_buster";
            case SPEAR -> "end_of_javelin";
            case GUITAR -> "cadenza";
        };
    }

    // 0.5きざみに丸めた攻撃力
    public double attack(WeaponSeries series) {
        return Math.round(series.attack * mult * 2.0D) / 2.0D;
    }

    // 左クリックで、バニラの殴る動きを使わない武器（弓と杖は撃つ。ギターは近くの敵をまとめて殴る）
    public boolean ranged() {
        return this == BOW || this == STAFF || this == GUITAR;
    }

    // スキルで減るゲージ（杖はEP、ハンマーはカートリッジ）。grade はそのスキルの段階、branch は 1 がα、2 がβ
    public int cost(int skill, int grade, int branch) {
        return switch (this) {
            case STAFF -> switch (skill) {
                case 0 -> branch == 1 ? 10 : 12;
                case 2, 7 -> 25;                    // アイシクル、アイスシャード
                case 6 -> branch == 1 ? 20 : 25;    // ファイアブラスト
                case 8, 13 -> 30;                   // フレイムグレネード、アークバレット
                case 9 -> 20;                       // サンダーマイン
                case 10 -> 5;                       // ブレイズブラスト（あとは燃やしている間に減る）
                default -> 0;
            };
            case HAMMER -> switch (skill) {
                case 0, 3 -> 3;
                case 2 -> grade >= 4 ? 2 : 3;
                case 6, 10 -> 2;                    // ハンマースロー、グランドストライク
                case 7, 9 -> 1;                     // ブーストスマッシュ、ストームウォール
                case 8 -> branch == 2 ? 1 : 2;      // アンカーダイブ
                case 12 -> branch == 2 ? 7 : 5;     // ヘヴィスナイプ
                case 14 -> branch == 1 ? 1 : 3;     // ファストドロウ
                default -> 0;                       // ロックボディと、弾を込めるスキル
            };
            default -> 0;
        };
    }
}
