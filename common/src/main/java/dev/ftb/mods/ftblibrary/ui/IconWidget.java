package dev.ftb.mods.ftblibrary.ui;

import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.Supplier;

public class IconWidget extends Widget {
    private final Supplier<Icon> iconSupplier;
    private final Runnable onClicked;

    public IconWidget(Panel panel, Icon icon) {
        this(panel, () -> icon, () -> {});
    }

    public IconWidget(Panel panel, Icon icon, Runnable onClicked) {
        this(panel, () -> icon, onClicked);
    }

    public IconWidget(Panel panel, Supplier<Icon> iconSupplier, Runnable onClicked) {
        super(panel);

        this.iconSupplier = iconSupplier;
        this.onClicked = onClicked;
    }

    @Override
    public void draw(GuiGraphics graphics, Theme theme, int x, int y, int w, int h) {
        iconSupplier.get().draw(graphics, x, y, w, h);
    }

    @Override
    public boolean mousePressed(MouseButton button) {
        if (isMouseOver()) {
            onClicked.run();
            return true;
        }
        return super.mousePressed(button);
    }
}
