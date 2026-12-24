/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityAcidSpit;
import com.imba.undyingarcana.EntityArcanist;
import com.imba.undyingarcana.EntityBoneColossus;
import com.imba.undyingarcana.EntityFrostLich;
import com.imba.undyingarcana.EntityInfernalBrute;
import com.imba.undyingarcana.EntityPlagueMother;
import com.imba.undyingarcana.EntitySkillArrow;
import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.EntitySpecialArrow;
import com.imba.undyingarcana.EntityThunderWarden;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.EntityUndyingKing;
import com.imba.undyingarcana.EntityVoidStalker;
import com.imba.undyingarcana.EntityZombieWarlord;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.RenderArcanist;
import com.imba.undyingarcana.RenderLSBoss;
import com.imba.undyingarcana.RenderSkillBolt;
import com.imba.undyingarcana.RenderSpecialArrow;
import com.imba.undyingarcana.RenderUAZombie;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.client.renderer.entity.RenderTippedArrow;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid="undyingarcana", value={Side.CLIENT})
public final class ClientModels {
    private ClientModels() {
    }

    @SubscribeEvent
    public static void onStitch(TextureStitchEvent.Pre e) {
        if ("textures".equals(e.getMap().getBasePath())) {
            for (String k : Relics.KIND) {
                e.getMap().registerSprite(new ResourceLocation("undyingarcana", "gui/relic_slot/" + k));
            }
        }
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        RenderingRegistry.registerEntityRenderingHandler(EntitySpecialArrow.class, RenderSpecialArrow::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityInfernalBrute.class, m -> new RenderLSBoss(m, "infernal_brute", 1.7f, 1.7f, 1.7f));
        RenderingRegistry.registerEntityRenderingHandler(EntityFrostLich.class, m -> new RenderLSBoss(m, "frost_lich", 1.5f, 1.5f, 1.5f));
        RenderingRegistry.registerEntityRenderingHandler(EntityMirrorLich.class, m -> new RenderLSBoss(m, "mirror_lich", 1.5f, 1.5f, 1.5f));
        RenderingRegistry.registerEntityRenderingHandler(EntityVoidStalker.class, m -> new RenderLSBoss(m, "void_stalker", 1.15f, 1.5f, 1.15f));
        RenderingRegistry.registerEntityRenderingHandler(EntityPlagueMother.class, m -> new RenderLSBoss(m, "plague_mother", 1.9f, 1.7f, 1.9f));
        RenderingRegistry.registerEntityRenderingHandler(EntityBoneColossus.class, m -> new RenderLSBoss(m, "bone_colossus", 2.2f, 2.2f, 2.2f));
        RenderingRegistry.registerEntityRenderingHandler(EntityThunderWarden.class, m -> new RenderLSBoss(m, "thunder_warden", 1.8f, 1.8f, 1.8f));
        RenderingRegistry.registerEntityRenderingHandler(EntityUndyingKing.class, m -> new RenderLSBoss(m, "undying_king", 1.9f, 1.9f, 1.9f));
        RenderingRegistry.registerEntityRenderingHandler(EntityCrimsonMatriarch.class, m -> new RenderLSBoss(m, "crimson_matriarch", 1.45f, 1.45f, 1.45f));
        RenderingRegistry.registerEntityRenderingHandler(EntityGaleSovereign.class, m -> new RenderLSBoss(m, "gale_sovereign", 1.55f, 1.55f, 1.55f));
        RenderingRegistry.registerEntityRenderingHandler(EntityFallenSeraph.class, m -> new RenderLSBoss(m, "fallen_seraph", 1.55f, 1.55f, 1.55f));
        RenderingRegistry.registerEntityRenderingHandler(EntityAstralCalamity.class, m -> new RenderLSBoss(m, "astral_calamity", 2.0f, 2.0f, 2.0f));
        RenderingRegistry.registerEntityRenderingHandler(EntityZombieWarlord.class, m -> new RenderLSBoss(m, "zombie_warlord", 1.35f, 1.35f, 1.35f));
        RenderingRegistry.registerEntityRenderingHandler(EntitySkillBolt.class, RenderSkillBolt::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityUAZombie.class, RenderUAZombie::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityArcanist.class, RenderArcanist::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityClanNPC.class, RenderClanNPC::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityBandit.class, RenderBandit<EntityBandit>::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityMercenary.class, RenderBandit<EntityMercenary>::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityBossEcho.class, RenderBossEcho::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityArcaneMerchant.class, RenderArcaneMerchant::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityNell.class, StoryClient.RenderNell::new);
        RenderingRegistry.registerEntityRenderingHandler(ArcaneCompanions.EntitySpectralSteed.class, RenderCompanions.SteedRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(ArcaneCompanions.EntityArcaneWisp.class, RenderCompanions.WispRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(ArcaneCompanions.EntityShadowHound.class, RenderCompanions.HoundRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(TrainingDummy.EntityDummy.class, DummyClient.RenderDummy::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityFaction.class, RenderFaction::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityWraith.class, RenderFaction.Wraith::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityAcidSpit.class, m -> new RenderSnowball<EntityAcidSpit>(m, Items.SLIME_BALL, Minecraft.getMinecraft().getRenderItem()){

            @Override
            public ItemStack getStackToRender(EntityAcidSpit e) {
                return new ItemStack(e.kind() == 1 ? Items.SNOWBALL : Items.SLIME_BALL);
            }
        });
        RenderingRegistry.registerEntityRenderingHandler(EntitySkillArrow.class, RenderTippedArrow::new);
        for (Item item : ModItems.ALL) {
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(NellLantern.BLOCK), 1, new ModelResourceLocation("undyingarcana:nells_lantern_gold", "inventory"));
    }
}

