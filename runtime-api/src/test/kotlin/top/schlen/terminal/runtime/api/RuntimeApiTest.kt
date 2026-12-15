package top.schlen.terminal.runtime.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeApiTest {
    @Test
    fun capabilitiesAreDistinct() {
        assertTrue(RuntimeCapabilities.PROOT.guestKernel.not())
        assertTrue(RuntimeCapabilities.QEMU_TCG.guestKernel)
        assertEquals(2, ResourceLimits.QEMU_DEFAULT.vcpus)
    }

    @Test
    fun sshRouteTableAllocatesUniquePorts() {
        val table = SshRouteTable()
        val a = table.allocate("a", RuntimeType.PROOT, "key")
        val b = table.allocate("b", RuntimeType.QEMU_TCG, "key")
        assertTrue(a.hostPort != b.hostPort)
    }

    @Test
    fun configStoreProjectsAcrossInstances() {
        val store = SharedConfigStore()
        store.publish(AgentConfigProjection("grok", "p1", "/grok/config.toml", "/grok/session", "wb", null, 1))
        store.publish(AgentConfigProjection("grok", "q1", "/grok/config.toml", "/grok/session", "wb", null, 1))
        assertEquals(2, store.forInstance("p1").size + store.forInstance("q1").size)
    }

    @Test
    fun qemuCommandUsesMttcgAndNineP() {
        val spec = InstanceSpec(
            id = "q1",
            name = "qemu",
            config = RuntimeConfig(RuntimeType.QEMU_TCG, "Alpine", Architecture.AARCH64, ResourceLimits.QEMU_DEFAULT),
        )
        val cmd = QemuCommandBuilder("/bin/qemu-system-aarch64").build(
            spec,
            "/boot/Image",
            "/boot/initrd",
            "/disk.qcow2",
            "/sdcard",
            22200,
        )
        assertTrue(cmd.contains("tcg,thread=multi"))
        assertTrue(cmd.contains("virtio-9p-device,fsdev=sdcard,mount_tag=sdcard"))
    }
}
