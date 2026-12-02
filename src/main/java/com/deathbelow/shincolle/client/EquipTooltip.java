package com.deathbelow.shincolle.client;

import com.deathbelow.shincolle.equip.Equipment;
import com.deathbelow.shincolle.equip.EquipmentItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Lists an equipment item's bonuses under its name. Green = good for the ship, red = a drawback. */
public final class EquipTooltip {

    public static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().getItem() instanceof com.deathbelow.shincolle.item.CommandScepterItem) {
            var stack = event.getItemStack();
            List<Component> t = event.getToolTip();
            List<String> names = com.deathbelow.shincolle.item.CommandScepterItem.names(stack);
            int f = com.deathbelow.shincolle.item.CommandScepterItem.formation(stack);
            t.add(Component.translatable("tooltip.shincolle.scepter.formation",
                    Component.translatable("formation.shincolle." + com.deathbelow.shincolle.entity.Formation.get(f).key()))
                    .withStyle(ChatFormatting.GOLD));
            String fid = com.deathbelow.shincolle.item.CommandScepterItem.data(stack).getStringOr("FleetId", "");
            if (!fid.isEmpty()) {
                t.add(Component.translatable("tooltip.shincolle.scepter.name",
                        com.deathbelow.shincolle.item.CommandScepterItem.fleetName(stack)).withStyle(ChatFormatting.AQUA));
            }
            t.add(Component.translatable("tooltip.shincolle.scepter.fleet", names.size()).withStyle(ChatFormatting.GRAY));
            for (String n : names) {
                t.add(Component.literal("  " + n).withStyle(ChatFormatting.WHITE));
            }
            var guard = com.deathbelow.shincolle.item.CommandScepterItem.guardPos(stack);
            if (guard != null) {
                t.add(Component.translatable("tooltip.shincolle.scepter.guard", guard.getX(), guard.getY(), guard.getZ())
                        .withStyle(ChatFormatting.YELLOW));
            }
            for (int i = 1; i <= 5; i++) {
                t.add(Component.translatable("tooltip.shincolle.scepter.help" + i).withStyle(ChatFormatting.DARK_GRAY));
            }
            return;
        }
        if (event.getItemStack().getItem() instanceof com.deathbelow.shincolle.item.ShipCapsuleItem) {
            var stack = event.getItemStack();
            if (com.deathbelow.shincolle.item.ShipCapsuleItem.isFilled(stack)) {
                event.getToolTip().add(Component.translatable("tooltip.shincolle.ship_capsule.filled",
                        com.deathbelow.shincolle.item.ShipCapsuleItem.data(stack).getIntOr("Level", 1)).withStyle(ChatFormatting.GRAY));
            } else {
                event.getToolTip().add(Component.translatable("tooltip.shincolle.ship_capsule").withStyle(ChatFormatting.GRAY));
            }
            return;
        }
        var simple = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        if (simple.getNamespace().equals("shincolle") && java.util.Set.of("marriage_ring", "modernization_kit", "kaitai_hammer", "training_book",
                "instant_construction_material", "target_wrench", "guide_book", "radar", "toy_airplane", "xp_grudge").contains(simple.getPath())) {
            event.getToolTip().add(Component.translatable("tooltip.shincolle." + simple.getPath()).withStyle(ChatFormatting.GRAY));
            return;
        }
        var st = event.getItemStack();
        if (st.getItem() instanceof com.deathbelow.shincolle.item.OwnerPaperItem) {
            event.getToolTip().add(Component.translatable("tooltip.shincolle.owner_paper").withStyle(ChatFormatting.GRAY));
            String from = com.deathbelow.shincolle.item.OwnerPaperItem.signerName(st, "From");
            String to = com.deathbelow.shincolle.item.OwnerPaperItem.signerName(st, "To");
            if (!from.isEmpty()) {
                event.getToolTip().add(Component.translatable("tooltip.shincolle.owner_paper.from", from).withStyle(ChatFormatting.YELLOW));
            }
            if (!to.isEmpty()) {
                event.getToolTip().add(Component.translatable("tooltip.shincolle.owner_paper.to", to).withStyle(ChatFormatting.YELLOW));
            }
            return;
        }
        if (st.getItem() instanceof com.deathbelow.shincolle.item.ShipyardToolItem.RecipePaper) {
            event.getToolTip().add(Component.translatable("tooltip.shincolle.recipe_paper").withStyle(ChatFormatting.GRAY));
            int[] a = com.deathbelow.shincolle.item.ShipyardToolItem.RecipePaper.amounts(st);
            if (a != null) {
                event.getToolTip().add(Component.translatable("tooltip.shincolle.recipe_paper.amounts", a[0], a[1], a[2], a[3])
                        .withStyle(ChatFormatting.YELLOW));
            }
            event.getToolTip().add(Component.translatable("tooltip.shincolle.recipe_paper.craft").withStyle(ChatFormatting.GRAY));
            Component craft = com.deathbelow.shincolle.item.ShipyardToolItem.RecipePaper.craftResult(st);
            if (craft != null) {
                event.getToolTip().add(Component.translatable("tooltip.shincolle.recipe_paper.crafts", craft).withStyle(ChatFormatting.YELLOW));
            }
            return;
        }
        if (st.getItem() instanceof com.deathbelow.shincolle.item.ShipTankItem tank) {
            event.getToolTip().add(Component.translatable("tooltip.shincolle.ship_tank").withStyle(ChatFormatting.GRAY));
            int n = com.deathbelow.shincolle.item.ShipTankItem.amount(st);
            String fid = com.deathbelow.shincolle.item.ShipTankItem.fluidId(st);
            if (n > 0) {
                var id = net.minecraft.resources.Identifier.tryParse(fid);
                Component fname = id == null ? Component.literal(fid)
                        : net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(id).defaultFluidState().createLegacyBlock().getBlock().getName();
                event.getToolTip().add(Component.translatable("tooltip.shincolle.ship_tank.amount", fname, n, tank.capacity()).withStyle(ChatFormatting.AQUA));
            } else {
                event.getToolTip().add(Component.translatable("tooltip.shincolle.ship_tank.empty", tank.capacity()).withStyle(ChatFormatting.DARK_GRAY));
            }
            return;
        }
        if (event.getItemStack().getItem() instanceof com.deathbelow.shincolle.item.ShipwreckItem) {
            net.minecraft.nbt.CompoundTag d = com.deathbelow.shincolle.item.ShipwreckItem.data(event.getItemStack());
            if (d != null) {
                int lv = d.getIntOr("Level", 1);
                List<Component> t = event.getToolTip();
                t.add(Component.translatable("tooltip.shincolle.shipwreck.level", lv).withStyle(ChatFormatting.GRAY));
                t.add(Component.translatable("tooltip.shincolle.shipwreck.cost",
                        com.deathbelow.shincolle.item.ShipwreckItem.levelCost(lv)).withStyle(ChatFormatting.AQUA));
                if (!d.getStringOr("Owner", "").isEmpty()) {
                    t.add(Component.literal(d.getStringOr("Owner", "")).withStyle(ChatFormatting.RED));
                }
                t.add(Component.translatable("tooltip.shincolle.shipwreck.hint").withStyle(ChatFormatting.DARK_GRAY));
            }
            return;
        }
        Equipment.Stats s = EquipmentItem.statsOf(event.getItemStack());
        if (s == null) {
            return;
        }
        List<Component> lines = event.getToolTip();
        int at = Math.min(1, lines.size());
        List<Component> add = new java.util.ArrayList<>();
        flat(add, "hp", s.hp());
        flat(add, "firepower", s.firepower());
        flat(add, "heavy", s.heavy());
        percent(add, "defense", s.defense());
        percent(add, "fire_rate", s.fireRate());
        percent(add, "speed", s.speed());
        flat(add, "range", s.range());
        percent(add, "crit", s.crit());
        percent(add, "accuracy", s.accuracy());
        percent(add, "dodge", s.dodge());
        flat(add, "anti_air", s.antiAir());
        flat(add, "anti_sub", s.antiSub());
        percent(add, "knockback", s.knockback());
        percent(add, "xp", s.xp());
        if (event.getItemStack().getItem() instanceof EquipmentItem item) {
            Equipment eq = item.equipment();
            int dbl = Math.round(Equipment.doubleShotChance(eq) * 100), tpl = Math.round(Equipment.tripleShotChance(eq) * 100);
            if (dbl > 0) {
                add.add(Component.translatable("tooltip.shincolle.equip.double_shot", dbl).withStyle(ChatFormatting.AQUA));
            }
            if (tpl > 0) {
                add.add(Component.translatable("tooltip.shincolle.equip.triple_shot", tpl).withStyle(ChatFormatting.AQUA));
            }
            if (eq.kind() == Equipment.Kind.DRUM) {
                add.add(Component.translatable("tooltip.shincolle.equip.drum").withStyle(ChatFormatting.AQUA));
            }
            if (eq.kind() == Equipment.Kind.PUMP) {
                add.add(Component.translatable("tooltip.shincolle.equip.pump").withStyle(ChatFormatting.AQUA));
            }
            if (eq.kind().carrierOnly()) {
                add.add(Component.translatable("tooltip.shincolle.equip.carrier_only").withStyle(ChatFormatting.GOLD));
            }
            if (Equipment.extraFighters(eq) > 0) {
                add.add(Component.translatable("tooltip.shincolle.equip.fighters", Equipment.extraFighters(eq)).withStyle(ChatFormatting.AQUA));
            }
            if (Equipment.extraBombers(eq) > 0) {
                add.add(Component.translatable("tooltip.shincolle.equip.bombers", Equipment.extraBombers(eq)).withStyle(ChatFormatting.AQUA));
            }
            int regen = Math.round(Equipment.regenBonus(eq) * 100);
            if (regen > 0) {
                add.add(Component.translatable("tooltip.shincolle.equip.regen", regen).withStyle(ChatFormatting.GREEN));
            }
            if (Equipment.isClusterBomb(eq)) {
                add.add(Component.translatable("tooltip.shincolle.equip.cluster").withStyle(ChatFormatting.AQUA));
            }
            if (Equipment.isTorpedo(eq)) {
                add.add(Component.translatable("tooltip.shincolle.equip.torpedo").withStyle(ChatFormatting.AQUA));
            }
        }
        add.add(Component.translatable("tooltip.shincolle.equip.hint").withStyle(ChatFormatting.DARK_GRAY));
        lines.addAll(at, add);
    }

    private static void flat(List<Component> out, String key, float v) {
        if (v != 0) {
            out.add(Component.translatable("tooltip.shincolle.equip." + key, num(v))
                    .withStyle(v > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }

    private static void percent(List<Component> out, String key, float v) {
        if (v != 0) {
            int p = Math.round(v * 100);
            out.add(Component.translatable("tooltip.shincolle.equip." + key, (p > 0 ? "+" : "") + p)
                    .withStyle(v > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }

    private static String num(float v) {
        return v == Math.round(v) ? String.valueOf(Math.round(v)) : String.format("%.2f", v).replaceAll("0+$", "");
    }

    private EquipTooltip() {}
}
