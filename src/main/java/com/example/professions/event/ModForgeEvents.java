package com.example.professions.event;

import com.example.professions.command.ProfessionCommands;
import com.example.professions.config.DefinitionLoadReport;
import com.example.professions.config.ModDefinitionManager;
import com.example.professions.config.ModServerConfig;
import com.example.professions.network.ModNetwork;
import com.example.professions.network.packet.S2COpenProfessionSelectionPacket;
import com.example.professions.network.view.ProfessionViewFactory;
import com.example.professions.permission.DenyMessageService;
import com.example.professions.permission.PermissionService;
import com.example.professions.permission.RecipeVisibilityService;
import com.example.professions.player.capability.IPlayerProfessionData;
import com.example.professions.player.capability.ModCapabilities;
import com.example.professions.player.capability.PlayerProfessionDataProvider;
import com.example.professions.player.service.PlayerProfessionService;
import com.example.professions.progress.RequirementProgressService;
import com.example.professions.progress.UnlockAvailabilityService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.AnimalTameEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ModForgeEvents {
    private static final Set<UUID> EQUIP_GUARD = new HashSet<UUID>();

    @SubscribeEvent
    public void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(PlayerProfessionDataProvider.ID, new PlayerProfessionDataProvider());
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();

        event.getOriginal().getCapability(ModCapabilities.PLAYER_PROFESSION_DATA).ifPresent(oldData ->
                event.getEntity().getCapability(ModCapabilities.PLAYER_PROFESSION_DATA).ifPresent(newData ->
                        newData.copyFrom(oldData)
                )
        );

        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer) {
            DenyMessageService.clearPlayer((ServerPlayer) event.getEntity());
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        IPlayerProfessionData data = PlayerProfessionService.getRequired(player);
        DefinitionLoadReport report = ModDefinitionManager.getLastReport();

        if (!data.hasCurrentProfession()) {
            ModNetwork.sendToPlayer(player, new S2COpenProfessionSelectionPacket(
                    ProfessionViewFactory.buildProfessionSelectionEntries(ModDefinitionManager.getRegistry()),
                    ModServerConfig.ALLOW_CLOSE_INITIAL_SELECTION.get()
            ));

            if (ModServerConfig.SHOW_SELECTION_HINT_ON_JOIN.get()) {
                player.sendSystemMessage(Component.literal(
                        "Профессия пока не выбрана. Меню можно открыть позже клавишей P."
                ));
            }
        }

        if (report.hasIssues()) {
            player.sendSystemMessage(Component.literal(
                    "В конфигурации профессий/навыков есть ошибки. Используй /profession defs"
            ));
        }

        UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
        RecipeVisibilityService.syncAll(player, ModDefinitionManager.getRegistry());
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        if (!(event.player instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.player;
        RecipeVisibilityService.syncCraftingResult(player, ModDefinitionManager.getRegistry());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        ModDefinitionManager.reload(event.getServer());
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        ModDefinitionManager.getRegistry().clear();
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        ProfessionCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        ItemStack stack = event.getItemStack();

        if (!PermissionService.canUseItem(player, stack, ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            DenyMessageService.sendDenied(player, "use_item:" + stack.getItem().toString(), "Ты не умеешь пользоваться этим предметом.");
        }
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        ItemStack stack = player.getItemInHand(event.getHand());

        if (!PermissionService.canUseItem(player, stack, ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            DenyMessageService.sendDenied(player, "use_item_block:" + stack.getItem().toString(), "Ты не умеешь пользоваться этим предметом.");
            return;
        }

        if (!PermissionService.canInteractBlock(player, event.getLevel().getBlockState(event.getPos()), ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            DenyMessageService.sendDenied(player, "interact_block:" + event.getPos().toShortString(), "Ты не умеешь взаимодействовать с этим блоком.");
        }
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        if (player.getAttackStrengthScale(0.5F) >= 1.0F) {
            RequirementProgressService.incrementSwingProgress(
                    player,
                    player.getMainHandItem().getItem(),
                    1,
                    ModDefinitionManager.getRegistry()
            );
            player.resetAttackStrengthTicker();
            UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        ItemStack stack = player.getItemInHand(event.getHand());
        Entity target = event.getTarget();

        if (!PermissionService.canUseItem(player, stack, ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            DenyMessageService.sendDenied(player, "use_item_entity:" + stack.getItem().toString(), "Ты не умеешь пользоваться этим предметом.");
            return;
        }

        if (stack.is(Items.LEAD) && !PermissionService.canUseLead(player, target.getType(), stack, ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            DenyMessageService.sendDenied(player, "use_lead:" + target.getType().toString(), "Ты не умеешь пользоваться поводком для этого существа.");
            return;
        }

        if (target instanceof Animal) {
            Animal animal = (Animal) target;
            if (animal.isFood(stack) && !PermissionService.canBreedEntity(player, animal.getType(), ModDefinitionManager.getRegistry())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
                DenyMessageService.sendDenied(player, "breed_entity:" + animal.getType().toString(), "Ты не умеешь разводить это существо.");
            }
        }
    }

    @SubscribeEvent
    public void onAnimalTame(AnimalTameEvent event) {
        if (!(event.getTamer() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getTamer();
        if (!PermissionService.canTameEntity(player, event.getAnimal().getType(), ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            DenyMessageService.sendDenied(player, "tame_entity:" + event.getAnimal().getType().toString(), "Ты не умеешь приручать это существо.");
        }
    }

    @SubscribeEvent
    public void onEntityMount(EntityMountEvent event) {
        if (event.isDismounting()) {
            return;
        }

        if (!(event.getEntityMounting() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntityMounting();
        Entity mounted = event.getEntityBeingMounted();

        if (!PermissionService.canRideEntity(player, mounted.getType(), ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            DenyMessageService.sendDenied(player, "ride_entity:" + mounted.getType().toString(), "Ты не умеешь ездить на этом существе.");
        }
    }

    @SubscribeEvent
    public void onEntityPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        if (!PermissionService.canPlaceBlock(player, event.getPlacedBlock(), ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            DenyMessageService.sendDenied(player, "place_block:" + event.getPlacedBlock().getBlock().toString(), "Ты не умеешь устанавливать этот блок.");
        }
    }

    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        boolean fullSwing = player.getAttackStrengthScale(0.5F) >= 1.0F;

        if (fullSwing) {
            RequirementProgressService.incrementSwingProgress(
                    player,
                    player.getMainHandItem().getItem(),
                    1,
                    ModDefinitionManager.getRegistry()
            );
        }

        if (event.getTarget() instanceof Player) {
            RequirementProgressService.incrementHitPlayerProgress(player, 1, ModDefinitionManager.getRegistry());
        } else {
            RequirementProgressService.incrementHitEntityProgress(player, event.getTarget().getType(), 1, ModDefinitionManager.getRegistry());
        }

        UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());

        if (!PermissionService.canDamageWithItem(player, player.getMainHandItem(), ModDefinitionManager.getRegistry())) {
            if (fullSwing) {
                player.resetAttackStrengthTicker();
            }
            event.setCanceled(true);
            DenyMessageService.sendDenied(player, "damage_item:" + player.getMainHandItem().getItem().toString(), "Ты не умеешь наносить урон этим предметом.");
        }
    }

    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getSource().getEntity();
        if (event.getEntity() instanceof Player) {
            RequirementProgressService.incrementDealDamagePlayerProgress(player, event.getAmount(), ModDefinitionManager.getRegistry());
        } else {
            RequirementProgressService.incrementDealDamageEntityProgress(player, event.getEntity().getType(), event.getAmount(), ModDefinitionManager.getRegistry());
        }

        UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
    }

    @SubscribeEvent
    public void onLivingEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        if (EQUIP_GUARD.contains(player.getUUID())) {
            return;
        }

        EquipmentSlot slot = event.getSlot();
        if (slot.getType() != EquipmentSlot.Type.ARMOR && slot != EquipmentSlot.OFFHAND) {
            return;
        }

        ItemStack to = event.getTo();
        if (to.isEmpty()) {
            return;
        }

        if (!PermissionService.canEquipItem(player, to, ModDefinitionManager.getRegistry())) {
            EQUIP_GUARD.add(player.getUUID());
            try {
                player.setItemSlot(slot, event.getFrom().copy());
                player.getInventory().placeItemBackInInventory(to.copy());
            } finally {
                EQUIP_GUARD.remove(player.getUUID());
            }

            DenyMessageService.sendDenied(player, "equip_item:" + to.getItem().toString(), "Ты не умеешь экипировать этот предмет.");
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        LivingEntity target = event.getEntity();
        Entity sourceEntity = event.getSource().getEntity();

        if (!(sourceEntity instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) sourceEntity;
        RequirementProgressService.incrementKillEntityProgress(
                player,
                target.getType(),
                1,
                ModDefinitionManager.getRegistry()
        );

        if (target instanceof Player) {
            RequirementProgressService.incrementKillPlayerProgress(player, 1, ModDefinitionManager.getRegistry());
        }

        UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
    }

    @SubscribeEvent
    public void onEntityItemPickup(EntityItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();
        RequirementProgressService.incrementObtainItemProgress(
                player,
                event.getItem().getItem().getItem(),
                event.getItem().getItem().getCount(),
                ModDefinitionManager.getRegistry()
        );
        UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
    }

    @SubscribeEvent
    public void onBlockToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer)) {
            return;
        }

        if (event.getFinalState() == null) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getPlayer();
        RequirementProgressService.incrementTillBlockProgress(
                player,
                event.getFinalState().getBlock(),
                1,
                ModDefinitionManager.getRegistry()
        );
        UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
    }

    @SubscribeEvent
    public void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getEntity();

        if (!PermissionService.canCraftItem(player, event.getCrafting(), ModDefinitionManager.getRegistry())) {
            removeCraftedResult(player, event.getCrafting());
            DenyMessageService.sendDenied(player, "craft_item:" + event.getCrafting().getItem().toString(), "Ты не умеешь крафтить этот предмет.");
            return;
        }

        RequirementProgressService.incrementCraftItemProgress(
                player,
                event.getCrafting().getItem(),
                event.getCrafting().getCount(),
                ModDefinitionManager.getRegistry()
        );
        UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer)) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.getPlayer();

        if (!PermissionService.canBreakBlock(player, event.getState(), ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            DenyMessageService.sendDenied(player, "break_block:" + event.getState().getBlock().toString(), "Ты не умеешь ломать этот блок.");
            return;
        }

        if (!PermissionService.canMineWithItem(player, player.getMainHandItem(), ModDefinitionManager.getRegistry())) {
            event.setCanceled(true);
            DenyMessageService.sendDenied(player, "mine_item:" + player.getMainHandItem().getItem().toString(), "Ты не умеешь добывать этим инструментом.");
            return;
        }

        RequirementProgressService.incrementBreakBlockProgress(
                player,
                event.getState().getBlock(),
                1,
                ModDefinitionManager.getRegistry()
        );
        UnlockAvailabilityService.syncUnlockableNotifications(player, ModDefinitionManager.getRegistry());
    }

    private void removeCraftedResult(ServerPlayer player, ItemStack crafted) {
        int remaining = crafted.getCount();

        ItemStack carried = player.containerMenu.getCarried();
        if (!carried.isEmpty() && ItemStack.isSameItemSameTags(carried, crafted)) {
            int remove = Math.min(remaining, carried.getCount());
            carried.shrink(remove);
            remaining -= remove;
        }

        for (int i = 0; i < player.getInventory().items.size() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, crafted)) {
                int remove = Math.min(remaining, stack.getCount());
                stack.shrink(remove);
                remaining -= remove;
            }
        }

        for (int i = 0; i < player.getInventory().armor.size() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().armor.get(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, crafted)) {
                int remove = Math.min(remaining, stack.getCount());
                stack.shrink(remove);
                remaining -= remove;
            }
        }

        ItemStack offhand = player.getInventory().offhand.get(0);
        if (remaining > 0 && !offhand.isEmpty() && ItemStack.isSameItemSameTags(offhand, crafted)) {
            int remove = Math.min(remaining, offhand.getCount());
            offhand.shrink(remove);
        }

        player.containerMenu.broadcastChanges();
    }
}