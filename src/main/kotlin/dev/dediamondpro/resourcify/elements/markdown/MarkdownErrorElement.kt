/*
 * This file is part of Resourcify
 * Copyright (C) 2026 DeDiamondPro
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

import dev.dediamondpro.minemark.MineMarkCore
import dev.dediamondpro.minemark.error.DefaultErrorResponseFactory
import dev.dediamondpro.minemark.error.ErrorResponseFactory
import dev.dediamondpro.minemark.style.Style

class MarkdownErrorElement<S : Style, R>(val core: MineMarkCore<S, R>) : DefaultErrorResponseFactory<S, R>(core) {
    override fun buildMarkdown(
        phase: ErrorResponseFactory.Phase,
        exception: Throwable
    ): String {
        return buildString {
            append("# An error has occurred\n")
            append("An error has occurred")
            if (phase != ErrorResponseFactory.Phase.UNKNOWN) {
                append(" during the ").append(phase.name.lowercase().replace('_', ' ')).append(" phase")
            }
            append(" of the Markdown: `").append(exception.javaClass.getName()).append("`\n\n")
            if (isMineMarkError(exception)) {
                append("This appears to be a bug in MineMark, please [report it here](")
                    .append("https://github.com/DeDiamondPro/MineMark/issues").append(").\n\n")
            } else {
                append("This appears to be a bug in Resourcify, please [report it here](")
                    .append("https://github.com/DeDiamondPro/Resourcify/issues").append(").\n\n")
            }
            append("```\n").append(getStackTrace(exception, 50).replace("```", "` ` `")).append("\n```\n")
        }
    }
}