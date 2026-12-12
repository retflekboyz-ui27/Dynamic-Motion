package com.example

import com.example.data.IslandSlotController
import com.example.data.LiveActivityEngine
import com.example.data.PreviewScenario
import com.example.model.ActivityCategory
import com.example.model.CapsuleLayoutMode
import com.example.model.DynamicConfig
import com.example.model.LiveActivity
import com.example.model.PriorityPreset
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class LiveActivityEngineTest {

    private lateinit var simulator: IslandSlotController

    @Before
    fun setup() {
        LiveActivityEngine.updateConfig(DynamicConfig())
        LiveActivityEngine.clearAllRealNotifications()
        simulator = IslandSlotController(simulationOnly = true)
        simulator.updateConfig(DynamicConfig())
    }

    @After
    fun tearDown() {
        simulator.clearSimulations()
        LiveActivityEngine.clearAllRealNotifications()
    }

    @Test
    fun threeCapsuleScenarioPopulatesAllThreeSlots() {
        simulator.loadScenario(PreviewScenario.TRIO)
        val state = simulator.slotState.value
        assertNotNull(state.left)
        assertNotNull(state.center)
        assertNotNull(state.right)
        assertEquals(ActivityCategory.CALL, state.center?.category)
    }

    @Test
    fun mostRecentlyOpenedActivityReturnsToCenterOnCollapse() {
        simulator.loadScenario(PreviewScenario.TRIO)
        val rightId = simulator.slotState.value.right!!.id

        simulator.expandActivity(rightId)
        assertEquals(rightId, simulator.slotState.value.expandedActivityId)

        simulator.collapsePanel()
        assertNull(simulator.slotState.value.expandedActivityId)
        assertEquals(rightId, simulator.slotState.value.center?.id)
    }

    @Test
    fun priorityPresetOrdersMusicFirstWhenConfigured() {
        simulator.updateConfig(DynamicConfig(priorityPreset = PriorityPreset.MUSIC_FIRST))
        simulator.loadScenario(PreviewScenario.TRIO)
        val state = simulator.slotState.value
        assertEquals(ActivityCategory.MUSIC, state.center?.category)
    }

    @Test
    fun singleCapsuleLayoutHidesSideCapsules() {
        simulator.updateConfig(DynamicConfig(layoutMode = CapsuleLayoutMode.SINGLE_CAPSULE))
        simulator.loadScenario(PreviewScenario.TRIO)
        val state = simulator.slotState.value
        assertNotNull(state.center)
        assertNull(state.left)
        assertNull(state.right)
    }

    @Test
    fun simulatedActivitiesNeverEnterRealOverlayEngine() {
        simulator.loadScenario(PreviewScenario.TRIO)
        assertEquals(3, simulator.slotState.value.activeCount)

        LiveActivityEngine.upsertActivity(
            LiveActivity(
                id = "sim_fake_call",
                packageName = "com.whatsapp",
                appLabel = "WhatsApp",
                category = ActivityCategory.CALL,
                title = "Simulated Call",
                isSimulated = true
            )
        )
        assertEquals(0, LiveActivityEngine.slotState.value.activeCount)
    }

    @Test
    fun androidSystemNotificationsAreIgnored() {
        LiveActivityEngine.upsertActivity(
            LiveActivity(
                id = "notif_android_usb",
                packageName = "android",
                appLabel = "Android System",
                category = ActivityCategory.SYSTEM,
                title = "USB debugging connected",
                notificationKey = "0|android|1|null|1000",
                isSimulated = false
            )
        )
        LiveActivityEngine.upsertActivity(
            LiveActivity(
                id = "notif_systemui_notice",
                packageName = "com.android.systemui",
                appLabel = "System UI",
                category = ActivityCategory.SYSTEM,
                title = "Screenshot saved",
                notificationKey = "0|com.android.systemui|2|null|1000",
                isSimulated = false
            )
        )
        assertEquals(0, LiveActivityEngine.slotState.value.activeCount)
    }
}
