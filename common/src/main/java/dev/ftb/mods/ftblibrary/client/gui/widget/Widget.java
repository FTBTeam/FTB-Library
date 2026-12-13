package dev.ftb.mods.ftblibrary.client.gui.widget;

import dev.ftb.mods.ftblibrary.util.Lazy;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import com.mojang.blaze3d.platform.Window;
import dev.ftb.mods.ftblibrary.client.gui.layout.Flex;
import dev.ftb.mods.ftblibrary.client.gui.layout.LayoutHints;
import dev.ftb.mods.ftblibrary.client.gui.CursorType;
import dev.ftb.mods.ftblibrary.client.gui.GuiHelper;
import dev.ftb.mods.ftblibrary.client.gui.IScreenWrapper;
import dev.ftb.mods.ftblibrary.client.gui.WidgetType;
import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.util.PositionedIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;

import java.nio.ByteBuffer;
import java.util.Optional;

public class Widget implements IScreenWrapper, Comparable<Widget> {
    protected final Panel parent;

    public int posX, posY, width, height;
    protected boolean isMouseOver;
    private DrawLayer drawLayer = DrawLayer.FOREGROUND;
    private final Lazy<Optional<ModalPanel>> modalAncestor = Lazy.of(this::findModalAncestor);
    private LayoutHints layoutHints = LayoutHints.DEFAULT;

    public Widget(Panel p) {
        parent = p;
    }

    // TODO: I think this is right.
    public static boolean isMouseButtonDown(MouseButton button) {
        int buttons = SDLMouse.SDL_GetMouseState(null, null);
        int mask = 1 << (button.id - 1);
        return (buttons & mask) != 0;
    }

    public static boolean isKeyDown(int scancode) {
        ByteBuffer state = SDLKeyboard.SDL_GetKeyboardState();
        return state != null && state.get(scancode) != 0;
    }
    public static String getClipboardString() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    public static void setClipboardString(String string) {
        Minecraft.getInstance().keyboardHandler.setClipboard(string);
    }

    public static boolean isShiftKeyDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    public static boolean isCtrlKeyDown() {
        return Minecraft.getInstance().hasControlDown();
    }

    public Panel getParent() {
        return parent;
    }

    public Optional<ModalPanel> getModalAncestor() {
        return modalAncestor.get();
    }

    private Optional<ModalPanel> findModalAncestor() {
        for (Panel p = getParent(); p != null; p = p.getParent()) {
            if (p instanceof ModalPanel mp) {
                return Optional.of(mp);
            }
        }
        return Optional.empty();
    }

    @Override
    public BaseScreen getGui() {
        return parent.getGui();
    }

    public int getPosX() {
        return posX;
    }

    public int getPosY() {
        return posY;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int v) {
        int old = width;
        width = Math.max(v, 0);
        if (width != old && parent != null) {
            parent.invalidateLayout();
        }
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int v) {
        int old = height;
        height = Math.max(v, 0);
        if (height != old && parent != null) {
            parent.invalidateLayout();
        }
    }

    /**
     * @return instructions for layouts that understand them; {@link LayoutHints#DEFAULT} unless set
     */
    public LayoutHints getLayoutHints() {
        return layoutHints;
    }

    /**
     * Set instructions for the parent's layout. Call this before the parent lays its widgets out.
     */
    public void setLayoutHints(LayoutHints hints) {
        layoutHints = hints == null ? LayoutHints.DEFAULT : hints;
        if (parent != null) {
            parent.invalidateLayout();
        }
    }

    /**
     * Whether this widget's size on one axis is decided by its own content, so a parent layout must not stretch it
     * along that axis (a {@link Flex#RESIZE} hint or a fill option is ignored for
     * it). False for ordinary widgets; {@link Panel#setFitContent(boolean, boolean)} turns it on for panels.
     *
     * @param horizontal true for the width, false for the height
     */
    public boolean isFittingContent(boolean horizontal) {
        return false;
    }

    public final void setPos(int x, int y) {
        setX(x);
        setY(y);
    }

    public final void setSize(int w, int h) {
        setWidth(w);
        setHeight(h);
    }

    public final Widget setPosAndSize(int x, int y, int w, int h) {
        setX(x);
        setY(y);
        setWidth(w);
        setHeight(h);
        return this;
    }

    public int getX() {
        return parent.getX() + posX;
    }

    public void setX(int v) {
        posX = v;
    }

    public int getY() {
        return parent.getY() + posY;
    }

    public void setY(int v) {
        posY = v;
    }

    public boolean collidesWith(int x, int y, int w, int h) {
        var ay = getY();
        if (ay >= y + h || ay + height <= y) {
            return false;
        }

        var ax = getX();
        return ax < x + w && ax + width > x;
    }

    public boolean isEnabled() {
        return true;
    }

    public boolean shouldDraw() {
        return true;
    }

    public Component getTitle() {
        return Component.empty();
    }

    public WidgetType getWidgetType() {
        return WidgetType.mouseOver(isMouseOver());
    }

    public void addMouseOverText(TooltipList list) {
        var title = getTitle();

        if (title.getContents() != PlainTextContents.EMPTY) {
            list.add(title);
        }
    }

    public final boolean isMouseOver() {
        return isMouseOver;
    }

    public boolean checkMouseOver(int mouseX, int mouseY) {
        if (parent == null) {
            return true;
        } else if (!parent.isMouseOver()) {
            return false;
        } else if (getGui().anyModalPanelOpen() && !getModalAncestor().equals(getGui().getTopModalPanel())) {
            return false;
        }

        var ax = getX();
        var ay = getY();
        return mouseX >= ax && mouseY >= ay && mouseX < ax + width && mouseY < ay + height;
    }

    public void updateMouseOver(int mouseX, int mouseY) {
        isMouseOver = checkMouseOver(mouseX, mouseY);
    }

    public boolean shouldAddMouseOverText() {
        return isEnabled() && isMouseOver();
    }

    public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
    }

    public boolean mousePressed(MouseButton button) {
        return false;
    }

    public boolean mouseDoubleClicked(MouseButton button) {
        return false;
    }

    public void mouseReleased(MouseButton button) {
    }

    /**
     * @deprecated use {@link #mouseScrolled(double, double, double, double)} instead
     */
    @Deprecated
    public boolean mouseScrolled(double scroll) {
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return false;
    }

    public boolean mouseDragged(int button, double dragX, double dragY) {
        return false;
    }

    public boolean keyPressed(Key key) {
        return false;
    }

    public boolean keyReleased(Key key) {
        return false;
    }

    public boolean charTyped(CharacterEvent event) {
        return false;
    }

    /**
     * @deprecated use {@link #getWindow()}
     */
    @Deprecated
    public Window getScreen() {
        return parent.getWindow();
    }

    public Window getWindow() {
        return parent.getWindow();
    }

    public int getMouseX() {
        return parent.getMouseX();
    }

    public int getMouseY() {
        return parent.getMouseY();
    }

    public DrawLayer getDrawLayer() {
        return drawLayer;
    }

    public void setDrawLayer(DrawLayer drawLayer) {
        this.drawLayer = drawLayer;
    }

    public float getPartialTicks() {
        return parent.getPartialTicks();
    }

    public boolean handleClick(String scheme, String path) {
        return parent.handleClick(scheme, path);
    }

    public final boolean handleClick(String click) {
        var index = click.indexOf(':');

        if (index == -1) {
            return handleClick("", click);
        }

        return handleClick(click.substring(0, index), click.substring(index + 1));
    }

    final boolean shouldRenderInLayer(DrawLayer layer, int x, int y, int w, int h) {
        return getDrawLayer() == layer
                && shouldDraw()
                && (!parent.getOnlyRenderWidgetsInside() || collidesWith(x, y, w, h));
    }

    public void onClosed() {
    }

    public Optional<PositionedIngredient> getIngredientUnderMouse() {
        return Optional.empty();
    }

    public boolean isGhostIngredientTarget(Object ingredient) {
        return false;
    }

    public void acceptGhostIngredient(Object ingredient) {
    }

    public void tick() {
    }

    public String toString() {
        var s = getClass().getSimpleName();

        if (s.isEmpty()) {
            s = getClass().getSuperclass().getSimpleName();
        }

        return s;
    }

    public void playClickSound() {
        GuiHelper.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 1F);
    }

    @Nullable
    public CursorType getCursor() {
        return null;
    }

    /**
     * Get a widget comparison for draw ordering. To preserve API constraints, the widget types should be checked,
     * and if not the same, comparison should always return 0. Positive or negative returns should only apply to
     * widgets of the same or compatible type.
     *
     * @param widget the other widget to check
     * @return see {@link Comparable}
     */
    @Override
    public int compareTo(@NonNull Widget widget) {
        // default: don't care. override this in subclasses which do care about relative draw order
        return 0;
    }

    public enum DrawLayer {
        BACKGROUND,
        FOREGROUND
    }
}
