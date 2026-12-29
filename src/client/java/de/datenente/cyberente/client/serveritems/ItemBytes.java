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
package de.datenente.cyberente.client.serveritems;

import de.datenente.cyberente.CyberEnte;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** An item the way Paper writes it: compressed NBT. */
public final class ItemBytes {

    private static final Logger LOGGER = LoggerFactory.getLogger(CyberEnte.MOD_ID);

    private ItemBytes() {}

    /** Empty for an item this version of Minecraft does not know. */
    public static Optional<ItemStack> read(byte[] item, HolderLookup.Provider registries) {
        try {
            CompoundTag tag = NbtIo.readCompressed(new ByteArrayInputStream(item), NbtAccounter.uncompressedQuota());
            return ItemStack.CODEC
                    .parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
                    .resultOrPartial(problem -> LOGGER.warn("Item of the server: {}", problem));
        } catch (IOException exception) {
            LOGGER.warn("Item of the server", exception);
            return Optional.empty();
        }
    }
}
