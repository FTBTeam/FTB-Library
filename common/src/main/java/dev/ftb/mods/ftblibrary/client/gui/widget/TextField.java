package dev.ftb.mods.ftblibrary.client.gui.widget;

import dev.ftb.mods.ftblibrary.client.gui.WidgetType;
import dev.ftb.mods.ftblibrary.client.gui.layout.LayoutHints;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.math.Bits;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Consumer;

public class TextField extends Widget {
    public int textFlags = 0;
    public int minWidth = 0;
    public int maxWidth = 5000;
    public int textSpacing = 10;
    public float scale = 1.0F;
    public Color4I textColor = Icon.empty();
    public boolean trim = false;
    private FormattedCharSequence[] formattedText = new FormattedCharSequence[0];
    private Component rawText = Component.empty();
    private boolean tooltip = false;
    private boolean wrapToWidth = false;
    private boolean sizing = false;

    public TextField(Panel panel) {
        super(panel);
    }

    public TextField addFlags(int flags) {
        textFlags |= flags;
        return this;
    }

    public TextField setMinWidth(int width) {
        minWidth = width;
        return this;
    }

    public TextField setMaxWidth(int width) {
        maxWidth = width;
        return this;
    }

    public TextField setColor(Color4I color) {
        textColor = color;
        return this;
    }

    public TextField setScale(float s) {
        scale = s;
        return this;
    }

    public TextField setSpacing(int s) {
        textSpacing = s;
        return this;
    }

    public TextField setTrim() {
        trim = true;
        return this;
    }

    public TextField showTooltipForLongText() {
        tooltip = true;
        return this;
    }

    /**
     * Let a layout decide how wide the text is: whenever the width is set from outside, for example by a layout that
<<<<<<< HEAD:common/src/main/java/dev/ftb/mods/ftblibrary/client/gui/widget/TextField.java
     * stretches the field ({@link LayoutHints#resize()}), the text wraps
     * again to that width and the height follows, so a panel that fits its content gets taller or shorter with it.
     * Text set afterwards wraps to the current width too, once it has one. Without this the text wraps to
=======
     * stretches the field ({@link LayoutHints#resize()}), the text wraps again to
     * that width and the height follows, so a panel that fits its content gets taller or shorter with it. Text set
     * afterwards wraps to the current width too, once it has one. Without this the text wraps to
>>>>>>> dafc3299 (chore: a couple of javadoc & package cleanups):common/src/main/java/dev/ftb/mods/ftblibrary/ui/TextField.java
     * {@link #setMaxWidth(int)} and sizes the field itself, as before.
     */
    public TextField setWrapToWidth() {
        wrapToWidth = true;
        return this;
    }

    public TextField setText(Component txt) {
        rawText = txt;
        if (wrapToWidth && width > 0) {
            return rewrap();
        }

        var theme = getGui().getTheme();
        formattedText = theme.getFont().split(Component.literal("").append(txt), maxWidth).toArray(new FormattedCharSequence[0]);

        return resize(theme);
    }

    public TextField setText(String txt) {
        return setText(Component.literal(txt));
    }

    public TextField reflow() {
        if (wrapToWidth && width > 0) {
            return rewrap();
        }

        var theme = getGui().getTheme();

        formattedText = theme.getFont().split(rawText, (int) (maxWidth / scale)).toArray(new FormattedCharSequence[0]);

        return resize(theme);
    }

    public TextField resize(Theme theme) {
        sizing = true;
        try {
            setWidth(0);

            for (var s : getDisplayedText()) {
                setWidth(Math.max(width, (int) ((float) theme.getStringWidth(s) * scale)));
            }

            setWidth(Mth.clamp(width, minWidth, maxWidth));
        } finally {
            sizing = false;
        }
        setHeight(heightOfLines(theme.getFontHeight()));
        return this;
    }

    private int heightOfLines(int fontHeight) {
        return (int) ((float) (Math.max(1, formattedText.length) * textSpacing - (textSpacing - fontHeight + 1)) * scale);
    }

    /** Wrap the text to the current width, keeping the width and changing the height. */
    private TextField rewrap() {
        formattedText = wrap(rawText, (int) (width / scale));
        setHeight(heightOfLines(fontHeight()));
        return this;
    }

    protected FormattedCharSequence[] wrap(Component text, int width) {
        return getGui().getTheme().getFont().split(Component.literal("").append(text), width).toArray(new FormattedCharSequence[0]);
    }

    @Override
    public void setWidth(int v) {
        boolean changed = v != width;
        super.setWidth(v);
        if (wrapToWidth && !sizing && changed && width > 0) {
            rewrap();
        }
    }

    int fontHeight() {
        return getGui().getTheme().getFontHeight();
    }

    @Override
    public void addMouseOverText(TooltipList list) {
        if (tooltip && formattedText.length > 1) {
            list.add(rawText);
        }
    }

    public void drawBackground(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
    }

    private FormattedCharSequence[] getDisplayedText() {
        return trim && formattedText.length > 0 ? new FormattedCharSequence[]{formattedText[0]} : formattedText;
    }

    @Override
    public void draw(GuiGraphicsExtractor graphics, Theme theme, int x, int y, int w, int h) {
        drawBackground(graphics, theme, x, y, w, h);

        if (formattedText.length != 0) {
            var centered = Bits.getFlag(textFlags, Theme.CENTERED);
            var centeredV = Bits.getFlag(textFlags, Theme.CENTERED_V);
            var col = textColor;
            if (col.isEmpty()) {
                col = theme.getContentColor(WidgetType.mouseOver(Bits.getFlag(textFlags, Theme.MOUSE_OVER)));
            }

            var tx = x + (centered ? w / 2 : 0);
            var ty = y + (centeredV ? (h - theme.getFontHeight()) / 2 : 0);
            int i;
            if (scale == 1.0F) {
                for (i = 0; i < getDisplayedText().length; ++i) {
                    theme.drawString(graphics, formattedText[i], tx, ty + i * textSpacing, col, textFlags);
                }
            } else {
                graphics.pose().pushMatrix();
                graphics.pose().translate(tx, ty);
                graphics.pose().scale(scale, scale);

                for (i = 0; i < getDisplayedText().length; ++i) {
                    theme.drawString(graphics, formattedText[i], 0, i * textSpacing, col, textFlags);
                }

                graphics.pose().popMatrix();
            }
        }
    }

    public Optional<Style> getClickableStyleAt(Theme theme, int mouseX, int mouseY) {
        int line = (mouseY - getY()) / textSpacing;

        if (line >= 0 && line < getDisplayedText().length) {
            boolean centered = Bits.getFlag(textFlags, Theme.CENTERED);
            int textWidth = theme.getFont().width(formattedText[line]);
            int xStart = centered ? getX() + (width - textWidth) / 2 : getX();

            if (mouseX >= xStart && mouseX <= xStart + textWidth) {
                var finder = new StyleFinder(theme.getFont(), mouseX, mouseY);
                finder.accept(xStart, getY() + line * textSpacing, formattedText[line]);
                return Optional.ofNullable(finder.result());
            }
        }
        return Optional.empty();
    }

    // like ActiveTextCollector.ClickableStyleFinder but finds both click and hover events
    private static class StyleFinder implements ActiveTextCollector {
        private static final Parameters INITIAL = new Parameters(new Matrix3x2f());
        private final Font font;
        private final int testX;
        private final int testY;
        private Parameters defaultParameters;
        private @Nullable Style result;
        private final Consumer<Style> styleScanner;

        StyleFinder(final Font font, final int testX, final int testY) {
            this.defaultParameters = INITIAL;
            this.styleScanner = style -> {
                if (style.getHoverEvent() != null || style.getClickEvent() != null) {
                    this.result = style;
                }

            };
            this.font = font;
            this.testX = testX;
            this.testY = testY;
        }

        @Override
        public Parameters defaultParameters() {
            return defaultParameters;
        }

        @Override
        public void defaultParameters(final Parameters newParameters) {
            this.defaultParameters = newParameters;
        }

        @Override
        public void accept(final TextAlignment alignment, final int anchorX, final int y, final Parameters parameters, final FormattedCharSequence text) {
            int leftX = alignment.calculateLeft(anchorX, font, text);
            GuiTextRenderState renderState = new GuiTextRenderState(font, text, parameters.pose(), leftX, y, ARGB.white(parameters.opacity()), 0, true, true, parameters.scissor());
            ActiveTextCollector.findElementUnderCursor(renderState, (float)testX, (float)testY, styleScanner);
        }

        @Override
        public void acceptScrolling(final Component message, final int centerX, final int left, final int right, final int top, final int bottom, final Parameters parameters) {
            int lineWidth = font.width(message);
            int lineHeight = 9;
            defaultScrollingHelper(message, centerX, left, right, top, bottom, lineWidth, lineHeight, parameters);
        }

        public @Nullable Style result() {
            return result;
        }
    }

}
