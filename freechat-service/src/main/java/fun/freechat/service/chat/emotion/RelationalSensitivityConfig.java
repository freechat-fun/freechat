package fun.freechat.service.chat.emotion;

public record RelationalSensitivityConfig(
        double bondPos,
        double bondNeg,
        double guardPos,
        double guardNeg,
        double romanticPos,
        double romanticNeg,
        double oxytocinBoostWeight,
        double romanticOxytocinWeight,
        double silenceBondReference,
        double romanticBondFloor,
        double romanticGuardInhibition) {

    public static RelationalSensitivityConfig defaults() {
        return new RelationalSensitivityConfig(0.045, 0.030, 0.055, 0.045, 0.040, 0.050, 0.22, 0.12, 0.40, 0.15, 0.85);
    }
}
