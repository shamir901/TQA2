package ai.ashna.tqrespec.data

/**
 * In-game rules for attribute/skill point math, ported from TQRespec's
 * attribute modifier rules (GPL-3.0).
 */
object GameRules {
    /** Attribute increments follow the game: attributes rise in steps of 4. */
    const val ATTRIBUTE_STEP = 4

    /** Each attribute point invested equals 1 available point; health/energy differ. */
    const val POINTS_PER_ATTRIBUTE_STEP = 1

    /** Health and energy increase by 40 per point invested (game rule). */
    const val HEALTH_PER_STEP = 40
    const val ENERGY_PER_STEP = 40

    /** Cost in attribute points to raise an attribute by one "step". */
    fun attributeStepCost(attribute: Attribute): Int =
        when (attribute) {
            Attribute.HEALTH, Attribute.ENERGY -> 1
            else -> 1
        }

    fun attributeStepIncrement(attribute: Attribute): Float = when (attribute) {
        Attribute.HEALTH -> HEALTH_PER_STEP.toFloat()
        Attribute.ENERGY -> ENERGY_PER_STEP.toFloat()
        else -> ATTRIBUTE_STEP.toFloat()
    }

    fun canIncrease(current: Float, availablePoints: Int, attribute: Attribute): Boolean =
        availablePoints >= attributeStepCost(attribute) && current < MAX_VALUE

    fun canDecrease(current: Float, attribute: Attribute): Boolean =
        current - attributeStepIncrement(attribute) >= MIN_VALUE
}

enum class Attribute { STRENGTH, DEXTERITY, INTELLIGENCE, HEALTH, ENERGY }

private const val MAX_VALUE = 65000f
private const val MIN_VALUE = 0f
