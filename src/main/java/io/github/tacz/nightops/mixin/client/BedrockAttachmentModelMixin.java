package io.github.tacz.nightops.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.BedrockAnimatedModel;
import com.tacz.guns.client.model.BedrockAttachmentModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.client.model.bedrock.ModelRendererWrapper;
import com.tacz.guns.client.resource.pojo.model.BedrockModelPOJO;
import com.tacz.guns.client.resource.pojo.model.BedrockVersion;
import io.github.tacz.nightops.client.render.FlashlightModelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = BedrockAttachmentModel.class, remap = false)
public abstract class BedrockAttachmentModelMixin extends BedrockAnimatedModel {
    @Unique
    private List<BedrockPart> taczNightOps$emitterPath;
    @Unique
    private boolean taczNightOps$emitterLookupDone = false;

    public BedrockAttachmentModelMixin(BedrockModelPOJO pojo, BedrockVersion version) {
        super(pojo, version);
    }

    @Inject(
            method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/RenderType;II)V",
            at = @At("TAIL")
    )
    private void taczNightOps$afterRenderAttachment(
            ItemStack attachmentItem,
            ItemStack currentGunItem,
            PoseStack poseStack,
            ItemDisplayContext transformType,
            RenderType renderType,
            int light,
            int overlay,
            CallbackInfo ci
    ) {
        if (!this.taczNightOps$emitterLookupDone) {
            this.taczNightOps$emitterLookupDone = true;
            ModelRendererWrapper wrapper = this.modelMap.get("flashlight_emitter");
            if (wrapper != null) {
                this.taczNightOps$emitterPath = this.getPath(wrapper);
            }
        }
        if (this.taczNightOps$emitterPath != null) {
            FlashlightModelRenderer.renderFlashlightEffects(
                    attachmentItem, currentGunItem, poseStack, transformType, this.taczNightOps$emitterPath);
        }
    }
}
