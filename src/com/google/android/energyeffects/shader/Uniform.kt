/*
 * SPDX-License-Identifier: Apache-2.0
 */

package com.google.android.energyeffects.shader

/** A uniform of the energy shader, keyed by its name in the AGSL source. */
sealed interface Uniform {
    val name: String
}

/** A float uniform. */
open class FloatUniform(override val name: String) : Uniform {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        other as FloatUniform
        return name == other.name
    }

    override fun hashCode(): Int = name.hashCode() * 31

    override fun toString(): String = "FloatUniform(name='$name')"
}

/** A float uniform in dp, scaled by the display density before it reaches the shader. */
class DpUniform(override val name: String) : FloatUniform(name) {
    override fun toString(): String = "DpUniform(name='$name')"
}

/** An int uniform. */
class IntUniform(override val name: String) : Uniform {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        other as IntUniform
        return name == other.name
    }

    override fun hashCode(): Int = name.hashCode() * 31

    override fun toString(): String = "IntUniform(name='$name')"
}

/** A `layout(color)` uniform, set from a color int or a Compose color. */
class ColorUniform(override val name: String) : Uniform {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        other as ColorUniform
        return name == other.name
    }

    override fun hashCode(): Int = name.hashCode() * 31

    override fun toString(): String = "ColorUniform(name='$name')"
}

/** A float array uniform. */
open class FloatArrayUniform(override val name: String) : Uniform {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        other as FloatArrayUniform
        return name == other.name
    }

    override fun hashCode(): Int = name.hashCode() * 31

    override fun toString(): String = "FloatArrayUniform(name='$name')"
}

/** A float array uniform in dp, scaled by the display density before it reaches the shader. */
class DpArrayUniform(override val name: String) : FloatArrayUniform(name) {
    override fun toString(): String = "DpArrayUniform(name='$name')"
}

/** A child shader uniform. */
class ShaderUniform(override val name: String) : Uniform {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        other as ShaderUniform
        return name == other.name
    }

    override fun hashCode(): Int = name.hashCode() * 31

    override fun toString(): String = "ShaderUniform(name='$name')"
}
