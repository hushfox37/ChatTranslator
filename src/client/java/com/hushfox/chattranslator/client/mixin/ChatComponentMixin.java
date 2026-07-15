package com.hushfox.chattranslator.client.mixin;

import com.hushfox.chattranslator.client.ChatTranslatorClient;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	@Inject(method = "clearMessages", at = @At("HEAD"))
	private void chatTranslator$cancelTranslationsOnClear(boolean clearHistory, CallbackInfo callbackInfo) {
		ChatTranslatorClient.onChatCleared();
	}
}
