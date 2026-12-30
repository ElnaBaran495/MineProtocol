package com.Baran.MineProtocol.weapon;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

import java.util.List;

// ギターの曲。音はバニラの音符ブロックだけ。メロディはどれもオリジナルで、全部同じ調なので、続けて弾いても音がぶつからない。
// 数字は音符ブロックの高さ（0〜24）、「-」は休み、「+」でつなぐと和音。ドラムは「x」のところで鳴る。
// 1つの音の長さは、曲ごとの最初の数字（ティック）。直したいときは、このファイルの文字だけを変えればよい
public class GuitarMusic {

    public record Part(Holder<SoundEvent> instrument, float volume, int[][] notes) {
    }

    public record Song(int step, List<Part> parts) {
        // 曲の長さ（ティック）
        public int length() {
            return step * parts.stream().mapToInt(p -> p.notes.length).max().orElse(0);
        }
    }

    private static final Holder<SoundEvent> GUITAR = SoundEvents.NOTE_BLOCK_GUITAR, BASS = SoundEvents.NOTE_BLOCK_BASS, PLING = SoundEvents.NOTE_BLOCK_PLING, BIT = SoundEvents.NOTE_BLOCK_BIT,
            HARP = SoundEvents.NOTE_BLOCK_HARP, CHIME = SoundEvents.NOTE_BLOCK_CHIME, BELL = SoundEvents.NOTE_BLOCK_BELL,
            KICK = SoundEvents.NOTE_BLOCK_BASEDRUM, SNARE = SoundEvents.NOTE_BLOCK_SNARE, HAT = SoundEvents.NOTE_BLOCK_HAT;

    // ---------- 左クリック ----------
    // 4段で1小節。続けて殴ると、4小節の曲になって最初に戻る
    public static final Song[][] COMBO = {
            bar("0", "12 15", "19 17", "15 17", "7+12+19"),
            bar("8", "20 19", "15 12", "15 19", "8+15+20"),
            bar("3", "22 19", "15 19", "22 24", "10+15+22"),
            bar("10", "17 19", "22 19", "17 14", "10+17+22")
    };
    // 長押し。押し続けると、同じ流れで和音が変わる
    public static final Song[] STRUM = {strum("0+7+12", "0"), strum("8+12+15", "8"), strum("3+10+15", "3"), strum("5+10+17", "10")};

    // ---------- スキル ----------
    public static final Song BREAK_FIRST = song(2, part(GUITAR, 0.9F, "0+7 - 0+7"), part(BASS, 0.9F, "0"), part(KICK, 0.9F, "x"));
    public static final Song BREAK_SECOND = song(2, part(GUITAR, 1.0F, "3+10 5+12 0+7+12 - 0+7+12"), part(BASS, 1.0F, "3 5 0"), part(KICK, 1.0F, "x - x"), part(SNARE, 0.8F, "- - x"));
    public static final Song AUDIO = song(2, part(GUITAR, 1.0F, "0+7+12 - 0+7+12 3+10+15 - 0+7+12 - -"), part(PLING, 0.5F, "12 15 19 24"), part(BASS, 1.0F, "0 - 0 3 - 0"), part(KICK, 1.0F, "x - x - - x"), part(SNARE, 0.7F, "- - - x"));
    // 音の波が続く間、1秒に1つずつ鳴らす
    public static final Song[] AUDIO_ZONE = {
            song(5, part(GUITAR, 0.6F, "12 19 15 19"), part(BASS, 0.7F, "0 - 0"), part(KICK, 0.7F, "x - x"), part(HAT, 0.4F, "- x - x")),
            song(5, part(GUITAR, 0.6F, "15 20 15 12"), part(BASS, 0.7F, "8 - 8"), part(KICK, 0.7F, "x - x"), part(HAT, 0.4F, "- x - x")),
            song(5, part(GUITAR, 0.6F, "15 22 19 22"), part(BASS, 0.7F, "3 - 3"), part(KICK, 0.7F, "x - x"), part(HAT, 0.4F, "- x - x")),
            song(5, part(GUITAR, 0.6F, "17 22 17 14"), part(BASS, 0.7F, "10 - 10"), part(KICK, 0.7F, "x - x"), part(HAT, 0.4F, "- x - x"))
    };
    public static final Song REVERB = song(2, part(HARP, 0.8F, "8 12 15 20 24"), part(CHIME, 0.4F, "- - - - 12"));
    // 回復エリアが光るたびに1つ
    public static final Song[] REVERB_ZONE = {song(3, part(HARP, 0.7F, "8+15 12 20 15")), song(3, part(HARP, 0.7F, "10+17 14 22 17")), song(3, part(HARP, 0.7F, "3+10 7 15 19")), song(3, part(HARP, 0.7F, "3+10+15 - 22"), part(CHIME, 0.4F, "- - 15"))};
    // ここからの演奏スキルは48ティック。12ティックごとに効果が出る
    public static final Song BRAVE = song(3, part(GUITAR, 0.9F, "12 - 15 17 20 - 19 15 19 - 22 19 17 14 17 22 24+12"), part(PLING, 0.35F, "- - - - 12 - - - 15 - - - 10 - 14 - 12+19"),
            part(BASS, 0.9F, "0 - 0 0 8 - 8 8 3 - 3 3 10 - 10 10 0"), part(KICK, 0.9F, "x - - x x - - x x - - x x - x - x"), part(SNARE, 0.6F, "- - x - - - x - - - x - - x x x x"));
    public static final Song ROUTERS = song(3, part(GUITAR, 0.8F, "12 - - 15 - 17 - 12 - 10 - 12 15 - 17 15 12"), part(BASS, 1.0F, "0 - 7 10 8 - 12 15 3 - 7 10 10 - 14 11 0"),
            part(BIT, 0.25F, "- 19+22 - - - 15+20 - - - 15+19 - - - 14+17 - - 15+19"), part(HAT, 0.5F, "x - x x x - x x x - x x x - x x x"), part(SNARE, 0.5F, "- - - - x - - - - - - - x - - - x"), part(KICK, 0.8F, "x - - - - - - x x - - - - - - x x"));
    public static final Song HALCYON = song(3, part(HARP, 0.8F, "8 12 15 20 10 14 17 22 7 10 14 19 0 7 12 15 19+24"), part(CHIME, 0.35F, "- - - 15 - - - 17 - - - 14 - - - - 12"), part(BASS, 0.6F, "8 - - - 10 - - - 7 - - - 0 - - - 0"));
    public static final Song BREAKING = song(3, part(GUITAR, 1.0F, "0+7 0 12 0 0+7 15 0 17 0+7 0 18 17 15 12 10 12 0+7+12"), part(BASS, 1.0F, "0 0 0 0 0 0 0 0 3 3 3 3 8 8 10 10 0"),
            part(KICK, 1.0F, "x - - x x - x - x - - x x - x x x"), part(SNARE, 0.8F, "- - x - - - x - - - x - - x - x x"), part(HAT, 0.4F, "x x x x x x x x x x x x x x x x"));
    public static final Song LULLABY = song(4, part(CHIME, 0.5F, "19 - 15 17 - 12 15 - 10 12 - - 7"), part(HARP, 0.5F, "3 10 - 8 15 - 8 12 - 0 7 12 0"));
    public static final Song MEDICAL = song(2, part(HARP, 0.8F, "3 7 10 15 19 22"), part(BELL, 0.3F, "- - - 3 - 10"));
    public static final Song SOLID = song(3, part(GUITAR, 0.9F, "0+7 - 0+7 3+10 5+12 - 0+7+12"), part(BIT, 0.3F, "12 - 12 15 17 - 19+24"), part(BASS, 1.0F, "0 - 0 3 5 - 0"), part(KICK, 0.9F, "x - x x x - x"), part(SNARE, 0.6F, "- - - - x x x"));
    public static final Song STUN = song(1, part(BIT, 0.5F, "24 - 18 - 24 - 18 - 12"), part(GUITAR, 0.9F, "6+12 - - - 6+12"), part(SNARE, 0.7F, "x"));
    public static final Song CHARGE = song(2, part(GUITAR, 0.8F, "0 3 5 7 10 12 15 17 19+24"), part(BASS, 0.8F, "0 - 0 - 0 - 0 - 0"), part(KICK, 0.8F, "x - x - x - x - x"), part(HAT, 0.5F, "- x - x - x - x"));
    // バインドロック：続けて撃つと、リフが進む
    public static final Song[] BIND = {
            song(2, part(GUITAR, 1.0F, "0+7 - 0+7 3+10"), part(BASS, 1.0F, "0 - 0 3"), part(KICK, 0.9F, "x - - x")),
            song(2, part(GUITAR, 1.0F, "5+12 - 5+12 3+10"), part(BASS, 1.0F, "5 - 5 3"), part(KICK, 0.9F, "x - - x"), part(SNARE, 0.6F, "- - x")),
            song(2, part(GUITAR, 1.0F, "3+10 5+12 0+7+12 - 0+7+12"), part(BASS, 1.0F, "3 5 0 - 0"), part(KICK, 1.0F, "x - x - x"), part(SNARE, 0.8F, "x x x - x"))
    };
    public static final Song SPIRIT = song(2, part(GUITAR, 1.0F, "0+7+12 - 0+7+12 3+10+15 5+12+17 - 10+17+22 - 12+19+24 - 24 22 24"), part(BASS, 1.0F, "0 - 0 3 5 - 10 - 0 - 0 - 0"),
            part(KICK, 1.0F, "x - x x x - x - x - x - x"), part(SNARE, 0.8F, "- - - - x - x x x"));

    // ---------- 必殺技 ----------
    // 2小節弾いて、かけ上がって、最後の一撃で決める。攻撃は CADENZA_HITS のティックで出る
    public static final int[] CADENZA_HITS = {0, 32, 80};
    public static final Song CADENZA = song(2,
            //                  1小節目                            2小節目                              かけ上がり              決め
            part(GUITAR, 1.0F, "12 - 12 15 - 17 - 19 - 17 15 - 12 10 12 15 20 - 20 19 - 17 - 15 17 - 17 19 - 22 - 19 10 15 19 22 17 22 19 23 0+7+12 - - 0+7+12 - 0+7+12 0+7+12 - 0+7+12+24"),
            part(PLING, 0.45F, "19 - - - - - - - - - - - 19 - 19 22 12 - 12 15 - 12 - 12 14 - 14 17 - 19 - 17 - 15 - 19 - 14 - 14 17 - 22 24 19 22 24 - 24"),
            part(BIT, 0.25F, "- - - - - - - - - - - - - - - - 8+15 - - - 8+15 - - - 10+17 - - - 10+17 - - - - - - - - - - - 12+19 - - 12+19 - - 12+19 - 12+19"),
            part(BASS, 1.0F, "0 0 - 0 0 - 0 0 0 0 - 0 0 - 0 7 8 8 - 8 8 - 8 8 10 10 - 10 10 - 10 10 3 3 3 3 10 10 7 7 0 - - 0 - 0 0 - 0"),
            part(KICK, 1.0F, "x - - x - - x - x - - x - - x - x - - x - - x - x - - x - - x - x - x - x - x x x - - x - x x - x"),
            part(SNARE, 0.8F, "- - - - x - - - - - - - x - - x - - - - x - - - - - - - x - x x x - x - x x x x x - - - x - x x x"),
            part(HAT, 0.45F, "x - x - x - x - x - x - x - x - x - x - x - x - x - x - x - x - - - - - - - - - x - x - x - x - x"));

    // ---------- 鳴らす ----------

    // 自分の場所で、今から弾く。武器を持ち替えると止まる
    public static void play(ServerPlayer player, Song song) {
        play(player, null, song);
    }

    // pos で鳴らす（null なら、動いている自分についてくる）。pos があるものは、持ち替えても続く
    public static void play(ServerPlayer player, Vec3 pos, Song song) {
        for (Part part : song.parts) {
            for (int i = 0; i < part.notes.length; i++) {
                int[] keys = part.notes[i];
                if (keys.length == 0) continue;
                Runnable run = () -> {
                    for (int key : keys) SkillTools.sound(player, pos == null ? player.position() : pos, part.instrument.value(), part.volume, (float) Math.pow(2.0D, (key - 12) / 12.0D));
                };
                if (i == 0) run.run();
                else if (pos == null) SkillTools.later(player, i * song.step, run);
                else SkillTools.lasting(player, i * song.step, run);
            }
        }
    }

    // ---------- 楽譜を読む ----------

    private static Song[] bar(String bass, String first, String second, String third, String fourth) {
        return new Song[]{
                song(4, part(GUITAR, 0.9F, first), part(BASS, 0.8F, bass), part(KICK, 0.8F, "x")),
                song(4, part(GUITAR, 0.9F, second), part(BASS, 0.6F, "- " + bass), part(HAT, 0.6F, "x x")),
                song(4, part(GUITAR, 0.9F, third), part(BASS, 0.8F, bass), part(SNARE, 0.6F, "x"), part(KICK, 0.6F, "- x")),
                song(4, part(GUITAR, 0.9F, fourth), part(BASS, 0.8F, bass), part(KICK, 0.8F, "x"), part(HAT, 0.6F, "x x x"))
        };
    }

    private static Song strum(String chord, String bass) {
        return song(3, part(GUITAR, 0.9F, chord + " - " + chord + " " + chord + " - " + chord), part(BASS, 0.9F, bass + " - - " + bass), part(KICK, 0.8F, "x - - x"), part(SNARE, 0.5F, "- - x - - x"), part(HAT, 0.4F, "x x x x x x"));
    }

    private static Song song(int step, Part... parts) {
        return new Song(step, List.of(parts));
    }

    private static Part part(Holder<SoundEvent> instrument, float volume, String text) {
        String[] words = text.trim().split(" +");
        int[][] notes = new int[words.length][];
        for (int i = 0; i < words.length; i++) {
            if (words[i].equals("-")) {
                notes[i] = new int[0];
            } else if (words[i].equals("x")) {
                notes[i] = new int[]{12};
            } else {
                String[] keys = words[i].split("\\+");
                notes[i] = new int[keys.length];
                for (int k = 0; k < keys.length; k++) notes[i][k] = Integer.parseInt(keys[k]);
            }
        }
        return new Part(instrument, volume, notes);
    }
}
