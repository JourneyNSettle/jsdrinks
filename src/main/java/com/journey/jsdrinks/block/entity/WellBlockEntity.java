package com.journey.jsdrinks.block.entity;

import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import com.journey.jsdrinks.JSDConfig;
import com.journey.jsdrinks.registry.JSDWells;
import com.journey.jsdrinks.well.WellAttachments;
import com.journey.jsdrinks.well.WellTags;
import com.journey.jsdrinks.block.well.WellBlock;
import com.journey.jsdrinks.block.well.WellGeometry;
import com.journey.jsdrinks.well.HandLink;
import com.journey.jsdrinks.well.WellFluid;
import com.journey.jsdrinks.well.WellShaft;

import java.util.UUID;

public class WellBlockEntity extends BlockEntity {
    private double storedLevel;
    private int maxFluidLevel;
    private long lastChangeTick;
    private Fluid fluid = Fluids.EMPTY;
    private int scanCooldown;
    private boolean scanDirty = true;
    private int rotationTimer;
    private float crankAngle;
    private int requiredFill;
    private double requiredDescent;
    private UUID linkedPlayer;
    private UUID bucketUuid;
    private ItemStack savedBucket = ItemStack.EMPTY;
    private double bucketX;
    private double bucketY;
    private double bucketZ;
    private int clientEntityId = -1;
    private boolean restorePending;
    private boolean released;

    public WellBlockEntity(BlockPos pos, BlockState state) {
        super(JSDWells.WELL_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WellBlockEntity well) {
        well.serverTick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, WellBlockEntity well) {
        if (well.rotationTimer > 0) {
            well.rotationTimer--;
        }
    }

    public void serverTick() {
        if (level == null || level.isClientSide) {
            return;
        }
        long now = Calendars.get(level).getTicks();
        if (restorePending) {
            if (!restoreBucket()) {
                return;
            }
        } else if (bucketUuid != null && findBucket() == null && bucketChunkLoaded()) {
            clearBucket(false);
        }

        if (scanDirty || scanCooldown <= 0) {
            scanCooldown = JSDConfig.SCAN_INTERVAL.get();
            scanDirty = false;
            applyScan(now);
        } else {
            scanCooldown--;
        }

        if (rotationTimer > 0) {
            rotationTimer--;
            crankAngle += (float) ((Math.PI * 2.0) / JSDConfig.CRANK_TICKS.get());
            ItemEntity rising = findBucket();
            if (rising != null) {
                crank(rising);
            }
            sync();
        }

        ItemEntity bucket = findBucket();
        if (bucket != null) {
            bucket.setUnlimitedLifetime();
            bucket.setInvulnerable(true);
            tryFill(bucket, now);
            rememberBucket(bucket);
        } else if (linkedPlayer != null) {
            forgetMissingPlayer();
        }
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level == null || level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            return startCrank() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        if (!held.isEmpty()) {
            return link(player, held) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        return unlink(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    public void catchTossed(ItemEntity entity) {
        if (level == null || level.isClientSide) {
            return;
        }
        linkedPlayer = null;
        bucketUuid = entity.getUUID();
        clientEntityId = entity.getId();
        savedBucket = entity.getItem().copy();
        bucketX = entity.getX();
        bucketY = entity.getY();
        bucketZ = entity.getZ();
        entity.setData(WellAttachments.ROPED, true);
        entity.setUnlimitedLifetime();
        entity.setInvulnerable(true);
        restorePending = false;
        sync();
    }

    public void unlinkPlayer(UUID playerId) {
        if (playerId.equals(linkedPlayer)) {
            linkedPlayer = null;
            requiredFill = 0;
            requiredDescent = 0;
            setChanged();
            sync();
        }
    }

    public void onStructureBroken() {
        if (released || level == null || level.isClientSide) {
            return;
        }
        released = true;
        ItemEntity bucket = findBucket();
        if (bucket != null) {
            releaseRope(bucket);
        } else if (!savedBucket.isEmpty() && bucketChunkLoaded()) {
            Block.popResource(level, worldPosition, savedBucket.copy());
        }
        clearPlayerAttachment();
        linkedPlayer = null;
        bucketUuid = null;
        savedBucket = ItemStack.EMPTY;
        requiredFill = 0;
        requiredDescent = 0;
        clientEntityId = -1;
    }

    public void markScanDirty() {
        scanDirty = true;
    }

    public int rotationTimer() {
        return rotationTimer;
    }

    public float crankAngle() {
        return crankAngle;
    }

    public UUID linkedPlayerId() {
        return linkedPlayer;
    }

    public int ropeEntityId() {
        return clientEntityId;
    }

    public void primeForTest(Fluid primed, int depth, double levelValue) {
        this.fluid = primed;
        this.maxFluidLevel = depth;
        this.storedLevel = levelValue;
        this.lastChangeTick = level == null ? 0 : Calendars.get(level).getTicks();
        this.scanCooldown = Integer.MAX_VALUE / 4;
        this.scanDirty = false;
        this.restorePending = false;
    }

    public void attachBucketForTest(ItemEntity entity, int fillMb, double descent) {
        catchTossed(entity);
        this.requiredFill = fillMb;
        this.requiredDescent = descent;
    }

    public Fluid fluidForTest() {
        return fluid;
    }

    public int depthForTest() {
        return maxFluidLevel;
    }

    public double levelForTest() {
        return currentLevel(level == null ? 0 : Calendars.get(level).getTicks());
    }

    private void applyScan(long now) {
        if (level == null) {
            return;
        }
        WellShaft.Result result = WellShaft.scan(level, worldPosition, facing(), JSDConfig.MIN_DEPTH.get());
        if (!result.valid()) {
            maxFluidLevel = 0;
            fluid = Fluids.EMPTY;
            storedLevel = 0;
            setChanged();
            return;
        }
        boolean changed = fluid != result.fluid() || maxFluidLevel != result.depth();
        maxFluidLevel = result.depth();
        fluid = result.fluid();
        if (changed) {
            storedLevel = maxFluidLevel;
            lastChangeTick = now;
        }
        setChanged();
    }

    private boolean startCrank() {
        ItemEntity bucket = findBucket();
        if (bucket == null || !(bucket.getY() < worldPosition.getY())) {
            return false;
        }
        if (rotationTimer == 0) {
            rotationTimer = JSDConfig.CRANK_TICKS.get();
            level.playSound(null, worldPosition, JSDWells.WELL_USE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            sync();
        }
        return true;
    }

    private boolean link(Player player, ItemStack held) {
        long now = Calendars.get(level).getTicks();
        applyScan(now);
        scanCooldown = JSDConfig.SCAN_INTERVAL.get();
        scanDirty = false;
        if (fluid == Fluids.EMPTY) {
            player.displayClientMessage(Component.translatable("block.jsdrinks.well.not_ready"), false);
            return false;
        }
        if (linkedPlayer != null || bucketUuid != null) {
            player.displayClientMessage(Component.translatable("block.jsdrinks.well.busy"), false);
            return false;
        }
        IFluidHandlerItem tank = held.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
        if (tank == null) {
            player.displayClientMessage(Component.translatable("block.jsdrinks.well.not_container"), false);
            return false;
        }
        int capacity = tank.fill(new FluidStack(fluid, 10000), IFluidHandler.FluidAction.SIMULATE);
        if (capacity <= 0) {
            player.displayClientMessage(Component.translatable("block.jsdrinks.well.not_container"), false);
            return false;
        }
        double levelNow = currentLevel(now);
        double cost = JSDConfig.BUCKET_COST.get();
        requiredFill = WellFluid.millibucketsToFill(levelNow, cost, capacity);
        requiredDescent = WellFluid.descent(maxFluidLevel, levelNow, requiredFill, cost);
        ItemStack lowered = player.getAbilities().instabuild ? held.copyWithCount(1) : held.split(1);
        ItemEntity entity = new ItemEntity(level, shaftCenterX(), worldPosition.getY() - 0.15, shaftCenterZ(), lowered);
        entity.setPickUpDelay(40);
        entity.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(entity);
        catchTossed(entity);
        level.playSound(null, worldPosition, JSDWells.WELL_CONNECT.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("block.jsdrinks.well.lowered"), false);
        return true;
    }

    private double shaftCenterX() {
        double sum = 0.0;
        var columns = WellGeometry.columns(worldPosition, facing());
        for (WellGeometry.Column column : columns) {
            sum += column.x() + 0.5;
        }
        return sum / columns.size();
    }

    private double shaftCenterZ() {
        double sum = 0.0;
        var columns = WellGeometry.columns(worldPosition, facing());
        for (WellGeometry.Column column : columns) {
            sum += column.z() + 0.5;
        }
        return sum / columns.size();
    }

    private boolean unlink(Player player) {
        if (!player.getUUID().equals(linkedPlayer)) {
            return false;
        }
        linkedPlayer = null;
        requiredFill = 0;
        requiredDescent = 0;
        player.removeData(WellAttachments.HAND_LINK);
        sync();
        return true;
    }

    private void crank(ItemEntity item) {
        boolean heavy = item.getItem().is(WellTags.BARRELS);
        if (rotationTimer != 0) {
            double offsetX = net.minecraft.util.Mth.clamp(worldPosition.getX() + 0.5 - item.getX(), -0.1, 0.1) / rotationTimer;
            double offsetZ = net.minecraft.util.Mth.clamp(worldPosition.getZ() + 0.5 - item.getZ(), -0.1, 0.1) / rotationTimer;
            item.move(MoverType.SELF, new Vec3(offsetX, 0.0, offsetZ));
        }
        double offsetY = JSDConfig.RAISE_PER_TICK.get();
        if (heavy) {
            offsetY *= 0.5;
        }
        double room = worldPosition.getY() - item.getY();
        if (room <= 0.0) {
            return;
        }
        item.move(MoverType.SELF, new Vec3(0.0, Math.min(offsetY, room), 0.0));
    }

    private void tryFill(ItemEntity item, long now) {
        if (requiredFill <= 0 || fluid == Fluids.EMPTY) {
            return;
        }
        if (!(item.getY() < worldPosition.getY() - requiredDescent) || !(item.getY() < worldPosition.getY() - maxFluidLevel)) {
            return;
        }
        if (!inShaft(item)) {
            releaseRope(item);
            clearBucket(false);
            return;
        }
        IFluidHandlerItem tank = item.getItem().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.ITEM);
        if (tank == null) {
            return;
        }
        double cost = JSDConfig.BUCKET_COST.get();
        double levelNow = currentLevel(now);
        int amount = WellFluid.millibucketsToFill(levelNow, cost, requiredFill);
        if (amount <= 0) {
            return;
        }
        int filled = tank.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
        if (filled <= 0) {
            return;
        }
        storedLevel = levelNow - filled * cost / 1000.0;
        lastChangeTick = now;
        item.setItem(tank.getContainer());
        item.setNoGravity(true);
        requiredFill = 0;
        requiredDescent = 0;
        setChanged();
    }

    private boolean inShaft(ItemEntity item) {
        BlockPos at = item.blockPosition();
        for (WellGeometry.Column column : WellGeometry.columns(worldPosition, facing())) {
            if (column.x() == at.getX() && column.z() == at.getZ()) {
                return true;
            }
        }
        return false;
    }

    private boolean restoreBucket() {
        if (!(level instanceof ServerLevel server)) {
            restorePending = false;
            return true;
        }
        if (bucketUuid != null) {
            Entity existing = server.getEntity(bucketUuid);
            if (existing instanceof ItemEntity item && item.isAlive()) {
                adopt(item);
                restorePending = false;
                return true;
            }
        }
        if (savedBucket.isEmpty()) {
            restorePending = false;
            clearBucket(false);
            return true;
        }
        if (!bucketChunkLoaded()) {
            return false;
        }
        ItemEntity spawned = new ItemEntity(level, bucketX, bucketY, bucketZ, savedBucket.copy());
        spawned.setDeltaMovement(Vec3.ZERO);
        spawned.setUnlimitedLifetime();
        spawned.setInvulnerable(true);
        spawned.setNoGravity(requiredFill <= 0);
        spawned.setData(WellAttachments.ROPED, true);
        level.addFreshEntity(spawned);
        bucketUuid = spawned.getUUID();
        clientEntityId = spawned.getId();
        restorePending = false;
        sync();
        return true;
    }

    private void adopt(ItemEntity item) {
        item.setData(WellAttachments.ROPED, true);
        item.setUnlimitedLifetime();
        item.setInvulnerable(true);
        if (requiredFill <= 0) {
            item.setNoGravity(true);
        }
        clientEntityId = item.getId();
        rememberBucket(item);
    }

    private void rememberBucket(ItemEntity item) {
        savedBucket = item.getItem().copy();
        bucketX = item.getX();
        bucketY = item.getY();
        bucketZ = item.getZ();
        clientEntityId = item.getId();
    }

    private void clearBucket(boolean dropSaved) {
        if (dropSaved && !savedBucket.isEmpty() && level != null) {
            Block.popResource(level, worldPosition, savedBucket.copy());
        }
        bucketUuid = null;
        savedBucket = ItemStack.EMPTY;
        requiredFill = 0;
        requiredDescent = 0;
        clientEntityId = -1;
        setChanged();
    }

    private void forgetMissingPlayer() {
        if (!(level instanceof ServerLevel server) || linkedPlayer == null) {
            return;
        }
        ServerPlayer player = server.getServer().getPlayerList().getPlayer(linkedPlayer);
        if (player == null) {
            return;
        }
        HandLink link = player.getExistingData(WellAttachments.HAND_LINK).orElse(null);
        if (link == null || !link.pos().equals(worldPosition) || !player.level().dimension().equals(link.dimension())) {
            linkedPlayer = null;
            requiredFill = 0;
            requiredDescent = 0;
            setChanged();
        }
    }

    private void clearPlayerAttachment() {
        if (!(level instanceof ServerLevel server) || linkedPlayer == null) {
            return;
        }
        ServerPlayer player = server.getServer().getPlayerList().getPlayer(linkedPlayer);
        if (player != null) {
            HandLink link = player.getExistingData(WellAttachments.HAND_LINK).orElse(null);
            if (link != null && link.pos().equals(worldPosition)) {
                player.removeData(WellAttachments.HAND_LINK);
            }
        }
    }

    private void clearOtherWell(Player player, HandLink previous) {
        if (!(player.level() instanceof ServerLevel server)) {
            return;
        }
        ServerLevel target = server.getServer().getLevel(previous.dimension());
        if (target != null && target.getBlockEntity(previous.pos()) instanceof WellBlockEntity other) {
            other.unlinkPlayer(player.getUUID());
        }
    }

    private ItemEntity findBucket() {
        if (bucketUuid == null || !(level instanceof ServerLevel server)) {
            return null;
        }
        Entity entity = server.getEntity(bucketUuid);
        if (entity instanceof ItemEntity item && item.isAlive()) {
            return item;
        }
        return null;
    }

    private boolean bucketChunkLoaded() {
        if (level == null || bucketUuid == null && savedBucket.isEmpty()) {
            return true;
        }
        return level.isLoaded(BlockPos.containing(bucketX, bucketY, bucketZ));
    }

    private void releaseRope(ItemEntity item) {
        item.setNoGravity(false);
        item.setInvulnerable(false);
        item.removeData(WellAttachments.ROPED);
    }

    private double currentLevel(long now) {
        long elapsed = Math.max(0L, now - lastChangeTick);
        return WellFluid.levelAt(storedLevel, elapsed, JSDConfig.REFILL_PER_TICK.get(), maxFluidLevel);
    }

    private Direction facing() {
        return getBlockState().getValue(WellBlock.FACING);
    }

    private void sync() {
        setChanged();
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        ClientboundBlockEntityDataPacket packet = ClientboundBlockEntityDataPacket.create(this);
        for (ServerPlayer player : server.players()) {
            if (player.distanceToSqr(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ()) < 64.0 * 64.0) {
                player.connection.send(packet);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("rotationTimer", rotationTimer);
        tag.putFloat("crankAngle", crankAngle);
        tag.putDouble("fluidLevel", storedLevel);
        tag.putInt("maxFluidLevel", maxFluidLevel);
        tag.putInt("scanCooldown", scanCooldown);
        tag.putLong("lastChange", lastChangeTick);
        tag.putInt("requiredFill", requiredFill);
        tag.putDouble("requiredDescent", requiredDescent);
        if (fluid != Fluids.EMPTY) {
            tag.putString("fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
        }
        if (linkedPlayer != null) {
            tag.putUUID("player", linkedPlayer);
        }
        if (bucketUuid != null) {
            tag.putUUID("bucketUuid", bucketUuid);
        }
        if (!savedBucket.isEmpty()) {
            CompoundTag stackTag = new CompoundTag();
            savedBucket.save(registries, stackTag);
            tag.put("bucket", stackTag);
            tag.putDouble("bucketX", bucketX);
            tag.putDouble("bucketY", bucketY);
            tag.putDouble("bucketZ", bucketZ);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        rotationTimer = tag.getInt("rotationTimer");
        crankAngle = tag.getFloat("crankAngle");
        storedLevel = tag.getDouble("fluidLevel");
        maxFluidLevel = tag.getInt("maxFluidLevel");
        scanCooldown = tag.getInt("scanCooldown");
        lastChangeTick = tag.getLong("lastChange");
        requiredFill = tag.getInt("requiredFill");
        requiredDescent = tag.getDouble("requiredDescent");
        fluid = Fluids.EMPTY;
        if (tag.contains("fluid")) {
            fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(tag.getString("fluid")));
            if (fluid == null) {
                fluid = Fluids.EMPTY;
            }
        }
        linkedPlayer = tag.hasUUID("player") ? tag.getUUID("player") : null;
        bucketUuid = tag.hasUUID("bucketUuid") ? tag.getUUID("bucketUuid") : null;
        savedBucket = ItemStack.EMPTY;
        if (tag.contains("bucket")) {
            savedBucket = ItemStack.parseOptional(registries, tag.getCompound("bucket"));
            bucketX = tag.getDouble("bucketX");
            bucketY = tag.getDouble("bucketY");
            bucketZ = tag.getDouble("bucketZ");
            restorePending = bucketUuid != null || !savedBucket.isEmpty();
        }
        if (tag.contains("RopeEntity")) {
            clientEntityId = tag.getInt("RopeEntity");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        int ropeId = clientEntityId;
        if (level instanceof ServerLevel server && bucketUuid != null) {
            Entity entity = server.getEntity(bucketUuid);
            if (entity != null) {
                ropeId = entity.getId();
            }
        }
        tag.putInt("RopeEntity", ropeId);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
