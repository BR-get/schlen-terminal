package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class RuntimeErrorDto implements Parcelable {
    public final String code;
    public final String message;
    public final String targetType;
    public final String targetId;
    public final long timestamp;

    public RuntimeErrorDto(String code, String message, String targetType, String targetId, long timestamp) {
        this.code = code;
        this.message = message;
        this.targetType = targetType;
        this.targetId = targetId;
        this.timestamp = timestamp;
    }

    protected RuntimeErrorDto(Parcel in) {
        code = in.readString();
        message = in.readString();
        targetType = in.readString();
        targetId = in.readString();
        timestamp = in.readLong();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(code);
        dest.writeString(message);
        dest.writeString(targetType);
        dest.writeString(targetId);
        dest.writeLong(timestamp);
    }

    public static final Creator<RuntimeErrorDto> CREATOR = new Creator<RuntimeErrorDto>() {
        @Override
        public RuntimeErrorDto createFromParcel(Parcel in) {
        String code = in.readString();
        String message = in.readString();
        String targetType = in.readString();
        String targetId = in.readString();
        long timestamp = in.readLong();
        return new RuntimeErrorDto(code, message, targetType, targetId, timestamp);
        }

        @Override
        public RuntimeErrorDto[] newArray(int size) {
            return new RuntimeErrorDto[size];
        }
    };
}
