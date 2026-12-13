package dev.ftb.mods.ftblibrary.client.config.gui;

import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.layout.WidgetLayout;
import dev.ftb.mods.ftblibrary.client.gui.screens.AbstractThreePanelScreen;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.*;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;
import org.apache.commons.lang3.mutable.MutableInt;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLKeycode;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static dev.ftb.mods.ftblibrary.util.TextComponentUtils.hotkeyTooltip;

public class EditConfigScreen extends AbstractThreePanelScreen<EditConfigScreen.ConfigPanel> {
    private final EditableConfigGroup group;
    private final Component title;
    private final List<Widget> allConfigButtons; // both groups and entries
    private final Button buttonCollapseAll, buttonExpandAll;

    private int groupSize = 0;
    private boolean autoclose = false;
    private int widestKey = 0;
    private int widestValue = 0;
    private boolean changed = false;
    private boolean openPrevScreenOnClose = true;
    private final boolean readOnly;

    public EditConfigScreen(EditableConfigGroup configGroup) {
        this(configGroup, false);
    }

    public EditConfigScreen(EditableConfigGroup configGroup, boolean readOnly) {
        super();

        this.readOnly = readOnly;
        group = configGroup;
        MutableComponent baseTitle = configGroup.getName().copy().withStyle(ChatFormatting.BOLD);
        title = readOnly ? baseTitle.append(" (").append(Component.translatable("ftblibrary.read_only")).append(")") : baseTitle;
        allConfigButtons = new ArrayList<>();

        List<EditableConfigValue<?>> list = new ArrayList<>();
        collectAllConfigValues(group, list);

        if (!list.isEmpty()) {
            ConfigGroupButton group = null;

            for (var value : list) {
                if (group == null || group.group != value.getGroup()) {
                    allConfigButtons.add(new VerticalSpaceWidget(mainPanel, 4));
                    group = new ConfigGroupButton(mainPanel, value.getGroup());
                    allConfigButtons.add(group);
                    groupSize++;
                }

                ConfigEntryButton<?> btn = new ConfigEntryButton<>(mainPanel, group, value);
                allConfigButtons.add(btn);
            }

            if (groupSize == 1) {
                allConfigButtons.remove(group);
            }
        }

        buttonExpandAll = new SimpleButton(topPanel, List.of(Component.translatable("gui.expand_all"), hotkeyTooltip("="), hotkeyTooltip("+")), Icons.EXPAND,
                (_, _) -> toggleAll(false));
        buttonCollapseAll = new SimpleButton(topPanel, List.of(Component.translatable("gui.collapse_all"), hotkeyTooltip("-")), Icons.COLLAPSE,
                (_, _) -> toggleAll(true));
    }

    private void toggleAll(boolean collapsed) {
        for (var w : allConfigButtons) {
            if (w instanceof ConfigGroupButton cgb) {
                cgb.setCollapsed(collapsed);
            }
        }

        scrollBar.setValue(0);
        getGui().refreshWidgets();
    }

    private void collectAllConfigValues(EditableConfigGroup group, List<EditableConfigValue<?>> list) {
        list.addAll(group.getValues().stream().sorted().toList());

        for (var subgroup : group.getSubgroups()) {
            collectAllConfigValues(subgroup, list);
        }
    }

    @Override
    public boolean onInit() {
        widestKey = widestValue = 0;
        MutableInt widestGroup = new MutableInt(0);
        MutableInt cfgHeight = new MutableInt(0);

        allConfigButtons.forEach(w -> {
            if (w instanceof ConfigEntryButton<?> eb) {
                widestKey = Math.max(widestKey, getTheme().getFont().width(eb.keyText.get()));
                widestValue = Math.max(widestValue, getTheme().getFont().width(eb.getValueStr()));
            } else if (w instanceof ConfigGroupButton gb) {
                widestGroup.setValue(Math.max(widestGroup.intValue(), getTheme().getStringWidth(gb.title)));
            }
            cfgHeight.add(w.height + 2);
        });

        setHeight(Mth.clamp(cfgHeight.intValue() + getTopPanelHeight() + BOTTOM_PANEL_H, 100, (int) (getWindow().getGuiScaledHeight() * .9f)));
        setWidth(Mth.clamp(Math.max(16 + widestKey + widestValue, widestGroup.intValue()) + 50, 176, (int) (getWindow().getGuiScaledWidth() * .9f)));

        return true;
    }

    /**
     * Set auto-close behaviour when Accept or Cancel buttons are clicked
     * @param autoclose true to close the config screen, false if the config group's save-callback should handle it
     */
    public EditConfigScreen setAutoclose(boolean autoclose) {
        this.autoclose = autoclose;
        return this;
    }

    public EditConfigScreen setOpenPrevScreenOnClose(boolean openPrevScreenOnClose) {
        this.openPrevScreenOnClose = openPrevScreenOnClose;
        return this;
    }

    @Override
    protected int getTopPanelHeight() {
        return 20;
    }

    @Override
    protected Panel createTopPanel() {
        return new CustomTopPanel();
    }

    @Override
    protected ConfigPanel createMainPanel() {
        return new ConfigPanel();
    }

    @Override
    protected void doAccept() {
        if (!readOnly) group.save(true);
        if (autoclose) closeGui(openPrevScreenOnClose);
    }

    @Override
    protected void doCancel() {
        if (changed) {
            openConfirmationModal(Component.translatable("ftblibrary.unsaved_changes"), this::reallyCancel)
                    .withButtonIcons(Icons.BIN, Icons.UNDO);
        } else {
            reallyCancel();
        }
    }

    private void reallyCancel() {
        group.save(false);
        if (autoclose) closeGui(openPrevScreenOnClose);
    }

    @Override
    public boolean onClosedByKey(Key key) {
        if (super.onClosedByKey(key)) {
            doCancel();
            return true;
        }

        return false;
    }

    @Override
    public boolean keyPressed(Key event) {
        if (super.keyPressed(event)) {
            return true;
        } else if (event.is(InputConstants.KEY_ADD) || event.is(InputConstants.KEY_EQUALS)) {
            buttonExpandAll.onClicked(MouseButton.LEFT);
        } else if (event.is(InputConstants.KEY_MINUS) || event.is(SDLKeycode.SDLK_KP_MEMSUBTRACT)) { // TODO: .KEY_KP_SUBTRACT (used to be this, not sure)
            buttonCollapseAll.onClicked(MouseButton.LEFT);
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    public static class ConfigGroupButton extends Button {
        private final EditableConfigGroup group;
        @Nullable private final MutableComponent info;
        private final MutableComponent title;
        private boolean collapsed = false;

        public ConfigGroupButton(Panel panel, EditableConfigGroup g) {
            super(panel);
            setHeight(14);
            group = g;

            if (group.getParent() != null) {
                List<EditableConfigGroup> groups = new ArrayList<>();
                while (g.getParent() != null) {
                    groups.add(g);
                    g = g.getParent();
                }
                title = groups.stream()
                        .map(grp -> Component.translatable(grp.getNameKey()).withStyle(ChatFormatting.YELLOW))
                        .reduce((g1, g2) -> g2.append(Component.literal(" → ").withStyle(ChatFormatting.GOLD)).append(g1))
                        .orElse(Component.empty());
            } else {
                title = Component.translatable("stat.generalButton").withStyle(ChatFormatting.YELLOW);
            }

            var infoKey = group.getPath() + ".info";
            info = Language.getInstance().has(infoKey) ? Component.translatable(infoKey) : null;
            setCollapsed(collapsed);
        }

        public void setCollapsed(boolean collapsed) {
            this.collapsed = collapsed;
            setTitle(Component.literal(this.collapsed ? "▶ " : "▼ ").withStyle(this.collapsed ? ChatFormatting.RED : ChatFormatting.GREEN).append(title));
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            theme.drawWidget(graphics, x, y, w, h, getWidgetType());
            theme.drawString(graphics, getTitle(), x + 3, y + 3);
            if (isMouseOver()) {
                IconHelper.renderIcon(Color4I.WHITE.withAlpha(33), graphics, x, y, w, h);
            }
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            if (info != null) {
                list.add(info);
            }
        }

        @Override
        public void onClicked(MouseButton button) {
            setCollapsed(!collapsed);
            getGui().refreshWidgets();
        }
    }

    private class ConfigEntryButton<T> extends Button implements EditStringConfigOverlay.PosProvider {
        private final ConfigGroupButton groupButton;
        private final EditableConfigValue<T> configValue;
        private final Supplier<Component> keyText;

        public ConfigEntryButton(Panel panel, ConfigGroupButton groupButton, EditableConfigValue<T> configValue) {
            super(panel);
            setHeight(getTheme().getFontHeight() + 2);
            this.groupButton = groupButton;
            this.configValue = configValue;

            keyText = () -> this.configValue.getCanEdit() ?
                    Component.literal(this.configValue.getName()) :
                    Component.literal(this.configValue.getName()).withStyle(getTheme().hasDarkBackground() ? ChatFormatting.DARK_GRAY : ChatFormatting.GRAY);
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            IconHelper.renderIcon(Icons.COLOR_BLANK.withColor(Color4I.GRAY), graphics, x, y + 1, 10, 10);
            IconHelper.renderIcon(Icons.INFO, graphics, x + 1, y + 2, 8, 8);

            theme.drawStringOnBackground(graphics, keyText.get(), x + 13, y + 2);

            Component valueText = configValue.getStringForGUI(configValue.getValue());

            int maxLen = width - (scrollBar.shouldDraw() ? scrollBar.width : 0) - widestKey;
            if (theme.getStringWidth(valueText) > maxLen) {
                valueText = Component.literal(theme.trimStringToWidth(valueText, maxLen).getString().trim() + "...");
            }

            var textCol = configValue.getColor(theme).mutable();
            textCol.setAlpha(configValue.getCanEdit() ? 255 : 128);

            if (isMouseOver()) {
                textCol.addBrightness(60);
                IconHelper.renderIcon(Color4I.WHITE.withAlpha(60), graphics, x, y, w, h);
            }

            IconHelper.renderIcon(Color4I.GRAY.withAlpha(33), graphics, x + widestKey + 18, y, 1, height);

            theme.drawString(graphics, valueText, x + widestKey + 23, y + 2, textCol, 0);
        }

        @Override
        public void onClicked(MouseButton button) {
            if (configValue.getCanEdit() && !readOnly && getMouseY() >= 20) {
                playClickSound();
                configValue.onClicked(this, button, accepted -> {
                    if (accepted) changed = true;
                    run();
                });
            }
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            if (getMouseY() > 18) {
                int x = getMouseX() - getX();
                if (x < 16) {
                    list.add(keyText.get().copy().withStyle(ChatFormatting.UNDERLINE));
                    var tooltip = configValue.getTooltip();

                    if (!tooltip.isEmpty()) {
                        for (var s : tooltip.split("\n")) {
                            list.styledString(s, Style.EMPTY.withItalic(true).withColor(TextColor.fromLegacyFormat(ChatFormatting.GRAY)));
                        }
                    }

                    list.blankLine();
                    configValue.addInfo(list, getTheme());
                }
            }
        }

        Component getValueStr() {
            return configValue.getStringForGUI(configValue.getValue());
        }

        @Override
        public Offset getOverlayOffset() {
            return new Offset(widestKey + 12, -2);
        }
    }

    public class ConfigPanel extends Panel {
        public ConfigPanel() {
            super(EditConfigScreen.this);
        }

        @Override
        public void addWidgets() {
            for (var w : allConfigButtons) {
                if (!(w instanceof ConfigEntryButton<?> cgb) || !cgb.groupButton.collapsed) {
                    add(w);
                }
            }
        }

        @Override
        public void alignWidgets() {
            allConfigButtons.forEach(btn -> {
                btn.setX(1);
                btn.setWidth(width - 2);
            });

            align(WidgetLayout.VERTICAL);
        }
    }

    protected class CustomTopPanel extends TopPanel {
        private final TextField titleLabel = new TextField(this);

        @Override
        public void addWidgets() {
            titleLabel.setText(getGui().getTitle());
            titleLabel.addFlags(Theme.CENTERED_V);
            add(titleLabel);

            if (groupSize > 1) {
                add(buttonExpandAll);
                add(buttonCollapseAll);
            }
        }

        @Override
        public void alignWidgets() {
            titleLabel.setPosAndSize(4, 0, titleLabel.width, height);
            if (groupSize > 1) {
                buttonExpandAll.setPos(width - 18, 2);
                buttonCollapseAll.setPos(width - 38, 2);
            }
        }
    }
}
