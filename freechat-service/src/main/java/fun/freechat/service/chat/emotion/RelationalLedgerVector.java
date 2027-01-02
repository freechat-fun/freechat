package fun.freechat.service.chat.emotion;

import java.util.LinkedHashMap;
import java.util.Map;

public record RelationalLedgerVector(double bondIntimacy, double guardedness, double romanticPull) {

    public RelationalLedgerVector {
        validate01("bondIntimacy", bondIntimacy);
        validate01("guardedness", guardedness);
        validate01("romanticPull", romanticPull);
    }

    public static RelationalLedgerVector defaults() {
        return new RelationalLedgerVector(0.15, 0.10, 0.05);
    }

    public BondStage bondStage() {
        return BondStage.fromBondIntimacy(bondIntimacy);
    }

    public Map<String, Double> asSnakeCaseMap() {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put("bond_intimacy", bondIntimacy);
        map.put("guardedness", guardedness);
        map.put("romantic_pull", romanticPull);
        return map;
    }

    public static RelationalLedgerVector fromSnakeCaseMap(Map<String, Double> map) {
        return new RelationalLedgerVector(map.get("bond_intimacy"), map.get("guardedness"), map.get("romantic_pull"));
    }

    private static void validate01(String field, double v) {
        if (!Double.isFinite(v) || v < 0.0 || v > 1.0) {
            throw new IllegalArgumentException(field + " must be finite in [0.0, 1.0], got " + v);
        }
    }
}
