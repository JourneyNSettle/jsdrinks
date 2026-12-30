package com.journey.jsdrinks.gametest;

import com.journey.jsdrinks.JourneyDrinks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import com.journey.jsdrinks.registry.JSDWells;
import com.journey.jsdrinks.block.well.WellBlock;
import com.journey.jsdrinks.block.well.WellGeometry;
import com.journey.jsdrinks.block.entity.WellBlockEntity;
import com.journey.jsdrinks.well.WellFluid;
import com.journey.jsdrinks.well.WellShaft;

@GameTestHolder(JourneyDrinks.MODID)
@PrefixGameTestTemplate(false)
public class WellGameTests {
    private static final BlockPos MASTER = new BlockPos(4, 30, 4);

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void freshSourceAtDepth(GameTestHelper helper) {
        BlockPos water = placeShaft(helper, 12, Blocks.WATER.defaultBlockState());
        WellShaft.Result result = scan(helper);
        helper.assertTrue(result.valid(), "fresh water was rejected");
        helper.assertTrue(result.fluid() == Fluids.WATER, "fluid was " + BuiltInRegistries.FLUID.getKey(result.fluid()));
        helper.assertValueEqual(result.depth(), helper.absolutePos(MASTER).getY() - 1 - water.getY(), "depth");
        helper.succeed();
    }

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void saltSourceAtDepth(GameTestHelper helper) {
        Fluid salt = requireFluid(helper, "tfc:salt_water");
        BlockPos water = placeShaft(helper, 12, salt.defaultFluidState().createLegacyBlock());
        FluidState placed = helper.getLevel().getFluidState(water);
        if (!placed.isSource() || placed.getType() != salt) {
            helper.fail("could not place tfc:salt_water, fluid=" + BuiltInRegistries.FLUID.getKey(placed.getType()));
            return;
        }
        WellShaft.Result result = scan(helper);
        helper.assertTrue(result.valid(), "salt water was rejected");
        helper.assertTrue(result.fluid() == salt, "fluid was " + BuiltInRegistries.FLUID.getKey(result.fluid()));
        helper.succeed();
    }

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void springAndRiverRejected(GameTestHelper helper) {
        rejectPlacedFluid(helper, "tfc:spring_water");
        rejectPlacedFluid(helper, "tfc:river_water");
        helper.succeed();
    }

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void bucketReceivesShaftFluid(GameTestHelper helper) {
        Fluid salt = requireFluid(helper, "tfc:salt_water");
        ServerLevel level = helper.getLevel();
        BlockPos master = helper.absolutePos(MASTER);
        level.setBlockAndUpdate(master, JSDWells.WELL.get().defaultBlockState().setValue(WellBlock.FACING, Direction.EAST));
        WellBlockEntity well = helper.getBlockEntity(MASTER);
        well.primeForTest(salt, 12, 12.0);
        Vec3 at = helper.absoluteVec(new Vec3(MASTER.getX() + 0.5, MASTER.getY() - 12.5, MASTER.getZ() + 0.5));
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.BUCKET));
        item.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(item);
        well.attachBucketForTest(item, 1000, 0.25);
        WellBlockEntity.serverTick(level, master, level.getBlockState(master), well);
        IFluidHandlerItem tank = item.getItem().getCapability(Capabilities.FluidHandler.ITEM);
        FluidStack inside = tank == null ? FluidStack.EMPTY : tank.getFluidInTank(0);
        if (inside.getFluid() != salt || inside.getAmount() != 1000) {
            helper.fail("bucket held " + inside.getAmount() + " of " + BuiltInRegistries.FLUID.getKey(inside.getFluid()) + " in " + item.getItem());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void shallowShaftRejected(GameTestHelper helper) {
        placeShaft(helper, 11, Blocks.WATER.defaultBlockState());
        helper.assertFalse(scan(helper).valid(), "an 11-block shaft was accepted");
        helper.succeed();
    }

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void brokenLiningInvalidates(GameTestHelper helper) {
        BlockPos water = placeShaft(helper, 12, Blocks.WATER.defaultBlockState());
        helper.assertTrue(scan(helper).valid(), "shaft should start valid");
        helper.getLevel().setBlockAndUpdate(water.north(), Blocks.AIR.defaultBlockState());
        helper.assertFalse(scan(helper).valid(), "broken lining stayed valid");
        ServerLevel level = helper.getLevel();
        BlockPos master = helper.absolutePos(MASTER);
        level.setBlockAndUpdate(master, JSDWells.WELL.get().defaultBlockState().setValue(WellBlock.FACING, Direction.EAST));
        WellBlockEntity well = helper.getBlockEntity(MASTER);
        well.primeForTest(Fluids.WATER, 12, 12);
        well.markScanDirty();
        WellBlockEntity.serverTick(level, master, level.getBlockState(master), well);
        helper.assertFalse(well.fluidForTest() != Fluids.EMPTY && well.depthForTest() > 0, "block entity kept a broken shaft");
        helper.succeed();
    }

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void oneBucketCostsAQuarterLevel(GameTestHelper helper) {
        double full = WellFluid.levelAt(12.0, 0, 3.0, 12.0);
        int filled = WellFluid.millibucketsToFill(full, 0.25, 1000);
        helper.assertValueEqual(filled, 1000, "millibuckets");
        double after = full - 1000 * 0.25 / 1000.0;
        helper.assertTrue(Math.abs(after - 11.75) < 0.0001, "level after one bucket was " + after);
        double restored = WellFluid.levelAt(after, 1, 3.0, 12.0);
        helper.assertTrue(Math.abs(restored - 12.0) < 0.0001, "level after one tick was " + restored);
        helper.succeed();
    }

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void bucketFillsAtDepth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos master = helper.absolutePos(MASTER);
        level.setBlockAndUpdate(master, JSDWells.WELL.get().defaultBlockState().setValue(WellBlock.FACING, Direction.EAST));
        WellBlockEntity well = helper.getBlockEntity(MASTER);
        well.primeForTest(Fluids.WATER, 12, 12.0);
        Vec3 at = helper.absoluteVec(new Vec3(MASTER.getX() + 0.5, MASTER.getY() - 12.5, MASTER.getZ() + 0.5));
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.BUCKET));
        item.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(item);
        well.attachBucketForTest(item, 1000, 0.25);
        WellBlockEntity.serverTick(level, master, level.getBlockState(master), well);
        if (!item.getItem().is(Items.WATER_BUCKET)) {
            helper.fail("bucket was " + item.getItem());
            return;
        }
        helper.assertTrue(Math.abs(well.levelForTest() - 11.75) < 0.0001, "stored level was " + well.levelForTest());
        helper.succeed();
    }

    @GameTest(template = "platform", templateNamespace = "jsdrinks")
    public void standsOverEmptyShaft(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos master = helper.absolutePos(MASTER);
        helper.assertTrue(WellGeometry.canPlace(level, master, Direction.EAST), "open ground was rejected");
        level.setBlockAndUpdate(master.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(master.offset(1, -1, 0), Blocks.STONE.defaultBlockState());
        helper.assertTrue(WellGeometry.canPlace(level, master, Direction.EAST), "solid ground under the well was rejected");
        level.setBlockAndUpdate(master.offset(1, 0, 0), Blocks.STONE.defaultBlockState());
        helper.assertFalse(WellGeometry.canPlace(level, master, Direction.EAST), "occupied footprint was allowed");
        level.setBlockAndUpdate(master.offset(1, 0, 0), Blocks.AIR.defaultBlockState());

        level.setBlockAndUpdate(master, JSDWells.WELL.get().defaultBlockState().setValue(WellBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(master.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(master.below(), Blocks.AIR.defaultBlockState());
        helper.assertBlockPresent(JSDWells.WELL.get(), MASTER);
        helper.succeed();
    }

    private static Fluid requireFluid(GameTestHelper helper, String id) {
        ResourceLocation name = ResourceLocation.parse(id);
        if (!BuiltInRegistries.FLUID.containsKey(name)) {
            helper.fail("missing " + id);
        }
        return BuiltInRegistries.FLUID.get(name);
    }

    private void rejectPlacedFluid(GameTestHelper helper, String id) {
        Fluid fluid = requireFluid(helper, id);
        BlockPos water = placeShaft(helper, 12, fluid.defaultFluidState().createLegacyBlock());
        FluidState placed = helper.getLevel().getFluidState(water);
        if (!placed.isSource() || placed.getType() != fluid) {
            helper.fail("could not place " + id + ", fluid=" + BuiltInRegistries.FLUID.getKey(placed.getType()));
        }
        helper.assertFalse(scan(helper).valid(), id + " was accepted");
    }

    private static BlockPos placeShaft(GameTestHelper helper, int depth, BlockState fluidBlock) {
        ServerLevel level = helper.getLevel();
        BlockPos master = helper.absolutePos(MASTER);
        BlockState bricks = brick();
        int startY = master.getY() - 1;
        int waterY = startY - depth;
        for (int y = startY; y >= waterY; y--) {
            for (BlockPos wall : WellGeometry.walls(master, Direction.EAST, y)) {
                level.setBlockAndUpdate(wall, bricks);
            }
        }
        BlockPos water = new BlockPos(master.getX(), waterY, master.getZ());
        level.setBlockAndUpdate(water, fluidBlock);
        return water;
    }

    private static WellShaft.Result scan(GameTestHelper helper) {
        return WellShaft.scan(helper.getLevel(), helper.absolutePos(MASTER), Direction.EAST, 12);
    }

    private static BlockState brick() {
        ResourceLocation id = ResourceLocation.parse("tfc:rock/bricks/granite");
        if (!BuiltInRegistries.BLOCK.containsKey(id)) {
            return Blocks.BRICKS.defaultBlockState();
        }
        return BuiltInRegistries.BLOCK.get(id).defaultBlockState();
    }
}
