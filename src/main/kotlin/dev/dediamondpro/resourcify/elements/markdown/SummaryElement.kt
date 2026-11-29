/*
 * This file is part of Resourcify
 * Copyright (C) 2024-2025 DeDiamondPro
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

package dev.dediamondpro.resourcify.elements.markdown

import dev.dediamondpro.minemark.LayoutData
import dev.dediamondpro.minemark.LayoutStyle
import dev.dediamondpro.minemark.data.ViewPort
import dev.dediamondpro.minemark.elementa.style.MarkdownStyle
import dev.dediamondpro.minemark.elements.ChildMovingElement
import dev.dediamondpro.minemark.elements.Element
import dev.dediamondpro.minemark.elements.impl.ImageElement
import dev.dediamondpro.minemark.elements.impl.TextElement
import dev.dediamondpro.minemark.utils.MouseButton
import dev.dediamondpro.resourcify.elements.McImage
import dev.dediamondpro.resourcify.gui.data.Icons
import dev.dediamondpro.resourcify.util.Utils
import gg.essential.elementa.components.image.extractMcScale
import gg.essential.elementa.renderer.ElementaExtractor
import org.xml.sax.Attributes
import java.awt.Color

@Suppress("UnstableApiUsage")
class SummaryElement(
    style: MarkdownStyle,
    layoutStyle: LayoutStyle,
    parent: Element<MarkdownStyle, ElementaExtractor>?,
    qName: String, attributes: Attributes?
) : ChildMovingElement<MarkdownStyle, ElementaExtractor>(style, layoutStyle, parent, qName, attributes) {
    private val actualParent = parent as? ExpandableMarkdownElement

    // Mimic Modrinth's flex style by putting an image and the other element side by side
    private var sideBySide = false
    private var imageChild: Element<MarkdownStyle, ElementaExtractor>? = null
    private var restChildren: List<Element<MarkdownStyle, ElementaExtractor>> = emptyList()
    private var imageOffsetY = 0f
    private var restOffsetX = 0f
    private var restOffsetY = 0f

    override fun generateNewLayout(layoutData: LayoutData, renderData: ElementaExtractor?) {
        sideBySide = false
        val image = children.firstOrNull { !isBlankText(it) }?.takeIf { isImage(it) }
        // Trim blank text elements
        val rest = children.drop(children.indexOf(image) + 1)
            .dropWhile { isBlankText(it) }
            .dropLastWhile { isBlankText(it) }
        if (image == null || rest.isEmpty()) {
            super.generateNewLayout(layoutData, renderData)
            return
        }

        image.generateLayoutInternal(layoutData, renderData)
        val imageWidth = layoutData.x
        val restWidth = layoutData.maxWidth - imageWidth - IMAGE_GAP
        if (imageWidth <= 0f || restWidth < MIN_REST_WIDTH) {
            // Not enough room or image not loaded yet
            for (child in children) {
                if (child != image) child.generateLayoutInternal(layoutData, renderData)
            }
            return
        }

        // Lay out rest to the right of the image
        val restLayout = LayoutData(restWidth)
        val firstLine = restLayout.currentLine
        rest.forEach { it.generateLayoutInternal(restLayout, renderData) }
        val lastLine = if (restLayout.isLineModified) restLayout.currentLine
        else restLayout.previousLine ?: restLayout.currentLine
        // Ignore padding of first and last line
        val restTop = firstLine.topSpacing
        val restHeight = lastLine.bottomY - lastLine.bottomSpacing - restTop

        val imageHeight = layoutData.lineHeight
        layoutData.updateLineHeight(restHeight)
        val lineHeight = layoutData.lineHeight
        val contentTop = layoutData.currentLine.y + layoutData.currentLine.topSpacing

        // Center the image and the other elements
        imageOffsetY = -(lineHeight - imageHeight) / 2f
        restOffsetX = imageWidth + IMAGE_GAP
        restOffsetY = contentTop + (lineHeight - restHeight) / 2f - restTop

        imageChild = image
        restChildren = rest
        sideBySide = true
    }

    override fun drawInternal(
        xOffset: Float, yOffset: Float, mouseX: Float, mouseY: Float,
        viewPort: ViewPort?, renderData: ElementaExtractor
    ) {
        if (!sideBySide) return super.drawInternal(xOffset, yOffset, mouseX, mouseY, viewPort, renderData)
        marker?.let {
            if (viewPort == null || viewPort.isInViewPort(
                    it.x + xOffset,
                    it.y + yOffset,
                    it.rightX + xOffset,
                    it.y + drawnMarkerHeight + yOffset
                )
            ) {
                drawMarker(it.x + xOffset, it.y + yOffset, it.width, it.height, renderData)
            }
        }
        forEachSideBySidechild(xOffset, yOffset, mouseX, mouseY) { child, x, y, mx, my ->
            if (viewPort == null || child.shouldDraw(viewPort, x, y)) {
                child.drawInternal(x, y, mx, my, viewPort, renderData)
            }
        }
    }

    override fun beforeDrawInternal(
        xOffset: Float, yOffset: Float, mouseX: Float, mouseY: Float, renderData: ElementaExtractor?
    ) {
        if (!sideBySide) return super.beforeDrawInternal(xOffset, yOffset, mouseX, mouseY, renderData)
        forEachSideBySidechild(xOffset, yOffset, mouseX, mouseY) { child, x, y, mx, my ->
            child.beforeDrawInternal(x, y, mx, my, renderData)
        }
    }

    override fun drawMarker(x: Float, y: Float, markerWidth: Float, totalHeight: Float, extractor: ElementaExtractor) {
        val isOpen = actualParent?.open == true
        val image = if (isOpen) openedImage else closedImage
        val imageWidth = if (isOpen) 7f else 8f
        val imageHeight = if (isOpen) 8f else 7f
        val realY = y + totalHeight / 2f - imageHeight / 2f
        image.extractMcScale(
            extractor, x + 1f, realY + 1f,
            imageWidth, imageHeight, iconShadowColor
        )
        image.extractMcScale(
            extractor, x, realY,
            imageWidth, imageHeight, iconColor
        )
    }

    override fun getMarkerWidth(layoutData: LayoutData?, renderData: ElementaExtractor?): Float {
        return 12f
    }

    override fun onMouseClickedInternal(button: MouseButton, mouseX: Float, mouseY: Float) {
        if (button == MouseButton.LEFT && marker != null && mouseY >= marker.y && mouseY < marker.y + marker.height) {
            actualParent?.open = !actualParent.open
            regenerateLayout()
        } else if (sideBySide) {
            forEachSideBySidechild(0f, 0f, mouseX, mouseY) { child, _, _, mx, my ->
                child.onMouseClickedInternal(button, mx, my)
            }
        } else {
            super.onMouseClickedInternal(button, mouseX, mouseY)
        }
    }

    private inline fun forEachSideBySidechild(
        xOffset: Float, yOffset: Float, mouseX: Float, mouseY: Float,
        action: (Element<MarkdownStyle, ElementaExtractor>, Float, Float, Float, Float) -> Unit
    ) {
        val baseX = xOffset + extraXOffset
        val baseY = yOffset + extraYOffset
        val baseMouseX = mouseX - extraXOffset
        val baseMouseY = mouseY - extraYOffset
        imageChild?.let { action(it, baseX, baseY + imageOffsetY, baseMouseX, baseMouseY - imageOffsetY) }
        for (child in restChildren) {
            action(
                child, baseX + restOffsetX, baseY + restOffsetY,
                baseMouseX - restOffsetX, baseMouseY - restOffsetY
            )
        }
    }

    companion object {
        private val closedImage = McImage(Icons.EXPANDABLE_CLOSED)
        private val openedImage = McImage(Icons.EXPANDABLE_OPENED)
        private val iconColor = Color.WHITE
        private val iconShadowColor = Utils.getShadowColor(iconColor)
        private const val IMAGE_GAP = 4f
        private const val MIN_REST_WIDTH = 80f

        private val textField = TextElement::class.java.getDeclaredField("text").apply { isAccessible = true }
        private fun isBlankText(element: Element<*, *>): Boolean =
            element is TextElement<*, *> && (textField.get(element) as String).isBlank()

        private fun isImage(element: Element<*, *>): Boolean {
            // Check if this element, or it's only child, is an image
            if (element is ImageElement<*, *, *>) return true
            val meaningful = element.children.filterNot { isBlankText(it) }
            return meaningful.size == 1 && isImage(meaningful[0])
        }
    }
}