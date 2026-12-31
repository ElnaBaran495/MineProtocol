package com.Baran.MineProtocol.entity.named;

// ネームドエネミーの目印
public interface NamedEnemy {

    NamedCore core();

    // エンダーマンの分身のように、報酬もHPバーもないものは false
    default boolean isReal() {
        return true;
    }
}
