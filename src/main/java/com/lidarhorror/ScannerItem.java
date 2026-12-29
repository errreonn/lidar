package com.lidarhorror;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.SimpleMenuProvider;
import com.lidarhorror.menu.ScannerMenu;

public final class ScannerItem extends Item {
    public ScannerItem() {
        super(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(LidarHorror.MOD_ID, "scanner")))
            .stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new ScannerMenu(id, inventory), ScannerMenu.title()));
            }
            return InteractionResult.SUCCESS;
        }
        if (player.getItemInHand(hand).is(LidarHorror.SCANNER.get())) ScannerBattery.markScanning(player);
        return InteractionResult.PASS;
    }
}
