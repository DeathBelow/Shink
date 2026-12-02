package com.deathbelow.shincolle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A waypoint remembers the next waypoint of its route. */
public class WaypointBlockEntity extends BlockEntity {
    private BlockPos next;
    /** A Crane where ships stop until it's done with them. */
    private BlockPos crane;

    public BlockPos getCrane() {
        return crane;
    }

    public void setCrane(BlockPos crane) {
        this.crane = crane;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Far corner of the box a mining ship clears (the waypoint is the other corner); null = tunnel ahead. */
    private BlockPos mineCorner;

    public BlockPos getMineCorner() {
        return mineCorner;
    }

    public void setMineCorner(BlockPos corner) {
        this.mineCorner = corner;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** A furnace or chest the ships stationed here work with (cooking, crafting). */
    private BlockPos work;

    public BlockPos getWork() {
        return work;
    }

    public void setWork(BlockPos work) {
        this.work = work;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public WaypointBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.WAYPOINT_BE.get(), pos, state);
    }

    public BlockPos getNext() {
        return next;
    }

    public void setNext(BlockPos next) {
        this.next = next;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (crane != null) {
            out.putInt("CraneX", crane.getX());
            out.putInt("CraneY", crane.getY());
            out.putInt("CraneZ", crane.getZ());
        }
        if (mineCorner != null) {
            out.putInt("MineX", mineCorner.getX());
            out.putInt("MineY", mineCorner.getY());
            out.putInt("MineZ", mineCorner.getZ());
        }
        if (work != null) {
            out.putInt("WorkX", work.getX());
            out.putInt("WorkY", work.getY());
            out.putInt("WorkZ", work.getZ());
        }
        if (next != null) {
            out.putInt("NextX", next.getX());
            out.putInt("NextY", next.getY());
            out.putInt("NextZ", next.getZ());
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        crane = in.getInt("CraneY").isPresent()
                ? new BlockPos(in.getIntOr("CraneX", 0), in.getIntOr("CraneY", 0), in.getIntOr("CraneZ", 0)) : null;
        mineCorner = in.getInt("MineY").isPresent()
                ? new BlockPos(in.getIntOr("MineX", 0), in.getIntOr("MineY", 0), in.getIntOr("MineZ", 0)) : null;
        work = in.getInt("WorkY").isPresent()
                ? new BlockPos(in.getIntOr("WorkX", 0), in.getIntOr("WorkY", 0), in.getIntOr("WorkZ", 0)) : null;
        next = in.getInt("NextY").isPresent()
                ? new BlockPos(in.getIntOr("NextX", 0), in.getIntOr("NextY", 0), in.getIntOr("NextZ", 0)) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
