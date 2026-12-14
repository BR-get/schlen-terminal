package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class RuntimeSnapshotMeta implements Parcelable {
    public final long stateVersion;
    public final int instanceCount;
    public final int sessionCount;
    public final int operationCount;
    public final int snapshotCount;
    public final ProtocolVersion protocolVersion;
    public final RuntimeCapabilities capabilities;

    public RuntimeSnapshotMeta(long stateVersion, int instanceCount, int sessionCount, int operationCount, int snapshotCount, ProtocolVersion protocolVersion, RuntimeCapabilities capabilities) {
        this.stateVersion = stateVersion;
        this.instanceCount = instanceCount;
        this.sessionCount = sessionCount;
        this.operationCount = operationCount;
        this.snapshotCount = snapshotCount;
        this.protocolVersion = protocolVersion;
        this.capabilities = capabilities;
    }

    protected RuntimeSnapshotMeta(Parcel in) {
        stateVersion = in.readLong();
        instanceCount = in.readInt();
        sessionCount = in.readInt();
        operationCount = in.readInt();
        snapshotCount = in.readInt();
        protocolVersion = (ProtocolVersion) in.readParcelable(getClass().getClassLoader());
        capabilities = (RuntimeCapabilities) in.readParcelable(getClass().getClassLoader());
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeLong(stateVersion);
        dest.writeInt(instanceCount);
        dest.writeInt(sessionCount);
        dest.writeInt(operationCount);
        dest.writeInt(snapshotCount);
        dest.writeParcelable(protocolVersion, flags);
        dest.writeParcelable(capabilities, flags);
    }

    public static final Creator<RuntimeSnapshotMeta> CREATOR = new Creator<RuntimeSnapshotMeta>() {
        @Override
        public RuntimeSnapshotMeta createFromParcel(Parcel in) {
        long stateVersion = in.readLong();
        int instanceCount = in.readInt();
        int sessionCount = in.readInt();
        int operationCount = in.readInt();
        int snapshotCount = in.readInt();
        ProtocolVersion protocolVersion = (ProtocolVersion) in.readParcelable(getClass().getClassLoader());
        RuntimeCapabilities capabilities = (RuntimeCapabilities) in.readParcelable(getClass().getClassLoader());
        return new RuntimeSnapshotMeta(stateVersion, instanceCount, sessionCount, operationCount, snapshotCount, protocolVersion, capabilities);
        }

        @Override
        public RuntimeSnapshotMeta[] newArray(int size) {
            return new RuntimeSnapshotMeta[size];
        }
    };
}
