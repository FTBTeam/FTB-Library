package dev.ftb.mods.ftblibrary.client.config.gui.resource;

import dev.ftb.mods.ftblibrary.FTBLibrary;
import dev.ftb.mods.ftblibrary.client.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableResource;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableString;
import dev.ftb.mods.ftblibrary.client.config.gui.EditMultilineStringConfigOverlay;
import dev.ftb.mods.ftblibrary.client.gui.GuiHelper;
import dev.ftb.mods.ftblibrary.client.gui.SimpleToast;
import dev.ftb.mods.ftblibrary.client.gui.WidgetType;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.screens.AbstractThreePanelScreen;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.*;
import dev.ftb.mods.ftblibrary.client.icon.Color4IRenderer;
import dev.ftb.mods.ftblibrary.client.icon.IconHelper;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.icon.ItemIcon;
import dev.ftb.mods.ftblibrary.nbtedit.NBTEditorScreen;
import dev.ftb.mods.ftblibrary.util.SearchTerms;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import com.google.common.base.Stopwatch;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.Items;
import org.apache.commons.lang3.Validate;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

public abstract class ResourceSelectorScreen<T> extends AbstractThreePanelScreen<ResourceSelectorScreen<T>.StacksPanel> {
    private static final int ITEM_COLS = 9;
    private static final int ITEM_ROWS = 5;

    private static final ExecutorService SEARCH_EXECUTOR = Executors.newSingleThreadExecutor(task -> {
        var thread = new Thread(task, "FTBLibrary-ItemSearch");
        thread.setDaemon(true);
        return thread;
    });

    private final EditableResource<T> config;
    private final ConfigCallback callback;
    private final TextField selectedLabel;
    private final TextBox searchBox;
    private final CountTextBox countBox;
    private final Button upBtn, downBtn;
    private final SearchModeButton searchModeButton;
    private final NBTButton nbtButton;
    public long update = Long.MAX_VALUE;
    // searches in flight; the first search of a large resource list can take a while, so we show a loading message
    private final AtomicInteger pendingSearches = new AtomicInteger();
    private SelectableResource<T> selectedStack = SelectableResource.empty(emptyResource());
    private int refreshTimer = 0;
    private int nRows = ITEM_ROWS;
    private int nCols = ITEM_COLS;

    public ResourceSelectorScreen(EditableResource<T> config, ConfigCallback callback) {
        super();

        this.config = config;
        this.callback = callback;

        searchModeButton = new SearchModeButton(topPanel);

        nbtButton = new NBTButton(topPanel);

        selectedLabel = new TextField(topPanel);

        searchBox = new TextBox(topPanel) {
            @Override
            public void onTextChanged() {
                refreshTimer = 5;
            }
        };
        searchBox.ghostText = I18n.get("gui.search_box");
        searchBox.setFocused(true);

        countBox = new CountTextBox();
        upBtn = new AdjusterButton(true);
        downBtn = new AdjusterButton(false);

        scrollBar.setCanAlwaysScroll(true);
        scrollBar.setScrollStep(19);

        setSelected(config.getResource());
    }

    protected abstract T emptyResource();

    public ResourceSelectorScreen<T> withGridSize(int rows, int cols) {
        Validate.isTrue(rows >= 1 && cols >= 1);
        nRows = rows;
        nCols = cols;
        return this;
    }

    @Override
    public boolean onInit() {
        setWidth(19 + 18 * nCols);
        setHeight(Math.min(getWindow().getGuiScaledHeight() * 19 / 20, 108 + 18 * nRows));
        return true;
    }

    @Override
    public void tick() {
        super.tick();

        if (refreshTimer > 0 && --refreshTimer == 0) {
            mainPanel.refreshWidgets();
        }
    }

    @Override
    protected int getTopPanelHeight() {
        return 78;
    }

    @Override
    protected StacksPanel createMainPanel() {
        return new StacksPanel();
    }

    @Override
    protected Panel createTopPanel() {
        return new CustomTopPanel();
    }

    @Override
    protected Pair<Integer, Integer> mainPanelInset() {
        return Pair.of(2, 2);
    }

    @Override
    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        super.drawBackground(graphics, theme, x, y, w, h);

        if (Util.getMillis() >= update) {
            update = Long.MAX_VALUE;
            pendingSearches.incrementAndGet();
            CompletableFuture.supplyAsync(() -> this.makeResourceWidgets(searchBox.getText().toLowerCase()), SEARCH_EXECUTOR)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            FTBLibrary.LOGGER.error("Failed to build resource list", ex);
                        }
                    })
                    .thenAcceptAsync(this::updateItemWidgets, Minecraft.getInstance())
                    .whenComplete((result, ex) -> pendingSearches.decrementAndGet());
        }
    }

    @Override
    public void drawForeground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        if (!selectedStack.isEmpty()) {
            IconHelper.renderIcon(selectedStack.getIcon(), graphics, getX() + 6, getY() + 17, 30, 30);
            if (countBox.shouldDraw()) {
                theme.drawString(graphics, "x", getX() + 38, getY() + 28, Theme.SHADOW);
            }
        }

        super.drawForeground(graphics, theme, x, y, w, h);
    }

    protected void setSelected(SelectableResource<T> stack) {
        long count = selectedStack.isEmpty() ? Math.max(stack.getCount(), countBox.getCount()) : selectedStack.getCount();
        selectedStack = stack.copyWithCount(count);

        Component name = selectedStack.isEmpty() ?
                Component.translatable("ftblibrary.gui.no_selection").withStyle(ChatFormatting.ITALIC) :
                selectedStack.getName();
        selectedLabel.setText(name);
        countBox.setText(Long.toString(config.fixedResourceSize().orElse(selectedStack.getCount())), false);
    }

    @Override
    protected void doCancel() {
        callback.save(false);
    }

    @Override
    protected void doAccept() {
        boolean changed = config.setResource(selectedStack);
        callback.save(changed);
    }

    protected abstract ResourceButton makeResourceButton(Panel panel, SelectableResource<T> resource);

    protected abstract ResourceButton makeEmptyResourceButton(Panel panel);

    protected abstract SearchModeIndex<ResourceSearchMode<T>> getSearchModeIndex();

    private Optional<ResourceSearchMode<T>> getActiveSearchMode() {
        return getSearchModeIndex().getCurrentSearchMode();
    }

    public List<Widget> makeResourceWidgets(String search) {
        var timer = Stopwatch.createStarted();

        if (getActiveSearchMode().isEmpty()) {
            return Collections.emptyList();
        }

        var items = getActiveSearchMode().get().getAllResources();
        List<Widget> widgets = new ArrayList<>(search.isEmpty() ? items.size() + 1 : 64);

        SearchTerms searchTerms = SearchTerms.parse(search);

        ResourceButton emptyButton = makeEmptyResourceButton(mainPanel);
        if (config.allowEmptyResource() && emptyButton.shouldAdd(searchTerms)) {
            emptyButton.setPos(1, 1);
            widgets.add(emptyButton);
        }

        for (SelectableResource<T> selectable : items) {
            if (!selectable.isEmpty()) {
                ResourceButton button = makeResourceButton(mainPanel, selectable);
                if (config.allowResource(selectable.resource()) && button.shouldAdd(searchTerms)) {
                    widgets.add(button);
                    var idx = widgets.size() - 1;
                    button.setPos(1 + (idx % nCols) * 18, 1 + (idx / nCols) * 18);
                }
            }
        }

        FTBLibrary.LOGGER.info("Done updating item list in {}μs!", timer.stop().elapsed(TimeUnit.MICROSECONDS));
        return widgets;
    }

    private void updateItemWidgets(List<Widget> items) {
        mainPanel.getWidgets().clear();
        mainPanel.addAll(items);
        scrollBar.setValue(0);
    }

    public class StacksPanel extends Panel {
        public StacksPanel() {
            super(ResourceSelectorScreen.this);
        }

        @Override
        public void addWidgets() {
            update = Util.getMillis() + 50L;
        }

        @Override
        public void alignWidgets() {
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            super.draw(graphics, theme, x, y, w, h);

            GuiHelper.drawHollowRect(graphics, x - 1, y - 1, w + 2, h + 2, Color4I.rgb(0x101010), false);

            if (pendingSearches.get() > 0 && getWidgets().isEmpty()) {
                theme.drawString(graphics, Component.translatable("ftblibrary.gui.loading").withStyle(ChatFormatting.ITALIC),
                        x + w / 2, y + h / 2, Theme.CENTERED | Theme.CENTERED_V);
            }
        }
    }

    private class SearchModeButton extends Button {
        public SearchModeButton(Panel panel) {
            super(panel);

            setSize(20, 20);
        }

        @Override
        public void drawIcon(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            getActiveSearchMode().ifPresent(mode -> IconHelper.renderIcon(mode.getIcon(), graphics, x + 4, y + 4, w - 8, h - 8));
        }

        @Override
        public Component getTitle() {
            return Component.translatable("ftblibrary.select_item.list_mode");
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            super.addMouseOverText(list);
            getActiveSearchMode().ifPresent(mode ->
                    list.add(mode.getDisplayName().copy().withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(" [" + mainPanel.getWidgets().size() + "]").withStyle(ChatFormatting.DARK_GRAY)))
            );
        }

        @Override
        public void onClicked(MouseButton button) {
            playClickSound();
            getSearchModeIndex().nextMode();
            mainPanel.refreshWidgets();
        }
    }

    private class NBTButton extends Button {
        public NBTButton(Panel panel) {
            super(panel, Component.translatable("ftblibrary.select_item.nbt"), ItemIcon.ofItem(Items.NAME_TAG));
        }

        @Override
        public void onClicked(MouseButton button) {
            playClickSound();

            CompoundTag toEdit = Objects.requireNonNullElse(selectedStack.getComponentsTag(), new CompoundTag());
            if (button.isLeft()) {
                EditableString config = new EditableString();
                // TODO: This is gone now.
//                config.updateValue(NbtUtils.prettyPrint(toEdit, true));
                getGui().pushModalPanel(makeMultilineEditPanel(config));
            } else if (button.isRight()) {
                CompoundTag info = Util.make(new CompoundTag(), tag -> tag.putString("type", "item"));
                new NBTEditorScreen(info, toEdit, (accepted, tag) -> {
                    if (accepted) {
                        selectedStack.applyComponentsTag(tag.copy());
                        ResourceSelectorScreen.this.openGuiLater();
                    }
                }).openGui();
            }
        }

        private EditMultilineStringConfigOverlay makeMultilineEditPanel(EditableString config) {
            var panel = new EditMultilineStringConfigOverlay(ResourceSelectorScreen.this, config, accepted -> {
                if (accepted) {
                    try {
                        selectedStack.applyComponentsTag(TagParser.parseCompoundFully(config.getValue()));
                    } catch (CommandSyntaxException e) {
                        SimpleToast.error(Component.translatable("ftblibrary.gui.error"), Component.literal(e.getMessage()));
                    }
                }
            });
            int w = getWindow().getGuiScaledWidth() - 10 - getX();
            panel.setPosAndSize(getPosX(), getPosY() + getHeight(), w, 50);
            return panel;
        }

        @Override
        public boolean shouldDraw() {
            return !selectedStack.isEmpty();
        }
    }

    private class CountTextBox extends TextBox {
        private static final Pattern INTEGER = Pattern.compile("^\\d+$");

        public CountTextBox() {
            super(topPanel);
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (!isMouseOver) return false;

            var directionlessDelta = scrollX != 0 ? scrollX : scrollY;
            if (isShiftKeyDown()) {
                int adj = directionlessDelta > 0 ? getCount() : -getCount() / 2;
                adjust(adj);
            } else {
                adjust((int) Math.signum(directionlessDelta));
            }
            return true;
        }

        @Override
        public void onTextChanged() {
            if (!selectedStack.isEmpty()) {
                selectedStack.setCount(Math.max(1, getCount()));
            }
        }

        @Override
        public boolean isValid(String txt) {
            return INTEGER.matcher(txt).matches();
        }

        private int getCount() {
            try {
                return Integer.parseInt(getText());
            } catch (NumberFormatException ignored) {
                return 1;
            }
        }

        void adjust(int offset) {
            int count = Math.max(1, getCount() + offset);
            setText(Integer.toString(count));
        }

        @Override
        public boolean shouldDraw() {
            return config.fixedResourceSize().isEmpty() && !selectedStack.isEmpty();
        }
    }

    protected abstract class ResourceButton extends Button {
        protected final SelectableResource<T> selectable;

        protected ResourceButton(Panel panel, SelectableResource<T> is) {
            super(panel, Component.empty(), Icons.BARRIER);

            setSize(18, 18);
            selectable = is;
//            title = selectable.getName();
            icon = selectable.getIcon();
        }

        public T getResource() {
            return selectable.resource();
        }

        public abstract boolean shouldAdd(SearchTerms search);

        @Override
        public Component getTitle() {
//            if (title == null) {
//                title = selectable.getName();
//            }
//
//            return title;
            return selectable.getName();
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            // nothing
        }

        @Override
        public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            theme.drawSlot(graphics, x, y, w, h, WidgetType.NORMAL);
            if (isMouseOver) {
                Color4IRenderer.INSTANCE.render(Color4I.WHITE.withAlpha(30), graphics, x + 1, y + 1, w - 2, h - 2);
            }
        }

        @Override
        public void drawIcon(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            super.drawIcon(graphics, theme, x + 1, y + 1, w - 2, h - 2);
        }

        @Override
        public void onClicked(MouseButton button) {
            playClickSound();
            setSelected(selectable); //.copyWithCount(Math.max(1, countBox.getCount())));
        }

        @Override
        public boolean mouseDoubleClicked(MouseButton button) {
            if (isMouseOver()) {
                setSelected(selectable.copyWithCount(Math.max(1, countBox.getCount())));
                doAccept();
                return true;
            }
            return false;
        }
    }

    private class AdjusterButton extends SimpleTextButton {
        private final boolean up;

        public AdjusterButton(boolean up) {
            super(topPanel, Component.literal(up ? "+" : "-"), Icon.empty());
            this.up = up;
        }

        @Override
        public void onClicked(MouseButton button) {
            int amt = isShiftKeyDown() ? (up ? countBox.getCount() : countBox.getCount() / 2) : 1;
            if (amt != 0) {
                countBox.adjust(up ? amt : -amt);
            }
        }

        @Override
        public boolean shouldDraw() {
            return config.fixedResourceSize().isEmpty() && !selectedStack.isEmpty();
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            // none
        }
    }

    private class CustomTopPanel extends TopPanel {
        @Override
        public void addWidgets() {
            add(selectedLabel);
            add(searchModeButton);
            add(searchBox);
            if (config.canHaveNBT()) {
                add(nbtButton);
            }
            if (config.fixedResourceSize().isEmpty()) {
                add(countBox);
                add(upBtn);
                add(downBtn);
            }
        }

        @Override
        public void alignWidgets() {
            selectedLabel.setPosAndSize(5, 5, getGui().width - 10, getTheme().getFontHeight());
            selectedLabel.setMaxWidth(selectedLabel.width).setTrim().showTooltipForLongText();

            searchModeButton.setPos(5, 54);
            searchBox.setPosAndSize(searchModeButton.posX + 22, 56, 100, 16);

            if (config.fixedResourceSize().isEmpty()) {
                countBox.setPosAndSize(46, 25, 45, 16);
                upBtn.setPosAndSize(countBox.posX + countBox.width + 1, 21, 12, 12);
                downBtn.setPosAndSize(countBox.posX + countBox.width + 1, 33, 12, 12);
            }
            if (config.canHaveNBT()) {
                int x = config.fixedResourceSize().isEmpty() ? upBtn.getPosX() + 16 : 44;
                nbtButton.setPosAndSize(x, 23, 20, 20);
            }
        }

        @Override
        public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
            super.drawBackground(graphics, theme, x, y, w, h);

            if (!selectedStack.isEmpty()) {
                theme.drawSlot(graphics, getX() + 5, getY() + 16, 32, 32, WidgetType.NORMAL);
            }
        }
    }

}
