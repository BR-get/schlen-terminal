package top.schlen.terminal.coremodel

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusMachinesTest {
    @Test
    fun instanceAllowsCreatingToReady() {
        assertTrue(StatusMachines.canTransition("Instance", "creating", "ready"))
    }

    @Test
    fun instanceRejectsStoppedToRunning() {
        assertFalse(StatusMachines.canTransition("Instance", "stopped", "running"))
    }
}
