package su.funtime.permitems.item.activation

enum class ActivationResult(val message: String) {
    SUCCESS("successfully-activated"),
    CHANGED("not-found-item"),
    PVP("cannot-activate-in-pvp"),
    FAILED("unavailable"),
    BUSY("busy")
}
