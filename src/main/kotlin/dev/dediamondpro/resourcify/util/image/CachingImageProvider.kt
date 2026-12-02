/*
 * This file is part of Resourcify
 * Copyright (C) 2024-2026 DeDiamondPro
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License Version 3 as published by the Free Software Foundation.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package dev.dediamondpro.resourcify.util.image

import dev.dediamondpro.minemark.providers.ImageProvider
import dev.dediamondpro.resourcify.elements.image.IUIImage
import dev.dediamondpro.resourcify.elements.image.UIAnimatedImage
import dev.dediamondpro.resourcify.elements.image.UIImageWrapper
import dev.dediamondpro.resourcify.util.getImageInputStream
import dev.dediamondpro.resourcify.util.runAsync
import dev.dediamondpro.resourcify.util.supply
import dev.dediamondpro.resourcify.util.toURI
import gg.essential.elementa.components.UIImage
import java.util.function.Consumer

object CachingImageProvider : ImageProvider<IUIImage> {
    override fun getImage(
        src: String,
        dimensionCallback: Consumer<ImageProvider.Dimension>,
        imageCallback: Consumer<IUIImage>
    ) {
        runAsync {
            val transformedUri = ImageURLUtils.getTransformedImageUrl(src.toURI())
            if (UIAnimatedImage.supportsExtension(ImageURLUtils.getExtension(transformedUri))) {
                var dimensionsSent = false
                val frames = AnimatedImageCache.getOrPut(transformedUri) {
                    UIAnimatedImage.provideFrames(
                        transformedUri.toURL().getImageInputStream() ?: error("Failed to setup connection")
                    ) { width, height ->
                        dimensionCallback.accept(ImageProvider.Dimension(width.toFloat(), height.toFloat()))
                        dimensionsSent = true
                    }
                }
                val image = UIAnimatedImage(supply { frames }, loadingImage = EmptyImage)
                if (!dimensionsSent) {
                    dimensionCallback.accept(ImageProvider.Dimension(image.imageWidth, image.imageHeight))
                }
                imageCallback.accept(image)
            } else {
                var dimensionsSent = false
                val image = UIImageWrapper(
                    ImageCache.getOrPut(transformedUri, {
                        val image = readImageWithEarlyDimensions(
                            transformedUri.toURL().getImageInputStream() ?: error("Failed to setup connection")
                        ) { width, height ->
                            dimensionCallback.accept(ImageProvider.Dimension(width.toFloat(), height.toFloat()))
                            dimensionsSent = true
                        } ?: error("Unsupported image format")
                         UIImage(
                            supply { image },
                            loadingImage = EmptyImage
                        ).apply {
                            if (image.isPixelArt()) {
                                textureMinFilter = UIImage.TextureScalingMode.NEAREST
                                textureMagFilter = UIImage.TextureScalingMode.NEAREST
                            } else {
                                textureMinFilter = UIImage.TextureScalingMode.LINEAR
                                textureMagFilter = UIImage.TextureScalingMode.LINEAR
                            }
                         }
                    })
                )
                if (!dimensionsSent) {
                    dimensionCallback.accept(ImageProvider.Dimension(image.imageWidth, image.imageHeight))
                }
                imageCallback.accept(image)
            }
        }
    }
}