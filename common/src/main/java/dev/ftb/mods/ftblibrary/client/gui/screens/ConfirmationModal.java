package dev.ftb.mods.ftblibrary.client.gui.screens;

import dev.ftb.mods.ftblibrary.client.gui.layout.WidgetLayout;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.*;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.apache.commons.lang3.Validate;

import java.util.List;

/**
 * Modal form of the vanilla ConfirmScreen. Use this in preference.
 */
public class ConfirmationModal extends ModalPanel {
    private static final int WIDTH = 210;

    private final List<Component> messages;
    private final BooleanConsumer onClicked;
    private LowerButtonPanel lower;
    private Icon<?> yesIcon = Icons.ACCEPT;
    private Icon<?> noIcon = Icons.CANCEL;

    public ConfirmationModal(Panel panel, List<Component> messages, BooleanConsumer onClicked) {
        super(panel);

        Validate.isTrue(!messages.isEmpty(), "must provide at least one message line");
        this.messages = messages;
        this.onClicked = onClicked;

        setExtraZlevel(900);
    }

    public ConfirmationModal withButtonIcons(Icon<?> yesIcon, Icon<?> noIcon) {
        this.yesIcon = yesIcon;
        this.noIcon = noIcon;
        if (!widgets.isEmpty()) {
            refreshWidgets();  // update buttons if panel already created
        }
        return this;
    }

    @Override
    public boolean clickingOutsideDismisses() {
        return false;
    }

    @Override
    public void addWidgets() {
        add(new VerticalSpaceWidget(this, 10));

        for (var message : messages) {
            TextField field = new TextField(this)
                    .setMaxWidth(WIDTH - 10).setMinWidth(WIDTH - 10)
                    .addFlags(Theme.CENTERED);
            field.setWidth(WIDTH);
            field.setText(message);
            add(field);
            add(new VerticalSpaceWidget(this, 5));
        }

        add(new VerticalSpaceWidget(this, 5));

        lower = new LowerButtonPanel(this, () -> clicked(true), () -> clicked(false))
                .withAcceptCancelText(Component.translatable("gui.yes"), Component.translatable("gui.no"))
                .withAcceptCancelIcons(yesIcon, noIcon)
                .stretchButtons(true);
        add(lower);
    }

    @Override
    public void alignWidgets() {
        lower.setSize(WIDTH, 30);
        lower.alignWidgets();
        int h = align(WidgetLayout.VERTICAL);

        int xPos = (parent.getWidth() - WIDTH) / 2;
        int yPos = (parent.getHeight() - h) / 2;
        setPosAndSize(xPos - parent.getX(), yPos - parent.getY(), WIDTH, h);
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        theme.drawContextMenuBackground(graphics, x, y, w, h);
    }

    private void clicked(boolean isYes) {
        onClicked.accept(isYes);
        getGui().popModalPanel();
    }
}
