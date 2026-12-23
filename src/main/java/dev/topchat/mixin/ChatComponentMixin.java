package dev.topchat.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.ChatComponent;
import java.lang.reflect.RecordComponent;
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public class ChatComponentMixin {
    private static final int TOP_MARGIN = 5;

    @Shadow @Final private List<?> trimmedMessages;

    // Ваниль считает низ чата как screenHeight - 40. Подменяем screenHeight,
    // поэтому двигаются и отрисовка, и кликабельные ссылки.
    @ModifyVariable(
        method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0
    )
    private int topchat$moveUp(int screenHeight, @Local(argsOnly = true) ChatComponent.DisplayMode mode,
                             @Local(argsOnly = true, ordinal = 1) int ticks) {
        Options options = Minecraft.getInstance().options;
        boolean open = mode.name().equals("FOREGROUND");
        double percent = open
            ? options.chatHeightFocused().get()
            : options.chatHeightUnfocused().get();
        int lineHeight = (int) (9.0 * (options.chatLineSpacing().get() + 1.0));
        int maxLines = ChatComponent.getHeight(percent) / lineHeight;

        // Сколько строк сейчас реально видно (новые идут первыми).
        // Без открытого чата сообщения гаснут через 200 тиков.
        int lines = 0;
        for (Object line : trimmedMessages) {
            if (lines >= maxLines) break;
            if (!open && ticks - topchat$addedTime(line) >= 200) break;
            lines++;
        }

        int chatHeight = (int) Math.ceil(lines * lineHeight * options.chatScale().get());
        return TOP_MARGIN + chatHeight + 40;
    }

    // Время появления строки: первое int-поле record'а или его родителя.
    private static int topchat$addedTime(Object record) {
        try {
            RecordComponent first = record.getClass().getRecordComponents()[0];
            Object value = first.getAccessor().invoke(record);
            return value instanceof Integer time ? time : topchat$addedTime(value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
