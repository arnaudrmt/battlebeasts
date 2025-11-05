package fr.arnaud.battlebeasts.models.machines;

import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;

public class MachinePart {
    private final Vector offset;
    private final String headItem;
    private final boolean isSmall;
    private final EulerAngle rotation;

    public MachinePart(Vector offset, String headItem, boolean isSmall, EulerAngle rotation) {
        this.offset = offset;
        this.headItem = headItem;
        this.isSmall = isSmall;
        this.rotation = rotation;
    }

    public Vector getOffset() { return offset; }
    public String getHeadItem() { return headItem; }
    public boolean isSmall() { return isSmall; }
    public EulerAngle getRotation() { return rotation; }
}
