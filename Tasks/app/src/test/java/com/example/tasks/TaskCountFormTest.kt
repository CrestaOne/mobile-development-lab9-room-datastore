package com.example.tasks

import com.example.tasks.ui.common.TaskCountForm
import com.example.tasks.ui.common.taskCountForm
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskCountFormTest {

    @Test
    fun oneForm_usedForOneTwentyOneAndHundredOne() {
        assertEquals(TaskCountForm.ONE, taskCountForm(1))
        assertEquals(TaskCountForm.ONE, taskCountForm(21))
        assertEquals(TaskCountForm.ONE, taskCountForm(101))
    }

    @Test
    fun fewAndManyForms_respectTeensAndLastDigit() {
        listOf(2, 3, 4, 22, 24, 102).forEach { count ->
            assertEquals("count=$count", TaskCountForm.FEW, taskCountForm(count))
        }
        listOf(0, 5, 10, 11, 12, 13, 14, 20, 25, 111).forEach { count ->
            assertEquals("count=$count", TaskCountForm.MANY, taskCountForm(count))
        }
    }
}
