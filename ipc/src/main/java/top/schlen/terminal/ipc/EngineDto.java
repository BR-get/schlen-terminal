package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class EngineDto implements Parcelable {
    public final String id;
    public final String name;
    public final String version;
    public final String installStatus;
    public final String executablePath;
    public final String capabilityFlags;

    public EngineDto(String id, String name, String version, String installStatus, String executablePath, String capabilityFlags) {
        this.id = id;
        this.name = name;
        this.version = version;
        this.installStatus = installStatus;
        this.executablePath = executablePath;
        this.capabilityFlags = capabilityFlags;
    }

    protected EngineDto(Parcel in) {
        id = in.readString();
        name = in.readString();
        version = in.readString();
        installStatus = in.readString();
        executablePath = in.readString();
        capabilityFlags = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(name);
        dest.writeString(version);
        dest.writeString(installStatus);
        dest.writeString(executablePath);
        dest.writeString(capabilityFlags);
    }

    public static final Creator<EngineDto> CREATOR = new Creator<EngineDto>() {
        @Override
        public EngineDto createFromParcel(Parcel in) {
        String id = in.readString();
        String name = in.readString();
        String version = in.readString();
        String installStatus = in.readString();
        String executablePath = in.readString();
        String capabilityFlags = in.readString();
        return new EngineDto(id, name, version, installStatus, executablePath, capabilityFlags);
        }

        @Override
        public EngineDto[] newArray(int size) {
            return new EngineDto[size];
        }
    };
}
