package com.hushfox.chattranslator.client;

import com.hushfox.chattranslator.config.ConfigException;
import com.hushfox.chattranslator.config.ConfigurationManager;
import com.hushfox.chattranslator.config.TranslatorConfig;
import com.hushfox.chattranslator.message.MessageFilter;
import com.hushfox.chattranslator.message.PreparedMessage;
import com.hushfox.chattranslator.queue.QueueFullException;
import com.hushfox.chattranslator.translation.TranslatedMessage;
import com.hushfox.chattranslator.translation.TranslationProviders;
import com.hushfox.chattranslator.translation.TranslationService;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.PlayerChatMessage;

import java.util.ArrayDeque;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;

final class ClientTranslationController {
	private static final String TEST_TEXT = "Hello, world!";

	private final Minecraft client = Minecraft.getInstance();
	private final ConfigurationManager configuration;
	private final ChatHudBridge hud = new ChatHudBridge(client);
	private final ArrayDeque<PendingMessage> pendingMessages = new ArrayDeque<>();
	private TranslationService translationService;
	private String serverId;
	private long generation;

	ClientTranslationController(ConfigurationManager configuration) {
		this.configuration = configuration;
		configuration.config().ifPresent(this::replaceTranslationService);
	}

	void receivePlayerMessage(Component renderedMessage, PlayerChatMessage signedMessage) {
		String text = signedMessage == null ? renderedMessage.getString() : signedMessage.signedContent();
		receive(renderedMessage, text, indentation(renderedMessage.getString(), text));
	}

	void receiveSystemMessage(Component message) {
		receive(message, message.getString(), "");
	}

	void tick() {
		while (!pendingMessages.isEmpty()) {
			PendingMessage message = pendingMessages.removeFirst();
			if (isActive()) {
				translate(message);
			}
		}
	}

	void join(String joinedServerId) {
		invalidateJobs();
		serverId = joinedServerId;

		Optional<TranslatorConfig> config = configuration.config();
		if (config.isEmpty()) {
			showConfigError();
			return;
		}
		if (!config.get().enabled()) {
			return;
		}
		if (!configuration.isServerAllowed(serverId)) {
			Component enable = Component.translatable("chat_translator.permission.enable")
				.withStyle(style -> style
					.withColor(ChatFormatting.GREEN)
					.withUnderlined(true)
					.withClickEvent(new ClickEvent.RunCommand("/chattranslate toggle"))
				);
			hud.show(Component.translatable("chat_translator.permission.required").append(" ").append(enable));
		}
	}

	void disconnect() {
		invalidateJobs();
		serverId = null;
	}

	void chatCleared() {
		invalidateJobs();
	}

	void toggle() {
		if (serverId == null) {
			hud.show(error("chat_translator.command.no_server"));
			return;
		}

		try {
			if (configuration.isServerAllowed(serverId)) {
				configuration.revokeServer(serverId);
				invalidateJobs();
				hud.show(info("chat_translator.command.disabled", serverId));
			} else {
				configuration.allowServer(serverId);
				hud.show(info("chat_translator.command.enabled", serverId));
			}
		} catch (ConfigException exception) {
			hud.show(failure(exception.getMessage()));
		}
	}

	ReloadFeedback saveAndReload(TranslatorConfig value) {
		try {
			configuration.saveConfig(value);
		} catch (ConfigException exception) {
			return reportConfigFailure(exception);
		}
		return reload();
	}

	ReloadFeedback reload() {
		if (!configuration.reload()) {
			return reportConfigFailure(configuration.configFailure().orElse(null));
		}

		invalidateJobs();
		configuration.config().ifPresent(this::replaceTranslationService);
		Component message = info("chat_translator.command.reloaded");
		hud.show(message);
		return new ReloadFeedback(true, message);
	}

	TranslatorConfig editableConfig() {
		return configuration.editableConfig();
	}

	Optional<ReloadFeedback> configurationFeedback() {
		return configuration.configFailure().map(exception ->
			new ReloadFeedback(false, configDetail(exception).copy().withStyle(ChatFormatting.DARK_RED))
		);
	}

	void status() {
		Optional<TranslatorConfig> config = configuration.config();
		if (config.isEmpty()) {
			showConfigError();
			return;
		}

		TranslatorConfig value = config.get();
		boolean allowed = serverId != null && configuration.isServerAllowed(serverId);
		hud.show(info(
			"chat_translator.command.status",
			value.enabled(),
			value.provider(),
			value.language(),
			allowed,
			translationService == null ? 0 : translationService.activeCount(),
			translationService == null ? 0 : translationService.queuedCount()
		));
	}

	void test() {
		Optional<TranslatorConfig> config = configuration.config();
		if (config.isEmpty() || translationService == null) {
			showConfigError();
			return;
		}

		PreparedMessage prepared = MessageFilter.prepare(TEST_TEXT).orElseThrow();
		hud.show(info("chat_translator.command.testing"));
		long jobGeneration = generation;
		translationService.translate(prepared, config.get().language()).whenComplete((result, error) ->
			client.execute(() -> {
				if (jobGeneration != generation) {
					return;
				}
				if (error == null) {
					hud.show(info("chat_translator.command.test_success", result.text()));
				} else if (!(unwrap(error) instanceof CancellationException)) {
					hud.show(failure(safeMessage(unwrap(error))));
				}
			})
		);
	}

	private void receive(Component original, String text, String indentation) {
		if (!isActive()) {
			return;
		}
		MessageFilter.prepare(text).ifPresent(prepared ->
			pendingMessages.addLast(new PendingMessage(original, prepared, indentation))
		);
	}

	private void translate(PendingMessage message) {
		TranslatorConfig config = configuration.config().orElseThrow();
		ChatHudBridge.Handle placeholder = hud.insertBelow(
			message.original(),
			line(message.indentation(), Component.translatable("chat_translator.status.translating"), ChatFormatting.GRAY)
		);
		long jobGeneration = generation;
		TranslationService service = translationService;
		service.translate(message.prepared(), config.language()).whenComplete((result, error) ->
			client.execute(() -> complete(jobGeneration, placeholder, message.indentation(), result, error))
		);
	}

	private void complete(
		long jobGeneration,
		ChatHudBridge.Handle placeholder,
		String indentation,
		TranslatedMessage result,
		Throwable error
	) {
		if (jobGeneration != generation) {
			return;
		}
		if (error == null) {
			if (result.sourceMatchesTarget()) {
				hud.remove(placeholder);
			} else {
				hud.replace(placeholder, line(indentation, Component.literal(result.text()), ChatFormatting.AQUA));
			}
			return;
		}

		Throwable cause = unwrap(error);
		if (cause instanceof CancellationException) {
			return;
		}
		if (cause instanceof QueueFullException) {
			hud.replace(placeholder, failureLine(indentation, "chat_translator.error.queue_full", cause.getMessage()));
		} else {
			hud.replace(placeholder, failureLine(indentation, "chat_translator.error.failed", safeMessage(cause)));
		}
	}

	private boolean isActive() {
		return serverId != null
			&& translationService != null
			&& configuration.config().map(TranslatorConfig::enabled).orElse(false)
			&& configuration.isServerAllowed(serverId);
	}

	private void replaceTranslationService(TranslatorConfig config) {
		if (translationService != null) {
			translationService.close();
		}
		translationService = new TranslationService(
			TranslationProviders.create(config),
			config.maxConcurrentRequests(),
			config.maxQueuedMessages()
		);
	}

	private void invalidateJobs() {
		generation++;
		pendingMessages.clear();
		if (translationService != null) {
			translationService.cancelAll();
		}
	}

	private void showConfigError() {
		reportConfigFailure(configuration.configFailure().orElse(null));
	}

	private ReloadFeedback reportConfigFailure(ConfigException exception) {
		Component detail = exception == null
			? Component.translatable("chat_translator.config.error.unavailable")
			: configDetail(exception);
		hud.show(failure(detail));
		return new ReloadFeedback(false, detail.copy().withStyle(ChatFormatting.DARK_RED));
	}

	private String indentation(String rendered, String body) {
		int bodyIndex = rendered.indexOf(body);
		if (bodyIndex <= 0) {
			return "";
		}
		int prefixWidth = client.font.width(rendered.substring(0, bodyIndex));
		int spaceWidth = Math.max(1, client.font.width(" "));
		return " ".repeat(Math.min(40, (prefixWidth + spaceWidth - 1) / spaceWidth));
	}

	private static Component line(String indentation, Component text, ChatFormatting color) {
		return Component.literal(indentation + "↳ ").withStyle(ChatFormatting.GRAY)
			.append(text.copy().withStyle(color));
	}

	private static Component failureLine(String indentation, String key, String detail) {
		return line(indentation, Component.translatable(key), ChatFormatting.DARK_RED)
			.copy().withStyle(style -> style.withHoverEvent(new HoverEvent.ShowText(Component.literal(detail))));
	}

	private static Component info(String key, Object... arguments) {
		return Component.translatable(key, arguments).withStyle(ChatFormatting.GRAY);
	}

	private static Component error(String key) {
		return Component.translatable(key).withStyle(ChatFormatting.DARK_RED);
	}

	private static Component failure(String detail) {
		return failure(Component.literal(detail));
	}

	private static Component failure(Component detail) {
		return Component.translatable("chat_translator.error.config")
			.withStyle(style -> style
				.withColor(ChatFormatting.DARK_RED)
				.withHoverEvent(new HoverEvent.ShowText(detail))
			);
	}

	private static Component configDetail(ConfigException exception) {
		return Component.translatable(exception.translationKey(), exception.translationArguments());
	}

	private static Throwable unwrap(Throwable error) {
		Throwable current = error;
		while ((current instanceof CompletionException) && current.getCause() != null) {
			current = current.getCause();
		}
		return current;
	}

	private static String safeMessage(Throwable error) {
		String message = error.getMessage();
		if (message == null || message.isBlank()) {
			return "Translation failed";
		}
		String singleLine = message.replace('\r', ' ').replace('\n', ' ').trim();
		return singleLine.substring(0, Math.min(singleLine.length(), 160));
	}

	private record PendingMessage(Component original, PreparedMessage prepared, String indentation) {
	}
}
