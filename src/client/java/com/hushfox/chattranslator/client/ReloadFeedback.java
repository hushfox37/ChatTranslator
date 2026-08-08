package com.hushfox.chattranslator.client;

import net.minecraft.network.chat.Component;

record ReloadFeedback(boolean success, Component message) {
}
