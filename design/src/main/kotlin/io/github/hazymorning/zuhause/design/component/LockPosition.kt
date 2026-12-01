package io.github.hazymorning.zuhause.design.component

/** Where a lock is, as its card shows it (components 3.13). */
public enum class LockPosition {
    Locked,
    Unlocked,

    /** The lock reports its door open. */
    Open,
    Locking,
    Unlocking,
    Jammed,
}
