package top.schlen.terminal.ipc;

import android.os.Parcel;
import android.os.Parcelable;

public final class InputBatch implements Parcelable {
    public final String sessionId;
    public final byte[] bytes;
    public final long clientSequence;

    public InputBatch(String sessionId, byte[] bytes, long clientSequence) {
        this.sessionId = sessionId;
        this.bytes = bytes;
        this.clientSequence = clientSequence;
    }

    protected InputBatch(Parcel in) {
        sessionId = in.readString();
        bytes = in.createByteArray();
        clientSequence = in.readLong();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(sessionId);
        dest.writeByteArray(bytes);
        dest.writeLong(clientSequence);
    }

    public static final Creator<InputBatch> CREATOR = new Creator<InputBatch>() {
        @Override
        public InputBatch createFromParcel(Parcel in) {
        String sessionId = in.readString();
        byte[] bytes = in.createByteArray();
        long clientSequence = in.readLong();
        return new InputBatch(sessionId, bytes, clientSequence);
        }

        @Override
        public InputBatch[] newArray(int size) {
            return new InputBatch[size];
        }
    };
}
