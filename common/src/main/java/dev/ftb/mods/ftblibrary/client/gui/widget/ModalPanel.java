package dev.ftb.mods.ftblibrary.client.gui.widget;

public abstract class ModalPanel extends Panel {
    int extraZlevel = 1;

    public ModalPanel(Panel panel) {
        super(panel);
    }

    @Override
    public boolean checkMouseOver(int mouseX, int mouseY) {
        var ax = getX();
        var ay = getY();
        return mouseX >= ax && mouseY >= ay && mouseX < ax + width && mouseY < ay + height;
    }

    public int getExtraZlevel() {
        return extraZlevel;
    }

    public void setExtraZlevel(int extraZlevel) {
        this.extraZlevel = extraZlevel;
    }

    /**
     * Does clicking outside this modal panel dismiss it? If you override this to return false, you <strong>must</strong>
     * provide some other way to dismiss the panel, typically pressing Escape or a close/cancel button.
     */
    public boolean clickingOutsideDismisses() {
        return true;
    }
}
