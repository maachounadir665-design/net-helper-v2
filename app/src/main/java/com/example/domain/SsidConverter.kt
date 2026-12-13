package com.example.domain

object SsidConverter {
  const val MAX_INPUT_LENGTH = 64

  private val MAPPING: Map<Char, Char> = mapOf(
    'f' to '0', '0' to 'f',
    'e' to '1', '1' to 'e',
    'd' to '2', '2' to 'd',
    'c' to '3', '3' to 'c',
    'b' to '4', '4' to 'b',
    'a' to '5', '5' to 'a',
    '6' to '9', '9' to '6',
    '7' to '8', '8' to '7',
  )

  enum class ConversionFormat {
    FH_TO_WLAN,
    WLAN_TO_FH,
  }

  enum class PrefixMode {
    PREFIX_FH,
    SUFFIX_FH,
    PREFIX_WLAN,
    SUFFIX_WLAN,
    RAW_SEGMENT,
  }

  sealed interface ConversionResult {
    data object Empty : ConversionResult

    data class Success(
      val originalInput: String,
      val cleanedInput: String,
      val segment: String,
      val output: String,
      val prefixMode: PrefixMode,
      val format: ConversionFormat,
    ) : ConversionResult

    sealed interface Warning : ConversionResult {
      data object MissingSegment : Warning
      data object InputTooLong : Warning
      data class InvalidCharacter(val invalidChar: Char) : Warning
    }
  }

  fun convert(
    raw: String,
    format: ConversionFormat = ConversionFormat.FH_TO_WLAN,
  ): ConversionResult {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
      return ConversionResult.Empty
    }
    if (trimmed.length > MAX_INPUT_LENGTH) {
      return ConversionResult.Warning.InputTooLong
    }

    val cleaned = trimmed.lowercase()
    val (segment, prefixMode) = when (format) {
      ConversionFormat.FH_TO_WLAN -> when {
        cleaned.startsWith("fh_") -> cleaned.removePrefix("fh_") to PrefixMode.PREFIX_FH
        cleaned.endsWith("_fh") -> cleaned.removeSuffix("_fh") to PrefixMode.SUFFIX_FH
        else -> cleaned to PrefixMode.RAW_SEGMENT
      }
      ConversionFormat.WLAN_TO_FH -> when {
        cleaned.startsWith("wlan_") -> cleaned.removePrefix("wlan_") to PrefixMode.PREFIX_WLAN
        cleaned.startsWith("wlan") -> cleaned.removePrefix("wlan") to PrefixMode.PREFIX_WLAN
        cleaned.endsWith("_wlan") -> cleaned.removeSuffix("_wlan") to PrefixMode.SUFFIX_WLAN
        else -> cleaned to PrefixMode.RAW_SEGMENT
      }
    }

    if (segment.isEmpty()) {
      return ConversionResult.Warning.MissingSegment
    }

    val outBuilder = StringBuilder(segment.length)
    for (ch in segment) {
      val mapped = MAPPING[ch] ?: return ConversionResult.Warning.InvalidCharacter(ch)
      outBuilder.append(mapped)
    }

    val outputPrefix = when (format) {
      ConversionFormat.FH_TO_WLAN -> "wlan"
      ConversionFormat.WLAN_TO_FH -> "fh_"
    }

    return ConversionResult.Success(
      originalInput = trimmed,
      cleanedInput = cleaned,
      segment = segment,
      output = "$outputPrefix$outBuilder",
      prefixMode = prefixMode,
      format = format,
    )
  }
}
