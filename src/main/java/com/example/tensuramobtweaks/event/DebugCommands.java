package com.example.tensuramobtweaks.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Command diagnosa (OP level 2) untuk mencari ID asli dan melihat kenapa tweak tidak jalan:
 *   /tensuratweaks find <teks>   -> cari ID entity yang mengandung teks (mis. lizard, barghest, hound)
 *   /tensuratweaks dims          -> daftar ID dimensi di server
 *   /tensuratweaks inspect       -> info 3 mob terdekat (ID, class, status netral, target goal)
 */
public final class DebugCommands {
    private DebugCommands() {}

    public static void onRegister(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("tensuratweaks")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("find")
                        .then(Commands.argument("text", StringArgumentType.word())
                                .executes(ctx -> find(ctx.getSource(), StringArgumentType.getString(ctx, "text")))))
                .then(Commands.literal("dims").executes(ctx -> dims(ctx.getSource())))
                .then(Commands.literal("inspect").executes(ctx -> inspect(ctx.getSource()))));
    }

    private static void say(CommandSourceStack src, String msg) {
        src.sendSuccess(() -> Component.literal(msg), false);
    }

    private static int find(CommandSourceStack src, String text) {
        String needle = text.toLowerCase(Locale.ROOT);
        int[] count = {0};
        BuiltInRegistries.ENTITY_TYPE.keySet().stream()
                .filter(id -> id.toString().contains(needle))
                .sorted(Comparator.comparing(ResourceLocation::toString))
                .limit(40)
                .forEach(id -> { say(src, " - " + id); count[0]++; });
        say(src, count[0] == 0 ? "Tidak ada entity dengan teks '" + text + "'." : "Ditemukan (maks 40 ditampilkan): " + count[0]);
        return count[0];
    }

    private static int dims(CommandSourceStack src) {
        src.getServer().levelKeys().forEach(k -> say(src, " - " + k.location()));
        return 1;
    }

    private static int inspect(CommandSourceStack src) {
        ServerPlayer player = src.getPlayer();
        if (player == null) {
            say(src, "Jalankan sebagai player.");
            return 0;
        }
        List<Mob> mobs = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16.0D));
        mobs.sort(Comparator.comparingDouble(m -> m.distanceToSqr(player)));
        if (mobs.isEmpty()) {
            say(src, "Tidak ada mob dalam 16 blok.");
            return 0;
        }
        for (Mob mob : mobs.subList(0, Math.min(3, mobs.size()))) {
            MobBehaviorEvents.Kind kind = MobBehaviorEvents.kindOf(mob);
            say(src, "== " + BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()) + "  (" + mob.getClass().getName() + ")");
            say(src, "   dikenali addon: " + (kind == null ? "TIDAK (ID tidak cocok config)" : kind)
                    + " | netral sekarang: " + (kind != null && MobBehaviorEvents.isNeutralNow(kind, mob)));
            say(src, "   target: " + mob.getTarget() + " | dimensi: " + mob.level().dimension().location());
            StringBuilder sb = new StringBuilder();
            for (WrappedGoal w : mob.targetSelector.getAvailableGoals()) {
                sb.append("\n     ").append(w.getPriority()).append(": ").append(w.getGoal().getClass().getName());
            }
            say(src, "   targetSelector:" + (sb.length() == 0 ? " (kosong)" : sb));
        }
        return 1;
    }
}
