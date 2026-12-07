package com.deathbelow.shincolle.menu;

import com.deathbelow.shincolle.ShinColle;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ShinColle.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<ShipMenu>> SHIP =
            MENUS.register("ship", () -> IMenuTypeExtension.create(ShipMenu::fromNetwork));

    public static final DeferredHolder<MenuType<?>, MenuType<ShipyardMenu>> SHIPYARD =
            MENUS.register("small_shipyard", () -> IMenuTypeExtension.create((id, inv, buf) -> new ShipyardMenu(id, inv)));

    public static final DeferredHolder<MenuType<?>, MenuType<LargeShipyardMenu>> LARGE_SHIPYARD =
            MENUS.register("large_shipyard", () -> IMenuTypeExtension.create((id, inv, buf) -> new LargeShipyardMenu(id, inv)));

    public static final DeferredHolder<MenuType<?>, MenuType<OpsTableMenu>> OPS_TABLE =
            MENUS.register("ops_table", () -> IMenuTypeExtension.create(OpsTableMenu::fromNetwork));

    private ModMenus() {}
}
