package top.schlen.terminal.agent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineRegistryTest {
    @Test
    fun sourceBuildStrategyIsRecorded() {
        assertTrue(EngineRegistryDefaults.grokBuild.source.buildScript != null)
        assertTrue(EngineRegistryDefaults.openCode.source.buildScript != null)
    }

    @Test
    fun freehandIsRegisteredWithoutInventingRepository() {
        val freehand = EngineRegistryDefaults.freehand
        assertFalse(freehand.name.isBlank())
        assertTrue(freehand.source.repository == null)
    }

    @Test
    fun firstEnginesSupportBothRuntimes() {
        assertTrue(EngineRegistryDefaults.grokBuild.runtimeSupport.supportsProot)
        assertTrue(EngineRegistryDefaults.grokBuild.runtimeSupport.supportsQemu)
        assertTrue(EngineRegistryDefaults.openCode.runtimeSupport.supportsQemu)
    }
}
