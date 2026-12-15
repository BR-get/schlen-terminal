package top.schlen.terminal.runtime.api

class QemuCommandBuilder(
    private val binaryPath: String,
) {
    fun build(
        spec: InstanceSpec,
        kernelPath: String,
        initrdPath: String,
        diskPath: String,
        sharedDir: String,
        sshHostPort: Int,
        initPath: String? = null,
        controlDir: String? = null,
    ): List<String> {
        val resources = spec.config.resources
        val vcpus = resources.vcpus.coerceIn(1, 8)
        val memoryMb = resources.memoryMb.coerceIn(512, 16384)
        val initArg = if (initPath != null) " init=$initPath" else ""
        val append = "console=ttyAMA0 root=/dev/vda rw rootwait rootfstype=ext4$initArg"
        return listOf(
            binaryPath,
            "-machine", "virt",
            "-accel", "tcg,thread=multi",
            "-cpu", "cortex-a57",
            "-smp", vcpus.toString(),
            "-m", "${memoryMb}M",
            "-kernel", kernelPath,
            "-initrd", initrdPath,
            "-drive", "file=$diskPath,if=none,id=hd0,format=qcow2",
            "-device", "virtio-blk-device,drive=hd0",
            "-fsdev", "local,id=sdcard,path=$sharedDir,security_model=none",
            "-device", "virtio-9p-device,fsdev=sdcard,mount_tag=sdcard",
            *controlArgs(controlDir),
            "-netdev", "user,id=net0,hostfwd=tcp:127.0.0.1:$sshHostPort-:22",
            "-device", "virtio-net-device,netdev=net0",
            "-display", "none",
            "-serial", "stdio",
            "-monitor", "none",
            "-no-reboot",
            "-append", append,
        )
    }

    private fun controlArgs(controlDir: String?): Array<String> {
        if (controlDir.isNullOrBlank()) return emptyArray()
        return arrayOf(
            "-fsdev", "local,id=schlenctl,path=$controlDir,security_model=none",
            "-device", "virtio-9p-device,fsdev=schlenctl,mount_tag=schlenctl",
        )
    }
}
