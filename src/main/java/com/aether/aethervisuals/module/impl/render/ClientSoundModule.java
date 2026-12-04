package com.aether.aethervisuals.module.impl.render;

import com.aether.aethervisuals.AetherVisuals;
import com.aether.aethervisuals.module.Category;
import com.aether.aethervisuals.module.Module;
import com.aether.aethervisuals.module.settings.BooleanSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

public class ClientSoundModule extends Module {

    public static final Identifier WELCOME_ID = Identifier.of(AetherVisuals.MOD_ID, "welcome");
    public static final SoundEvent WELCOME_SOUND = SoundEvent.of(WELCOME_ID);

    public final BooleanSetting toggleSounds = new BooleanSetting("Звуки клика", true);
    public final BooleanSetting welcomeVoice = new BooleanSetting("Голос при входе", true);
    private static boolean welcomed = false;

    public ClientSoundModule() {
        super("ClientSound", "Звуки переключения функций и голосовое приветствие при запуске", Category.RENDER);
        setEnabled(true);
    }

    public void playToggleSound(boolean enabled) {
        if (!isEnabled() || !toggleSounds.getValue()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getSoundManager() != null) {
            float pitch = enabled ? 1.45f : 0.92f;
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, pitch, 0.45f));
        }
    }

    public void playWelcomeVoice() {
        if (welcomed || !isEnabled() || !welcomeVoice.getValue()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getSoundManager() != null) {
            welcomed = true;
            mc.getSoundManager().play(PositionedSoundInstance.master(WELCOME_SOUND, 1.0f, 1.0f));
        }
    }
}
