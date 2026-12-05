package legendgear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Random;
import legendgear.LegendGear;
import legendgear.entity.BombEntity;
import legendgear.entity.EnderBombEntity;
import legendgear.entity.GrindStarEntity;
import legendgear.entity.HookshotHookEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ExperienceOrbRenderState;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** The entity renderers of LegendGear's ClientProxy that draw more than an item: bomb, ender bomb, starbeam, hookshot, XP. */
public final class LGEntityRenderers {
    private LGEntityRenderers() {
    }

    static float lineWidth() {
        return Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    }

    /** A camera-facing square of the given texture, -0.5..0.5 wide and -0.25..0.75 high like RenderSnowball. */
    static void billboard(PoseStack pose, SubmitNodeCollector collector, RenderType type, int color, int light) {
        collector.submitCustomGeometry(pose, type, (p, b) -> {
            corner(b, p, color, light, -0.5F, -0.25F, 0.0F, 1.0F);
            corner(b, p, color, light, 0.5F, -0.25F, 1.0F, 1.0F);
            corner(b, p, color, light, 0.5F, 0.75F, 1.0F, 0.0F);
            corner(b, p, color, light, -0.5F, 0.75F, 0.0F, 0.0F);
        });
    }

    private static void corner(VertexConsumer b, PoseStack.Pose p, int color, int light, float x, float y, float u, float v) {
        b.addVertex(p, x, y, 0.0F).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0.0F, 1.0F, 0.0F);
    }

    // ------------------------------------------------------------------------------------------------ RenderBomb

    /**
     * RenderBomb: the bomb's icon facing the camera at half size, flashing (custom model data of the entity's item, see
     * {@link BombEntity#getItem()}) and swelling to 3/4 size in the last ten ticks of the fuse; on an arrow 0.6 lower.
     */
    public static class Bomb extends EntityRenderer<BombEntity, Bomb.State> {
        private final ItemModelResolver itemModelResolver;

        public static class State extends ThrownItemRenderState {
            float scale;
            boolean riding;
        }

        public Bomb(EntityRendererProvider.Context context) {
            super(context);
            this.itemModelResolver = context.getItemModelResolver();
            this.shadowRadius = 0.125F;
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(BombEntity bomb, State state, float partialTicks) {
            super.extractRenderState(bomb, state, partialTicks);
            this.itemModelResolver.updateForNonLiving(state.item, bomb.getItem(), ItemDisplayContext.GROUND, bomb);
            int fuse = bomb.fuse();
            state.scale = fuse > 10 ? 0.5F : 0.5F + (0.25F - 0.25F * fuse / 10.0F);
            state.riding = bomb.getVehicle() != null;
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            pose.translate(0.0F, state.riding ? 0.1F - 0.6F : 0.1F, 0.0F);
            // the ground transform of a flat item already halves it
            float s = state.scale / 0.5F;
            pose.scale(s, s, s);
            pose.rotate(camera.orientation);
            state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
            super.submit(state, pose, collector, camera);
        }
    }

    // ------------------------------------------------------------------------------------------------ RenderEnderBomb

    /** RenderEnderBomb: three jittering rings (12 segments, dark to light purple) at the bomb's radius, full bright. */
    public static class EnderBomb extends EntityRenderer<EnderBombEntity, EnderBomb.State> {
        private static final int[] COLORS = {0x1E0D35, 0x4E226A, 0x9040FF};
        private final Random rand = new Random();

        public static class State extends EntityRenderState {
            double radius;
        }

        public EnderBomb(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(EnderBombEntity bomb, State state, float partialTicks) {
            super.extractRenderState(bomb, state, partialTicks);
            state.radius = bomb.radius;
        }

        @Override
        protected boolean affectedByCulling(EnderBombEntity entity) {
            return false;
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            float width = lineWidth();
            for (int color : COLORS) {
                Vec3[] ring = this.ring(state.radius);
                collector.submitCustomGeometry(pose, RenderTypes.lines(), (p, b) -> {
                    for (int i = 0; i < ring.length - 1; i++) {
                        line(b, p, ring[i], ring[i + 1], 0xFF000000 | color, width);
                    }
                });
            }
            super.submit(state, pose, collector, camera);
        }

        private Vec3[] ring(double radius) {
            int segments = 12;
            double fuzz = 0.05 * radius;
            Vec3[] points = new Vec3[segments + 1];
            for (int i = 0; i < segments; i++) {
                double th = Math.PI * 2 * i / segments + radius;
                points[i] = new Vec3(Math.cos(th) * radius + this.rand.nextGaussian() * fuzz, this.rand.nextGaussian() * fuzz,
                        Math.sin(th) * radius + this.rand.nextGaussian() * fuzz);
            }
            points[segments] = points[0];
            return points;
        }
    }

    static void line(VertexConsumer b, PoseStack.Pose p, Vec3 from, Vec3 to, int color, float width) {
        Vec3 n = to.subtract(from).normalize();
        b.addVertex(p, (float) from.x, (float) from.y, (float) from.z).setColor(color).setNormal(p, (float) n.x, (float) n.y, (float) n.z).setLineWidth(width);
        b.addVertex(p, (float) to.x, (float) to.y, (float) to.z).setColor(color).setNormal(p, (float) n.x, (float) n.y, (float) n.z).setLineWidth(width);
    }

    // ------------------------------------------------------------------------------------------------ RenderGrindStar

    /** RenderGrindStar: a rainbow line from the torch the star left to the one it goes to, full bright. */
    public static class GrindStar extends EntityRenderer<GrindStarEntity, GrindStar.State> {
        public static class State extends EntityRenderState {
            Vec3 from = Vec3.ZERO;
            Vec3 to = Vec3.ZERO;
        }

        public GrindStar(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(GrindStarEntity star, State state, float partialTicks) {
            super.extractRenderState(star, state, partialTicks);
            Vec3 at = star.getPosition(partialTicks);
            state.from = star.fromNode().subtract(at);
            state.to = star.toNode().subtract(at);
        }

        @Override
        protected boolean affectedByCulling(GrindStarEntity entity) {
            return false;
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            float time = (System.currentTimeMillis() % 1000000L) / 50.0F * 0.4F;
            float r = (Mth.sin(time) + 1.0F) * 0.5F;
            float g = (Mth.sin(time + 2.1F) + 1.0F) * 0.5F;
            float bl = (Mth.sin(time + 4.2F) + 1.0F) * 0.5F;
            float min = Math.min(r, Math.min(g, bl));
            r -= min;
            g -= min;
            bl -= min;
            float s = 1.0F / Math.max(r, Math.max(g, bl));
            int color = 0xFF000000 | (int) (Math.min(s * r * 0.5F + 0.5F, 1.0F) * 255) << 16 | (int) (Math.min(s * g * 0.5F + 0.5F, 1.0F) * 255) << 8
                    | (int) (Math.min(s * bl * 0.5F + 0.5F, 1.0F) * 255);
            float width = lineWidth();
            collector.submitCustomGeometry(pose, RenderTypes.lines(), (p, b) -> line(b, p, state.from, state.to, color, width));
            super.submit(state, pose, collector, camera);
        }
    }

    // ------------------------------------------------------------------------------------------------ RenderHookshot

    /**
     * RenderHookshot: the barb (itemHookshot_barb) facing the camera at half size while it flies, and the black chain
     * from the shooter's hand, sagging like a fishing line (the same curve, 16 segments).
     */
    public static class Hookshot extends EntityRenderer<HookshotHookEntity, Hookshot.State> {
        private static final RenderType BARB = RenderTypes.entityCutout(LegendGear.id("textures/item/itemhookshot_barb.png"));

        public static class State extends EntityRenderState {
            boolean anchored;
            Vec3 chain;
        }

        public Hookshot(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        protected boolean affectedByCulling(HookshotHookEntity entity) {
            return false;
        }

        @Override
        public void extractRenderState(HookshotHookEntity hook, State state, float partialTicks) {
            super.extractRenderState(hook, state, partialTicks);
            state.anchored = hook.anchored();
            Player shooter = hook.shooter();
            if (shooter == null) {
                state.chain = null;
            } else {
                float swing = Mth.sin(Mth.sqrt(shooter.getSwingAnimation(partialTicks)) * (float) Math.PI);
                state.chain = this.handPos(shooter, swing, partialTicks).subtract(hook.getPosition(partialTicks).add(0.0, 0.25, 0.0));
            }
        }

        /** FishingHookRenderer.getPlayerHandPos, with the arm that holds the hookshot. */
        private Vec3 handPos(Player owner, float swing, float partialTicks) {
            HumanoidArm arm = owner.getUsedItemHand() == InteractionHand.MAIN_HAND ? owner.getMainArm() : owner.getMainArm().getOpposite();
            int invert = arm == HumanoidArm.RIGHT ? 1 : -1;
            if (this.entityRenderDispatcher.options.getCameraType().isFirstPerson() && owner == Minecraft.getInstance().player) {
                float fov = this.entityRenderDispatcher.options.fov().get().intValue();
                double scale = 960.0 / fov;
                Vec3 view = this.entityRenderDispatcher.camera.getNearPlane(fov).getPointOnPlane(invert * 0.525F, -0.1F).scale(scale)
                        .yRot(swing * 0.5F).xRot(-swing * 0.7F);
                return owner.getEyePosition(partialTicks).add(view);
            }
            float yRot = Mth.lerp(partialTicks, owner.yBodyRotO, owner.yBodyRot) * (float) (Math.PI / 180.0);
            double sin = Mth.sin(yRot);
            double cos = Mth.cos(yRot);
            float s = owner.getScale();
            double right = invert * 0.35 * s;
            double forward = 0.8 * s;
            float y = owner.isCrouching() ? -0.1875F : 0.0F;
            return owner.getEyePosition(partialTicks).add(-cos * right - sin * forward, y - 0.45 * s, -sin * right + cos * forward);
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            if (!state.anchored) {
                pose.pushPose();
                pose.scale(0.5F, 0.5F, 0.5F);
                pose.rotate(camera.orientation);
                billboard(pose, collector, BARB, -1, state.lightCoords);
                pose.popPose();
            }
            Vec3 chain = state.chain;
            if (chain != null) {
                float width = lineWidth();
                collector.submitCustomGeometry(pose, RenderTypes.lines(), (p, b) -> {
                    Vec3 last = point(chain, 0.0F);
                    for (int i = 1; i <= 16; i++) {
                        Vec3 next = point(chain, i / 16.0F);
                        line(b, p, last, next, 0xFF000000, width);
                        last = next;
                    }
                });
            }
            super.submit(state, pose, collector, camera);
        }

        private static Vec3 point(Vec3 d, float a) {
            return new Vec3(d.x * a, d.y * (a * a + a) * 0.5 + 0.25, d.z * a);
        }
    }

    // ------------------------------------------------------------------------------------------------ RenderPrismaticXP

    /**
     * RenderPrismaticXP (config toggle PrismaticXP, on in the pack): experience orbs from xporb.png, full bright, in a
     * rainbow colour cycling once a second and shifted by the orb's position.
     */
    public static class PrismaticXp extends EntityRenderer<ExperienceOrb, ExperienceOrbRenderState> {
        private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucent(LegendGear.id("textures/entity/xporb.png"));

        public PrismaticXp(EntityRendererProvider.Context context) {
            super(context);
            this.shadowRadius = 0.15F;
            this.shadowStrength = 0.75F;
        }

        @Override
        public ExperienceOrbRenderState createRenderState() {
            return new ExperienceOrbRenderState();
        }

        @Override
        public void extractRenderState(ExperienceOrb orb, ExperienceOrbRenderState state, float partialTicks) {
            super.extractRenderState(orb, state, partialTicks);
            state.icon = orb.getIcon();
        }

        @Override
        public void submit(ExperienceOrbRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            int icon = state.icon;
            float u0 = (icon % 4 * 16) / 64.0F;
            float u1 = (icon % 4 * 16 + 16) / 64.0F;
            float v0 = (icon / 4 * 16) / 64.0F;
            float v1 = (icon / 4 * 16 + 16) / 64.0F;
            float phase = (float) ((System.currentTimeMillis() % 1000L) / 1000.0F + (state.x + state.z) * 0.05);
            float[] c = FallingStarRenderer.rainbow(phase);
            int color = 0xFF000000 | (int) (c[0] * 255) << 16 | (int) (c[1] * 255) << 8 | (int) (c[2] * 255);
            pose.pushPose();
            pose.rotate(camera.orientation);
            pose.scale(0.3F, 0.3F, 0.3F);
            collector.submitCustomGeometry(pose, RENDER_TYPE, (p, b) -> {
                b.addVertex(p, -0.5F, -0.25F, 0.0F).setColor(color).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
                b.addVertex(p, 0.5F, -0.25F, 0.0F).setColor(color).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
                b.addVertex(p, 0.5F, 0.75F, 0.0F).setColor(color).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
                b.addVertex(p, -0.5F, 0.75F, 0.0F).setColor(color).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
            });
            pose.popPose();
            super.submit(state, pose, collector, camera);
        }
    }
}
