package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class SessionDto implements Parcelable {
    public final String id;
    public final String title;
    public final String engineRef;
    public final String providerRef;
    public final String providerSnapshotRef;
    public final String instanceRef;
    public final String promptHookProfileRef;
    public final String status;
    public final String workingDirRef;
    public final String environmentProfileRef;
    public final String migrationType;
    public final long createdAt;
    public final long updatedAt;

    public SessionDto(String id, String title, String engineRef, String providerRef, String providerSnapshotRef, String instanceRef, String promptHookProfileRef, String status, String workingDirRef, String environmentProfileRef, String migrationType, long createdAt, long updatedAt) {
        this.id = id;
        this.title = title;
        this.engineRef = engineRef;
        this.providerRef = providerRef;
        this.providerSnapshotRef = providerSnapshotRef;
        this.instanceRef = instanceRef;
        this.promptHookProfileRef = promptHookProfileRef;
        this.status = status;
        this.workingDirRef = workingDirRef;
        this.environmentProfileRef = environmentProfileRef;
        this.migrationType = migrationType;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    protected SessionDto(Parcel in) {
        id = in.readString();
        title = in.readString();
        engineRef = in.readString();
        providerRef = in.readString();
        providerSnapshotRef = in.readString();
        instanceRef = in.readString();
        promptHookProfileRef = in.readString();
        status = in.readString();
        workingDirRef = in.readString();
        environmentProfileRef = in.readString();
        migrationType = in.readString();
        createdAt = in.readLong();
        updatedAt = in.readLong();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(title);
        dest.writeString(engineRef);
        dest.writeString(providerRef);
        dest.writeString(providerSnapshotRef);
        dest.writeString(instanceRef);
        dest.writeString(promptHookProfileRef);
        dest.writeString(status);
        dest.writeString(workingDirRef);
        dest.writeString(environmentProfileRef);
        dest.writeString(migrationType);
        dest.writeLong(createdAt);
        dest.writeLong(updatedAt);
    }

    public static final Creator<SessionDto> CREATOR = new Creator<SessionDto>() {
        @Override
        public SessionDto createFromParcel(Parcel in) {
        String id = in.readString();
        String title = in.readString();
        String engineRef = in.readString();
        String providerRef = in.readString();
        String providerSnapshotRef = in.readString();
        String instanceRef = in.readString();
        String promptHookProfileRef = in.readString();
        String status = in.readString();
        String workingDirRef = in.readString();
        String environmentProfileRef = in.readString();
        String migrationType = in.readString();
        long createdAt = in.readLong();
        long updatedAt = in.readLong();
        return new SessionDto(id, title, engineRef, providerRef, providerSnapshotRef, instanceRef, promptHookProfileRef, status, workingDirRef, environmentProfileRef, migrationType, createdAt, updatedAt);
        }

        @Override
        public SessionDto[] newArray(int size) {
            return new SessionDto[size];
        }
    };
}
