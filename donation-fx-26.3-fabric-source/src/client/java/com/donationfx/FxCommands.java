package com.donationfx;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;

import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

/** Client-side chat commands: /donationfx (or the short /dfx). They never talk to the server. */
final class FxCommands {
	private static final String PREFIX = "\u00a76[Donation FX]\u00a7r ";
	private static final double[] TEST_AMOUNTS = {25_000, 250_000, 2_500_000, 150_000_000, 2_000_000_000};
	private static final String[] TEST_NAMES = {"Steve", "Alex", "Herobrine", "DonutFan", "xX_Gamer_Xx"};
	private static int testIndex;

	private FxCommands() {
	}

	static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		LiteralArgumentBuilder<FabricClientCommandSource> builder = ClientCommands.literal("donationfx")
			.executes(ctx -> help(ctx.getSource()))
			.then(ClientCommands.literal("test")
				.executes(ctx -> test(ctx.getSource(), null, null))
				.then(ClientCommands.argument("amount", StringArgumentType.word())
					.executes(ctx -> test(ctx.getSource(), StringArgumentType.getString(ctx, "amount"), null))
					.then(ClientCommands.argument("name", StringArgumentType.word())
						.executes(ctx -> test(ctx.getSource(),
							StringArgumentType.getString(ctx, "amount"),
							StringArgumentType.getString(ctx, "name"))))))
			.then(ClientCommands.literal("demo")
				.executes(ctx -> demo(ctx.getSource())))
			.then(ClientCommands.literal("toggle")
				.executes(ctx -> {
					FxConfig.enabled = !FxConfig.enabled;
					FxConfig.save();
					return say(ctx.getSource(), "Payment detection is now " + onOff(FxConfig.enabled) + ".");
				}))
			.then(ClientCommands.literal("sound")
				.executes(ctx -> {
					FxConfig.sound = !FxConfig.sound;
					FxConfig.save();
					return say(ctx.getSource(), "Sounds are now " + onOff(FxConfig.sound) + ".");
				}))
			.then(ClientCommands.literal("effects")
				.executes(ctx -> {
					FxConfig.effects = !FxConfig.effects;
					FxConfig.save();
					return say(ctx.getSource(), "Confetti, coins, fireworks and glow are now " + onOff(FxConfig.effects) + ".");
				}))
			.then(ClientCommands.literal("debug")
				.executes(ctx -> {
					FxConfig.debug = !FxConfig.debug;
					FxConfig.save();
					return say(ctx.getSource(), "Debug logging is now " + onOff(FxConfig.debug)
						+ ". Unrecognised \"paid\" lines are written to logs/latest.log.");
				}))
			.then(ClientCommands.literal("min")
				.then(ClientCommands.argument("amount", StringArgumentType.word())
					.executes(ctx -> {
						double v = Money.parse(StringArgumentType.getString(ctx, "amount"));
						if (Double.isNaN(v) || v < 0) {
							return fail(ctx.getSource(), "I couldn't read that amount. Try something like 250k or 1m.");
						}
						FxConfig.minAmount = v;
						FxConfig.save();
						return say(ctx.getSource(), "Payments below " + Money.compact(v, false) + " are now ignored.");
					})))
			.then(ClientCommands.literal("scale")
				.then(ClientCommands.argument("size", FloatArgumentType.floatArg(0.5f, 2.0f))
					.executes(ctx -> {
						FxConfig.scale = FloatArgumentType.getFloat(ctx, "size");
						FxConfig.save();
						return say(ctx.getSource(), "Card size set to " + FxConfig.scale + ".");
					})))
			.then(ClientCommands.literal("clear")
				.executes(ctx -> {
					AnimationManager.get().clear();
					return say(ctx.getSource(), "Cleared all running animations.");
				}))
			.then(ClientCommands.literal("reload")
				.executes(ctx -> {
					FxConfig.load();
					return say(ctx.getSource(), "Config reloaded.");
				}))
			.then(ClientCommands.literal("status")
				.executes(ctx -> status(ctx.getSource())));

		LiteralCommandNode<FabricClientCommandSource> root = dispatcher.register(builder);
		dispatcher.register(ClientCommands.literal("dfx").redirect(root));
	}

	private static int help(FabricClientCommandSource source) {
		say(source, "Commands (you can also type /dfx):");
		source.sendFeedback(Component.literal(" /donationfx test [amount] [name]  - preview an animation, e.g. /dfx test 5m Steve"));
		source.sendFeedback(Component.literal(" /donationfx demo  - preview all 5 tiers one after another"));
		source.sendFeedback(Component.literal(" /donationfx toggle | sound | effects  - switch things on/off"));
		source.sendFeedback(Component.literal(" /donationfx min <amount>  - ignore small payments, e.g. /dfx min 100k"));
		source.sendFeedback(Component.literal(" /donationfx scale <0.5-2>  - card size"));
		source.sendFeedback(Component.literal(" /donationfx status | clear | reload | debug"));
		return Command.SINGLE_SUCCESS;
	}

	private static int test(FabricClientCommandSource source, String amountText, String name) {
		double amount;
		if (amountText == null) {
			amount = TEST_AMOUNTS[testIndex % TEST_AMOUNTS.length];
		} else {
			amount = Money.parse(amountText);
			if (Double.isNaN(amount) || amount <= 0) {
				return fail(source, "I couldn't read that amount. Try something like 250k, 5m or 1.5b.");
			}
		}
		String donor = name != null ? name : TEST_NAMES[testIndex % TEST_NAMES.length];
		testIndex++;
		AnimationManager.get().submit(donor, amount);
		return say(source, "Showing " + Tier.of(amount).label.toLowerCase() + " from " + donor + " (" + Money.compact(amount, false) + ").");
	}

	private static int demo(FabricClientCommandSource source) {
		for (int i = 0; i < TEST_AMOUNTS.length; i++) {
			AnimationManager.get().submit(TEST_NAMES[i], TEST_AMOUNTS[i]);
		}
		return say(source, "Playing all 5 tiers. Up to 3 cards show at once, the rest wait in line.");
	}

	private static int status(FabricClientCommandSource source) {
		say(source, "Detection " + onOff(FxConfig.enabled) + ", sounds " + onOff(FxConfig.sound)
			+ ", effects " + onOff(FxConfig.effects) + ", size " + FxConfig.scale + ".");
		source.sendFeedback(Component.literal(" Ignoring payments below " + Money.compact(FxConfig.minAmount, false) + "."));
		source.sendFeedback(Component.literal(" Tiers start at: big " + Money.compact(FxConfig.thresholds[0], false)
			+ ", epic " + Money.compact(FxConfig.thresholds[1], false)
			+ ", legendary " + Money.compact(FxConfig.thresholds[2], false)
			+ ", mythic " + Money.compact(FxConfig.thresholds[3], false) + "."));
		return Command.SINGLE_SUCCESS;
	}

	private static String onOff(boolean value) {
		return value ? "ON" : "OFF";
	}

	private static int say(FabricClientCommandSource source, String text) {
		source.sendFeedback(Component.literal(PREFIX + text));
		return Command.SINGLE_SUCCESS;
	}

	private static int fail(FabricClientCommandSource source, String text) {
		source.sendError(Component.literal(text));
		return 0;
	}
}
