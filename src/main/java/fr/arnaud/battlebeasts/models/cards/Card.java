package fr.arnaud.battlebeasts.models.cards;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.models.Stats;

public class Card {

    private final int databaseId;
    private final String templateId;
    private int experience;
    private Stats bonusStats;
    private String equippedWeaponId;

    public Card(int databaseId, String templateId, int experience, Stats bonusStats, String equippedWeaponId) {
        this.databaseId = databaseId;
        this.templateId = templateId;
        this.experience = experience;
        this.bonusStats = bonusStats;
        this.equippedWeaponId = equippedWeaponId;
    }

    public int getDatabaseId() { return databaseId; }
    public String getTemplateId() { return templateId; }
    public int getExperience() { return experience; }
    public Stats getBonusStats() { return bonusStats; }
    public String getEquippedWeaponId() { return equippedWeaponId; }

    public void setExperience(int experience) { this.experience = experience; }
    public void setEquippedWeaponId(String equippedWeaponId) { this.equippedWeaponId = equippedWeaponId; }

    public CardTemplate getTemplate() {
        return BattleBeasts.getInstance().getCardManager().getTemplate(templateId);
    }
}
