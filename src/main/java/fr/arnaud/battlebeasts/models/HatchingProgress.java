package fr.arnaud.battlebeasts.models;

import java.sql.Timestamp;

public class HatchingProgress {
    private final String eggId;
    private final Timestamp hatchFinishTimestamp;

    public HatchingProgress(String eggId, Timestamp hatchFinishTimestamp) {
        this.eggId = eggId;
        this.hatchFinishTimestamp = hatchFinishTimestamp;
    }

    public String getEggId() { return eggId; }
    public Timestamp getHatchFinishTimestamp() { return hatchFinishTimestamp; }
}
