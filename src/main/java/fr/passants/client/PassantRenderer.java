package fr.passants.client;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import fr.passants.Config;
import fr.passants.PassantEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.resources.ResourceLocation;

public class PassantRenderer extends HumanoidMobRenderer<PassantEntity, PlayerModel<PassantEntity>> {
    private final PlayerModel<PassantEntity> modeleClassique;
    private final PlayerModel<PassantEntity> modeleFin;

    public PassantRenderer(EntityRendererProvider.Context contexte) {
        super(contexte, new PlayerModel<>(contexte.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        modeleClassique = model;
        modeleFin = new PlayerModel<>(contexte.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    private record Apparence(ResourceLocation texture, boolean bras_fins) {}

    private static Apparence apparence(PassantEntity passant) {
        GameProfile profil = passant.getProfil();
        if (profil != null) {
            SkinManager skins = Minecraft.getInstance().getSkinManager();
            MinecraftProfileTexture skin = skins.getInsecureSkinInformation(profil)
                    .get(MinecraftProfileTexture.Type.SKIN);
            if (skin != null) {
                return new Apparence(skins.registerTexture(skin, MinecraftProfileTexture.Type.SKIN),
                        "slim".equals(skin.getMetadata("model")));
            }
        }
        return new Apparence(DefaultPlayerSkin.getDefaultSkin(passant.getUUID()),
                "slim".equals(DefaultPlayerSkin.getSkinModelName(passant.getUUID())));
    }

    @Override
    public void render(PassantEntity passant, float rotation, float partiel, PoseStack pose,
                       MultiBufferSource tampon, int lumiere) {
        model = apparence(passant).bras_fins() ? modeleFin : modeleClassique;
        // Un passant n'a jamais rien en main, sauf une arme : bras tendus pour viser.
        HumanoidModel.ArmPose posture = passant.getMainHandItem().isEmpty()
                ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.CROSSBOW_HOLD;
        model.rightArmPose = posture;
        model.leftArmPose = posture;
        super.render(passant, rotation, partiel, pose, tampon, lumiere);
    }

    @Override
    public ResourceLocation getTextureLocation(PassantEntity passant) {
        return apparence(passant).texture();
    }

    @Override
    protected void scale(PassantEntity passant, PoseStack pose, float partiel) {
        pose.scale(0.9375F, 0.9375F, 0.9375F); // même taille qu'un joueur
    }

    @Override
    protected boolean shouldShowName(PassantEntity passant) {
        return Config.NOMS.get() && !passant.isInvisible()
                && entityRenderDispatcher.distanceToSqr(passant) < 1024.0D;
    }
}
