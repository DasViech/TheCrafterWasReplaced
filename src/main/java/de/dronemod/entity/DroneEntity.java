package de.dronemod.entity;

import com.geckolib.animation.object.PlayState;
import de.dronemod.inventory.DroneMenu;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.Container;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.Containers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import de.dronemod.item.ModItems;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import de.dronemod.scripting.controller.DroneScriptController;



public class DroneEntity extends Mob implements GeoEntity {

    private final DroneScriptController scriptController;

    private static final EntityDataAccessor<Integer> DATA_HURT =
            SynchedEntityData.defineId(
                    DroneEntity.class,
                    EntityDataSerializers.INT
            );

    private static final EntityDataAccessor<Integer> DATA_HURT_DIR =
            SynchedEntityData.defineId(
                    DroneEntity.class,
                    EntityDataSerializers.INT
            );

    private static final EntityDataAccessor<Float> DATA_DAMAGE =
            SynchedEntityData.defineId(
                    DroneEntity.class,
                    EntityDataSerializers.FLOAT
            );

    private final AnimatableInstanceCache geoCache =
            GeckoLibUtil.createInstanceCache(this);

    private final SimpleContainer inventory = new SimpleContainer(9);

    public DroneEntity(EntityType<? extends DroneEntity> entityType, Level level) {
        super(entityType, level);
        this.scriptController = new DroneScriptController(this);
        setNoGravity(true);
    }

    public boolean moveOneBlock(Direction direction) {
        Vec3 movement = new Vec3(
                direction.getStepX(),
                direction.getStepY(),
                direction.getStepZ()
        );

        BlockPos targetPos = BlockPos.containing(
                getX(), getY(), getZ()
        ).relative(direction);

        if (!level().getBlockState(targetPos).isAir()) {
            return false;
        }

        AABB targetBox = getBoundingBox().move(movement);

        if (!level().noCollision(this, targetBox)) {
            return false;
        }

        if (direction.getAxis() != Direction.Axis.Y) {
            setYRot(direction.toYRot());
            setYHeadRot(direction.toYRot());
            setYBodyRot(direction.toYRot());
        }

        setPos(
                getX() + movement.x,
                getY() + movement.y,
                getZ() + movement.z
        );

        if (direction.getAxis() != Direction.Axis.Y) {
            triggerAnim("flight", "flight_forward");
        }

        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        //permanent rotating animation
        controllers.add(
                new AnimationController<>("propeller", state ->
                        state.setAndContinue(
                                RawAnimation.begin().thenLoop("propeller_spin")
                        )
                )
        );

        //flight animation
        controllers.add(
                new AnimationController<>("flight", state -> PlayState.STOP)
                        .triggerableAnim(
                                "flight_forward",
                                RawAnimation.begin().thenPlay("flight_forward")
                        )
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    public Container getInventory() {
        return inventory;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);

            if (!stack.isEmpty()) {
                output.store(
                        "Slot" + i,
                        ItemStack.CODEC,
                        stack
                );
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = input.read(
                    "Slot" + i,
                    ItemStack.CODEC
            ).orElse(ItemStack.EMPTY);

            inventory.setItem(i, stack);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new ExtendedMenuProvider<Integer>() {

                @Override
                public Component getDisplayName() {
                    return Component.literal("Drone");
                }

                @Override
                public Integer getScreenOpeningData(ServerPlayer player) {
                    return DroneEntity.this.getId();
                }

                @Override
                public DroneMenu createMenu(
                        int containerId,
                        Inventory inventory,
                        Player player
                ) {
                    return new DroneMenu(
                            containerId,
                            inventory,
                            DroneEntity.this.getId()
                    );
                }
            });
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        super.dropAllDeathLoot(level, source);

        Containers.dropContents(level, this, inventory);

        spawnAtLocation(level, ModItems.DRONE);
    }

    public boolean mineBlock(ServerLevel level) {
        BlockPos blockPos = this.blockPosition().below();

        BlockState state = level.getBlockState(blockPos);

        // Only allow blocks with hardness <= stone
        float hardness = state.getDestroySpeed(level, blockPos);

        if (state.isAir() || hardness < 0 || hardness > 1.5f) {
            return false;
        }

        // Get block drops
        BlockEntity blockEntity = level.getBlockEntity(blockPos);

        List<ItemStack> drops = Block.getDrops(
                state,
                level,
                blockPos,
                blockEntity
        );

        // Simulate adding all drops
        SimpleContainer simulatedInventory =
                new SimpleContainer(inventory.getContainerSize());

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            simulatedInventory.setItem(i, inventory.getItem(i).copy());
        }

        for (ItemStack drop : drops) {
            ItemStack remaining = simulatedInventory.addItem(drop.copy());

            if (!remaining.isEmpty()) {
                return false;
            }
        }

        // Destroy block without dropping items into the world
        if (!level.destroyBlock(blockPos, false, this, 512)) {
            return false;
        }

        // Add drops to drone inventory
        for (ItemStack drop : drops) {
            inventory.addItem(drop.copy());
        }

        return true;
    }

    public boolean placeBlock(ServerLevel level) {
        return placeBlock(level, null);
    }

    public boolean placeBlock(ServerLevel level, Block requestedBlock) {
        BlockPos blockPos = this.blockPosition().below();

        // Target must be replaceable
        if (!level.getBlockState(blockPos).canBeReplaced()) {
            return false;
        }

        // Find matching block in drone inventory
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);

            if (!(stack.getItem() instanceof BlockItem blockItem)) {
                continue;
            }

            // Skip blocks that do not match the requested block
            if (requestedBlock != null && blockItem.getBlock() != requestedBlock) {
                continue;
            }

            ItemStack placementStack = stack.copy();

            BlockHitResult hitResult = new BlockHitResult(
                    Vec3.atCenterOf(blockPos),
                    Direction.UP,
                    blockPos,
                    false
            );

            BlockPlaceContext context = new BlockPlaceContext(
                    level,
                    null,
                    InteractionHand.MAIN_HAND,
                    placementStack,
                    hitResult
            );

            InteractionResult result = blockItem.place(context);

            if (result.consumesAction()) {
                stack.shrink(1);
                return true;
            }
        }

        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);

        builder.define(DATA_DAMAGE, 0.0F);
        builder.define(DATA_HURT, 0);
        builder.define(DATA_HURT_DIR, 1);
    }

    public float getDamage() {
        return this.entityData.get(DATA_DAMAGE);
    }

    public void setDamage(float damage) {
        this.entityData.set(DATA_DAMAGE, damage);
    }

    @Override
    public void tick() {
        super.tick();

        if (!level().isClientSide()) {
            if (getDamage() > 0.0F) {
                setDamage(Math.max(0.0F, getDamage() - 1.0F));
            }

            scriptController.tick();
        }
    }

    public int getHurtTime() {
        return this.entityData.get(DATA_HURT);
    }

    public void setHurtTime(int hurtTime) {
        this.entityData.set(DATA_HURT, hurtTime);
    }

    public int getDroneHurtDir() {
        return this.entityData.get(DATA_HURT_DIR);
    }

    public void setDroneHurtDir(int hurtDir) {
        this.entityData.set(DATA_HURT_DIR, hurtDir);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isRemoved()) {
            return true;
        }

        if (this.isInvulnerableToBase(source)) {
            return false;
        }

        setDroneHurtDir(-getDroneHurtDir());
        setHurtTime(10);

        this.markHurt();

        setDamage(getDamage() + damage * 10.0F);

        this.gameEvent(
                net.minecraft.world.level.gameevent.GameEvent.ENTITY_DAMAGE,
                source.getEntity()
        );

        Entity attacker = source.getEntity();

        boolean creativePlayer =
                attacker instanceof Player player
                        && player.getAbilities().instabuild;

        if (creativePlayer) {
            this.discard();
        } else if (getDamage() > 40.0F) {
            dropAllDeathLoot(level, source);
            this.discard();
        }

        return true;
    }

    private Container getContainerBelow(ServerLevel level) {
        BlockPos blockPos = this.blockPosition().below();

        BlockEntity blockEntity = level.getBlockEntity(blockPos);

        if (blockEntity instanceof Container container) {
            return container;
        }

        return null;
    }

    public int takeItem(ServerLevel level, Item item, int amount) {
        Container container = getContainerBelow(level);

        if (container == null) {
            return 0;
        }

        int remaining = amount;
        int transferred = 0;

        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);

            if (!stack.is(item)) {
                continue;
            }

            int available = stack.getCount();
            int toTransfer = Math.min(available, remaining);

            ItemStack extracted = stack.copy();
            extracted.setCount(toTransfer);

            int leftover = inventory.addItem(extracted).getCount();
            int actuallyTransferred = toTransfer - leftover;

            stack.shrink(actuallyTransferred);

            transferred += actuallyTransferred;
            remaining -= actuallyTransferred;

            if (remaining <= 0) {
                break;
            }
        }

        container.setChanged();

        return transferred;
    }

    public int takeItem(ServerLevel level, Item item) {
        return takeItem(level, item, Integer.MAX_VALUE);
    }

    public int storeItem(ServerLevel level, Item item, int amount) {
        Container container = getContainerBelow(level);

        if (container == null) {
            return 0;
        }

        int remaining = amount;
        int transferred = 0;

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);

            if (!stack.is(item)) {
                continue;
            }

            int available = stack.getCount();
            int toTransfer = Math.min(available, remaining);

            ItemStack extracted = stack.copy();
            extracted.setCount(toTransfer);

            int actuallyTransferred = 0;

            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack targetStack = container.getItem(slot);

                if (targetStack.isEmpty()) {
                    int maxTransfer = Math.min(
                            toTransfer - actuallyTransferred,
                            extracted.getMaxStackSize()
                    );

                    ItemStack newStack = extracted.copy();
                    newStack.setCount(maxTransfer);

                    container.setItem(slot, newStack);
                    actuallyTransferred += maxTransfer;
                }
                else if (targetStack.is(item) && targetStack.getCount() < targetStack.getMaxStackSize()) {
                    int space = targetStack.getMaxStackSize() - targetStack.getCount();
                    int transfer = Math.min(
                            space,
                            toTransfer - actuallyTransferred
                    );

                    targetStack.grow(transfer);
                    actuallyTransferred += transfer;
                }

                if (actuallyTransferred >= toTransfer) {
                    break;
                }
            }

            stack.shrink(actuallyTransferred);

            transferred += actuallyTransferred;
            remaining -= actuallyTransferred;

            if (remaining <= 0) {
                break;
            }
        }

        container.setChanged();

        return transferred;
    }

    public int storeItem(ServerLevel level, Item item) {
        return storeItem(level, item, Integer.MAX_VALUE);
    }

    public DroneScriptController getScriptController() {
        return scriptController;
    }

}