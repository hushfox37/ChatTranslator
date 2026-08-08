package com.hushfox.chattranslator.client;

import com.hushfox.chattranslator.config.ProviderSettings;
import com.hushfox.chattranslator.config.ProviderType;
import com.hushfox.chattranslator.config.TranslatorConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.ClothConfigScreen;
import me.shedaniel.clothconfig2.gui.entries.BooleanListEntry;
import me.shedaniel.clothconfig2.gui.entries.DropdownBoxEntry;
import me.shedaniel.clothconfig2.gui.entries.StringListEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;

final class ChatTranslatorConfigScreen {
	private static final List<String> PROVIDERS = List.of("openai", "deepl", "libretranslate");
	private static final List<String> LANGUAGES = List.of(
		"zh-CN", "zh-TW", "en", "ja", "ko", "fr", "de", "es", "ru", "pt-BR"
	);

	private ChatTranslatorConfigScreen() {
	}

	static Screen create(Screen parent) {
		ClientTranslationController controller = ChatTranslatorClient.controller();
		return build(
			parent,
			controller,
			new FormState(controller.editableConfig()),
			controller.configurationFeedback().orElse(null)
		);
	}

	private static Screen build(
		Screen parent,
		ClientTranslationController controller,
		FormState state,
		ReloadFeedback feedback
	) {
		ConfigBuilder builder = ConfigBuilder.create()
			.setParentScreen(parent)
			.setTitle(Component.translatable("chat_translator.config.title"))
			.setDoesConfirmSave(false);
		ConfigEntryBuilder entries = builder.entryBuilder();
		ConfigCategory category = builder.getOrCreateCategory(Component.translatable("chat_translator.config.category"));

		if (feedback != null) {
			Component message = feedback.success()
				? feedback.message().copy().withStyle(ChatFormatting.GREEN)
				: feedback.message().copy().withStyle(ChatFormatting.RED);
			category.addEntry(entries.startTextDescription(message).build());
		}

		BooleanListEntry enabled = entries
			.startBooleanToggle(Component.translatable("chat_translator.config.enabled"), state.enabled)
			.setTooltip(Component.translatable("chat_translator.config.enabled.tooltip"))
			.setSaveConsumer(value -> state.enabled = value)
			.build();
		category.addEntry(enabled);

		DropdownBoxEntry<String> provider = entries
			.startStringDropdownMenu(
				Component.translatable("chat_translator.config.provider"),
				state.provider.configValue(),
				ChatTranslatorConfigScreen::providerName
			)
			.setSelections(PROVIDERS)
			.setSuggestionMode(false)
			.setSaveConsumer(value -> state.provider = parseProvider(value, state.provider))
			.build();
		category.addEntry(provider);

		DropdownBoxEntry<String> language = entries
			.startStringDropdownMenu(
				Component.translatable("chat_translator.config.language"),
				state.language,
				Component::literal
			)
			.setSelections(LANGUAGES)
			.setSuggestionMode(true)
			.setTooltip(Component.translatable("chat_translator.config.language.tooltip"))
			.setSaveConsumer(value -> state.language = value)
			.build();
		category.addEntry(language);

		String defaultUrl = ProviderSettings.defaults(state.provider).baseUrl();
		DropdownBoxEntry<String> baseUrl = entries
			.startStringDropdownMenu(
				Component.translatable("chat_translator.config.base_url"),
				state.baseUrl,
				Component::literal
			)
			.setSelections(List.of(defaultUrl))
			.setSuggestionMode(true)
			.setTooltip(Component.translatable(endpointTooltip(state.provider)))
			.setSaveConsumer(value -> state.baseUrl = value)
			.build();
		category.addEntry(baseUrl);

		StringListEntry apiKey = entries
			.startStrField(Component.translatable("chat_translator.config.api_key"), state.apiKey)
			.setTooltip(Component.translatable(apiKeyTooltip(state.provider)))
			.setSaveConsumer(value -> state.apiKey = value)
			.build();
		category.addEntry(apiKey);

		StringListEntry model = null;
		if (state.provider == ProviderType.OPENAI) {
			model = entries
				.startStrField(Component.translatable("chat_translator.config.model"), state.model)
				.setTooltip(Component.translatable("chat_translator.config.model.tooltip"))
				.setSaveConsumer(value -> state.model = value)
				.build();
			category.addEntry(model);
		}

		DynamicScreen screen = new DynamicScreen(
			parent,
			builder.getTitle(),
			Map.of("general", category),
			builder.getDefaultBackgroundTexture(),
			controller,
			state,
			enabled,
			provider,
			language
		);
		screen.setSavingRunnable(() -> {
			TranslatorConfig value = state.toConfig();
			state.load(value);
			ReloadFeedback result = controller.saveAndReload(value);
			Minecraft.getInstance().setScreen(build(parent, controller, state, result));
		});
		return screen;
	}

	private static Component providerName(String value) {
		ProviderType provider = parseProvider(value, null);
		return provider == null
			? Component.literal(value)
			: Component.translatable("chat_translator.config.provider." + provider.configValue());
	}

	private static ProviderType parseProvider(String value, ProviderType fallback) {
		try {
			return ProviderType.parse(value);
		} catch (RuntimeException exception) {
			return fallback;
		}
	}

	private static String endpointTooltip(ProviderType provider) {
		return "chat_translator.config.base_url.tooltip." + provider.configValue();
	}

	private static String apiKeyTooltip(ProviderType provider) {
		return provider == ProviderType.LIBRETRANSLATE
			? "chat_translator.config.api_key.tooltip.optional"
			: "chat_translator.config.api_key.tooltip.required";
	}

	private static final class DynamicScreen extends ClothConfigScreen {
		private final ClientTranslationController controller;
		private final FormState state;
		private final BooleanListEntry enabledEntry;
		private final DropdownBoxEntry<String> providerEntry;
		private final DropdownBoxEntry<String> languageEntry;

		private DynamicScreen(
			Screen parent,
			Component title,
			Map<String, ConfigCategory> categories,
			Identifier background,
			ClientTranslationController controller,
			FormState state,
			BooleanListEntry enabledEntry,
			DropdownBoxEntry<String> providerEntry,
			DropdownBoxEntry<String> languageEntry
		) {
			super(parent, title, categories, background);
			this.controller = controller;
			this.state = state;
			this.enabledEntry = enabledEntry;
			this.providerEntry = providerEntry;
			this.languageEntry = languageEntry;
		}

		@Override
		public void saveAll(boolean quitAfterSave) {
			super.saveAll(false);
		}

		@Override
		public void tick() {
			super.tick();
			ProviderType selected = parseProvider(providerEntry.getValue(), state.provider);
			if (selected == state.provider) {
				return;
			}

			state.enabled = enabledEntry.getValue();
			state.language = languageEntry.getValue();
			state.switchProvider(selected);
			Minecraft.getInstance().setScreen(build(parent, controller, state, null));
		}
	}

	private static final class FormState {
		private boolean enabled;
		private ProviderType provider;
		private String language;
		private String baseUrl;
		private String apiKey;
		private String model;
		private int timeoutSeconds;
		private int maxConcurrentRequests;
		private int maxQueuedMessages;

		private FormState(TranslatorConfig config) {
			load(config);
		}

		private void load(TranslatorConfig config) {
			enabled = config.enabled();
			provider = parseProvider(config.provider(), ProviderType.OPENAI);
			language = config.language() == null ? "" : config.language();
			ProviderSettings settings = config.providerSettings() == null
				? ProviderSettings.defaults(provider)
				: config.providerSettings();
			baseUrl = settings.baseUrl();
			apiKey = settings.apiKey();
			model = settings.model();
			timeoutSeconds = config.timeoutSeconds();
			maxConcurrentRequests = config.maxConcurrentRequests();
			maxQueuedMessages = config.maxQueuedMessages();
		}

		private void switchProvider(ProviderType selected) {
			provider = selected;
			ProviderSettings settings = ProviderSettings.defaults(selected);
			baseUrl = settings.baseUrl();
			apiKey = "";
			model = "";
		}

		private TranslatorConfig toConfig() {
			return new TranslatorConfig(
				enabled,
				provider.configValue(),
				language == null ? "" : language.trim(),
				timeoutSeconds,
				maxConcurrentRequests,
				maxQueuedMessages,
				new ProviderSettings(baseUrl, apiKey, provider == ProviderType.OPENAI ? model : "")
			);
		}
	}
}
