package io.github.hazymorning.zuhause.design.catalog

import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.PreparedImage

/** A catalog backdrop ready to draw, with what the prepare step found; [image] is null for a generated one. */
internal data class PreparedBackdrop(val backdrop: Backdrop, val image: PreparedImage?)
