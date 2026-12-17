package dev.ftb.mods.ftblibrary.client.config.gui;

import dev.ftb.mods.ftblibrary.client.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableStringifiedConfig;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.*;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public class EditStringConfigOverlay<T> extends ModalPanel {
    protected final EditField textBox;
    private final Button accept, cancel;
    private final EditableStringifiedConfig<T> config;
    private final ConfigCallback callback;
    private final TextField titleField;
    @Nullable
    private final Component title;
    private boolean addAcceptCancelButtons = true;
    private T currentValue;

    public EditStringConfigOverlay(Panel panel, EditableStringifiedConfig<T> config, ConfigCallback callback) {
        this(panel, config, callback, null);
    }

    public EditStringConfigOverlay(Panel panel, EditableStringifiedConfig<T> config, ConfigCallback callback, @Nullable Component title) {
        super(panel);
        this.config = config;
        this.callback = callback;
        this.currentValue = config.copy(config.getValue());
        this.title = title;

        width = Math.clamp(currentValue == null ? 0 : getGui().getTheme().getStringWidth(config.getStringFromValue(currentValue)) + 86,
                150, getWindow().getGuiScaledWidth() * 3 / 4);

        titleField = new TextField(this).addFlags(Theme.SHADOW).setText(Objects.requireNonNullElse(title, Component.empty()));
        titleField.setSize(0, 0);
        accept = Button.builder(this, mb -> onAccepted())
                .enabledWhen(this::isValid)
                .withIcon(Icons.ACCEPT).withDisabledIcon(Icons.ACCEPT.withColor(Color4I.DARK_GRAY))
                .build();
        cancel = Button.builder(this, mb -> onCancelled()).withIcon(Icons.CANCEL).build();
        textBox = new EditField();
    }

    public EditStringConfigOverlay<T> atPosition(int x, int y) {
        setPos(x, y);
        return this;
    }

    public EditStringConfigOverlay<T> atMousePosition() {
        int absX = Math.min(getMouseX(), getWindow().getGuiScaledWidth() - width);
        int absY = Math.min(getMouseY(), getWindow().getGuiScaledHeight() - height);
        return atPosition(absX - parent.getX(), absY - parent.getY() - (int) parent.getScrollY());
    }

    @Override
    public boolean clickingOutsideDismisses() {
        return false;
    }

    @Override
    public void addWidgets() {
        if (title != null) {
            add(titleField);
        }
        add(textBox);
        if (addAcceptCancelButtons) {
            add(accept);
            add(cancel);
        }
    }

    @Override
    public void alignWidgets() {
        if (title != null) {
            titleField.setPosAndSize(2, 2, width, getGui().getTheme().getFontHeight() + 4);
        }
        textBox.setPosAndSize(2, titleField.getHeight() + 1, width - 36, 14);
        if (addAcceptCancelButtons) {
            accept.setPosAndSize(textBox.width + 3, textBox.getPosY() - 1, 16, 16);
            cancel.setPosAndSize(accept.getPosX() + accept.width + 1, textBox.getPosY() - 1, 16, 16);
        }

        height = title == null ? 16 : 30;
    }

    @Override
    public boolean keyPressed(Key key) {
        if (key.esc()) {
            onCancelled();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        theme.drawContextMenuBackground(graphics, x - 1, y - 1, w + 2, h + 2);
    }

    protected void onAccepted() {
        if (textBox.isTextValid()) {
            config.updateValue(currentValue);
            callback.save(true);
            getGui().popModalPanel();
        }
    }

    protected void onCancelled() {
        callback.save(false);
        getGui().popModalPanel();
    }

    private boolean isValid() {
        return textBox.isTextValid();
    }

    /**
     * @param addAcceptCancelButtons if true, accept and cancel buttons will be added to the overlay
     */
    public void setAddAcceptCancelButtons(boolean addAcceptCancelButtons) {
        this.addAcceptCancelButtons = addAcceptCancelButtons;
    }

    /**
     * Provides positioning information for when an edit panel needs to be overlaid on the widget
     */
    public interface PosProvider {
        Offset getOverlayOffset();

        record Offset(int x, int y) {
            public static final Offset NONE = new Offset(0, 0);
        }
    }

    protected class EditField extends TextBox {
        public EditField() {
            super(EditStringConfigOverlay.this);

            setText(config.getStringFromValue(EditStringConfigOverlay.this.currentValue));
            textColor = Color4I.WHITE;
            setCursorPos(0);
            setSelectionPos(getText().length());
            setFocused(true);
        }

        @Override
        public boolean allowInput() {
            return config.getCanEdit();
        }

        @Override
        public boolean isValid(String txt) {
            return config.parse(null, txt);
        }

        @Override
        public void onTextChanged() {
            config.parse(t -> currentValue = t, getText());
        }

        @Override
        public void onEnterPressed() {
            if (config.getCanEdit()) {
                accept.onClicked(MouseButton.LEFT);
            }
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            var directionlessDelta = scrollX != 0 ? scrollX : scrollY;
            return config.scrollValue(currentValue, directionlessDelta > 0).map(v -> {
                textBox.setText(config.getStringFromValue(v));
                textBox.setSelectionPos(textBox.getCursorPos());
                return true;
            }).orElse(super.mouseScrolled(mouseX, mouseY, scrollX, scrollY));
        }
    }
}
