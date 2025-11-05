package fr.arnaud.battlebeasts.models.machines;

import org.bukkit.ChatColor;

import java.util.List;

public class CustomMachineTemplate {
    private final String id;
    private final String displayName;
    private final String interactionType;
    private final List<MachinePart> parts;

    public CustomMachineTemplate(String id, String displayName, String interactionType, List<MachinePart> parts) {
        this.id = id;
        this.displayName = displayName;
        this.interactionType = interactionType;
        this.parts = parts;
    }

    public String getId() { return id; }
    public String getDisplayName() { return ChatColor.translateAlternateColorCodes('&', displayName); }
    public String getInteractionType() { return interactionType; }
    public List<MachinePart> getParts() { return parts; }
}
