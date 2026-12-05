package twilightforest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;
import twilightforest.gen.TFFeature;
import twilightforest.gen.TFLayout;
import twilightforest.world.TFChunkGenerator;
import twilightforest.world.TFSpawns;

/**
 * CommandTFLocate of 1.5.2 ("tflocate", printed the monster list of the player's spot to the console), made a test
 * command: {@code /twilightforest locate} names the feature the spot belongs to (TFFeature.getNearestFeature), the
 * feature of the nearest feature chunk and the monsters that may spawn there; {@code /twilightforest locate <feature>
 * [cells]} finds the nearest feature chunk of that kind (cells of 16 × 16 chunks, 64 by default). Works from any
 * dimension: the x/z of the source are read in the Twilight Forest. Op level 2, like CommandBase of 1.5.2.
 */
final class TFCommand {
    private static final SimpleCommandExceptionType NO_FOREST = new SimpleCommandExceptionType(
            Component.literal("The Twilight Forest is not loaded"));

    private TFCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("twilightforest").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("locate").executes(TFCommand::here)
                        .then(Commands.argument("feature", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(TFFeature.all().stream().map(TFFeature::key), b))
                                .executes(c -> find(c, 64))
                                .then(Commands.argument("cells", IntegerArgumentType.integer(1, 1024))
                                        .executes(c -> find(c, IntegerArgumentType.getInteger(c, "cells")))))));
    }

    private static TFChunkGenerator generator(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerLevel level = c.getSource().getLevel();
        if (!(level.getChunkSource().getGenerator() instanceof TFChunkGenerator)) {
            level = c.getSource().getServer().getLevel(TwilightForest.DIMENSION);
        }
        if (level != null && level.getChunkSource().getGenerator() instanceof TFChunkGenerator generator) {
            return generator;
        }
        throw NO_FOREST.create();
    }

    private static void say(CommandContext<CommandSourceStack> c, String text) {
        c.getSource().sendSuccess(() -> Component.literal(text), false);
    }

    private static int here(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        TFChunkGenerator generator = generator(c);
        TFLayout layout = generator.world().layout();
        BlockPos pos = BlockPos.containing(c.getSource().getPosition());
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        TFFeature nearest = TFFeature.getNearestFeature(cx, cz, layout);
        int fx = Math.round(cx / 16.0F) * 16;
        int fz = Math.round(cz / 16.0F) * 16;
        TFFeature cell = TFFeature.getFeatureDirectlyAt(fx, fz, layout);
        say(c, "Biome " + layout.biomeAt(pos.getX(), pos.getZ()).name + ", feature here: " + nearest);
        say(c, "Nearest feature chunk " + fx + ", " + fz + " (block " + ((fx << 4) + 8) + ", " + ((fz << 4) + 8) + "): " + cell);
        ServerLevel level = c.getSource().getServer().getLevel(TwilightForest.DIMENSION);
        if (level != null) {
            var monsters = TFSpawns.mobsAt(generator.world(), level, MobCategory.MONSTER, pos, level.getBiome(pos));
            StringBuilder text = new StringBuilder("Monsters:");
            if (monsters == null) {
                text.append(" those of the biome");
            } else if (monsters.isEmpty()) {
                text.append(" none");
            } else {
                monsters.unwrap().forEach(w -> text.append(' ').append(BuiltInRegistries.ENTITY_TYPE.getKey(w.value().type()).getPath())
                        .append('×').append(w.weight()));
            }
            say(c, text.toString());
        }
        return nearest.featureID;
    }

    private static int find(CommandContext<CommandSourceStack> c, int cells) throws CommandSyntaxException {
        String key = StringArgumentType.getString(c, "feature");
        TFFeature wanted = TFFeature.all().stream().filter(f -> f.key().equals(key)).findFirst().orElse(null);
        if (wanted == null) {
            c.getSource().sendFailure(Component.literal("Unknown feature " + key));
            return 0;
        }
        TFLayout layout = generator(c).world().layout();
        Vec3 from = c.getSource().getPosition();
        int startX = Math.round(((int) Math.floor(from.x) >> 4) / 16.0F);
        int startZ = Math.round(((int) Math.floor(from.z) >> 4) / 16.0F);
        // rings of feature cells around the source; within a ring the nearest by distance
        for (int rad = 0; rad <= cells; rad++) {
            int bestX = 0;
            int bestZ = 0;
            double best = Double.MAX_VALUE;
            for (int x = -rad; x <= rad; x++) {
                for (int z = -rad; z <= rad; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != rad) {
                        continue;
                    }
                    int fx = (startX + x) * 16;
                    int fz = (startZ + z) * 16;
                    if (TFFeature.getFeatureDirectlyAt(fx, fz, layout) == wanted) {
                        double dx = (fx << 4) + 8 - from.x;
                        double dz = (fz << 4) + 8 - from.z;
                        double dist = dx * dx + dz * dz;
                        if (dist < best) {
                            best = dist;
                            bestX = fx;
                            bestZ = fz;
                        }
                    }
                }
            }
            if (best < Double.MAX_VALUE) {
                int blockX = (bestX << 4) + 8;
                int blockZ = (bestZ << 4) + 8;
                say(c, wanted + " at chunk " + bestX + ", " + bestZ + " (block " + blockX + ", " + blockZ + "), "
                        + (int) Math.sqrt(best) + " blocks away");
                return Math.max(1, (int) Math.sqrt(best));
            }
        }
        c.getSource().sendFailure(Component.literal("No " + wanted + " within " + cells + " feature cells"));
        return 0;
    }
}
