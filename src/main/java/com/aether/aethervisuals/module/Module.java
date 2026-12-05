package com.aether.aethervisuals.module;

import com.aether.aethervisuals.AetherVisuals;
import com.aether.aethervisuals.module.impl.render.ClientSoundModule;
import com.aether.aethervisuals.module.settings.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public abstract class Module {
    private final String name;
    private final String description;
    private final Category category;
    private boolean enabled;
    private int keybind = -1;
    private boolean autoScanned = false;

    protected final List<Setting<?>> settings = new ArrayList<>();

    public Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected void addSettings(Setting<?>... settings) {
        for (Setting<?> s : settings) {
            if (s != null && !this.settings.contains(s)) {
                this.settings.add(s);
            }
        }
    }

    private void ensureSettingsScanned() {
        if (autoScanned) return;
        autoScanned = true;
        try {
            for (Field field : this.getClass().getDeclaredFields()) {
                if (Setting.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    Object val = field.get(this);
                    if (val instanceof Setting<?> s && !this.settings.contains(s)) {
                        this.settings.add(s);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick() {}
    public void onRender2D(DrawContext context, float tickDelta) {}
    public void onRender3D(MatrixStack matrices, float tickDelta) {}

    public void toggle() {
        setEnabled(!enabled);
        if (AetherVisuals.getInstance() != null && AetherVisuals.getInstance().getModuleManager() != null) {
            ClientSoundModule sound = AetherVisuals.getInstance().getModuleManager().getModule(ClientSoundModule.class);
            if (sound != null && !(this instanceof ClientSoundModule)) {
                sound.playToggleSound(this.enabled);
            }
        }
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        this.enabled = enabled;
        if (enabled) onEnable();
        else onDisable();
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    public int getKeybind() { return keybind; }
    public void setKeybind(int keybind) { this.keybind = keybind; }

    public List<Setting<?>> getSettings() {
        ensureSettingsScanned();
        return settings;
    }
}
