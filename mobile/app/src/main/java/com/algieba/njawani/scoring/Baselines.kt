package com.algieba.njawani.scoring

/**
 * Raw score a neatly written suku typically gets. Some shapes score low even when written well
 * (marks far from the letter, forms people write differently from the font), so scores are divided
 * by this. From 64 neat samples, each pulled toward [GENERAL_BASELINE] as if by two more samples.
 * Depends on every constant of the scorer: recompute after changing one (write-feature-plan.md §9).
 */
fun baseline(suku: String) = BASELINES[suku] ?: GENERAL_BASELINE

/** For suku without samples yet. */
const val GENERAL_BASELINE = 0.345f

private val BASELINES = mapOf(
    "ꦏꦶꦂ" to 0.247f,
    "ꦏꦸ" to 0.386f,
    "ꦏꦸꦂ" to 0.329f,
    "ꦏ꧀" to 0.339f,
    "ꦒ" to 0.295f,
    "ꦒꦼ" to 0.300f,
    "ꦕꦁ" to 0.422f,
    "ꦗ" to 0.370f,
    "ꦗꦃ" to 0.210f,
    "ꦗꦼ" to 0.299f,
    "ꦠ" to 0.537f,
    "ꦠꦶ" to 0.334f,
    "ꦠ꧀" to 0.377f,
    "ꦣꦁ" to 0.361f,
    "ꦣꦸ" to 0.383f,
    "ꦤꦸꦁ" to 0.333f,
    "ꦤ꧀ꦏꦼ" to 0.289f,
    "ꦤ꧀ꦝꦸ" to 0.394f,
    "ꦤ꧀ꦠ" to 0.336f,
    "ꦤ꧀ꦥꦺꦴ" to 0.239f,
    "ꦤ꧀ꦱꦼ" to 0.254f,
    "ꦥ" to 0.581f,
    "ꦥ꧀" to 0.351f,
    "ꦥ꧀ꦠꦺꦴ" to 0.313f,
    "ꦧꦸ" to 0.312f,
    "ꦩ" to 0.463f,
    "ꦩ꧀" to 0.421f,
    "ꦩ꧀ꦥꦸ" to 0.407f,
    "ꦫ" to 0.275f,
    "ꦫꦸ" to 0.400f,
    "ꦭ" to 0.421f,
    "ꦭꦶ" to 0.320f,
    "ꦭꦸ" to 0.441f,
    "ꦭ꧀" to 0.330f,
    "ꦮꦼ" to 0.353f,
    "ꦱ" to 0.405f,
    "ꦱꦶ" to 0.333f,
    "ꦱ꧀" to 0.366f,
    "ꦱ꧀ꦫ" to 0.310f,
)
