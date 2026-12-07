package dev.ftb.mods.ftblibrary.ui.misc;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.ui.*;
import dev.ftb.mods.ftblibrary.ui.layout.Align;
import dev.ftb.mods.ftblibrary.ui.layout.Flex;
import dev.ftb.mods.ftblibrary.ui.layout.LayoutHints;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

import static dev.ftb.mods.ftblibrary.util.TextComponentUtils.hotkeyTooltip;

public class LowerButtonPanel extends Panel {
    private final Button buttonAccept, buttonCancel;
    private boolean stretchButtons = false;

    public LowerButtonPanel(Panel parent, Runnable onAccept, Runnable onCancel) {
        this(parent, onAccept, onCancel, () -> true);
    }

    public LowerButtonPanel(Panel parent, Runnable onAccept, Runnable onCancel, BooleanSupplier acceptEnabledWhen) {
        super(parent);

        buttonAccept = SimpleTextButton.acceptBuilder(this, mb -> onAccept.run(), hotkeyTooltip("⇧ + Enter"))
                .enabledWhen(acceptEnabledWhen)
                .build();
        buttonCancel = SimpleTextButton.cancel(this, mb -> onCancel.run(), hotkeyTooltip("ESC"));
    }

    public LowerButtonPanel withAcceptCancelText(Component accept, Component cancel) {
        buttonAccept.setTitle(accept);
        buttonCancel.setTitle(cancel);
        return this;
    }

    public LowerButtonPanel withAcceptCancelIcons(Icon accept, Icon cancel) {
        buttonAccept.setIcon(accept);
        buttonCancel.setIcon(cancel);
        return this;
    }

    public LowerButtonPanel stretchButtons(boolean stretchButtons) {
        this.stretchButtons = stretchButtons;
        return this;
    }

    @Override
    public void addWidgets() {
        if (!stretchButtons) {
            add(SpacerWidget.horizontal(this, 1).expand());
        }
        add(buttonAccept);
        add(buttonCancel);
    }

    @Override
    public void alignWidgets() {
        if (stretchButtons) {
            // stretch both buttons to fill the entire width of the panel
            buttonCancel.setLayoutHints(LayoutHints.DEFAULT.withHFlex(Flex.RESIZE));
            buttonAccept.setLayoutHints(LayoutHints.DEFAULT.withHFlex(Flex.RESIZE));
        }
        align(WidgetLayout.horizontal().crossAlign(Align.CENTER).spacing(5).padding(4).build());
    }

    @Override
    public void drawBackground(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
        theme.drawPanelBackground(graphics, x, y, w, h);
        Color4I.GRAY.withAlpha(64).draw(graphics, x, y, w, 1);
    }
}
