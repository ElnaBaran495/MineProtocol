package com.Baran.MineProtocol.weapon;

// 槍・杖・剣・弓の動きの番号。武器種ごとに GROUP 個ずつ使う。形は client/weapon/MotionTable にある（弓だけは BowRender）
public class Motions {

    public static final int GROUP = 20;

    public static final int SPEAR_IDLE = 0, SPEAR_SWEEP = 1, SPEAR_BACK = 2, SPEAR_THRUST = 3, SPEAR_JAB = 4, SPEAR_UPPER = 5, SPEAR_LEAP = 6, SPEAR_DIVE = 7,
            SPEAR_SLAM = 8, SPEAR_THROW = 9, SPEAR_CHARGE = 10, SPEAR_RAISE = 11, SPEAR_BUTT = 12;
    public static final int STAFF_IDLE = 20, STAFF_LOOP_RIGHT = 21, STAFF_LOOP_LEFT = 22, STAFF_LOOP = 23, STAFF_SWEEP = 24, STAFF_DROP = 25, STAFF_PRAY = 26,
            STAFF_PUSH = 27, STAFF_LIFT = 28, STAFF_RISE = 29;
    public static final int SWORD_IDLE = 40, SWORD_SLASH = 41, SWORD_RETURN = 42, SWORD_SWEEP = 43, SWORD_SWEEP_BACK = 44, SWORD_CLEAVE = 45, SWORD_THRUST = 46,
            SWORD_PLANT = 47, SWORD_LIFT = 48, SWORD_RUSH = 49, SWORD_BASH = 50;
    public static final int BOW_IDLE = 60, BOW_SHOT = 61;

    // その番号の動きを使う武器種
    public static WeaponKind kind(int id) {
        return switch (id / GROUP) {
            case 0 -> WeaponKind.SPEAR;
            case 1 -> WeaponKind.STAFF;
            case 2 -> WeaponKind.SWORD;
            default -> WeaponKind.BOW;
        };
    }
}
