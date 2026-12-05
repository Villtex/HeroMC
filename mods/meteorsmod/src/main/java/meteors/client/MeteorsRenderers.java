package meteors.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import meteors.MeteorType;
import meteors.MeteorsMod;
import meteors.block.MeteorShieldBlock;
import meteors.block.MeteorShieldBlockEntity;
import meteors.block.MeteorTimerBlockEntity;
import net.minecraft.client.model.animal.feline.AbstractFelineModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The block entity renderers of Falling Meteors and the comet kitty's space helmet. */
public final class MeteorsRenderers {
    private MeteorsRenderers() {
    }

    // ------------------------------------------------------------------------------------------------ meteor shield

    /**
     * TileEntityMeteorShieldRayRenderer: while the shield charges (power 1-4) a ray (ModelMeteorShieldRay, half size,
     * shieldRay.png) climbs from the shield and drifts off in its direction, tilted 45 degrees that way; a fully charged
     * shield sends up a beacon beam in the colour of the last meteor it stopped (metbeam.png, frezabeam.png, ...), 256
     * blocks high once it has grown.
     */
    public static class Shield implements BlockEntityRenderer<MeteorShieldBlockEntity, Shield.State> {
        private static final RenderType RAY = RenderTypes.entityCutout(MeteorsMod.id("textures/entity/shield_ray.png"));
        private static final ModelPart BEAM = rayModel();

        public static class State extends BlockEntityRenderState {
            boolean ray;
            boolean beacon;
            float rayHeight;
            float rayX;
            float rayZ;
            float tiltX;
            float tiltZ;
            float modifier;
            float animationTime;
            Identifier beamTexture = MeteorsMod.id("textures/entity/metbeam.png");
        }

        public Shield(BlockEntityRendererProvider.Context context) {
        }

        /** ModelMeteorShieldRay: the beam part (64x32), its rotation point (0, 19, 0) applied by the renderer. */
        private static ModelPart rayModel() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("beam", CubeListBuilder.create()
                    .texOffs(0, 6).addBox(-6.0F, -5.0F, -3.0F, 12, 10, 6)
                    .texOffs(0, 0).addBox(-3.0F, -5.0F, -6.0F, 6, 10, 12)
                    .texOffs(36, 0).addBox(3.0F, -5.0F, 3.0F, 1, 10, 1)
                    .texOffs(36, 0).addBox(-4.0F, -5.0F, 3.0F, 1, 10, 1)
                    .texOffs(36, 0).addBox(-4.0F, -5.0F, -4.0F, 1, 10, 1)
                    .texOffs(36, 0).addBox(3.0F, -5.0F, -4.0F, 1, 10, 1), PartPose.ZERO);
            return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("beam");
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(MeteorShieldBlockEntity shield, State state, float partialTicks, Vec3 camera,
                                       ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
            BlockEntityRenderer.super.extractRenderState(shield, state, partialTicks, camera, crumbling);
            int power = shield.getBlockState().getValue(MeteorShieldBlock.POWER);
            state.ray = shield.renderRay && power < 5;
            state.beacon = shield.renderRay && power == 5;
            state.rayHeight = shield.rayHeight;
            state.rayX = shield.rayXMod;
            state.rayZ = shield.rayZMod;
            float quarter = (float) (Math.PI / 4);
            state.tiltZ = shield.direction > 0 ? quarter * Math.signum(shield.rayZMod) : 0.0F;
            state.tiltX = shield.direction > 0 ? -quarter * Math.signum(shield.rayXMod) : 0.0F;
            if (state.beacon) {
                state.modifier = shield.beaconModifier();
                MeteorType type = shield.getLastStopped();
                state.beamTexture = MeteorsMod.id("textures/entity/" + type.beam + "beam.png");
                state.animationTime = (shield.getLevel() == null ? 0L : shield.getLevel().getGameTime()) + partialTicks;
            }
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (state.ray) {
                pose.pushPose();
                pose.translate(0.5F + state.rayX, state.rayHeight + 0.75F, 0.5F + state.rayZ);
                pose.scale(0.5F, 0.5F, 0.5F);
                pose.translate(0.0F, 19.0F / 16.0F, 0.0F);
                pose.rotate(Axis.ZP.rotation(state.tiltZ));
                pose.rotate(Axis.XP.rotation(state.tiltX));
                // full bright: the light of the opaque shield block itself is 0 (1.5.2 drew it without lighting)
                collector.submitModelPart(BEAM, pose, RAY, 0xF000F0, OverlayTexture.NO_OVERLAY, null);
                pose.popPose();
            } else if (state.beacon) {
                // the inner beam turning with radius 0.2, the outer square from 0.2 to 0.8 (radius 0.3), 256 * modifier high
                BeaconRenderer.submitBeaconBeam(pose, collector, state.beamTexture, 1.0F, state.animationTime, 0,
                        (int) (256.0F * state.modifier), 0xFFFFFFFF, 0.2F, 0.3F);
            }
        }

        @Override
        public AABB getRenderBoundingBox(MeteorShieldBlockEntity shield) {
            return new AABB(shield.getBlockPos()).inflate(101.0, 0.0, 101.0).expandTowards(0.0, 257.0, 0.0);
        }

        @Override
        public boolean shouldRenderOffScreen() {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 256;
        }
    }

    // ------------------------------------------------------------------------------------------------ meteor timer

    /**
     * TileEntityMeteorTimerRenderer: ModelMeteorTimer (metTimer.png) over the half-high timer: a plate one pixel thick
     * at half height and three crystal shards (meteorite, frezarite, kreknorite) circling its centre at their own speed.
     * The original turned them by 0.02, 0.01 and 0.003 radians per frame; here per 1/60 second.
     */
    public static class Timer implements BlockEntityRenderer<MeteorTimerBlockEntity, BlockEntityRenderState> {
        private static final RenderType TYPE = RenderTypes.entityCutout(MeteorsMod.id("textures/entity/meteor_timer.png"));
        private static final ModelPart BASE;
        private static final ModelPart METEORITE;
        private static final ModelPart FREZARITE;
        private static final ModelPart KREKNORITE;
        private static final float[] SPEED = {0.02F * 60.0F, 0.01F * 60.0F, 0.003F * 60.0F};
        private static final float[] START = {(float) (Math.random() * 360.0), (float) (Math.random() * 360.0), (float) (Math.random() * 360.0)};

        static {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(4, 0).addBox(0.0F, 0.0F, 0.0F, 14, 1, 14), PartPose.ZERO);
            root.addOrReplaceChild("meteorite", CubeListBuilder.create().texOffs(0, 7).addBox(-2.0F, 0.0F, -1.0F, 1, 3, 2), PartPose.ZERO);
            root.addOrReplaceChild("frezarite", CubeListBuilder.create().texOffs(9, 0).addBox(-4.0F, 0.0F, -1.0F, 1, 3, 2), PartPose.ZERO);
            root.addOrReplaceChild("kreknorite", CubeListBuilder.create().texOffs(0, 0).addBox(6.0F, 0.0F, -1.0F, 1, 3, 2), PartPose.ZERO);
            ModelPart baked = LayerDefinition.create(mesh, 64, 32).bakeRoot();
            BASE = baked.getChild("base");
            METEORITE = baked.getChild("meteorite");
            FREZARITE = baked.getChild("frezarite");
            KREKNORITE = baked.getChild("kreknorite");
        }

        public Timer(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public BlockEntityRenderState createRenderState() {
            return new BlockEntityRenderState();
        }

        @Override
        public void submit(BlockEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            float seconds = (System.currentTimeMillis() % 3_600_000L) / 1000.0F;
            pose.pushPose();
            pose.translate(1.0F / 16.0F, 8.0F / 16.0F, 1.0F / 16.0F);
            collector.submitModelPart(BASE, pose, TYPE, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            pose.popPose();
            ModelPart[] shards = {METEORITE, FREZARITE, KREKNORITE};
            for (int i = 0; i < 3; i++) {
                pose.pushPose();
                pose.translate(0.5F, 10.0F / 16.0F, 0.5F);
                pose.rotate(Axis.YP.rotation(START[i] + seconds * SPEED[i]));
                collector.submitModelPart(shards[i], pose, TYPE, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
                pose.popPose();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ comet kitty

    /**
     * ModelCometKitty: the space helmet over the cat's head (texture regions of cometKitty.png), turning and moving with
     * the head (same rotation point, also when sitting or sneaking). On kittens one pixel higher (their head sits lower
     * in its box in 26.3).
     */
    public static class KittyHelmet extends RenderLayer<CatRenderState, AbstractFelineModel<CatRenderState>> {
        private static final RenderType TYPE = RenderTypes.entityTranslucent(MeteorsMod.id("textures/entity/comet_kitty.png"));
        private static final ModelPart HELMET = helmet();

        public KittyHelmet(RenderLayerParent<CatRenderState, AbstractFelineModel<CatRenderState>> renderer) {
            super(renderer);
        }

        private static ModelPart helmet() {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("helmet", CubeListBuilder.create()
                    .texOffs(34, 17).addBox(-3.5F, -4.0F, -5.0F, 7, 7, 8)
                    .texOffs(48, 12).addBox(-1.0F, -6.0F, -3.0F, 2, 1, 4)
                    .texOffs(14, 25).addBox(4.0F, -2.0F, -3.0F, 1, 3, 4)
                    .texOffs(24, 25).addBox(-5.0F, -2.0F, -3.0F, 1, 3, 4)
                    .texOffs(6, 29).addBox(-6.0F, -1.0F, -2.0F, 1, 1, 2)
                    .texOffs(0, 29).addBox(5.0F, -1.0F, -2.0F, 1, 1, 2), PartPose.ZERO);
            return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("helmet");
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, CatRenderState state, float yRot, float xRot) {
            if (state.isInvisible) {
                return;
            }
            pose.pushPose();
            this.getParentModel().root().getChild("head").translateAndRotate(pose);
            if (state.isBaby) {
                pose.translate(0.0F, -1.0F / 16.0F, 0.0F);
            }
            collector.submitModelPart(HELMET, pose, TYPE, light, LivingEntityRenderer.getOverlayCoords(state, 0.0F), null);
            pose.popPose();
        }
    }
}
