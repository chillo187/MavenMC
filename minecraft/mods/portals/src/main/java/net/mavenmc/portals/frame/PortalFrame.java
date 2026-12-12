package net.mavenmc.portals.frame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.portals.link.PortalBox;

/** A portal whose frame was changed in the editor (TP8d): its dimension, box, anchor block and frame block id. */
public record PortalFrame(String dimension, PortalBox box, long anchor, String block) {
    public static final Codec<PortalFrame> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(PortalFrame::dimension),
            PortalBox.CODEC.fieldOf("box").forGetter(PortalFrame::box),
            Codec.LONG.fieldOf("anchor").forGetter(PortalFrame::anchor),
            Codec.STRING.fieldOf("block").forGetter(PortalFrame::block)
    ).apply(instance, PortalFrame::new));
}
