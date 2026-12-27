package com.example.tasks.ui.common

/** Русская форма существительного для целого количества задач. */
enum class TaskCountForm {
    ONE,
    FEW,
    MANY
}

fun taskCountForm(count: Int): TaskCountForm {
    val lastTwo = count % 100
    val lastOne = count % 10
    return when {
        lastOne == 1 && lastTwo != 11 -> TaskCountForm.ONE
        lastOne in 2..4 && lastTwo !in 12..14 -> TaskCountForm.FEW
        else -> TaskCountForm.MANY
    }
}
