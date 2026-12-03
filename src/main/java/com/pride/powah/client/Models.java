package com.pride.powah.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/** Powah's entity-style models (ReactorModel, CableModel, OrbModel) as 1.12 ModelRenderers: same boxes, same UVs. */
public final class Models {
    private Models() {}

    static ModelRenderer box(ModelBase m, int u, int v, float x, float y, float z, int w, int h, int d, float py) {
        ModelRenderer r = new ModelRenderer(m, u, v);
        r.mirror = false;
        r.addBox(x, y, z, w, h, d);
        r.setRotationPoint(0, py, 0);
        return r;
    }

    public static final class Reactor extends ModelBase {
        public final ModelRenderer body;

        public Reactor() {
            textureWidth = 256;
            textureHeight = 128;
            body = new ModelRenderer(this, 0, 0);
            body.mirror = true;
            body.addBox(-24F, -32F, -24F, 48, 64, 48);
            body.setRotationPoint(0, -8F, 0);
        }
    }

    public static final class Orb extends ModelBase {
        public final ModelRenderer cube;

        public Orb() {
            textureWidth = 20;
            textureHeight = 10;
            cube = new ModelRenderer(this, 0, 0);
            cube.mirror = true;
            cube.addBox(-2.5F, -2.5F, -2.5F, 5, 5, 5);
        }
    }

    /** index = EnumFacing index (down up north south west east), already flipped like Powah's getIndicatorPart */
    public static final class Cable extends ModelBase {
        public final ModelRenderer[] arm = new ModelRenderer[6], plate = new ModelRenderer[6];

        public Cable() {
            textureWidth = 64;
            textureHeight = 32;
            ModelRenderer north = box(this, 0, 10, -1.5F, -1.5F, -7.75F, 3, 3, 6, 14), northP = box(this, 0, 20, -2.5F, -2.5F, -8.2F, 5, 5, 1, 14);
            ModelRenderer south = box(this, 0, 0, -1.5F, -1.5F, 1.75F, 3, 3, 6, 14), southP = box(this, 0, 20, -2.5F, -2.5F, 7.2F, 5, 5, 1, 14);
            ModelRenderer west = box(this, 19, 0, -7.75F, -1.5F, -1.5F, 6, 3, 3, 14), westP = box(this, 13, 20, -8.2F, -2.5F, -2.5F, 1, 5, 5, 14);
            ModelRenderer east = box(this, 19, 7, 1.75F, -1.5F, -1.5F, 6, 3, 3, 14), eastP = box(this, 13, 20, 7.2F, -2.5F, -2.5F, 1, 5, 5, 14);
            ModelRenderer down = box(this, 38, 10, -1.5F, -7.75F, -1.5F, 3, 6, 3, 14), downP = box(this, 26, 20, -2.5F, -8.2F, -2.5F, 5, 1, 5, 14);
            ModelRenderer up = box(this, 38, 0, -1.5F, 1.75F, -1.5F, 3, 6, 3, 14), upP = box(this, 26, 20, -2.5F, 7.2F, -2.5F, 5, 1, 5, 14);
            arm[0] = up; plate[0] = upP;          // DOWN
            arm[1] = down; plate[1] = downP;      // UP
            arm[2] = south; plate[2] = southP;    // NORTH
            arm[3] = north; plate[3] = northP;    // SOUTH
            arm[4] = west; plate[4] = westP;      // WEST
            arm[5] = east; plate[5] = eastP;      // EAST
        }
    }
}
