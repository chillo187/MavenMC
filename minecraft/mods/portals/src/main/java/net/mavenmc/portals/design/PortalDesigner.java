package net.mavenmc.portals.design;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.label.PortalLabel;
import net.mavenmc.portals.label.PortalLabels;
import net.mavenmc.portals.style.PortalStyles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Designer for new portals (TP8f): the Portal Control Block, its network messages and "Build directly" (creative mode
 * only) and blueprints (TP8g, survival and creative). Recipe of the control block (owner decision 2026-12-12, B):
 * obsidian in the corners, amethyst shards at the sides, an ender pearl in the middle.
 */
public final class PortalDesigner {
    public static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, TruePortals.id("portal_control"));
    public static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, TruePortals.id("portal_control"));
    private static Block block;

    private PortalDesigner() {
    }

    public static void register() {
        block = Registry.register(BuiltInRegistries.BLOCK, BLOCK_KEY, new PortalControlBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE).strength(5.0F, 1200.0F).sound(SoundType.STONE).lightLevel(state -> 7)
                .setId(BLOCK_KEY)));
        Item item = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
                new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(ITEM_KEY)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(item));
        PayloadTypeRegistry.clientboundPlay().register(OpenDesignerPayload.TYPE, OpenDesignerPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DesignerMessagePayload.TYPE, DesignerMessagePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BlueprintGhostsPayload.TYPE, BlueprintGhostsPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(PlaceGhostBlockPayload.TYPE, PlaceGhostBlockPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PlaceGhostBlockPayload.TYPE, (payload, context) -> Blueprints.placeGhost(context.player(),
                payload.pos(), payload.hand() == 1 ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND));
        PayloadTypeRegistry.serverboundPlay().register(BuildPortalPayload.TYPE, BuildPortalPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BuildPortalPayload.TYPE, (payload, context) -> handle(context.player(), payload));
        Blueprints.register();
    }

    public static Block block() {
        return block;
    }

    /** The control block was right-clicked: open the designer for a new portal on the player's client. */
    public static void open(ServerPlayer player, BlockPos pos, Direction facing) {
        if (ServerPlayNetworking.canSend(player, OpenDesignerPayload.TYPE)) {
            OpenDesignerPayload payload = Blueprints.at(player.level(), pos)
                    .map(b -> {
                        int[] progress = Blueprints.progress(player.level(), b);
                        return new OpenDesignerPayload(pos.immutable(), facing, b, progress[0], progress[1]);
                    })
                    .orElse(new OpenDesignerPayload(pos.immutable(), facing));
            ServerPlayNetworking.send(player, payload);
        }
    }

    /** Handles the designer's buttons: build directly, place blueprint, finish now, cancel blueprint. */
    public static void handle(ServerPlayer player, BuildPortalPayload p) {
        switch (p.action()) {
            case BuildPortalPayload.BUILD -> build(player, p);
            case BuildPortalPayload.BLUEPRINT -> blueprint(player, p);
            case BuildPortalPayload.FINISH, BuildPortalPayload.CANCEL -> blueprintAction(player, p.control(), p.action());
            default -> {
            }
        }
    }

    /** "Place blueprint" (survival and creative): placed where the player confirmed the preview, checked like building. */
    public static Blueprints.Result blueprint(ServerPlayer player, BuildPortalPayload p) {
        ServerLevel level = player.level();
        BlockPos control = p.control();
        Blueprints.Result result;
        // The preview may be moved away from the control block: the player must be near the spot he confirmed.
        boolean near = level.isLoaded(p.anchor()) && player.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(p.anchor())) <= 24 * 24;
        if (!near || !valid(player, p, false)) {
            result = Blueprints.Result.INVALID;
        } else {
            Identifier id = Identifier.tryParse(p.frame());
            Block frame = id == null ? Blocks.AIR : BuiltInRegistries.BLOCK.getValue(id);
            result = Blueprints.place(level, control, p.anchor(), Direction.from2DDataValue(p.facing()), PortalForm.values()[p.form()],
                    p.width(), p.height(), PortalOrientation.values()[p.orientation()],
                    PortalColor.values()[p.color()], frame, p.name(), p.frequency(), Ignition.of(p.ignition()), p.item(), p.style());
        }
        tell(player, switch (result) {
            case PLACED -> "true_portals.designer.blueprint_placed";
            case BLOCKED -> "true_portals.designer.blocked";
            default -> "true_portals.designer.invalid";
        });
        return result;
    }

    /** "Finish now" (creative only) or "Cancel blueprint" for the blueprint at this control block. */
    public static Blueprints.Result blueprintAction(ServerPlayer player, BlockPos control, int action) {
        ServerLevel level = player.level();
        if (!level.isLoaded(control) || !player.isWithinBlockInteractionRange(control, 1.0) || !level.getBlockState(control).is(block)) {
            tell(player, "true_portals.designer.invalid");
            return Blueprints.Result.INVALID;
        }
        if (action == BuildPortalPayload.FINISH && !player.getAbilities().instabuild) {
            tell(player, "true_portals.designer.creative_only");
            return Blueprints.Result.INVALID;
        }
        Blueprints.Result result = action == BuildPortalPayload.FINISH ? Blueprints.finishNow(level, control) : Blueprints.cancel(level, control);
        tell(player, switch (result) {
            case FINISHED -> "true_portals.designer.built";
            case CANCELLED -> "true_portals.designer.blueprint_cancelled";
            case BLOCKED -> "true_portals.designer.blocked";
            default -> "true_portals.designer.invalid";
        });
        return result;
    }

    private static boolean valid(ServerPlayer player, BuildPortalPayload p) {
        return valid(player, p, true);
    }

    /** The design's values are in range; {@code reach}: the player must reach the control block (else just loaded). */
    private static boolean valid(ServerPlayer player, BuildPortalPayload p, boolean reach) {
        ServerLevel level = player.level();
        BlockPos control = p.control();
        return level.isLoaded(control) && (!reach || player.isWithinBlockInteractionRange(control, 1.0)) && level.getBlockState(control).is(block)
                && p.form() >= 0 && p.form() < PortalForm.values().length
                && p.orientation() >= 0 && p.orientation() < PortalOrientation.values().length
                && p.color() >= 0 && p.color() < PortalColor.values().length
                && p.frequency() <= 9999 && p.name().strip().length() <= PortalLabel.MAX_NAME
                && p.ignition() >= 0 && p.ignition() < Ignition.values().length && validItem(p);
    }

    /** Item and liquid ignitions need an item from the allowed list that fits the method. */
    private static boolean validItem(BuildPortalPayload p) {
        Ignition ignition = Ignition.of(p.ignition());
        if (ignition != Ignition.ITEM && ignition != Ignition.LIQUID) {
            return true;
        }
        return IgnitionItems.method(IgnitionItems.item(p.item())) == ignition;
    }

    private static void tell(ServerPlayer player, String key) {
        if (ServerPlayNetworking.canSend(player, DesignerMessagePayload.TYPE)) {
            ServerPlayNetworking.send(player, new DesignerMessagePayload(key));
        }
    }

    /** "Build directly": checks and builds; returns the result (also told to the player's designer). */
    public static PortalBuilder.Result build(ServerPlayer player, BuildPortalPayload p) {
        ServerLevel level = player.level();
        BlockPos control = p.control();
        PortalBuilder.Result result;
        String message;
        if (!player.getAbilities().instabuild) {
            result = PortalBuilder.Result.INVALID;
            message = "true_portals.designer.creative_only";
        } else if (!valid(player, p) || Blueprints.at(level, control).isPresent()) {
            result = PortalBuilder.Result.INVALID;
            message = "true_portals.designer.invalid";
        } else {
            Identifier id = Identifier.tryParse(p.frame());
            Block frame = id == null ? Blocks.AIR : BuiltInRegistries.BLOCK.getValue(id);
            Direction facing = level.getBlockState(control).getValue(PortalControlBlock.FACING);
            PortalOrientation orientation = PortalOrientation.values()[p.orientation()];
            result = PortalBuilder.build(level, control, facing, PortalForm.values()[p.form()], p.width(), p.height(), orientation,
                    PortalColor.values()[p.color()], frame);
            message = switch (result) {
                case BUILT -> "";
                case BLOCKED -> "true_portals.designer.blocked";
                case INVALID -> "true_portals.designer.invalid";
            };
            if (result == PortalBuilder.Result.BUILT) {
                BlockPos inside = PortalBuilder.plan(control, facing, PortalForm.values()[p.form()], p.width(), p.height(), orientation)
                        .portal().get(0);
                PortalStyles.restyle(level, inside, PortalStyles.surfaceOf(p.style()), PortalStyles.particleOf(p.style()));
                if (!p.name().isBlank()) {
                    PortalLabels.set(level, inside, p.name(), PortalLabel.WHITE, PortalLabel.DEFAULT_RANGE, false);
                }
                if (p.frequency() >= 0 && Frequencies.set(level, inside, p.frequency()) == Frequencies.Result.IN_USE) {
                    message = "true_portals.designer.built_frequency_in_use";
                }
            }
        }
        tell(player, result == PortalBuilder.Result.BUILT && message.isEmpty() ? "true_portals.designer.built" : message);
        return result;
    }
}
