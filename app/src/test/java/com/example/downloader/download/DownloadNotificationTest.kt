package com.example.downloader.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DownloadNotificationTest {

    @Test
    fun buildIntentData_sameTaskDifferentActions_differentUris() {
        val pause = DownloadNotification.buildIntentData("task1", DownloadActionReceiver.ACTION_PAUSE)
        val cancel = DownloadNotification.buildIntentData("task1", DownloadActionReceiver.ACTION_CANCEL)

        assertNotEquals(pause, cancel)
    }

    @Test
    fun buildIntentData_differentTasks_differentUris() {
        val first = DownloadNotification.buildIntentData("task1", DownloadActionReceiver.ACTION_PAUSE)
        val second = DownloadNotification.buildIntentData("task2", DownloadActionReceiver.ACTION_PAUSE)

        assertNotEquals(first, second)
    }

    @Test
    fun buildIntentData_containsTaskAndAction() {
        val data = DownloadNotification.buildIntentData("task1", DownloadActionReceiver.ACTION_RESUME)

        assertEquals("mediaro://task/task1/${DownloadActionReceiver.ACTION_RESUME}", data)
    }
}
