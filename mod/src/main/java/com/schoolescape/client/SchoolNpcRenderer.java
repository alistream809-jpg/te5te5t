package com.schoolescape.client;

import com.schoolescape.SchoolEscape;
import com.schoolescape.SchoolNpc;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public class SchoolNpcRenderer extends MobRenderer<SchoolNpc, NpcModel> {
    private final ResourceLocation[] textures;

    public SchoolNpcRenderer(EntityRendererProvider.Context ctx, String prefix, int count) {
        super(ctx, new NpcModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new ItemInHandLayer<>(this, ctx.getItemInHandRenderer()));
        textures = new ResourceLocation[count];
        for (int i = 0; i < count; i++)
            textures[i] = new ResourceLocation(SchoolEscape.MODID, "textures/entity/" + prefix + "_" + i + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(SchoolNpc e) {
        return textures[Math.floorMod(e.getSkin(), textures.length)];
    }
}
