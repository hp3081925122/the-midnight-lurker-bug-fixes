package com.hp.midnightlurkerbugfix.test;

import com.hp.midnightlurkerbugfix.MidnightLurkerBugFixMod;
import com.hp.midnightlurkerbugfix.helper.ProcFixHelper;
import net.mcreator.midnightlurker.network.OutcastTradesButtonMessage;
import net.mcreator.midnightlurker.world.inventory.OutcastTradesMenu;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.mcreator.midnightlurker.MidnightlurkerMod;
import net.mcreator.midnightlurker.block.entity.UmbralOakBarrelBlockEntity;
import net.mcreator.midnightlurker.configuration.LurkerConfigConfiguration;
import net.mcreator.midnightlurker.entity.DiscipleEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerBossFinalFormEntity;
import net.mcreator.midnightlurker.entity.MidnightLurkerEntity;
import net.mcreator.midnightlurker.entity.MidnightPhantomHeadEntity;
import net.mcreator.midnightlurker.entity.MidnightPhantomLurkerEntity;
import net.mcreator.midnightlurker.entity.MidnightPhantomLurkerRendererEntity;
import net.mcreator.midnightlurker.entity.OmineyeEntity;
import net.mcreator.midnightlurker.entity.OnyxArrowEntity;
import net.mcreator.midnightlurker.entity.VoidEyeEntity;
import net.mcreator.midnightlurker.entity.VoidOnyxPickaxeProjectileEntity;
import net.mcreator.midnightlurker.entity.VoidScytheProjectileEntity;
import net.mcreator.midnightlurker.init.MidnightlurkerModBlocks;
import net.mcreator.midnightlurker.init.MidnightlurkerModEntities;
import net.mcreator.midnightlurker.init.MidnightlurkerModItems;
import net.mcreator.midnightlurker.init.MidnightlurkerModMobEffects;
import net.mcreator.midnightlurker.network.GloomstoneAlterGuiButtonMessage;
import net.mcreator.midnightlurker.network.OutcastTradesSlotMessage;
import net.mcreator.midnightlurker.procedures.AdvancementBossesGetProcedure;
import net.mcreator.midnightlurker.procedures.AggroPotionAddTickProcedure;
import net.mcreator.midnightlurker.procedures.BeholderOnBlockRightClickedProcedure;
import net.mcreator.midnightlurker.procedures.LurkerExtinguishTorchesProcedure;
import net.mcreator.midnightlurker.procedures.MidnightLurkerBreakBlocksInstantlyProcedureProcedure;
import net.mcreator.midnightlurker.procedures.OmineyeOnEntityTickUpdateProcedure;
import net.mcreator.midnightlurker.procedures.VitalityCrystalBoostOnEffectActiveTickProcedure;
import net.mcreator.midnightlurker.procedures.VoidEyeOnEntityTickUpdateProcedure;
import net.mcreator.midnightlurker.procedures.VoidOnyxPickaxeProjectileOnEntityTickUpdateProcedure;
import net.mcreator.midnightlurker.procedures.VoidScytheProjectileOnEntityTickUpdateProcedure;
import net.mcreator.midnightlurker.procedures.WarpAndSteelRightclickedOnBlockProcedure;
import net.mcreator.midnightlurker.world.inventory.UmbralOakBarrelGuiMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.util.UUID;

/**
 * The Midnight Lurker Bug Fixes 服务端全量回归与 Mixin 审计 GameTest 套件。
 */
@GameTestHolder(MidnightLurkerBugFixMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class MidnightLurkerBugFixGameTests {
    private static final String EMPTY = "empty";

    private static ServerPlayer createMockServerPlayer(ServerLevel level, BlockPos pos) {
        MinecraftServer server = level.getServer();
        ServerPlayer player = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "TestLurkerPlayer"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel().pipeline().addLast("packet_handler", connection);
        player.connection = new ServerGamePacketListenerImpl(server, connection, player);
        player.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        return player;
    }

    @GameTest(template = EMPTY)
    public static void outcastAtomicTrade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        Container chest = (Container) level.getBlockEntity(pos);
        chest.setItem(2, new ItemStack(Items.DIAMOND));
        ServerPlayer player = createMockServerPlayer(level, pos);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        OutcastTradesMenu menu;
        try {
            buf.writeBlockPos(pos);
            menu = new OutcastTradesMenu(1, player.getInventory(), buf);
        } finally {
            buf.release();
        }
        player.containerMenu = menu;
        menu.getSlot(0).set(new ItemStack(MidnightlurkerModItems.DARK_SPINAL_SHARD.get()));
        OutcastTradesButtonMessage.handleButtonAction(player, 0, pos.getX(), pos.getY(), pos.getZ());
        if (!chest.getItem(2).is(Items.DIAMOND) || !chest.getItem(0).isEmpty() || menu.getSlot(1).getItem().getCount() != 16) {
            helper.fail("Trade bound to a nearby chest or failed to update immediately");
        }
        ItemStack oldResult = menu.getSlot(1).getItem().copy();
        OutcastTradesButtonMessage.handleButtonAction(player, 1, pos.getX(), pos.getY(), pos.getZ());
        if (menu.getSlot(1).hasItem()) {
            helper.fail("Stale offer after changing the selected trade");
        }
        menu.getSlot(1).set(oldResult);
        if (menu.getSlot(1).mayPickup(player)) {
            helper.fail("Pickup was allowed without the new price");
        }
        OutcastTradesButtonMessage.handleButtonAction(player, 0, pos.getX(), pos.getY(), pos.getZ());
        for (int i = 0; i < 36; ++i) {
            player.getInventory().setItem(i, new ItemStack(Items.EMERALD, 64));
        }
        player.getInventory().setItem(0, new ItemStack(Items.EMERALD, 63));
        if (!menu.quickMoveStack(player, 1).isEmpty() || !menu.getSlot(0).hasItem()
                || player.getInventory().getItem(0).getCount() != 63) {
            helper.fail("Partial transfer spent currency");
        }
        menu.clicked(1, 1, ClickType.PICKUP, player);
        if (menu.getCarried().getCount() != 16 || !menu.getCarried().is(Items.EMERALD)
                || menu.getSlot(0).hasItem() || menu.getSlot(1).hasItem()) {
            helper.fail("Expected one complete payout and one payment");
        }
        player.getInventory().setItem(0, ItemStack.EMPTY);
        menu.getSlot(0).set(new ItemStack(MidnightlurkerModItems.DARK_SPINAL_SHARD.get()));
        if (menu.quickMoveStack(player, 1).getCount() != 16 || menu.getSlot(0).hasItem()
                || player.getInventory().getItem(0).getCount() != 16) {
            helper.fail("A valid shift-click trade did not complete");
        }
        MidnightLurkerBugFixMod.LOGGER.debug("Verified isolated outcast inventory and complete payouts");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void voidGatewayClearance(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // 测试结构可能生成在地下，使用构建高度上限附近的空域。
        BlockPos origin = helper.absolutePos(new BlockPos(1, 2, 1)).atY(level.getMaxBuildHeight() - 8);
        var plate = level.getStructureManager().get(ProcFixHelper.PORTAL_PLATE_VOID).orElseThrow();
        var gateway = level.getStructureManager().get(ProcFixHelper.PORTAL_GATEWAY_VOID).orElseThrow();
        BlockPos floor = origin.offset(1, 0, 1);
        level.setBlock(floor, Blocks.OBSIDIAN.defaultBlockState(), 3);
        BlockPos obstruction = origin.offset(1, 1, 5);
        try {
            if (!ProcFixHelper.canPlaceVoidTemplate(level, origin, gateway)
                    || !ProcFixHelper.canPlaceVoidTemplate(level, origin, plate)) {
                helper.fail("Open gateway footprint or existing base rejected");
            }
            level.setBlock(obstruction, Blocks.CHEST.defaultBlockState(), 3);
            if (ProcFixHelper.canPlaceVoidTemplate(level, origin, gateway)
                    || !ProcFixHelper.canPlaceVoidTemplate(level, origin, plate)) {
                helper.fail("Gateway did not check the full template independently of its plate");
            }
            ServerPlayer player = createMockServerPlayer(level, floor);
            if (!ProcFixHelper.canLand(level, player, player.position())) {
                helper.fail("Safe obsidian landing rejected");
            }
            level.setBlock(floor.above(2), Blocks.STONE.defaultBlockState(), 3);
            if (ProcFixHelper.canLand(level, player, player.position())) {
                helper.fail("A head-only obstruction was missed");
            }
            level.setBlock(floor.above(2), Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(floor, Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            if (ProcFixHelper.canLand(level, player, player.position())
                    || ProcFixHelper.canPlaceVoidTemplate(level, origin, plate)) {
                helper.fail("Unsafe floor accepted or overwritten");
            }
        } finally {
            level.setBlock(obstruction, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(floor.above(2), Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(floor, Blocks.AIR.defaultBlockState(), 3);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void mixinAuditAllServerMixins(GameTestHelper helper) {
        MixinEnvironment.getCurrentEnvironment().audit();
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void mapColorsLeavesCollisionAndSignal(GameTestHelper helper) {
        Block[] mappedBlocks = new Block[]{
                MidnightlurkerModBlocks.DARK_SPINAL_CHECKERED_DEEPSLATE.get(),
                MidnightlurkerModBlocks.GLOOMSTONE_ALTER.get(),
                MidnightlurkerModBlocks.UMBRAL_OAK_LEAVES.get(),
                MidnightlurkerModBlocks.HOWLING_WILLOW_LEAVES.get(),
                MidnightlurkerModBlocks.HANGING_HOWLING_WILLOW_LEAVES.get(),
                MidnightlurkerModBlocks.MYOVECRA.get(),
                MidnightlurkerModBlocks.CALLUS_MYOVECRA.get(),
                MidnightlurkerModBlocks.VOID_GATEWAY_BLOCK.get(),
                MidnightlurkerModBlocks.BURNTOUT_LANTERN.get(),
                MidnightlurkerModBlocks.UMBURN_FIRE.get()
        };
        for (Block block : mappedBlocks) {
            MapColor color = block.defaultMapColor();
            if (color == MapColor.NONE) {
                helper.fail("Block still has MapColor.NONE: " + ForgeRegistries.BLOCKS.getKey(block));
                return;
            }
        }

        // 三种树叶不应要求正确工具掉落，恢复空手与剪刀掉落
        Block[] leaves = new Block[]{
                MidnightlurkerModBlocks.UMBRAL_OAK_LEAVES.get(),
                MidnightlurkerModBlocks.HOWLING_WILLOW_LEAVES.get(),
                MidnightlurkerModBlocks.HANGING_HOWLING_WILLOW_LEAVES.get()
        };
        for (Block leaf : leaves) {
            if (leaf.defaultBlockState().requiresCorrectToolForDrops()) {
                helper.fail("Leaf block still requiresCorrectToolForDrops: " + ForgeRegistries.BLOCKS.getKey(leaf));
                return;
            }
        }

        // 树荫光照恢复
        BlockState umbralLeaf = MidnightlurkerModBlocks.UMBRAL_OAK_LEAVES.get().defaultBlockState();
        if (umbralLeaf.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) != 1) {
            helper.fail("UmbralOakLeaves getLightBlock expected 1");
            return;
        }

        // 木按钮与木压力板无实体碰撞箱
        Block[] noCollisionBlocks = new Block[]{
                MidnightlurkerModBlocks.UMBRAL_OAK_BUTTON.get(),
                MidnightlurkerModBlocks.HOWLING_WILLOW_BUTTON.get(),
                MidnightlurkerModBlocks.UMBRAL_OAK_PRESSURE_PLATE.get(),
                MidnightlurkerModBlocks.HOWLING_WILLOW_PRESSURE_PLATE.get()
        };
        for (Block b : noCollisionBlocks) {
            if (!b.defaultBlockState().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) {
                helper.fail("Button/PressurePlate still has collision shape: " + ForgeRegistries.BLOCKS.getKey(b));
                return;
            }
        }

        // BeholderBlock#getSignal 在非 Level 的 EmptyBlockGetter 下不得抛 ClassCastException
        BlockState beholder = MidnightlurkerModBlocks.BEHOLDER.get().defaultBlockState();
        beholder.getSignal(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.NORTH);
        BlockState echoBeholder = MidnightlurkerModBlocks.ECHOING_BEHOLDER.get().defaultBlockState();
        echoBeholder.getSignal(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.NORTH);

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void entityTrackingCategoriesAndPhantomSounds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
            if (key != null && "midnightlurker".equals(key.getNamespace())) {
                if (type.clientTrackingRange() > 16) {
                    helper.fail("Entity tracking range too large (" + type.clientTrackingRange() + "): " + key);
                    return;
                }
            }
        }
        if (MidnightlurkerModEntities.VILLAGER_OUTCAST.get().getCategory() != MobCategory.CREATURE) {
            helper.fail("VILLAGER_OUTCAST category should be CREATURE");
            return;
        }
        if (MidnightlurkerModEntities.VOID_MISSILE_PROJECTILE.get().getCategory() != MobCategory.MISC) {
            helper.fail("VOID_MISSILE_PROJECTILE category should be MISC");
            return;
        }

        // 三个幻影实体受击/死亡音效必须非空
        MidnightPhantomHeadEntity ph = MidnightlurkerModEntities.MIDNIGHT_PHANTOM_HEAD.get().create(level);
        MidnightPhantomLurkerEntity pl = MidnightlurkerModEntities.MIDNIGHT_PHANTOM_LURKER.get().create(level);
        MidnightPhantomLurkerRendererEntity pr = MidnightlurkerModEntities.MIDNIGHT_PHANTOM_LURKER_RENDERER.get().create(level);
        if (ph == null || pl == null || pr == null) {
            helper.fail("Failed to create phantom entities");
            return;
        }
        if (ph.getHurtSound(level.damageSources().generic()) == null || ph.getDeathSound() == null
                || pl.getHurtSound(level.damageSources().generic()) == null || pl.getDeathSound() == null
                || pr.getHurtSound(level.damageSources().generic()) == null || pr.getDeathSound() == null) {
            helper.fail("Phantom entity hurt/death sound returned null");
            return;
        }

        // OnyxArrowEntity 不返回共享静态单例
        OnyxArrowEntity arrow = new OnyxArrowEntity(MidnightlurkerModEntities.ONYX_ARROW.get(), level);
        try {
            java.lang.reflect.Method pickupMethod = OnyxArrowEntity.class.getDeclaredMethod("getPickupItem");
            pickupMethod.setAccessible(true);
            ItemStack p1 = (ItemStack) pickupMethod.invoke(arrow);
            ItemStack p2 = (ItemStack) pickupMethod.invoke(arrow);
            if (p1 == p2) {
                helper.fail("OnyxArrowEntity#getPickupItem returned shared singleton ItemStack");
                return;
            }
        } catch (Throwable t) {
            helper.fail("Failed to invoke OnyxArrowEntity#getPickupItem: " + t.getMessage());
            return;
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void containersPortableItemsAndMcr63(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));

        // 5 个残页便携道具：铁砧改名不含 Inventory 键不得 NPE，且干净物品不写空 {} NBT
        Item[] pages = new Item[]{
                MidnightlurkerModItems.OUTCAST_TORN_PAGE_APALLO.get(),
                MidnightlurkerModItems.OUTCAST_TORN_PAGE_BASILISK.get(),
                MidnightlurkerModItems.OUTCAST_TORN_PAGE_CERES.get(),
                MidnightlurkerModItems.OUTCAST_TORN_PAGE_DIOGENES.get(),
                MidnightlurkerModItems.OUTCAST_TORN_PAGE_ENOS.get()
        };
        for (Item page : pages) {
            ItemStack clean = new ItemStack(page);
            page.getShareTag(clean);
            if (clean.hasTag()) {
                helper.fail("MCR-22 violated on clean page item: " + ForgeRegistries.ITEMS.getKey(page));
                return;
            }
            CompoundTag renamedTag = new CompoundTag();
            CompoundTag display = new CompoundTag();
            display.putString("Name", "{\"text\":\"Renamed\"}");
            renamedTag.put("display", display);
            page.readShareTag(clean, renamedTag);
        }

        // UmbralOakBarrel MCR-63 结构战利品表解包 + MCR-11 缓存槽位 + MCR-43 可翻译标题
        level.setBlock(absPos, MidnightlurkerModBlocks.UMBRAL_OAK_BARREL.get().defaultBlockState(), 3);
        if (!(level.getBlockEntity(absPos) instanceof UmbralOakBarrelBlockEntity barrelBe)) {
            helper.fail("UmbralOakBarrelBlockEntity not created");
            return;
        }
        int[] s1 = barrelBe.getSlotsForFace(Direction.UP);
        int[] s2 = barrelBe.getSlotsForFace(Direction.DOWN);
        if (s1 != s2) {
            helper.fail("UmbralOakBarrelBlockEntity#getSlotsForFace not cached");
            return;
        }
        barrelBe.setLootTable(new ResourceLocation("minecraft", "chests/simple_dungeon"), 12345L);
        ServerPlayer player = createMockServerPlayer(level, absPos);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeBlockPos(absPos);
        UmbralOakBarrelGuiMenu menu = new UmbralOakBarrelGuiMenu(1, player.getInventory(), buf);
        if (barrelBe.saveWithFullMetadata().contains("LootTable")) {
            helper.fail("MCR-63 failed: UmbralOakBarrel lootTable was not unpacked on menu open");
            return;
        }
        if (!menu.stillValid(player)) {
            helper.fail("UmbralOakBarrelGuiMenu#stillValid returned false for adjacent player");
            return;
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void zeroDivisionAndAiGoalNpeSafety(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));

        // 1. VoidEye 默认 DATA_RandomRadiusMaxTime = 0 时执行 tick 不得除零崩服
        VoidEyeEntity voidEye = MidnightlurkerModEntities.VOID_EYE.get().create(level);
        if (voidEye == null) {
            helper.fail("Failed to create VoidEyeEntity");
            return;
        }
        voidEye.setPos(absPos.getX() + 0.5, absPos.getY() + 2.0, absPos.getZ() + 0.5);
        voidEye.getEntityData().set(VoidEyeEntity.DATA_RandomRadiusMaxTime, 0);
        VoidEyeOnEntityTickUpdateProcedure.execute(level, absPos.getX(), absPos.getY() + 2, absPos.getZ(), voidEye);

        // 2. VoidOnyxPickaxeProjectile 与 VoidScytheProjectile 在致命速率 vx = 1.074 (15 - round(1.153*13) == 0) 下不得 % 0L 崩服
        VoidOnyxPickaxeProjectileEntity pickProj = MidnightlurkerModEntities.VOID_ONYX_PICKAXE_PROJECTILE.get().create(level);
        VoidScytheProjectileEntity scytheProj = MidnightlurkerModEntities.VOID_SCYTHE_PROJECTILE.get().create(level);
        if (pickProj == null || scytheProj == null) {
            helper.fail("Failed to create projectile entities");
            return;
        }
        pickProj.setPos(absPos.getX() + 0.5, absPos.getY() + 3.0, absPos.getZ() + 0.5);
        pickProj.setDeltaMovement(new Vec3(1.074, 0.0, 0.0));
        VoidOnyxPickaxeProjectileOnEntityTickUpdateProcedure.execute(level, absPos.getX(), absPos.getY() + 3, absPos.getZ(), pickProj);

        scytheProj.setPos(absPos.getX() + 0.5, absPos.getY() + 3.0, absPos.getZ() + 0.5);
        scytheProj.setDeltaMovement(new Vec3(1.074, 0.0, 0.0));
        VoidScytheProjectileOnEntityTickUpdateProcedure.execute(level, absPos.getX(), absPos.getY() + 3, absPos.getZ(), scytheProj);

        // 3. Omineye isAggressive == true 且 target == null 不得 NPE
        OmineyeEntity omineye = MidnightlurkerModEntities.OMINEYE.get().create(level);
        if (omineye == null) {
            helper.fail("Failed to create OmineyeEntity");
            return;
        }
        omineye.setPos(absPos.getX() + 0.5, absPos.getY() + 2.0, absPos.getZ() + 0.5);
        omineye.setAggressive(true);
        omineye.setTarget(null);
        OmineyeOnEntityTickUpdateProcedure.execute(level, absPos.getX(), absPos.getY() + 2, absPos.getZ(), omineye);

        // 4. Disciple & MidnightPhantomHead 无目标 tick 安全
        DiscipleEntity disciple = MidnightlurkerModEntities.DISCIPLE.get().create(level);
        MidnightPhantomHeadEntity phantomHead = MidnightlurkerModEntities.MIDNIGHT_PHANTOM_HEAD.get().create(level);
        if (disciple != null) {
            disciple.setPos(absPos.getX() + 0.5, absPos.getY() + 2.0, absPos.getZ() + 0.5);
            disciple.aiStep();
        }
        if (phantomHead != null) {
            phantomHead.setPos(absPos.getX() + 0.5, absPos.getY() + 2.0, absPos.getZ() + 0.5);
            phantomHead.aiStep();
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void bypassInvulnerabilityKillAllowed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));

        MidnightLurkerBossEntity boss = MidnightlurkerModEntities.MIDNIGHT_LURKER_BOSS.get().create(level);
        MidnightLurkerBossFinalFormEntity finalBoss = MidnightlurkerModEntities.MIDNIGHT_LURKER_BOSS_FINAL_FORM.get().create(level);
        MidnightLurkerEntity lurker = MidnightlurkerModEntities.MIDNIGHT_LURKER.get().create(level);
        if (boss == null || finalBoss == null || lurker == null) {
            helper.fail("Failed to instantiate boss/lurker entities");
            return;
        }
        boss.setPos(absPos.getX() + 0.5, absPos.getY() + 1.0, absPos.getZ() + 0.5);
        finalBoss.setPos(absPos.getX() + 1.5, absPos.getY() + 1.0, absPos.getZ() + 0.5);
        lurker.setPos(absPos.getX() + 2.5, absPos.getY() + 1.0, absPos.getZ() + 0.5);
        level.addFreshEntity(boss);
        level.addFreshEntity(finalBoss);
        level.addFreshEntity(lurker);

        boss.kill();
        finalBoss.kill();
        lurker.kill();

        if (!boss.isDeadOrDying() && !boss.isRemoved()) {
            helper.fail("MidnightLurkerBoss survived /kill");
            return;
        }
        if (!finalBoss.isDeadOrDying() && !finalBoss.isRemoved()) {
            helper.fail("MidnightLurkerBossFinalForm survived /kill");
            return;
        }
        if (!lurker.isDeadOrDying() && !lurker.isRemoved()) {
            helper.fail("MidnightLurker survived /kill");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void torchConfigAndBlockGriefProtection(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos torchPos = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos bedrockPos = helper.absolutePos(new BlockPos(3, 2, 2));
        BlockPos chestPos = helper.absolutePos(new BlockPos(4, 2, 2));

        level.setBlock(torchPos.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(torchPos, Blocks.TORCH.defaultBlockState(), 3);
        level.setBlock(bedrockPos, Blocks.BEDROCK.defaultBlockState(), 3);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);

        // 验证关闭 LURKER_EXTINGUISH_TORCHES 后，调用火把熄灭过程绝不会熄灭火把
        boolean oldVal = LurkerConfigConfiguration.LURKER_EXTINGUISH_TORCHES.get();
        try {
            LurkerConfigConfiguration.LURKER_EXTINGUISH_TORCHES.set(false);
            LurkerExtinguishTorchesProcedure.execute(level, torchPos.getX(), torchPos.getY(), torchPos.getZ());
            if (!level.getBlockState(torchPos).is(Blocks.TORCH)) {
                helper.fail("Torch was extinguished despite LURKER_EXTINGUISH_TORCHES = false");
                return;
            }
        } finally {
            LurkerConfigConfiguration.LURKER_EXTINGUISH_TORCHES.set(oldVal);
        }

        // 验证破墙与传送门点火不得破坏基岩与箱子
        MidnightLurkerEntity lurker = MidnightlurkerModEntities.MIDNIGHT_LURKER.get().create(level);
        if (lurker != null) {
            lurker.setPos(bedrockPos.getX() + 0.5, bedrockPos.getY(), bedrockPos.getZ() + 0.5);
            MidnightLurkerBreakBlocksInstantlyProcedureProcedure.execute(level, bedrockPos.getX(), bedrockPos.getY(), bedrockPos.getZ(), lurker);
            MidnightLurkerBreakBlocksInstantlyProcedureProcedure.execute(level, chestPos.getX(), chestPos.getY(), chestPos.getZ(), lurker);
        }
        ServerPlayer player = createMockServerPlayer(level, bedrockPos);
        WarpAndSteelRightclickedOnBlockProcedure.execute(level, bedrockPos.getX(), bedrockPos.getY() - 1, bedrockPos.getZ(), player, new ItemStack(MidnightlurkerModItems.WARP_AND_STEEL.get()));
        WarpAndSteelRightclickedOnBlockProcedure.execute(level, chestPos.getX(), chestPos.getY() - 1, chestPos.getZ(), player, new ItemStack(MidnightlurkerModItems.WARP_AND_STEEL.get()));

        if (!level.getBlockState(bedrockPos).is(Blocks.BEDROCK)) {
            helper.fail("Bedrock was destroyed by lurker or warp_and_steel");
            return;
        }
        if (!level.getBlockState(chestPos).is(Blocks.CHEST)) {
            helper.fail("Chest container was destroyed by lurker or warp_and_steel");
            return;
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aggroLogicAndVitalityEffectThrottle(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));
        ServerPlayer player = createMockServerPlayer(level, absPos);
        Cow cow = EntityType.COW.create(level);
        if (cow != null) {
            cow.setPos(absPos.getX() + 1.5, absPos.getY() + 1.0, absPos.getZ() + 0.5);
            level.addFreshEntity(cow);
        }

        // 附近只有普通奶牛而无激怒潜伏者时，不得错误施加 LURKER_ANGERED
        AggroPotionAddTickProcedure.execute(level, absPos.getX(), absPos.getY() + 1, absPos.getZ(), player);
        if (player.hasEffect(MidnightlurkerModMobEffects.LURKER_ANGERED.get())) {
            helper.fail("AggroPotionAddTickProcedure still inverted: applied LURKER_ANGERED near vanilla cow");
            return;
        }

        // VitalityCrystalBoost 剩余 150 tick 时不应被每 tick 重置回 200 tick
        player.addEffect(new MobEffectInstance(MidnightlurkerModMobEffects.VITALITY_CRYSTAL_BOOST.get(), 150, 0, false, false));
        VitalityCrystalBoostOnEffectActiveTickProcedure.execute(player);
        MobEffectInstance after = player.getEffect(MidnightlurkerModMobEffects.VITALITY_CRYSTAL_BOOST.get());
        if (after == null || after.getDuration() > 150) {
            helper.fail("VitalityCrystalBoost still spamming duration reset to 200 every tick");
            return;
        }

        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void networkGuiSecurityAndWorkQueueSafety(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));
        ServerPlayer player = createMockServerPlayer(level, absPos);

        // 未打开交易菜单与祭坛菜单时伪造发包不得刷经验球或启动 Boss 战
        OutcastTradesSlotMessage.handleSlotAction(player, 1, 1, 0, absPos.getX(), absPos.getY(), absPos.getZ());
        GloomstoneAlterGuiButtonMessage.handleButtonAction(player, 0, absPos.getX(), absPos.getY(), absPos.getZ());

        // 延迟队列放入抛异常任务与负延迟任务不得击穿主循环
        MidnightlurkerMod.queueServerWork(-5, () -> {
            throw new RuntimeException("Intentional GameTest queue exception");
        });
        MidnightlurkerMod.queueServerWork(0, null);

        helper.runAfterDelay(3, helper::succeed);
    }

    @GameTest(template = EMPTY)
    public static void datapackTagsLootAndAdvancements(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absPos = helper.absolutePos(new BlockPos(2, 2, 2));

        TagKey<Block> needsNetherite = BlockTags.create(new ResourceLocation("forge", "needs_netherite_tool"));
        if (!MidnightlurkerModBlocks.VOID_ONYX_ORE.get().defaultBlockState().is(needsNetherite)
                || !MidnightlurkerModBlocks.VOID_ONYX_BLOCK.get().defaultBlockState().is(needsNetherite)) {
            helper.fail("void_onyx_ore / void_onyx_block missing forge:needs_netherite_tool tag");
            return;
        }
        if (!MidnightlurkerModBlocks.MYOVECRA.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_HOE)) {
            helper.fail("myovecra missing minecraft:mineable/hoe tag");
            return;
        }

        LootTable lurklingLoot = level.getServer().getLootData().getLootTable(new ResourceLocation("midnightlurker", "entities/lurkling"));
        LootTable outcastLoot = level.getServer().getLootData().getLootTable(new ResourceLocation("midnightlurker", "entities/villager_outcast"));
        if (lurklingLoot == LootTable.EMPTY || outcastLoot == LootTable.EMPTY) {
            helper.fail("Entity loot table failed to load");
            return;
        }

        // 进度与交互过程在安全调用下不得崩溃
        ServerPlayer player = createMockServerPlayer(level, absPos);
        AdvancementBossesGetProcedure.execute(player, player);
        BeholderOnBlockRightClickedProcedure.execute(level, absPos.getX(), absPos.getY(), absPos.getZ(), player);

        helper.succeed();
    }
}
