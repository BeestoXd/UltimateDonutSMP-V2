package com.bx.ultimateDonutSmp2.dialogs;

import io.papermc.paper.dialog.Dialog;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Collects what a screen consists of, for {@link ChestDialogMenu} to draw (#448).
 *
 * <p>Spigot has none of the dialog classes. The ones in the signatures here are never loaded,
 * because nothing calls into them: {@link #build()} leaves the result in the player's session and
 * returns null.</p>
 */
final class ChestScreen extends DialogFactory.Screen {

    /** A picture inside a label, which an item name can't show. */
    private static final Pattern ICON_TAG = Pattern.compile(
            "<(?:(?:item|sprite|head|player_head):[^>]*|shard)>\\s*", Pattern.CASE_INSENSITIVE);

    /** The lists that other screens lead back to. */
    private static final Set<String> LISTS = Set.of(DialogActions.MAIN_MENU, DialogActions.HOMES,
            DialogActions.HOMES_MENU, DialogActions.FRIENDS, DialogActions.STATS_MENU,
            DialogActions.PAY_MENU, DialogActions.TPA);

    /** One item in the chest. Without an action and a command it is only there to be read. */
    record Button(String name, List<String> lore, ItemStack icon, String iconName, String action, String command) {

        boolean isInert() {
            return action == null && command == null;
        }
    }

    private final DialogSession session;
    private final boolean root;
    private final List<String> texts = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private String title = "";
    private ItemStack item;
    private DialogConfig.InputSpec input;
    private Button exit;
    private ItemStack nextIcon;
    private String nextIconName;
    private boolean nextGoesBack;

    ChestScreen(DialogSession session, boolean root) {
        this.session = session;
        this.root = root;
    }

    String title() {
        return title;
    }

    List<String> texts() {
        return texts;
    }

    ItemStack item() {
        return item;
    }

    DialogConfig.InputSpec input() {
        return input;
    }

    List<Button> buttons() {
        return buttons;
    }

    Button exit() {
        return exit;
    }

    @Override
    public DialogFactory.Screen title(String raw) {
        this.title = withoutIcons(raw);
        return this;
    }

    @Override
    public DialogFactory.Screen externalTitle(String raw) {
        return this;
    }

    @Override
    public DialogFactory.Screen columns(int columns) {
        return this;
    }

    @Override
    public DialogFactory.Screen canCloseWithEscape(boolean value) {
        return this;
    }

    @Override
    public DialogFactory.Screen pause(boolean value) {
        return this;
    }

    @Override
    public DialogFactory.Screen afterAction(String raw) {
        return this;
    }

    @Override
    public DialogFactory.Screen text(String raw, int width) {
        texts.addAll(lines(raw));
        return this;
    }

    @Override
    public DialogFactory.Screen text(Component component) {
        return text(DialogText.legacy(component));
    }

    @Override
    public DialogFactory.Screen item(ItemStack stack) {
        this.item = stack;
        return this;
    }

    @Override
    public DialogFactory.Screen boolInput(String id, String label, boolean initial) {
        throw new UnsupportedOperationException("Not needed by any screen that is drawn as a chest");
    }

    @Override
    public DialogFactory.Screen textInput(String id, String label, String initial, int maxLength, boolean multiline) {
        throw new UnsupportedOperationException("Not needed by any screen that is drawn as a chest");
    }

    @Override
    public DialogFactory.Screen input(DialogConfig.InputSpec spec) {
        if (spec != null && !spec.isDropdown()) {
            this.input = spec;
        }
        return this;
    }

    @Override
    public DialogFactory.Screen icon(ItemStack icon) {
        this.nextIcon = icon;
        return this;
    }

    @Override
    public DialogFactory.Screen chestItem(ItemStack stack) {
        return item(stack);
    }

    @Override
    public DialogFactory.Screen icon(String name) {
        this.nextIconName = name;
        return this;
    }

    @Override
    public DialogFactory.Screen back() {
        this.nextGoesBack = true;
        return this;
    }

    @Override
    public DialogFactory.Screen button(DialogConfig.ButtonSpec spec) {
        if (spec == null || spec.label() == null) {
            return this;
        }
        String action = actionId(spec.action());
        boolean goesBack = nextGoesBack || !root && exit == null && action != null && LISTS.contains(action);
        nextGoesBack = false;
        if (goesBack) {
            return exit(spec);
        }
        buttons.add(toButton(spec));
        return this;
    }

    @Override
    public DialogFactory.Screen button(Component label, Component tooltip, int width, String action) {
        if (label != null) {
            buttons.add(button(DialogText.legacy(label), lines(DialogText.legacy(tooltip)), actionId(action), null));
        }
        return this;
    }

    @Override
    public DialogFactory.Screen inertButton(String label, String tooltip, int width) {
        if (label != null) {
            buttons.add(button(withoutIcons(label), lines(tooltip), null, null));
        }
        return this;
    }

    @Override
    public DialogFactory.Screen exit(DialogConfig.ButtonSpec spec) {
        this.exit = spec == null || spec.label() == null || spec.label().isBlank() ? null : toButton(spec);
        return this;
    }

    @Override
    public boolean isEmpty() {
        return buttons.isEmpty();
    }

    @Override
    public Dialog build() {
        session.setChestScreen(this);
        return null;
    }

    @Override
    public Dialog buildConfirmation(DialogConfig.ButtonSpec yes, DialogConfig.ButtonSpec no) {
        button(no);
        button(yes);
        return build();
    }

    private Button toButton(DialogConfig.ButtonSpec spec) {
        return button(withoutIcons(spec.label()), lines(spec.tooltip()),
                spec.hasAction() ? actionId(spec.action()) : null,
                spec.hasAction() || !spec.hasCommand() ? null : spec.command());
    }

    private Button button(String name, List<String> lore, String action, String command) {
        Button button = new Button(name, lore, nextIcon, nextIconName, action, command);
        nextIcon = null;
        nextIconName = null;
        return button;
    }

    private static String actionId(String configured) {
        Key key = configured == null || configured.isBlank() ? null : DialogActions.key(configured);
        return DialogActions.isOurs(key) ? key.value() : null;
    }

    private static List<String> lines(String raw) {
        return raw == null || raw.isBlank() ? List.of() : Arrays.asList(withoutIcons(raw).split("\n"));
    }

    static String withoutIcons(String raw) {
        return raw == null ? "" : ICON_TAG.matcher(raw).replaceAll("");
    }
}
