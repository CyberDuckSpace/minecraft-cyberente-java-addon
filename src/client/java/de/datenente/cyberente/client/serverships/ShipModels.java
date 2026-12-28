/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.client.serverships;

import com.mojang.logging.LogUtils;
import de.datenente.cyberente.client.lights.LightQuads;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.ModelBaker;
import org.slf4j.Logger;

/** Adds fire and light to the item models of the ships while Minecraft loads them; every problem leaves them as they are. */
class ShipModels {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final ShipKinds kinds;

    ShipModels(ShipKinds kinds) {
        this.kinds = kinds;
    }

    ItemModel replace(ItemModel model, ModelModifier.AfterBakeItem.Context context) {
        try {
            ModelBaker baker = context.bakingContext().blockModelBaker();
            if (ShipKinds.isRing(context.itemId())) return ring(model, context, baker);
            return this.kinds
                    .ofModel(context.itemId())
                    .<ItemModel>map(kind -> new HullModel(model, ShipLights.of(kind, baker)))
                    .orElse(model);
        } catch (RuntimeException problem) {
            LOGGER.warn("{} will have no fire and light", context.itemId(), problem);
            return model;
        }
    }

    private ItemModel ring(ItemModel model, ModelModifier.AfterBakeItem.Context context, ModelBaker baker) {
        if (!(context.sourceModel() instanceof CuboidItemModelWrapper.Unbaked source)) return model;
        if (!source.tints().isEmpty()) return model;
        return this.kinds
                .withRing()
                .<ItemModel>map(kind -> RingModel.bake(
                        model, source, ShipLights.ofRing(kind, new LightQuads(baker)), baker, context.transformation()))
                .orElse(model);
    }
}
