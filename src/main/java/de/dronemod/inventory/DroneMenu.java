
package de.dronemod.inventory;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import de.dronemod.entity.DroneEntity;
import de.dronemod.registry.ModMenuTypes;

public class DroneMenu extends AbstractContainerMenu {

    private final SimpleContainer droneInventory;
    private final DroneEntity drone;

    public DroneMenu(
            int containerId,
            Inventory playerInventory,
            Integer entityId
    ) {
        super(ModMenuTypes.DRONE_MENU, containerId);

        // Find the drone using its entity ID
        if (playerInventory.player.level().getEntity(entityId) instanceof DroneEntity foundDrone) {
            this.drone = foundDrone;
            this.droneInventory = (SimpleContainer) foundDrone.getInventory();
        } else {
            this.drone = null;
            this.droneInventory = new SimpleContainer(9);
        }

        // Drone inventory: 3x3
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(
                        droneInventory,
                        col + row * 3,
                        62 + col * 18,
                        17 + row * 18
                ));
            }
        }

        // Player inventory: 3 rows, 9 columns
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(
                        playerInventory,
                        col + row * 9 + 9,
                        8 + col * 18,
                        84 + row * 18
                ));
            }
        }

        // Hotbar
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(
                    playerInventory,
                    col,
                    8 + col * 18,
                    142
            ));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();

            if (index < 9) {
                if (!this.moveItemStackTo(stack, 9, 45, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(stack, 0, 9, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return drone != null
                && drone.isAlive()
                && drone.distanceToSqr(player) <= 64.0;
    }

    public DroneEntity getDrone() {
        return drone;
    }

}
