package fun.freechat.service.chat.emotion;

public enum BondStage {
    EARLY_ACQUAINTANCE,
    FAMILIAR_CLOSENESS,
    DEEP_BOND;

    public static BondStage fromBondIntimacy(double bondIntimacy) {
        if (bondIntimacy < 0.28) {
            return EARLY_ACQUAINTANCE;
        }
        if (bondIntimacy < 0.62) {
            return FAMILIAR_CLOSENESS;
        }
        return DEEP_BOND;
    }
}
