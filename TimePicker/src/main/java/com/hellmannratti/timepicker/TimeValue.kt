package com.hellmannratti.timepicker

import androidx.compose.runtime.Immutable

@Immutable
data class TimeValue(
    val hour: Int,  // 0..23
    val minute: Int // 0..59
)
