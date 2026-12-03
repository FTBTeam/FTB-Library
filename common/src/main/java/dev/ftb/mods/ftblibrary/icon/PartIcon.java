package dev.ftb.mods.ftblibrary.icon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.ftb.mods.ftblibrary.FTBLibrary;
import dev.ftb.mods.ftblibrary.client.icon.IconRenderer;
import dev.ftb.mods.ftblibrary.client.icon.PartIconRenderer;
import org.jspecify.annotations.Nullable;


public class PartIcon extends IconWithParent<PartIcon> {
    public int textureWidth, textureHeight;
    public int textureU, textureV, corner, subWidth, subHeight;

    public @Nullable Icon<?> all, middleU, middleD, middleL, middleR, cornerNN, cornerPN, cornerNP, cornerPP, center;

    public PartIcon(Icon<?> icon, int textureU, int textureV, int subWidth, int subHeight, int corner, int textureWidth, int textureHeight) {
        super(icon);
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.textureU = textureU;
        this.textureV = textureV;
        this.subWidth = subWidth;
        this.subHeight = subHeight;
        this.corner = corner;
        updateParts();
    }

    public PartIcon(Icon<?> icon, int x, int y, int w, int h, int c) {
        this(icon, x, y, w, h, c, 256, 256);
    }

    public PartIcon(String iconId, int textureU, int textureV, int subWidth, int subHeight, int corner, int textureWidth, int textureHeight) {
        this(Icon.getIcon(iconId), textureU, textureV, subWidth, subHeight, corner, textureWidth, textureHeight);
    }

    public PartIcon(Icon<?> icon) {
        this(icon, 0, 0, 256, 256, 6);
    }

    public static Icon<?> fromJson(JsonObject json) {
        try {
            return new PartIcon(
                    getIcon(json.get("parent")),
                    json.get("x").getAsInt(),
                    json.get("y").getAsInt(),
                    json.get("width").getAsInt(),
                    json.get("height").getAsInt(),
                    json.get("corner").getAsInt(),
                    json.get("texture_width").getAsInt(),
                    json.get("texture_height").getAsInt()
            );
        } catch (Exception e) {
            FTBLibrary.LOGGER.warn("invalid part icon JSON: {}", json.toString());
            return Icon.empty();
        }
    }

    public static PartIcon wholeTexture(String textureId, int textureWidth, int textureHeight, int corner) {
        return new PartIcon(textureId, 0, 0, textureWidth, textureHeight, corner, textureWidth, textureHeight);
    }

    public PartIcon setTextureSize(int w, int h) {
        textureWidth = w;
        textureHeight = h;
        return this;
    }

    private Icon<?> get(int x, int y, int w, int h) {
        return getParent().withUV(textureU + x, textureV + y, w, h, textureWidth, textureHeight);
    }

    public void updateParts() {
        var mw = subWidth - corner * 2;
        var mh = subHeight - corner * 2;
        all = get(0, 0, subWidth, subHeight);
        middleU = get(corner, 0, mw, corner);
        middleD = get(corner, subHeight - corner, mw, corner);
        middleL = get(0, corner, corner, mh);
        middleR = get(subWidth - corner, corner, corner, mh);
        cornerNN = get(0, 0, corner, corner);
        cornerPN = get(subWidth - corner, 0, corner, corner);
        cornerNP = get(0, subHeight - corner, corner, corner);
        cornerPP = get(subWidth - corner, subHeight - corner, corner, corner);
        center = get(corner, corner, mw, mh);
    }

    @Override
    public PartIcon copy() {
        return new PartIcon(getParent().copy(), textureU, textureV, subWidth, subHeight, corner, textureWidth, textureHeight);
    }

    @Override
    protected void setProperties(IconProperties properties) {
        super.setProperties(properties);
        textureU = properties.getInt("x", textureU);
        textureV = properties.getInt("y", textureV);
        subWidth = properties.getInt("width", subHeight);
        subHeight = properties.getInt("height", subHeight);
        corner = properties.getInt("corner", corner);
        textureWidth = properties.getInt("texture_w", textureWidth);
        textureHeight = properties.getInt("texture_h", textureHeight);

        var s = properties.getString("pos", "");

        if (!s.isEmpty()) {
            var s1 = s.split(",", 4);

            if (s1.length == 4) {
                textureU = Integer.parseInt(s1[0]);
                textureV = Integer.parseInt(s1[1]);
                subWidth = Integer.parseInt(s1[2]);
                subHeight = Integer.parseInt(s1[3]);
            }
        }

        updateParts();
    }

    @Override
    public IconRenderer<PartIcon> getRenderer() {
        return PartIconRenderer.INSTANCE;
    }

    @Override
    public JsonElement getJson() {
        var json = new JsonObject();
        json.addProperty("id", "part");
        json.add("parent", getParent().getJson());
        json.addProperty("x", textureU);
        json.addProperty("y", textureV);
        json.addProperty("width", subWidth);
        json.addProperty("height", subHeight);
        json.addProperty("corner", corner);
        json.addProperty("texture_width", textureWidth);
        json.addProperty("texture_height", textureHeight);
        return json;
    }
}
