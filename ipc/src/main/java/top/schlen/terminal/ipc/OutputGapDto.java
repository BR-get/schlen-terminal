package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class OutputGapDto implements Parcelable {
    public final String sessionId;
    public final long fromSequence;
    public final long toSequence;
    public final String reason;

    public OutputGapDto(String sessionId, long fromSequence, long toSequence, String reason) {
        this.sessionId = sessionId;
        this.fromSequence = fromSequence;
        this.toSequence = toSequence;
        this.reason = reason;
    }

    protected OutputGapDto(Parcel in) {
        sessionId = in.readString();
        fromSequence = in.readLong();
        toSequence = in.readLong();
        reason = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(sessionId);
        dest.writeLong(fromSequence);
        dest.writeLong(toSequence);
        dest.writeString(reason);
    }

    public static final Creator<OutputGapDto> CREATOR = new Creator<OutputGapDto>() {
        @Override
        public OutputGapDto createFromParcel(Parcel in) {
        String sessionId = in.readString();
        long fromSequence = in.readLong();
        long toSequence = in.readLong();
        String reason = in.readString();
        return new OutputGapDto(sessionId, fromSequence, toSequence, reason);
        }

        @Override
        public OutputGapDto[] newArray(int size) {
            return new OutputGapDto[size];
        }
    };
}
