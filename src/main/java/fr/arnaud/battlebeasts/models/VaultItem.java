package fr.arnaud.battlebeasts.models;

public class VaultItem {

    private final String itemTemplateId;
    private final String itemType;
    private int quantity;

    public VaultItem(String itemTemplateId, String itemType, int quantity) {
        this.itemTemplateId = itemTemplateId;
        this.itemType = itemType;
        this.quantity = quantity;
    }

    public String getItemTemplateId() { return itemTemplateId; }
    public String getItemType() { return itemType; }
    public int getQuantity() { return quantity; }

    public void setQuantity(int quantity) { this.quantity = quantity; }
}
