import java.util.Map;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.resources.Identifier;

/**
 * The model layer definitions of D-309, a line each for kiln/tests/model_definitions.rs: a mesh has a root, a mod's parts
 * and poses are kept and bake into a tree of model parts with the same names, poses and boxes, a part's pose can be
 * stored and loaded again, an entity model set bakes the layers it holds, and UVPair packs two floats into a long. Runs
 * as a source file with kiln-runtime.jar and the libraries on the class path.
 */
public class ModelDefinitions {
    public static void main(String[] args) {
        // As Wavey Capes builds its cape: a root, one child with a box, offset.
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition cape = root.addOrReplaceChild("cape",
                CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, 0.0F, -1.0F, 10.0F, 16.0F, 1.0F,
                        CubeDeformation.NONE, 1.0F, 0.5F),
                PartPose.offset(0.0F, 0.0F, 2.0F));
        cape.addOrReplaceChild("part0", CubeListBuilder.create().addBox(0, 0, 0, 1, 1, 1), PartPose.rotation(0.5F, 0, 0));
        System.out.println("root " + (root != null) + " child " + (root.getChild("cape") == cape));

        ModelPart baked = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        ModelPart bakedCape = baked.getChild("cape");
        ModelPart.Cube box = bakedCape.cubes.get(0);
        System.out.println("baked " + bakedCape.z + " " + bakedCape.getChild("part0").xRot + " " + bakedCape.cubes.size()
                + " " + box.minX + " " + box.maxY + " " + bakedCape.hasChild("part0") + " " + baked.hasChild("nope"));

        System.out.println("parts " + baked.getAllParts().size() + " lookup "
                + (baked.createPartLookup().apply("part0") == bakedCape.getChild("part0")) + " "
                + (baked.createPartLookup().apply("root") == baked));

        bakedCape.setPos(1, 2, 3);
        bakedCape.setRotation(0.1F, 0.2F, 0.3F);
        PartPose stored = bakedCape.storePose();
        bakedCape.resetPose();
        String afterReset = bakedCape.x + "," + bakedCape.z;
        bakedCape.loadPose(stored);
        System.out.println("pose " + afterReset + " " + bakedCape.x + "," + bakedCape.yRot + " scale " + bakedCape.xScale);

        boolean empty = baked.getChild("nope").isEmpty() && baked.hasChild("nope")
                && root.getChild("head").addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO) != null;
        PartDefinition replaced = root.addOrReplaceChild("cape", CubeListBuilder.create(), PartPose.ZERO);
        System.out.println("missing made empty " + empty + " replaced keeps children " + (replaced.getChild("part0") != null)
                + " cleared " + mesh.getRoot().clearRecursively().getChild("cape").getChild("part0").bake(1, 1).isEmpty());

        ModelLayerLocation layer = new ModelLayerLocation(Identifier.fromNamespaceAndPath("test", "cape"), "main");
        EntityModelSet set = new EntityModelSet(Map.of(layer, LayerDefinition.create(mesh, 64, 32)));
        System.out.println("set " + set.bakeLayer(layer).hasChild("cape"));

        long packed = UVPair.pack(0.25F, -3.5F);
        System.out.println("uv " + UVPair.unpackU(packed) + " " + UVPair.unpackV(packed));
    }
}
