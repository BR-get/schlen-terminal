package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class SnapshotDto implements Parcelable {
    public final String id;
    public final String type;
    public final String targetId;
    public final String path;
    public final String hash;
    public final String status;
    public final String credentialPolicy;
    public final long createdAt;

    public SnapshotDto(String id, String type, String targetId, String path, String hash, String status, String credentialPolicy, long createdAt) {
        this.id = id;
        this.type = type;
        this.targetId = targetId;
        this.path = path;
        this.hash = hash;
        this.status = status;
        this.credentialPolicy = credentialPolicy;
        this.createdAt = createdAt;
    }

    protected SnapshotDto(Parcel in) {
        id = in.readString();
        type = in.readString();
        targetId = in.readString();
        path = in.readString();
        hash = in.readString();
        status = in.readString();
        credentialPolicy = in.readString();
        createdAt = in.readLong();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(type);
        dest.writeString(targetId);
        dest.writeString(path);
        dest.writeString(hash);
        dest.writeString(status);
        dest.writeString(credentialPolicy);
        dest.writeLong(createdAt);
    }

    public static final Creator<SnapshotDto> CREATOR = new Creator<SnapshotDto>() {
        @Override
        public SnapshotDto createFromParcel(Parcel in) {
        String id = in.readString();
        String type = in.readString();
        String targetId = in.readString();
        String path = in.readString();
        String hash = in.readString();
        String status = in.readString();
        String credentialPolicy = in.readString();
        long createdAt = in.readLong();
        return new SnapshotDto(id, type, targetId, path, hash, status, credentialPolicy, createdAt);
        }

        @Override
        public SnapshotDto[] newArray(int size) {
            return new SnapshotDto[size];
        }
    };
}
