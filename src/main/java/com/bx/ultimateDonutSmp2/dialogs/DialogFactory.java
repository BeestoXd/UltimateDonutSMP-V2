package com.bx.ultimateDonutSmp2.dialogs;

import com.bx.ultimateDonutSmp2.utils.BedrockPlayers;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Assembles Adventure dialogs out of {@link DialogConfig} specs.
 *
 * <p>This is the only place that decides how a configured button becomes an action. Both
 * {@code ACTION} and {@code COMMAND} end up as a namespaced custom click that
 * {@link DialogListener} routes back to {@link DialogManager}: routing commands through the
 * plugin as well means the dialog is always closed before the command runs, so a command that
 * opens nothing does not leave the menu hanging over the world. {@code ACTION} wins when a
 * button carries both.
 */
public final class DialogFactory {

    /**
     * What a screen is put together from. {@link PaperScreen} turns it into a dialog, and
     * {@link ChestScreen} into a chest on servers that have no dialogs.
     */
    public abstract static class Screen {

        public abstract Screen title(String raw);

        public abstract Screen externalTitle(String raw);

        public abstract Screen columns(int columns);

        public abstract Screen canCloseWithEscape(boolean value);

        public abstract Screen pause(boolean value);

        public abstract Screen afterAction(String raw);

        /** Adds a paragraph of text. Blank input is skipped so an unset DESCRIPTION adds nothing. */
        public Screen text(String raw) {
            return text(raw, 0);
        }

        /**
         * Adds a paragraph of text at an explicit GUI width so wrapping matches a reference layout.
         * {@code width <= 0} keeps Paper's default (200).
         */
        public abstract Screen text(String raw, int width);

        public abstract Screen text(Component component);

        /** Adds the icon shown above the dialog contents. A blank or unknown material is skipped. */
        public Screen item(String materialName) {
            Material material = parseMaterial(materialName);
            return material == null ? this : item(new ItemStack(material));
        }

        public abstract Screen item(ItemStack stack);

        public Screen inputs(List<DialogConfig.InputSpec> specs) {
            if (specs != null) {
                specs.forEach(this::input);
            }
            return this;
        }

        public abstract Screen boolInput(String id, String label, boolean initial);

        public abstract Screen textInput(String id, String label, String initial, int maxLength, boolean multiline);

        public abstract Screen input(DialogConfig.InputSpec spec);

        /** What the next button shows in a chest. Dialogs have the picture in the label already. */
        public Screen icon(ItemStack icon) {
            return this;
        }

        /** Looks the picture of the next button up under this name instead of its action. */
        public Screen icon(String name) {
            return this;
        }

        /** The item at the top of a chest, where a dialog shows the head in its text. */
        public Screen chestItem(ItemStack stack) {
            return this;
        }

        /** Marks the next button as the way back, which a chest puts in its bottom row. */
        public Screen back() {
            return this;
        }

        public Screen buttons(List<DialogConfig.ButtonSpec> specs) {
            if (specs != null) {
                specs.forEach(this::button);
            }
            return this;
        }

        public abstract Screen button(DialogConfig.ButtonSpec spec);

        /** Adds a button straight from its parts, for rows the config cannot describe. */
        public Screen button(String label, String tooltip, int width, String action) {
            return button(new DialogConfig.ButtonSpec(label, tooltip, DialogConfig.clampWidth(width), action, null));
        }

        public abstract Screen button(Component label, Component tooltip, int width, String action);

        /** Adds a button that runs a command as the player. */
        public Screen commandButton(String label, String tooltip, int width, String command) {
            return button(new DialogConfig.ButtonSpec(
                    label, tooltip, DialogConfig.clampWidth(width), null, command));
        }

        /** Adds a button with no action at all, used for locked or informational slots. */
        public abstract Screen inertButton(String label, String tooltip, int width);

        /** A button that opens a web page. Only dialogs have it, and not the forms of Bedrock. */
        public Screen linkButton(String label, int width, String url) {
            throw new UnsupportedOperationException("Not needed by any screen that is drawn as a chest");
        }

        /** The same, pinned below everything else. */
        public Screen linkExit(String label, int width, String url) {
            throw new UnsupportedOperationException("Not needed by any screen that is drawn as a chest");
        }

        /** The button pinned below the grid, rendered full width by the client. */
        public Screen exit(String label, String action, int width) {
            return label == null || label.isBlank()
                    ? this
                    : exit(new DialogConfig.ButtonSpec(label, null, DialogConfig.clampWidth(width), action, null));
        }

        public abstract Screen exit(DialogConfig.ButtonSpec spec);

        public abstract boolean isEmpty();

        public abstract Dialog build();

        /** Builds a yes/no dialog instead of a button grid. */
        public abstract Dialog buildConfirmation(DialogConfig.ButtonSpec yes, DialogConfig.ButtonSpec no);

        static Material parseMaterial(String name) {
            if (name == null || name.isBlank()) {
                return null;
            }
            return Material.matchMaterial(name.trim().toUpperCase(java.util.Locale.ROOT));
        }
    }

    /** Mutable accumulator so screens can build a dialog without threading a dozen arguments. */
    private static final class PaperScreen extends Screen {

        private final Player viewer;
        private final CommandRegistrar commands;
        /** Geyser shows dialogs as Bedrock forms, which can do less and look different. */
        private final boolean bedrock;
        private final List<DialogBody> body = new ArrayList<>();
        private final List<DialogInput> inputs = new ArrayList<>();
        private final List<ActionButton> buttons = new ArrayList<>();
        private Component title = Component.empty();
        private Component externalTitle;
        private ActionButton exitAction;
        private int columns = 1;
        private boolean canCloseWithEscape = true;
        private boolean pause = false;
        private DialogBase.DialogAfterAction afterAction = DialogBase.DialogAfterAction.NONE;

        private PaperScreen(Player viewer, CommandRegistrar commands) {
            this.viewer = viewer;
            this.commands = commands;
            this.bedrock = BedrockPlayers.isBedrock(viewer);
        }

        private Component content(Component component) {
            return bedrock ? DialogText.withoutIcons(component) : component;
        }

        private Component label(Component component) {
            return bedrock ? DialogText.bedrockLabel(component) : component;
        }

        private void addText(Component component, int width) {
            Component shown = content(component);
            body.add(width > 0
                    ? DialogBody.plainMessage(shown, DialogConfig.clampWidth(width))
                    : DialogBody.plainMessage(shown));
        }

        @Override
        public Screen title(String raw) {
            this.title = label(DialogText.of(raw, viewer));
            return this;
        }

        @Override
        public Screen externalTitle(String raw) {
            this.externalTitle = raw == null || raw.isBlank() ? null : DialogText.of(raw, viewer);
            return this;
        }

        @Override
        public Screen columns(int columns) {
            this.columns = Math.max(1, Math.min(8, columns));
            return this;
        }

        @Override
        public Screen canCloseWithEscape(boolean value) {
            this.canCloseWithEscape = value;
            return this;
        }

        @Override
        public Screen pause(boolean value) {
            this.pause = value;
            return this;
        }

        @Override
        public Screen afterAction(String raw) {
            this.afterAction = parseAfterAction(raw, DialogBase.DialogAfterAction.NONE);
            return this;
        }

        /**
         * Adds a paragraph of text at an explicit GUI width so wrapping matches a reference layout.
         * {@code width <= 0} keeps Paper's default (200).
         */
        @Override
        public Screen text(String raw, int width) {
            if (raw != null && !raw.isBlank()) {
                for (Component line : DialogText.lines(raw, viewer)) {
                    addText(line, width);
                }
            }
            return this;
        }

        @Override
        public Screen text(Component component) {
            if (component != null) {
                addText(component, 0);
            }
            return this;
        }

        @Override
        public Screen item(ItemStack stack) {
            if (stack != null && !stack.getType().isAir()) {
                body.add(DialogBody.item(stack)
                        .showDecorations(false)
                        .showTooltip(false)
                        .build());
            }
            return this;
        }

        /**
         * True/false as a full-width dropdown. A checkbox sits on the left of the dialog and the
         * client draws its label in italic, so it does not line up with the text boxes.
         */
        @Override
        public Screen boolInput(String id, String label, boolean initial) {
            Component component = DialogText.tooltip(label, viewer);
            List<SingleOptionDialogInput.OptionEntry> entries = List.of(
                    SingleOptionDialogInput.OptionEntry.create("true", DialogText.of("true", viewer), initial),
                    SingleOptionDialogInput.OptionEntry.create("false", DialogText.of("false", viewer), !initial)
            );
            inputs.add(DialogInput.singleOption(id, component == null ? Component.empty() : component, entries)
                    .width(310)
                    .labelVisible(true)
                    .build());
            return this;
        }

        /**
         * A labelled text box. {@code multiline} is for block text such as a Discord description,
         * where the line breaks are part of the value.
         */
        @Override
        public Screen textInput(String id, String label, String initial, int maxLength, boolean multiline) {
            Component component = DialogText.tooltip(label, viewer);
            int limit = Math.min(1024, Math.max(1, maxLength));
            String value = initial == null ? "" : initial;
            if (value.length() > limit) {
                value = value.substring(0, limit);
            }
            var builder = DialogInput.text(id, component == null ? Component.empty() : component)
                    .width(310)
                    .maxLength(limit)
                    .labelVisible(true)
                    .initial(value);
            if (multiline) {
                builder.multiline(TextDialogInput.MultilineOptions.create(8, 90));
            }
            inputs.add(builder.build());
            return this;
        }

        @Override
        public Screen input(DialogConfig.InputSpec spec) {
            if (spec == null) {
                return this;
            }
            if (spec.isDropdown()) {
                List<SingleOptionDialogInput.OptionEntry> entries = new ArrayList<>();
                boolean anyDefault = spec.options().stream().anyMatch(DialogConfig.OptionSpec::isDefault);
                for (int index = 0; index < spec.options().size(); index++) {
                    DialogConfig.OptionSpec option = spec.options().get(index);
                    // The client refuses a dropdown with no selected entry, so an unmarked list
                    // falls back to selecting its first option.
                    boolean initial = anyDefault ? option.isDefault() : index == 0;
                    entries.add(SingleOptionDialogInput.OptionEntry.create(
                            option.id(),
                            label(DialogText.ofOrEmpty(option.label(), viewer)),
                            initial
                    ));
                }
                inputs.add(DialogInput.singleOption(spec.id(), content(DialogText.ofOrEmpty(spec.label(), viewer)), entries)
                        .width(spec.width())
                        .labelVisible(false)
                        .build());
                return this;
            }

            var builder = DialogInput.text(spec.id(), content(DialogText.ofOrEmpty(spec.label(), viewer)))
                    .width(spec.width())
                    .maxLength(spec.maxLength());
            if (spec.initial() != null && !spec.initial().isEmpty()) {
                builder.initial(spec.initial());
            }
            inputs.add(builder.build());
            return this;
        }

        @Override
        public Screen button(DialogConfig.ButtonSpec spec) {
            if (bedrock && spec != null && !spec.hasAction() && !spec.hasCommand()) {
                return inertButton(spec.label(), spec.tooltip(), spec.width());
            }
            ActionButton button = toButton(spec, viewer, commands, bedrock);
            if (button != null) {
                buttons.add(button);
            }
            return this;
        }

        @Override
        public Screen button(Component label, Component tooltip, int width, String action) {
            if (label == null) {
                return this;
            }
            var builder = ActionButton.builder(label(label))
                    .width(DialogConfig.clampWidth(width));
            if (tooltip != null) {
                builder.tooltip(tooltip);
            }
            if (action != null) {
                Key key = DialogActions.key(action);
                if (key != null) {
                    builder.action(DialogAction.customClick(key, null));
                }
            }
            buttons.add(builder.build());
            return this;
        }

        /** Adds a button with no action at all, used for locked or informational slots. */
        @Override
        public Screen inertButton(String label, String tooltip, int width) {
            if (label == null) {
                return this;
            }
            if (bedrock) {
                // Every button in a form closes it, so one that does nothing is only text there.
                return label.isBlank() ? this : text(label);
            }
            var builder = ActionButton.builder(DialogText.of(label, viewer))
                    .width(DialogConfig.clampWidth(width));
            applyTooltip(builder, tooltip, viewer);
            buttons.add(builder.build());
            return this;
        }

        @Override
        public Screen linkButton(String label, int width, String url) {
            buttons.add(toLinkButton(label, width, url));
            return this;
        }

        @Override
        public Screen linkExit(String label, int width, String url) {
            this.exitAction = toLinkButton(label, width, url);
            return this;
        }

        private ActionButton toLinkButton(String label, int width, String url) {
            return ActionButton.builder(DialogText.of(label, viewer))
                    .width(DialogConfig.clampWidth(width))
                    .action(DialogAction.staticAction(ClickEvent.openUrl(url)))
                    .build();
        }

        @Override
        public Screen exit(DialogConfig.ButtonSpec spec) {
            this.exitAction = toButton(spec, viewer, commands, bedrock);
            return this;
        }

        @Override
        public boolean isEmpty() {
            return buttons.isEmpty();
        }

        @Override
        public Dialog build() {
            DialogBase base = base();

            DialogType type;
            if (buttons.isEmpty()) {
                type = exitAction == null ? DialogType.notice() : DialogType.notice(exitAction);
            } else {
                var multi = DialogType.multiAction(List.copyOf(buttons)).columns(columns);
                if (exitAction != null) {
                    multi.exitAction(exitAction);
                }
                type = multi.build();
            }

            DialogBase builtBase = base;
            DialogType builtType = type;
            return Dialog.create(factory -> factory.empty().base(builtBase).type(builtType));
        }

        /**
         * The external title is what the client shows when the dialog is reached from a list, and
         * it is optional, so it is only set when the config actually gave one.
         */
        private DialogBase base() {
            DialogBase.Builder builder = DialogBase.builder(title)
                    .canCloseWithEscape(canCloseWithEscape)
                    .pause(pause)
                    // NONE keeps the dialog open until the server answers. Geyser does that by sending the
                    // same form again after every press, and the copy then blocks the next screen (#387).
                    .afterAction(bedrock ? DialogBase.DialogAfterAction.CLOSE : afterAction)
                    .body(List.copyOf(body))
                    .inputs(List.copyOf(inputs));
            if (externalTitle != null) {
                builder.externalTitle(externalTitle);
            }
            return builder.build();
        }

        /** Builds a yes/no dialog instead of a button grid. */
        @Override
        public Dialog buildConfirmation(DialogConfig.ButtonSpec yes, DialogConfig.ButtonSpec no) {
            DialogBase base = base();
            ActionButton yesButton = toButton(yes, viewer, commands, bedrock);
            ActionButton noButton = toButton(no, viewer, commands, bedrock);
            return Dialog.create(factory -> factory.empty()
                    .base(base)
                    .type(DialogType.confirmation(yesButton, noButton)));
        }
    }

    private DialogFactory() {
    }

    /** Hands a command to the session and gets back the id a button can carry. */
    @FunctionalInterface
    public interface CommandRegistrar {
        String register(String command);
    }

    public static Screen screen(Player viewer, CommandRegistrar commands) {
        return new PaperScreen(viewer, commands);
    }

    /** Without a registrar, command buttons fall back to a plain client-side run-command. */
    public static Screen screen(Player viewer) {
        return new PaperScreen(viewer, null);
    }

    private static ActionButton toButton(
            DialogConfig.ButtonSpec spec,
            Player viewer,
            CommandRegistrar commands,
            boolean bedrock
    ) {
        if (spec == null || spec.label() == null) {
            return null;
        }
        Component label = DialogText.of(spec.label(), viewer);
        var builder = ActionButton.builder(bedrock ? DialogText.bedrockLabel(label) : label)
                .width(DialogConfig.clampWidth(spec.width()));
        applyTooltip(builder, spec.tooltip(), viewer);

        if (spec.hasAction()) {
            Key key = DialogActions.key(spec.action());
            if (key != null) {
                builder.action(DialogAction.customClick(key, null));
            }
        } else if (spec.hasCommand()) {
            DialogAction action = commandAction(spec.command(), commands);
            if (action != null) {
                builder.action(action);
            }
        }
        return builder.build();
    }

    /**
     * Turns a configured {@code COMMAND} into an action.
     *
     * <p>A command template is a macro: the server refuses to build one that has no
     * {@code $(input)} variable in it, which is every plain command an operator is likely to
     * write. So a template is only used when the command actually substitutes an input.
     * Everything else is registered with the player's session and dispatched by the plugin,
     * which closes the dialog first.
     */
    private static DialogAction commandAction(String configured, CommandRegistrar commands) {
        String command = configured.trim();
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        // A template substitutes the dialog's own inputs, so the client has to run that one.
        if (usesInputSubstitution(command)) {
            return DialogAction.commandTemplate(command);
        }
        if (commands != null) {
            String id = commands.register(command);
            if (id != null) {
                return DialogAction.customClick(DialogActions.of(DialogActions.RUN_COMMAND, id), null);
            }
        }
        return DialogAction.staticAction(ClickEvent.runCommand('/' + command));
    }

    /** True when the command references a dialog input, e.g. {@code msg $(player_name) hi}. */
    static boolean usesInputSubstitution(String command) {
        if (command == null) {
            return false;
        }
        int open = command.indexOf("$(");
        return open >= 0 && command.indexOf(')', open + 2) > open + 2;
    }

    /** A tooltip is optional, so an unset one is left off rather than sent as an empty line. */
    private static void applyTooltip(ActionButton.Builder builder, String tooltip, Player viewer) {
        Component rendered = DialogText.tooltip(tooltip, viewer);
        if (rendered != null) {
            builder.tooltip(rendered);
        }
    }

    private static DialogBase.DialogAfterAction parseAfterAction(String raw, DialogBase.DialogAfterAction fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return DialogBase.DialogAfterAction.valueOf(raw.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    /** Shorthand used by screens that only need one token pair. */
    public static Map<String, String> tokens(String... pairs) {
        return DialogConfig.tokens(pairs);
    }
}
