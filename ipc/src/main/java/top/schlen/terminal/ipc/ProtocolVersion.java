package top.schlen.terminal.ipc;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;

public final class ProtocolVersion implements Parcelable {
    public final int major;
    public final int minor;
    public final int patch;
    public final int minSupportedMajor;
    public final Bundle featureMap;

    public ProtocolVersion(int major, int minor, int patch, int minSupportedMajor, Bundle featureMap) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
        this.minSupportedMajor = minSupportedMajor;
        this.featureMap = featureMap;
    }

    protected ProtocolVersion(Parcel in) {
        major = in.readInt();
        minor = in.readInt();
        patch = in.readInt();
        minSupportedMajor = in.readInt();
        featureMap = in.readBundle(getClass().getClassLoader());
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(major);
        dest.writeInt(minor);
        dest.writeInt(patch);
        dest.writeInt(minSupportedMajor);
        dest.writeBundle(featureMap);
    }

    public static final Creator<ProtocolVersion> CREATOR = new Creator<ProtocolVersion>() {
        @Override
        public ProtocolVersion createFromParcel(Parcel in) {
        int major = in.readInt();
        int minor = in.readInt();
        int patch = in.readInt();
        int minSupportedMajor = in.readInt();
        Bundle featureMap = in.readBundle(getClass().getClassLoader());
        return new ProtocolVersion(major, minor, patch, minSupportedMajor, featureMap);
        }

        @Override
        public ProtocolVersion[] newArray(int size) {
            return new ProtocolVersion[size];
        }
    };
}
