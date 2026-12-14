package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class OutputBatchDto implements Parcelable {
    public final String sessionId;
    public final long startSequence;
    public final long endSequence;
    public final long timestamp;
    public final byte[] bytes;
    public final boolean truncated;

    public OutputBatchDto(String sessionId, long startSequence, long endSequence, long timestamp, byte[] bytes, boolean truncated) {
        this.sessionId = sessionId;
        this.startSequence = startSequence;
        this.endSequence = endSequence;
        this.timestamp = timestamp;
        this.bytes = bytes;
        this.truncated = truncated;
    }

    protected OutputBatchDto(Parcel in) {
        sessionId = in.readString();
        startSequence = in.readLong();
        endSequence = in.readLong();
        timestamp = in.readLong();
        bytes = in.createByteArray();
        truncated = in.readInt() != 0;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(sessionId);
        dest.writeLong(startSequence);
        dest.writeLong(endSequence);
        dest.writeLong(timestamp);
        dest.writeByteArray(bytes);
        dest.writeInt(truncated ? 1 : 0);
    }

    public static final Creator<OutputBatchDto> CREATOR = new Creator<OutputBatchDto>() {
        @Override
        public OutputBatchDto createFromParcel(Parcel in) {
        String sessionId = in.readString();
        long startSequence = in.readLong();
        long endSequence = in.readLong();
        long timestamp = in.readLong();
        byte[] bytes = in.createByteArray();
        boolean truncated = in.readInt() != 0;
        return new OutputBatchDto(sessionId, startSequence, endSequence, timestamp, bytes, truncated);
        }

        @Override
        public OutputBatchDto[] newArray(int size) {
            return new OutputBatchDto[size];
        }
    };
}
