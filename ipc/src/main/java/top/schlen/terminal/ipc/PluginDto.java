package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class PluginDto implements Parcelable {
    public final String id;
    public final String name;
    public final String version;
    public final String installStatus;
    public final String runtimeStatus;
    public final String capabilityGrants;

    public PluginDto(String id, String name, String version, String installStatus, String runtimeStatus, String capabilityGrants) {
        this.id = id;
        this.name = name;
        this.version = version;
        this.installStatus = installStatus;
        this.runtimeStatus = runtimeStatus;
        this.capabilityGrants = capabilityGrants;
    }

    protected PluginDto(Parcel in) {
        id = in.readString();
        name = in.readString();
        version = in.readString();
        installStatus = in.readString();
        runtimeStatus = in.readString();
        capabilityGrants = in.readString();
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
        dest.writeString(runtimeStatus);
        dest.writeString(capabilityGrants);
    }

    public static final Creator<PluginDto> CREATOR = new Creator<PluginDto>() {
        @Override
        public PluginDto createFromParcel(Parcel in) {
        String id = in.readString();
        String name = in.readString();
        String version = in.readString();
        String installStatus = in.readString();
        String runtimeStatus = in.readString();
        String capabilityGrants = in.readString();
        return new PluginDto(id, name, version, installStatus, runtimeStatus, capabilityGrants);
        }

        @Override
        public PluginDto[] newArray(int size) {
            return new PluginDto[size];
        }
    };
}
