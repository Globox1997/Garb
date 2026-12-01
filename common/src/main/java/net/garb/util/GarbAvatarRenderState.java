package net.garb.util;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;

public class GarbAvatarRenderState extends AvatarRenderState {

    public ItemStack backStack = ItemStack.EMPTY;
    public ItemStack beltStack = ItemStack.EMPTY;
    public final ItemStackRenderState backItem = new ItemStackRenderState();
    public final ItemStackRenderState beltItem = new ItemStackRenderState();
}
