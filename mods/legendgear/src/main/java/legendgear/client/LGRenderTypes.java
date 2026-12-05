package legendgear.client;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.function.Function;
import legendgear.LegendGear;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * The blending of the original renderers: glBlendFunc(GL_SRC_ALPHA, GL_ONE) without lighting, depth writes and culling
 * (skybeam, falling star, starbeam). 26.3 has no textured type with this blend, so the entity shader of the eyes
 * (emissive, no overlay) gets its own pipeline.
 */
public final class LGRenderTypes {
    private LGRenderTypes() {
    }

    public static final RenderPipeline ADDITIVE_PIPELINE = RenderPipeline.builder(RenderPipelines.ENTITY_NO_LIGHTMAP_SNIPPET, RenderPipelines.EYES_SNIPPET)
            .withLocation(LegendGear.id("pipeline/additive"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .build();

    private static final Function<Identifier, RenderType> ADDITIVE = Util.memoize(texture -> RenderType.create(LegendGear.MOD_ID + "_additive",
            RenderSetup.builder(ADDITIVE_PIPELINE).withTexture("Sampler0", texture).sortOnUpload().createRenderSetup()));

    /** Textured, vertex coloured, full bright, added onto what is behind (GL_SRC_ALPHA, GL_ONE). */
    public static RenderType additive(Identifier texture) {
        return ADDITIVE.apply(texture);
    }

    static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(ADDITIVE_PIPELINE);
    }
}
