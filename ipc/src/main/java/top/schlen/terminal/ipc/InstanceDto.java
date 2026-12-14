package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class InstanceDto implements Parcelable {
    public final String id;
    public final String name;
    public final String distro;
    public final String status;
    public final String rootfsPath;
    public final String workingDirRef;
    public final String environmentProfileRef;
    public final long createdAt;
    public final long updatedAt;

    public InstanceDto(String id, String name, String distro, String status, String rootfsPath, String workingDirRef, String environmentProfileRef, long createdAt, long updatedAt) {
        this.id = id;
        this.name = name;
        this.distro = distro;
        this.status = status;
        this.rootfsPath = rootfsPath;
        this.workingDirRef = workingDirRef;
        this.environmentProfileRef = environmentProfileRef;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    protected InstanceDto(Parcel in) {
        id = in.readString();
        name = in.readString();
        distro = in.readString();
        status = in.readString();
        rootfsPath = in.readString();
        workingDirRef = in.readString();
        environmentProfileRef = in.readString();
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
        dest.writeString(name);
        dest.writeString(distro);
        dest.writeString(status);
        dest.writeString(rootfsPath);
        dest.writeString(workingDirRef);
        dest.writeString(environmentProfileRef);
        dest.writeLong(createdAt);
        dest.writeLong(updatedAt);
    }

    public static final Creator<InstanceDto> CREATOR = new Creator<InstanceDto>() {
        @Override
        public InstanceDto createFromParcel(Parcel in) {
        String id = in.readString();
        String name = in.readString();
        String distro = in.readString();
        String status = in.readString();
        String rootfsPath = in.readString();
        String workingDirRef = in.readString();
        String environmentProfileRef = in.readString();
        long createdAt = in.readLong();
        long updatedAt = in.readLong();
        return new InstanceDto(id, name, distro, status, rootfsPath, workingDirRef, environmentProfileRef, createdAt, updatedAt);
        }

        @Override
        public InstanceDto[] newArray(int size) {
            return new InstanceDto[size];
        }
    };
}
