package com.bx.ultimateDonutSmp2.managers;

import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.floodgate.api.FloodgateApi;

import java.util.function.Consumer;

/** The form of {@link BedrockChatPrompt}: a title, one text field and the Submit button. */
public final class BedrockTextForm implements BedrockChatPrompt.TextForm {

    @Override
    public boolean send(Player player, String title, String label, String current, Consumer<String> answer) {
        CustomForm.Builder form = CustomForm.builder()
                .title(title)
                .input(label, "", current);
        form.validResultHandler(response -> answer.accept(typed(response)));
        form.closedOrInvalidResultHandler(() -> answer.accept(null));
        try {
            return FloodgateApi.getInstance().sendForm(player.getUniqueId(), form);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    private static String typed(CustomFormResponse response) {
        String typed = response.asInput(0);
        return typed == null ? "" : typed;
    }
}
