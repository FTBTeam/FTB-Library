package dev.ftb.mods.ftblibrary.client.gui.screens;

import com.mojang.datafixers.util.Pair;
import dev.ftb.mods.ftblibrary.client.gui.layout.Insets;
import dev.ftb.mods.ftblibrary.client.gui.layout.WidgetLayout;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.TextBox;
import dev.ftb.mods.ftblibrary.client.gui.widget.TextField;
import dev.ftb.mods.ftblibrary.client.gui.widget.Widget;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

/**
 * Base class for a screen which displays a scrollable list of buttons, with an optional search text box.
 */
public abstract class AbstractButtonListScreen extends AbstractThreePanelScreen<AbstractButtonListScreen.ButtonPanel> {
    private static final int SCROLLBAR_WIDTH = 16;
    private static final int GUTTER_SIZE = 5;
    private final TextBox searchBox;
    private final TextField titleField;
    private Component title = Component.empty();
    private boolean hasSearchBox;
    private int borderH, borderV, borderW;

    public AbstractButtonListScreen() {
        super();

        scrollBar.setCanAlwaysScroll(true);
        scrollBar.setScrollStep(20);

        titleField = new TextField(topPanel);

        searchBox = new TextBox(topPanel) {
            @Override
            public void onTextChanged() {
                mainPanel.refreshWidgets();
            }
        };
        searchBox.ghostText = I18n.get("gui.search_box");
        hasSearchBox = false;
    }

    public void setHasSearchBox(boolean newVal) {
        if (hasSearchBox != newVal) {
            hasSearchBox = newVal;
            refreshWidgets();
        }
    }

    public String getFilterText(Widget widget) {
        return widget.getTitle().getString().toLowerCase();
    }

    @Override
    protected int getTopPanelHeight() {
        return hasSearchBox ?
                GUTTER_SIZE * 3 + titleField.getHeight() + searchBox.getHeight() :
                GUTTER_SIZE * 2 + titleField.getHeight();
    }

    @Override
    protected Panel createTopPanel() {
        return new ButtonListTopPanel();
    }

    @Override
    protected ButtonPanel createMainPanel() {
        return new ButtonPanel();
    }

    @Override
    protected Pair<Integer, Integer> mainPanelInset() {
        return Pair.of(2, 2);
    }

    /**
     * Override this method to add your buttons to the panel. Just add the buttons; the panel will take care of
     * the vertical button layout for you.
     *
     * @param panel the panel to add buttons to
     */
    public abstract void addButtons(Panel panel);

    @Override
    public Component getTitle() {
        return title;
    }

    public void setTitle(Component txt) {
        title = txt;
        titleField.setText(txt);
    }

    public void setBorder(int h, int v, int w) {
        borderH = h;
        borderV = v;
        borderW = w;
    }

    public void focus() {
        searchBox.setFocused(true);
    }

    /// Implement on widgets being added to the list to allow extra searching in addition to the widget's visible title.
    @FunctionalInterface
    public interface ExtendedSearch {
        /// {@return true if this widget should be included in the list}
        /// @param filterText the text currently in the search box, always lowercased and non-empty
        boolean extendedSearch(String filterText);
    }

    protected class ButtonPanel extends Panel {
        public ButtonPanel() {
            super(AbstractButtonListScreen.this);
        }

        @Override
        public void add(Widget widget) {
            if (!hasSearchBox
                    || searchBox.getText().isEmpty()
                    || getFilterText(widget).contains(searchBox.getText().toLowerCase())
                    || widget instanceof ExtendedSearch e && e.extendedSearch(searchBox.getText().toLowerCase()))
            {
                super.add(widget);
            }
        }

        @Override
        public void addWidgets() {
            addButtons(this);
        }

        @Override
        public void alignWidgets() {
            align(WidgetLayout.vertical()
                    .padding(new Insets(borderV, borderH, borderV, borderH))
                    .spacing(borderW)
                    .fillCross()
                    .build());
        }
    }

    protected class ButtonListTopPanel extends TopPanel {
        @Override
        public void addWidgets() {
            super.addWidgets();

            add(titleField);

            if (hasSearchBox) {
                add(searchBox);
                searchBox.setFocused(true);
            }
        }

        @Override
        public void alignWidgets() {
            super.alignWidgets();

            titleField.setPosAndSize(GUTTER_SIZE, GUTTER_SIZE, parent.width - GUTTER_SIZE * 2, titleField.getHeight());

            if (hasSearchBox) {
                int textFieldWidth = shouldShowCloseButton() ? parent.width - GUTTER_SIZE * 2 - 16 : parent.width - GUTTER_SIZE * 2;
                int textFieldHeight = getTheme().getFontHeight() + 6;
                int textFieldY = titleField.getHeight() == 0 ? (height - textFieldHeight) / 2 : titleField.getPosY() + titleField.getHeight() + GUTTER_SIZE;
                searchBox.setPosAndSize(GUTTER_SIZE, textFieldY, textFieldWidth, textFieldHeight);
            }
        }
    }
}
